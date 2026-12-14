package dev.codex.go.runtime

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import dev.codex.go.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipFile

internal sealed interface CliUpdate {
    data object Idle : CliUpdate
    data object Checking : CliUpdate
    data object Current : CliUpdate
    data object Failed : CliUpdate
    data class Available(val asset: CliAsset) : CliUpdate
    data class Downloading(val asset: CliAsset, val percent: Int) : CliUpdate
    data class Ready(val asset: CliAsset, val file: File) : CliUpdate
}

// Verify the stream before making the file visible to the package installer.
internal fun CliAsset.copyVerified(input: InputStream, output: OutputStream?, progress: (Int) -> Unit) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(128 * 1024)
    var count = 0L
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        count += read
        check(count <= bytes)
        digest.update(buffer, 0, read)
        output?.write(buffer, 0, read)
        progress((count.toDouble() / bytes * 100).toInt())
    }
    check(count == bytes && digest.digest().joinToString("") { "%02x".format(it) } == sha256)
}

@Suppress("DEPRECATION")
internal fun CliAsset.verifyPackage(context: Context, file: File) {
    val manager = context.packageManager
    val flags = PackageManager.GET_SIGNING_CERTIFICATES
    val info = checkNotNull(manager.getPackageArchiveInfo(file.path, flags))
    check(info.packageName == InstalledCli.PACKAGE && info.versionName == version)
    check(checkNotNull(info.applicationInfo).flags and ApplicationInfo.FLAG_HAS_CODE == 0)
    val ours = checkNotNull(manager.getPackageInfo(context.packageName, flags).signingInfo).apkContentsSigners
    val theirs = checkNotNull(info.signingInfo).apkContentsSigners
    check(ours.isNotEmpty() && ours.toSet() == theirs.toSet())
    ZipFile(file).use { zip ->
        val entry = checkNotNull(zip.getEntry("assets/cli/manifest.json"))
        val manifest = zip.getInputStream(entry).bufferedReader().use { JSONObject(it.readText()) }
        check(manifest.getInt("format") == 1 && manifest.getString("abi") == BuildConfig.RUNTIME_ABI)
        check(manifest.getString("version") == version)
        val name = manifest.getJSONObject("bindings").getString("/opt/codex/bin/codex")
        check(name.matches(Regex("libguest_[a-f0-9]{16}[.]so")))
        check(zip.getEntry("lib/${BuildConfig.RUNTIME_ABI}/$name") != null)
    }
}

internal class CliUpdater(
    private val context: Context, private val scope: CoroutineScope, private val prefs: SharedPreferences
) {
    private val dir = File(context.cacheDir, "cli-updates")
    private val status = MutableStateFlow<CliUpdate>(CliUpdate.Idle)
    val state = status.asStateFlow()
    private val auto = MutableStateFlow(prefs.getBoolean("cliAuto", false))
    val automatic = auto.asStateFlow()
    private val network = context.getSystemService(ConnectivityManager::class.java)
    private var job: Job? = null
    private var automaticJob = false
    private fun installed() = InstalledCli.find(context)?.version ?: BuildConfig.CODEX_VERSION

    fun setAuto(enabled: Boolean) {
        prefs.edit().putBoolean("cliAuto", enabled).apply()
        auto.value = enabled
        if (enabled && !network.isActiveNetworkMetered) checkNow(true)
        if (!enabled && automaticJob) cancel()
    }

    fun onOpen() {
        if (job?.isActive == true) return
        val elapsed = System.currentTimeMillis() - prefs.getLong("cliChecked", 0L)
        if (auto.value && !network.isActiveNetworkMetered && elapsed !in 0L until 86_400_000L) {
            checkNow(true)
        } else if (prefs.contains("cliCached")) {
            val ready = status.value as? CliUpdate.Ready
            if (ready != null && ready.file.isFile && !AppUpdates.isAtLeast(installed(), ready.asset.version)) return
            runUpdate(false) {
                val info = JSONObject(prefs.getString("cliCached", null)!!)
                val asset = CliAsset(info.getString("version"), "", info.getString("sha256"), info.getLong("bytes"))
                if (AppUpdates.isAtLeast(installed(), asset.version) || !cached(asset).isFile) {
                    clearCache()
                    CliUpdate.Idle
                } else verifiedCache(asset)
            }
        }
    }

    private fun cached(asset: CliAsset): File {
        check(asset.sha256.matches(Regex("[0-9a-f]{64}")))
        return File(dir, "${asset.sha256}.apk")
    }

    private fun clearCache() {
        prefs.edit().remove("cliCached").apply()
        dir.deleteRecursively()
    }

    private suspend fun verifiedCache(asset: CliAsset): CliUpdate.Ready {
        val file = cached(asset)
        val task = currentCoroutineContext()
        try {
            file.inputStream().use { asset.copyVerified(it, null) { task.ensureActive() } }
            asset.verifyPackage(context, file)
            return CliUpdate.Ready(asset, file)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { clearCache(); throw e }
    }

    fun checkNow(background: Boolean = false) = runUpdate(background) {
        status.value = CliUpdate.Checking
        val asset = AppUpdates.newerCli(AppUpdates.releases(), installed(), BuildConfig.RUNTIME_ABI)
        val result = when {
            asset == null -> { clearCache(); CliUpdate.Current }
            cached(asset).exists() -> verifiedCache(asset)
            background && !network.isActiveNetworkMetered -> fetch(asset, true)
            else -> CliUpdate.Available(asset)
        }
        if (background) prefs.edit().putLong("cliChecked", System.currentTimeMillis()).apply()
        result
    }

    fun download(asset: CliAsset) = runUpdate(false) { fetch(asset, false) }
    fun cancel() { job?.cancel() }

    private fun runUpdate(background: Boolean, action: suspend () -> CliUpdate) {
        if (job?.isActive == true) return
        automaticJob = background
        job = scope.launch {
            status.value = try { withContext(Dispatchers.IO) { action() } }
            catch (cancelled: CancellationException) {
                status.value = CliUpdate.Idle
                throw cancelled
            } catch (_: Exception) { CliUpdate.Failed }
        }
    }

    private suspend fun fetch(asset: CliAsset, background: Boolean): CliUpdate {
        val task = currentCoroutineContext()
        status.value = CliUpdate.Downloading(asset, 0)
        clearCache()
        check(dir.mkdirs() || dir.isDirectory)
        val part = File(dir, "cli.part.apk")
        val connection = URL(asset.url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept-Encoding", "identity")
        try {
            check(connection.responseCode == 200 && connection.url.protocol == "https")
            var last = -1
            connection.inputStream.use { input ->
                part.outputStream().buffered().use { output ->
                    asset.copyVerified(input, output) { percent ->
                        task.ensureActive()
                        if (last != percent) {
                            if (background && network.isActiveNetworkMetered) throw CancellationException()
                            status.value = CliUpdate.Downloading(asset, percent)
                            last = percent
                        }
                    }
                }
            }
            asset.verifyPackage(context, part)
            task.ensureActive()
            val apk = cached(asset)
            check(part.renameTo(apk))
            val record = JSONObject().put("version", asset.version).put("sha256", asset.sha256).put("bytes", asset.bytes)
            prefs.edit().putString("cliCached", record.toString()).apply()
            return CliUpdate.Ready(asset, apk)
        } finally { connection.disconnect(); part.delete() }
    }
}

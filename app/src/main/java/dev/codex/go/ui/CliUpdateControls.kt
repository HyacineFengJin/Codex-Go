package dev.codex.go.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import dev.codex.go.runtime.CliUpdate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.codex.go.R
import dev.codex.go.i18n.tr
import dev.codex.go.runtime.EnginePhase
import dev.codex.go.runtime.EngineService
import dev.codex.go.runtime.EngineState
import dev.codex.go.runtime.InstalledCli

@Composable
internal fun CliUpdateControls(state: EngineState, engine: EngineService) {
    val context = LocalContext.current
    val updater = engine.cliUpdates
    val status by updater.state.collectAsState()
    val automatic by updater.automatic.collectAsState()
    var installedVersion by remember { mutableStateOf<String?>(null) }
    var installHint by remember(status) { mutableIntStateOf(0) }
    LifecycleResumeEffect(context) {
        installedVersion = InstalledCli.find(context)?.version
        onPauseOrDispose { }
    }
    val label = tr(R.string.use_independent_cli)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            val running = state.runningIndependentCli
            val installed = installedVersion
            val status = when {
                running != null -> tr(R.string.cli_pack_running, running)
                installed != null -> tr(R.string.cli_pack_installed, installed)
                else -> tr(R.string.cli_pack_not_installed)
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
        if (installedVersion != null || state.runningIndependentCli != null) {
            Switch(state.useIndependentCli, engine::setIndependentCli,
                enabled = !state.busy && state.phase != EnginePhase.Preparing,
                modifier = Modifier.semantics { contentDescription = label })
        }
    }
    val autoLabel = tr(R.string.cli_auto)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(autoLabel, style = MaterialTheme.typography.titleSmall)
            Text(tr(R.string.cli_auto_hint), style = MaterialTheme.typography.bodySmall)
        }
        Switch(automatic, updater::setAuto, modifier = Modifier.semantics { contentDescription = autoLabel })
    }
    when (val update = status) {
        CliUpdate.Checking -> Text(tr(R.string.app_update_checking))
        is CliUpdate.Downloading -> {
            LinearProgressIndicator(progress = { update.percent / 100f }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.cli_progress, update.asset.version, update.percent), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = updater::cancel) { Text(tr(R.string.cancel)) }
            }
        }
        is CliUpdate.Available -> Button(onClick = { updater.download(update.asset) }) {
            Text(tr(R.string.cli_download, update.asset.version, (update.asset.bytes + 999999) / 1000000))
        }
        is CliUpdate.Ready -> {
            val running = state.phase == EnginePhase.Ready
            val idle = !state.busy && !state.accountBusy && !state.loadingHistory && state.phase != EnginePhase.Preparing
            if (running || !idle) Text(tr(R.string.cli_stop_hint), style = MaterialTheme.typography.bodySmall)
            Button(enabled = idle, onClick = {
                if (running) {
                    engine.stopEngine(stopService = false)
                } else if (!update.file.isFile) {
                    updater.checkNow()
                } else {
                    try {
                        if (!context.packageManager.canRequestPackageInstalls()) {
                            installHint = R.string.cli_allow
                            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                        } else {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", update.file)
                            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            installHint = 0
                        }
                    } catch (_: Exception) { installHint = R.string.cli_failed }
                }
            }) { Text(if (running) tr(R.string.stop_local_environment) else tr(R.string.cli_install, update.asset.version)) }
            if (installHint != 0) Text(tr(installHint), style = MaterialTheme.typography.bodySmall)
        }
        else -> {
            if (update == CliUpdate.Failed) Text(tr(R.string.cli_failed), color = MaterialTheme.colorScheme.error)
            if (update == CliUpdate.Current) Text(tr(R.string.cli_current), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { updater.checkNow() }) { Text(tr(R.string.cli_check)) }
        }
    }
}

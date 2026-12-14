package dev.codex.go

import dev.codex.go.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream

class CliUpdateTest {
    private val digest = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private fun release(version: String, abi: String = "arm64-v8a"): JSONObject {
        val asset = JSONObject().put("name", "codex-cli-$version-$abi.apk").put("size", 3)
            .put("browser_download_url", "https://example.org/other.apk").put("digest", "sha256:$digest")
        return JSONObject().put("tag_name", "cli-v$version").put("assets", JSONArray().put(asset))
    }

    @Test fun selectsHighestStableByAbiAndReconstructsUrl() {
        val list = JSONArray().put(release("0.99.0")).put(release("0.100.0")).put(release("0.101.0", "x86_64"))
            .put(release("1.0.0").put("prerelease", true)).put(release("1.1.0").put("draft", true))
            .put(release("1.2.0").put("tag_name", "../other"))
        val asset = checkNotNull(AppUpdates.newerCli(list, "0.98.1", "arm64-v8a"))
        assertEquals("0.100.0", asset.version)
        assertEquals("${AppUpdates.RELEASES}/download/cli-v0.100.0/codex-cli-0.100.0-arm64-v8a.apk", asset.url)
        assertNull(AppUpdates.newerCli(list, "0.100.0", "arm64-v8a"))
    }

    @Test fun rejectsAssetsWithoutDigestOrSize() {
        for (key in listOf("size", "digest")) {
            val data = release("0.180.0")
            data.getJSONArray("assets").getJSONObject(0).remove(key)
            assertNull(AppUpdates.newerCli(JSONArray().put(data), "0.177.4", "arm64-v8a"))
        }
    }

    @Test fun rejectsShortLongOrCorruptDownloads() {
        val asset = CliAsset("1.0.0", "", digest, 3)
        for (text in listOf("ab", "abcd", "abd")) assertThrows(IllegalStateException::class.java) {
            asset.copyVerified(text.byteInputStream(), null) {}
        }
        val output = ByteArrayOutputStream()
        asset.copyVerified("abc".byteInputStream(), output) { assertEquals(100, it) }
        assertEquals("abc", output.toString())
    }
}

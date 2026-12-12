package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ota.OtaApkInstaller
import com.example.ota.OtaManifestParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OTA Starter", appName)
  }

  @Test
  fun `file provider resolves downloaded apk cache path`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val otaDir = File(context.cacheDir, "ota_updates").apply { mkdirs() }
    val fakeApk = File(otaDir, "ota_update.apk").apply { writeText("apk-bytes") }

    val uri = OtaApkInstaller.getApkContentUri(context, fakeApk)
    assertEquals("content", uri.scheme)
    assertEquals("${context.packageName}.fileprovider", uri.authority)
    assertTrue(uri.path?.contains("ota_updates_cache/ota_update.apk") == true)
  }

  @Test
  fun `manifest parser parses valid json and detects newer version`() {
    val json =
      """
      {
        "versionCode": 5,
        "versionName": "2.1.0",
        "apkUrl": "https://example.com/app-v2.1.0.apk",
        "sha256": "ABCDEF1234",
        "releaseNotes": "Bug fixes and OTA improvements",
        "forceUpdate": true
      }
      """.trimIndent()

    val manifest = OtaManifestParser.parse(json)
    assertEquals(5L, manifest.versionCode)
    assertEquals("2.1.0", manifest.versionName)
    assertEquals("https://example.com/app-v2.1.0.apk", manifest.apkUrl)
    assertEquals("abcdef1234", manifest.sha256)
    assertEquals("Bug fixes and OTA improvements", manifest.releaseNotes)
    assertTrue(manifest.forceUpdate)
    assertTrue(OtaManifestParser.isUpdateAvailable(installedVersionCode = 1L, remoteVersionCode = manifest.versionCode))
    assertFalse(OtaManifestParser.isUpdateAvailable(installedVersionCode = 5L, remoteVersionCode = manifest.versionCode))
  }

  @Test
  fun `hardcoded manifest url matches build config`() {
    val expected =
      "https://raw.githubusercontent.com/businesskingscopia-oss/update-center/main/spakifix%20apk/version.json"
    assertEquals(expected, BuildConfig.OTA_MANIFEST_URL)
    assertEquals(expected, com.example.ota.OtaViewModel.MANIFEST_URL)
  }
}

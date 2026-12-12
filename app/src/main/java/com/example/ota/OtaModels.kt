package com.example.ota

import org.json.JSONObject
import java.io.File

data class OtaManifest(
  val versionCode: Long,
  val versionName: String,
  val apkUrl: String,
  val releaseNotes: String = "",
  val sha256: String? = null,
  val forceUpdate: Boolean = false,
)

sealed interface OtaUpdateState {
  data object Idle : OtaUpdateState

  data object Checking : OtaUpdateState

  data class UpToDate(val checkedAtMillis: Long) : OtaUpdateState

  data class UpdateAvailable(val manifest: OtaManifest) : OtaUpdateState

  data class Downloading(
    val manifest: OtaManifest,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val progress: Float?,
  ) : OtaUpdateState

  data class AwaitingInstallPermission(
    val manifest: OtaManifest,
    val apkFile: File,
  ) : OtaUpdateState

  data class ReadyToInstall(
    val manifest: OtaManifest,
    val apkFile: File,
  ) : OtaUpdateState

  data class Error(
    val message: String,
    val retryableManifest: OtaManifest? = null,
  ) : OtaUpdateState
}

sealed interface OtaDownloadEvent {
  data class Progress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val progress: Float?,
  ) : OtaDownloadEvent

  data class Completed(val apkFile: File) : OtaDownloadEvent
}

object OtaManifestParser {
  fun parse(rawJson: String): OtaManifest {
    val json = JSONObject(rawJson)
    val versionCode = json.optLong("versionCode", -1L)
    require(versionCode > 0L) { "Manifest 'versionCode' must be a positive integer." }

    val versionName = json.optString("versionName", "").trim()
    require(versionName.isNotEmpty()) { "Manifest 'versionName' must not be empty." }

    val apkUrl = json.optString("apkUrl", "").trim()
    require(apkUrl.startsWith("https://") || apkUrl.startsWith("http://")) {
      "Manifest 'apkUrl' must be a valid HTTP/HTTPS URL."
    }

    val releaseNotes = json.optString("releaseNotes", "").trim()
    val sha256 =
      json.optString("sha256", "").trim().lowercase().takeIf { it.isNotEmpty() }
    val forceUpdate = json.optBoolean("forceUpdate", false)

    return OtaManifest(
      versionCode = versionCode,
      versionName = versionName,
      apkUrl = apkUrl,
      releaseNotes = releaseNotes,
      sha256 = sha256,
      forceUpdate = forceUpdate,
    )
  }

  fun isUpdateAvailable(installedVersionCode: Long, remoteVersionCode: Long): Boolean {
    return remoteVersionCode > installedVersionCode
  }
}

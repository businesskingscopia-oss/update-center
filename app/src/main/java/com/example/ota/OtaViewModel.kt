package com.example.ota

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface OtaUiEffect {
  data object RequestUnknownSourcesPermission : OtaUiEffect
}

class OtaViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val settingsStore = OtaSettingsStore(appContext)
  private val repository = OtaRepository(appContext)

  val installedVersionCode: Long
  val installedVersionName: String

  init {
    val packageInfo =
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          appContext.packageManager.getPackageInfo(
            appContext.packageName,
            PackageManager.PackageInfoFlags.of(0),
          )
        } else {
          @Suppress("DEPRECATION")
          appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }
      } catch (_: Exception) {
        null
      }

    installedVersionCode =
      packageInfo?.let { PackageInfoCompat.getLongVersionCode(it) }
        ?: BuildConfig.VERSION_CODE.toLong()
    installedVersionName = packageInfo?.versionName ?: BuildConfig.VERSION_NAME
  }

  val manifestUrl: StateFlow<String> =
    settingsStore.manifestUrlFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = BuildConfig.OTA_MANIFEST_URL,
    )

  val isPlaceholderUrl: StateFlow<Boolean> =
    manifestUrl
      .map { OtaSettingsStore.isPlaceholderUrl(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = OtaSettingsStore.isPlaceholderUrl(BuildConfig.OTA_MANIFEST_URL),
      )

  private val _updateState = MutableStateFlow<OtaUpdateState>(OtaUpdateState.Idle)
  val updateState: StateFlow<OtaUpdateState> = _updateState.asStateFlow()

  private val _showUpdateDialog = MutableStateFlow(false)
  val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

  private val _uiEffects = MutableSharedFlow<OtaUiEffect>(extraBufferCapacity = 1)
  val uiEffects: SharedFlow<OtaUiEffect> = _uiEffects.asSharedFlow()

  private var checkJob: Job? = null
  private var downloadJob: Job? = null
  private var hasAttemptedAutoInstallAfterPermission = false

  init {
    checkOnLaunch()
  }

  private fun checkOnLaunch() {
    viewModelScope.launch {
      val configuredUrl = settingsStore.manifestUrlFlow.first()
      if (!OtaSettingsStore.isPlaceholderUrl(configuredUrl)) {
        checkForUpdates(urlOverride = configuredUrl, openDialogOnError = false)
      }
    }
  }

  fun checkForUpdates(
    urlOverride: String? = null,
    openDialogOnError: Boolean = true,
  ) {
    checkJob?.cancel()
    checkJob =
      viewModelScope.launch {
        val targetUrl = (urlOverride ?: manifestUrl.value).trim()
        if (OtaSettingsStore.isPlaceholderUrl(targetUrl)) {
          _updateState.value =
            OtaUpdateState.Error(
              message = "Manifest URL is still the placeholder. Enter your hosted version.json URL first.",
            )
          return@launch
        }

        _updateState.value = OtaUpdateState.Checking
        try {
          val manifest = repository.fetchManifest(targetUrl)
          if (OtaManifestParser.isUpdateAvailable(installedVersionCode, manifest.versionCode)) {
            _updateState.value = OtaUpdateState.UpdateAvailable(manifest)
            _showUpdateDialog.value = true
          } else {
            _updateState.value = OtaUpdateState.UpToDate(System.currentTimeMillis())
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (t: Throwable) {
          _updateState.value =
            OtaUpdateState.Error(
              message = t.message ?: "Unable to reach update manifest.",
            )
          if (openDialogOnError) {
            _showUpdateDialog.value = true
          }
        }
      }
  }

  fun saveManifestUrlAndCheck(newUrl: String) {
    viewModelScope.launch {
      settingsStore.saveManifestUrl(newUrl)
      val saved = settingsStore.manifestUrlFlow.first()
      checkForUpdates(urlOverride = saved, openDialogOnError = true)
    }
  }

  fun resetManifestUrl() {
    viewModelScope.launch {
      settingsStore.resetToDefault()
      _updateState.value = OtaUpdateState.Idle
      _showUpdateDialog.value = false
    }
  }

  fun openUpdateDialog() {
    _showUpdateDialog.value = true
  }

  fun dismissUpdateDialog() {
    val current = _updateState.value
    if (current is OtaUpdateState.Downloading) return
    if (current is OtaUpdateState.UpdateAvailable && current.manifest.forceUpdate) return
    _showUpdateDialog.value = false
  }

  fun startUpdateDownload(manifest: OtaManifest) {
    downloadJob?.cancel()
    hasAttemptedAutoInstallAfterPermission = false
    downloadJob =
      viewModelScope.launch {
        _updateState.value = OtaUpdateState.Downloading(manifest, 0L, -1L, 0f)
        _showUpdateDialog.value = true
        try {
          repository.downloadApk(manifest.apkUrl, manifest.sha256).collect { event ->
            when (event) {
              is OtaDownloadEvent.Progress -> {
                _updateState.value =
                  OtaUpdateState.Downloading(
                    manifest = manifest,
                    bytesDownloaded = event.bytesDownloaded,
                    totalBytes = event.totalBytes,
                    progress = event.progress,
                  )
              }
              is OtaDownloadEvent.Completed -> {
                proceedToInstall(manifest, event.apkFile)
              }
            }
          }
        } catch (ce: CancellationException) {
          _updateState.value = OtaUpdateState.UpdateAvailable(manifest)
          throw ce
        } catch (t: Throwable) {
          _updateState.value =
            OtaUpdateState.Error(
              message = t.message ?: "Failed to download APK.",
              retryableManifest = manifest,
            )
        }
      }
  }

  fun cancelDownload() {
    downloadJob?.cancel()
    downloadJob = null
    val current = _updateState.value
    if (current is OtaUpdateState.Downloading) {
      _updateState.value = OtaUpdateState.UpdateAvailable(current.manifest)
    }
  }

  fun requestInstallPermission() {
    _uiEffects.tryEmit(OtaUiEffect.RequestUnknownSourcesPermission)
  }

  fun onAppResumed() {
    val current = _updateState.value
    if (current is OtaUpdateState.AwaitingInstallPermission &&
      !hasAttemptedAutoInstallAfterPermission &&
      OtaApkInstaller.canRequestPackageInstalls(appContext)
    ) {
      hasAttemptedAutoInstallAfterPermission = true
      launchInstall(current.manifest, current.apkFile)
    }
  }

  fun triggerInstallNow() {
    when (val current = _updateState.value) {
      is OtaUpdateState.ReadyToInstall -> launchInstall(current.manifest, current.apkFile)
      is OtaUpdateState.AwaitingInstallPermission -> {
        if (OtaApkInstaller.canRequestPackageInstalls(appContext)) {
          launchInstall(current.manifest, current.apkFile)
        } else {
          requestInstallPermission()
        }
      }
      else -> Unit
    }
  }

  private fun proceedToInstall(manifest: OtaManifest, apkFile: File) {
    if (OtaApkInstaller.canRequestPackageInstalls(appContext)) {
      launchInstall(manifest, apkFile)
    } else {
      _updateState.value = OtaUpdateState.AwaitingInstallPermission(manifest, apkFile)
      _uiEffects.tryEmit(OtaUiEffect.RequestUnknownSourcesPermission)
    }
  }

  private fun launchInstall(manifest: OtaManifest, apkFile: File) {
    _updateState.value = OtaUpdateState.ReadyToInstall(manifest, apkFile)
    val result = OtaApkInstaller.launchInstaller(appContext, apkFile)
    result.onFailure { err ->
      _updateState.value =
        OtaUpdateState.Error(
          message = err.message ?: "Unable to open Android package installer.",
          retryableManifest = manifest,
        )
    }
  }
}

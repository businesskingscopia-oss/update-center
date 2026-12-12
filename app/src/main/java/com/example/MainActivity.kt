package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ota.OtaApkInstaller
import com.example.ota.OtaStarterScreen
import com.example.ota.OtaUiEffect
import com.example.ota.OtaUpdateDialog
import com.example.ota.OtaViewModel
import com.example.ui.theme.OtaStarterTheme

class MainActivity : ComponentActivity() {
  private val otaViewModel: OtaViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      OtaStarterTheme {
        val updateState by otaViewModel.updateState.collectAsStateWithLifecycle()
        val showDialog by otaViewModel.showUpdateDialog.collectAsStateWithLifecycle()
        val manifestUrl by otaViewModel.manifestUrl.collectAsStateWithLifecycle()
        val isPlaceholderUrl by otaViewModel.isPlaceholderUrl.collectAsStateWithLifecycle()

        val unknownSourcesLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
          ) {
            otaViewModel.onAppResumed()
          }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
          otaViewModel.onAppResumed()
        }

        LaunchedEffect(otaViewModel) {
          otaViewModel.uiEffects.collect { effect ->
            when (effect) {
              OtaUiEffect.RequestUnknownSourcesPermission -> {
                unknownSourcesLauncher.launch(
                  OtaApkInstaller.createInstallPermissionIntent(this@MainActivity),
                )
              }
            }
          }
        }

        OtaStarterScreen(
          installedVersionName = otaViewModel.installedVersionName,
          installedVersionCode = otaViewModel.installedVersionCode,
          manifestUrl = manifestUrl,
          isPlaceholderUrl = isPlaceholderUrl,
          updateState = updateState,
          onCheckUpdates = { otaViewModel.checkForUpdates() },
          onOpenUpdateDialog = { otaViewModel.openUpdateDialog() },
          onSaveManifestUrl = { otaViewModel.saveManifestUrlAndCheck(it) },
          onResetManifestUrl = { otaViewModel.resetManifestUrl() },
        )

        if (showDialog) {
          OtaUpdateDialog(
            state = updateState,
            installedVersionName = otaViewModel.installedVersionName,
            installedVersionCode = otaViewModel.installedVersionCode,
            onStartUpdate = { otaViewModel.startUpdateDownload(it) },
            onCancelDownload = { otaViewModel.cancelDownload() },
            onRequestPermission = { otaViewModel.requestInstallPermission() },
            onTriggerInstall = { otaViewModel.triggerInstallNow() },
            onDismiss = { otaViewModel.dismissUpdateDialog() },
          )
        }
      }
    }
  }
}

package com.example.ota

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import java.util.Locale

@Composable
fun OtaUpdateDialog(
  state: OtaUpdateState,
  installedVersionName: String,
  installedVersionCode: Long,
  onStartUpdate: (OtaManifest) -> Unit,
  onCancelDownload: () -> Unit,
  onRequestPermission: () -> Unit,
  onTriggerInstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val isBlocking =
    state is OtaUpdateState.Downloading ||
      (state is OtaUpdateState.UpdateAvailable && state.manifest.forceUpdate)

  AlertDialog(
    onDismissRequest = { if (!isBlocking) onDismiss() },
    properties =
      DialogProperties(
        dismissOnBackPress = !isBlocking,
        dismissOnClickOutside = !isBlocking,
      ),
    icon = {
      val (icon, tint) =
        when (state) {
          is OtaUpdateState.Downloading ->
            Icons.Rounded.Downloading to MaterialTheme.colorScheme.primary
          is OtaUpdateState.AwaitingInstallPermission ->
            Icons.Rounded.Security to MaterialTheme.colorScheme.tertiary
          is OtaUpdateState.ReadyToInstall ->
            Icons.Rounded.InstallMobile to MaterialTheme.colorScheme.secondary
          is OtaUpdateState.Error ->
            Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
          is OtaUpdateState.UpToDate ->
            Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.secondary
          else -> Icons.Rounded.SystemUpdate to MaterialTheme.colorScheme.primary
        }
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
      }
    },
    title = {
      val titleText =
        when (state) {
          is OtaUpdateState.Downloading -> stringResource(R.string.ota_downloading_status)
          is OtaUpdateState.AwaitingInstallPermission ->
            stringResource(R.string.ota_permission_needed_title)
          is OtaUpdateState.ReadyToInstall -> stringResource(R.string.ota_update_available_title)
          is OtaUpdateState.Error -> stringResource(R.string.ota_error_title)
          else -> stringResource(R.string.ota_update_available_title)
        }
      Text(text = titleText, style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        when (state) {
          is OtaUpdateState.UpdateAvailable -> {
            VersionTransitionPill(
              installedVersionName = installedVersionName,
              installedVersionCode = installedVersionCode,
              remoteManifest = state.manifest,
            )
            if (state.manifest.releaseNotes.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = stringResource(R.string.ota_whats_new_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = state.manifest.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          is OtaUpdateState.Downloading -> {
            VersionTransitionPill(
              installedVersionName = installedVersionName,
              installedVersionCode = installedVersionCode,
              remoteManifest = state.manifest,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (state.progress != null) {
                LinearProgressIndicator(
                  progress = { state.progress },
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(8.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .testTag("ota_download_progress_bar"),
                )
              } else {
                LinearProgressIndicator(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(8.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .testTag("ota_download_progress_bar"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                val sizeText =
                  if (state.totalBytes > 0L) {
                    "${formatBytes(state.bytesDownloaded)} / ${formatBytes(state.totalBytes)}"
                  } else {
                    formatBytes(state.bytesDownloaded)
                  }
                Text(
                  text = sizeText,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val pctText =
                  state.progress?.let { "${(it * 100).toInt()}%" } ?: "…"
                Text(
                  text = pctText,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          is OtaUpdateState.AwaitingInstallPermission -> {
            Text(
              text =
                stringResource(
                  R.string.ota_permission_needed_body,
                  stringResource(R.string.app_name),
                ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          is OtaUpdateState.ReadyToInstall -> {
            Text(
              text = stringResource(R.string.ota_ready_to_install_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          is OtaUpdateState.Error -> {
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }

          else -> Unit
        }
      }
    },
    confirmButton = {
      when (state) {
        is OtaUpdateState.UpdateAvailable -> {
          Button(
            onClick = { onStartUpdate(state.manifest) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("ota_dialog_update_button"),
          ) {
            Text(stringResource(R.string.ota_dialog_update_button))
          }
        }
        is OtaUpdateState.AwaitingInstallPermission -> {
          Button(
            onClick = onRequestPermission,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("ota_dialog_grant_permission_button"),
          ) {
            Text(stringResource(R.string.ota_dialog_grant_permission_button))
          }
        }
        is OtaUpdateState.ReadyToInstall -> {
          Button(
            onClick = onTriggerInstall,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("ota_dialog_install_button"),
          ) {
            Text(stringResource(R.string.ota_dialog_install_button))
          }
        }
        is OtaUpdateState.Error -> {
          if (state.retryableManifest != null) {
            Button(
              onClick = { onStartUpdate(state.retryableManifest) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("ota_dialog_retry_button"),
            ) {
              Text(stringResource(R.string.ota_dialog_retry_button))
            }
          } else {
            Button(
              onClick = onDismiss,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("ota_dialog_dismiss_button"),
            ) {
              Text(stringResource(R.string.ota_dismiss))
            }
          }
        }
        else -> Unit
      }
    },
    dismissButton = {
      when (state) {
        is OtaUpdateState.UpdateAvailable -> {
          if (!state.manifest.forceUpdate) {
            TextButton(
              onClick = onDismiss,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("ota_dialog_later_button"),
            ) {
              Text(stringResource(R.string.ota_dialog_later_button))
            }
          }
        }
        is OtaUpdateState.Downloading -> {
          TextButton(
            onClick = onCancelDownload,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("ota_dialog_cancel_button"),
          ) {
            Text(stringResource(R.string.ota_dialog_cancel_button))
          }
        }
        is OtaUpdateState.AwaitingInstallPermission,
        is OtaUpdateState.ReadyToInstall -> {
          TextButton(
            onClick = onDismiss,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("ota_dialog_later_button"),
          ) {
            Text(stringResource(R.string.ota_dialog_later_button))
          }
        }
        is OtaUpdateState.Error -> {
          if (state.retryableManifest != null) {
            TextButton(
              onClick = onDismiss,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("ota_dialog_dismiss_button"),
            ) {
              Text(stringResource(R.string.ota_dismiss))
            }
          }
        }
        else -> Unit
      }
    },
  )
}

@Composable
private fun VersionTransitionPill(
  installedVersionName: String,
  installedVersionCode: Long,
  remoteManifest: OtaManifest,
) {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text =
        stringResource(
          R.string.ota_version_transition,
          installedVersionName,
          installedVersionCode,
          remoteManifest.versionName,
          remoteManifest.versionCode,
        ),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
  }
}

private fun formatBytes(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
  val mb = kb / 1024.0
  return String.format(Locale.US, "%.2f MB", mb)
}

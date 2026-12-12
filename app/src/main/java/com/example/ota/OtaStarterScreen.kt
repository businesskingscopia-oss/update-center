package com.example.ota

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun OtaStarterScreen(
  installedVersionName: String,
  installedVersionCode: Long,
  manifestUrl: String,
  isPlaceholderUrl: Boolean,
  updateState: OtaUpdateState,
  onCheckUpdates: () -> Unit,
  onOpenUpdateDialog: () -> Unit,
  onSaveManifestUrl: (String) -> Unit,
  onResetManifestUrl: () -> Unit,
) {
  var urlDraft by remember(manifestUrl) { mutableStateOf(manifestUrl) }
  val focusManager = LocalFocusManager.current

  LaunchedEffect(manifestUrl) {
    urlDraft = manifestUrl
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        HeroHeaderCard(
          installedVersionName = installedVersionName,
          installedVersionCode = installedVersionCode,
        )

        UpdateSuccessBannerCard(installedVersionName = installedVersionName)

        AnimatedVisibility(visible = isPlaceholderUrl) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            border =
              BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = stringResource(R.string.ota_manifest_unconfigured),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }

        UpdateStatusCard(
          updateState = updateState,
          onCheckUpdates = onCheckUpdates,
          onOpenUpdateDialog = onOpenUpdateDialog,
        )

        ManifestConfigCard(
          urlDraft = urlDraft,
          onUrlDraftChange = { urlDraft = it },
          onSaveAndCheck = {
            focusManager.clearFocus()
            onSaveManifestUrl(urlDraft)
          },
          onReset = {
            focusManager.clearFocus()
            onResetManifestUrl()
          },
        )

        FeaturePlaceholderCard()
      }
    }
  }
}

@Composable
private fun HeroHeaderCard(
  installedVersionName: String,
  installedVersionCode: Long,
) {
  val gradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
        ),
    )

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.background(gradient).padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudSync,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
          )
        }
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.ota_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.ota_installed_version_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "v$installedVersionName ($installedVersionCode)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("installed_version_label"),
          )
        }
      }
    }
  }
}

@Composable
private fun UpdateStatusCard(
  updateState: OtaUpdateState,
  onCheckUpdates: () -> Unit,
  onOpenUpdateDialog: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = stringResource(R.string.ota_status_section_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (updateState) {
          is OtaUpdateState.Checking -> {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.5.dp,
            )
            Text(
              text = stringResource(R.string.ota_checking),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          is OtaUpdateState.UpToDate -> {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = stringResource(R.string.ota_up_to_date),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          is OtaUpdateState.UpdateAvailable -> {
            Icon(
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text =
                stringResource(
                  R.string.ota_update_available_banner,
                  updateState.manifest.versionName,
                  updateState.manifest.versionCode,
                ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          is OtaUpdateState.Downloading -> {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.5.dp,
            )
            Text(
              text = stringResource(R.string.ota_downloading_status),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          is OtaUpdateState.AwaitingInstallPermission,
          is OtaUpdateState.ReadyToInstall -> {
            Icon(
              imageVector = Icons.Rounded.CloudDone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = stringResource(R.string.ota_ready_to_install_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          is OtaUpdateState.Error -> {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
            Text(
              text = stringResource(R.string.ota_status_error_prefix, updateState.message),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
          OtaUpdateState.Idle -> {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.ota_status_idle),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Button(
          onClick = onCheckUpdates,
          enabled = updateState !is OtaUpdateState.Checking && updateState !is OtaUpdateState.Downloading,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("check_updates_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.ota_check_now))
        }

        if (updateState is OtaUpdateState.UpdateAvailable ||
          updateState is OtaUpdateState.AwaitingInstallPermission ||
          updateState is OtaUpdateState.ReadyToInstall
        ) {
          FilledTonalButton(
            onClick = onOpenUpdateDialog,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("open_update_dialog_button"),
          ) {
            Text(stringResource(R.string.ota_view_update_dialog))
          }
        }
      }
    }
  }
}

@Composable
private fun ManifestConfigCard(
  urlDraft: String,
  onUrlDraftChange: (String) -> Unit,
  onSaveAndCheck: () -> Unit,
  onReset: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.ota_manifest_url_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = urlDraft,
        onValueChange = onUrlDraftChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.labelMedium,
        placeholder = { Text(stringResource(R.string.ota_manifest_url_hint)) },
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
          ),
        keyboardActions = KeyboardActions(onDone = { onSaveAndCheck() }),
        modifier = Modifier.fillMaxWidth().testTag("manifest_url_input"),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onSaveAndCheck,
          enabled = urlDraft.isNotBlank(),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("save_and_check_button"),
        ) {
          Text(stringResource(R.string.ota_save_and_check))
        }

        TextButton(
          onClick = onReset,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("reset_manifest_url_button"),
        ) {
          Text(stringResource(R.string.ota_reset_default))
        }
      }
    }
  }
}

@Composable
private fun FeaturePlaceholderCard() {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Rounded.Layers,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.ota_placeholder_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.ota_placeholder_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun UpdateSuccessBannerCard(installedVersionName: String) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.secondaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth().testTag("update_success_banner"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Text(
        text = stringResource(R.string.ota_update_success_banner, installedVersionName),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}

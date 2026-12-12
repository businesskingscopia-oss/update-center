package com.example.ota

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

object OtaApkInstaller {
  private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  fun canRequestPackageInstalls(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun createInstallPermissionIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }

  fun getApkContentUri(context: Context, apkFile: File): Uri {
    val authority = "${context.packageName}.fileprovider"
    return FileProvider.getUriForFile(context, authority, apkFile)
  }

  fun createInstallIntent(context: Context, apkFile: File): Intent {
    val apkUri = getApkContentUri(context, apkFile)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(apkUri, APK_MIME_TYPE)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun launchInstaller(context: Context, apkFile: File): Result<Unit> {
    return runCatching {
      require(apkFile.exists() && apkFile.length() > 0L) {
        "Downloaded APK file is missing or empty."
      }
      val intent = createInstallIntent(context, apkFile)
      context.startActivity(intent)
    }
  }
}

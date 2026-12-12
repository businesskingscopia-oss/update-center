package com.example.ota

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class OtaRepository(
  private val context: Context,
  private val client: OkHttpClient = defaultOkHttpClient(),
) {

  suspend fun fetchManifest(manifestUrl: String): OtaManifest =
    withContext(Dispatchers.IO) {
      val cleanUrl = manifestUrl.trim()
      require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
        "Manifest URL must start with https:// or http://"
      }

      val request =
        Request.Builder()
          .url(cleanUrl)
          .cacheControl(CacheControl.FORCE_NETWORK)
          .header("Accept", "application/json")
          .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          throw IOException("Server returned HTTP ${response.code} (${response.message})")
        }
        val body = response.body?.string() ?: throw IOException("Empty response body from manifest URL")
        OtaManifestParser.parse(body)
      }
    }

  fun downloadApk(apkUrl: String, expectedSha256: String? = null): Flow<OtaDownloadEvent> =
    flow {
      val updatesDir = File(context.cacheDir, OTA_CACHE_DIR).apply { mkdirs() }
      val tempFile = File(updatesDir, "update_download.tmp")
      val finalFile = File(updatesDir, "ota_update.apk")

      if (tempFile.exists()) tempFile.delete()
      if (finalFile.exists()) finalFile.delete()

      val request =
        Request.Builder()
          .url(apkUrl.trim())
          .cacheControl(CacheControl.FORCE_NETWORK)
          .build()

      val call = client.newCall(request)
      try {
        call.execute().use { response ->
          if (!response.isSuccessful) {
            throw IOException("APK download failed with HTTP ${response.code}")
          }

          val body = response.body ?: throw IOException("Empty APK response body")
          val totalBytes = body.contentLength()
          val digest = if (!expectedSha256.isNullOrBlank()) MessageDigest.getInstance("SHA-256") else null

          emit(
            OtaDownloadEvent.Progress(
              bytesDownloaded = 0L,
              totalBytes = totalBytes,
              progress = if (totalBytes > 0L) 0f else null,
            )
          )

          body.byteStream().use { input ->
            FileOutputStream(tempFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              var totalRead = 0L
              var lastEmittedBytes = 0L
              var lastEmitTimeMs = System.currentTimeMillis()

              while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read == -1) break

                output.write(buffer, 0, read)
                digest?.update(buffer, 0, read)
                totalRead += read

                val now = System.currentTimeMillis()
                val bytesDelta = totalRead - lastEmittedBytes
                if (now - lastEmitTimeMs >= 80L || bytesDelta >= 64 * 1024L) {
                  val progress =
                    if (totalBytes > 0L) (totalRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    else null
                  emit(OtaDownloadEvent.Progress(totalRead, totalBytes, progress))
                  lastEmittedBytes = totalRead
                  lastEmitTimeMs = now
                }
              }

              output.flush()
              emit(
                OtaDownloadEvent.Progress(
                  bytesDownloaded = totalRead,
                  totalBytes = if (totalBytes > 0L) totalBytes else totalRead,
                  progress = 1f,
                )
              )
            }
          }

          if (digest != null && !expectedSha256.isNullOrBlank()) {
            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualSha.equals(expectedSha256.trim(), ignoreCase = true)) {
              tempFile.delete()
              throw SecurityException("APK SHA-256 verification failed. Expected $expectedSha256, got $actualSha.")
            }
          }

          if (!tempFile.renameTo(finalFile)) {
            tempFile.copyTo(finalFile, overwrite = true)
            tempFile.delete()
          }

          emit(OtaDownloadEvent.Completed(finalFile))
        }
      } catch (t: Throwable) {
        call.cancel()
        if (tempFile.exists()) tempFile.delete()
        throw t
      }
    }.flowOn(Dispatchers.IO)

  companion object {
    private const val OTA_CACHE_DIR = "ota_updates"

    fun defaultOkHttpClient(): OkHttpClient {
      return OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    }
  }
}

package com.studywithlove.app.v2.data.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateDownloadInfo(
    val isDownloading: Boolean = false,
    val progress: Int = 0,
    val isReadyToInstall: Boolean = false,
    val error: String? = null
)

object AppUpdateManager {
    private const val REPOSITORY = "badalovnazim22-glitch/study-with-love-2"
    private const val RELEASE_URL = "https://api.github.com/repos/$REPOSITORY/releases/tags/latest"
    private const val PREFS = "app_update"
    private const val KEY_DOWNLOAD_ID = "download_id"
    private const val KEY_PENDING_INSTALL = "pending_install"
    private const val KEY_DOWNLOAD_ERROR = "download_error"
    private const val APK_NAME = "study-with-love-update.apk"

    fun checkAndDownload(context: Context, currentVersionCode: Int, onResult: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val connection = URL(RELEASE_URL).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "StudyWithLove-Android")
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw IllegalStateException(
                        when (responseCode) {
                            404 -> "Релиз обновления ещё не опубликован."
                            403 -> "GitHub временно ограничил запросы. Попробуйте позже."
                            else -> "GitHub вернул ошибку HTTP $responseCode."
                        }
                    )
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

                val json = JSONObject(response)
                val body = json.optString("body")
                val versionCode = Regex("""versionCode\s*[:=]\s*(\d+)""")
                    .find(body)?.groupValues?.get(1)?.toIntOrNull()
                    ?: throw IllegalStateException("В релизе отсутствует номер версии.")
                if (versionCode <= currentVersionCode) {
                    withContext(Dispatchers.Main) { onResult("У вас установлена последняя версия.") }
                    return@launch
                }

                val assets = json.getJSONArray("assets")
                var apkUrl: String? = null
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    if (asset.optString("name") == "app-release.apk") {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
                val downloadUrl = apkUrl?.takeIf { it.startsWith("https://github.com/") }
                    ?: throw IllegalStateException("В опубликованном релизе не найден APK-файл.")
                withContext(Dispatchers.Main) {
                    enqueueDownload(context.applicationContext, downloadUrl, versionCode)
                    onResult("Найдена новая версия $versionCode. Загрузка началась.")
                }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(error.message?.let { "Не удалось проверить обновление: $it" }
                        ?: "Не удалось проверить обновление.")
                }
            }
        }
    }

    private fun enqueueDownload(context: Context, url: String, versionCode: Int) {
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Study with Love — обновление")
            .setDescription("Загрузка версии $versionCode")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, APK_NAME)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previousId = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (previousId >= 0L) manager.remove(previousId)
        prefs.edit()
            .remove(KEY_DOWNLOAD_ERROR)
            .putBoolean(KEY_PENDING_INSTALL, false)
            .remove(KEY_DOWNLOAD_ID)
            .apply()
        val id = manager.enqueue(request)
        prefs.edit().putLong(KEY_DOWNLOAD_ID, id).apply()
    }

    fun getDownloadInfo(context: Context): UpdateDownloadInfo? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val error = prefs.getString(KEY_DOWNLOAD_ERROR, null)
        if (error != null) return UpdateDownloadInfo(error = error)

        val id = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id < 0L) {
            return if (prefs.getBoolean(KEY_PENDING_INSTALL, false)) {
                UpdateDownloadInfo(isReadyToInstall = true)
            } else null
        }

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(id)
        manager.query(query).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            return when (status) {
                DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> {
                    val progress = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                    UpdateDownloadInfo(isDownloading = true, progress = progress)
                }
                DownloadManager.STATUS_SUCCESSFUL -> UpdateDownloadInfo(isReadyToInstall = true, progress = 100)
                DownloadManager.STATUS_FAILED -> {
                    val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                    prefs.edit().remove(KEY_DOWNLOAD_ID).putString(KEY_DOWNLOAD_ERROR, "Не удалось загрузить APK (код $reason).").apply()
                    UpdateDownloadInfo(error = "Не удалось загрузить APK (код $reason).")
                }
                else -> {
                    prefs.edit().remove(KEY_DOWNLOAD_ID).putString(KEY_DOWNLOAD_ERROR, "Неизвестное состояние загрузки. Повторите проверку обновления.").apply()
                    UpdateDownloadInfo(error = "Неизвестное состояние загрузки. Повторите проверку обновления.")
                }
            }
        }
    }

    fun onDownloadComplete(context: Context, completedId: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_DOWNLOAD_ID, -1L) != completedId) return

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(completedId)
        manager.query(query).use { cursor ->
            if (!cursor.moveToFirst()) return
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                prefs.edit().remove(KEY_DOWNLOAD_ID).putString(KEY_DOWNLOAD_ERROR, "Не удалось загрузить APK (код $reason).").apply()
                return
            }
        }
        prefs.edit().putBoolean(KEY_PENDING_INSTALL, true).apply()
    }

    fun resumePendingInstallation(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PENDING_INSTALL, false)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) return
        continueInstallation(context)
    }

    fun installDownloadedUpdate(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id >= 0L) {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (!cursor.moveToFirst() || cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) != DownloadManager.STATUS_SUCCESSFUL) {
                    Toast.makeText(context, "Загрузка ещё не завершена.", Toast.LENGTH_SHORT).show()
                    return
                }
            }
        }
        continueInstallation(context)
    }

    private fun continueInstallation(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val apk = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), APK_NAME)
        if (!apk.exists()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PENDING_INSTALL, false).putString(KEY_DOWNLOAD_ERROR, "Загруженный APK не найден. Проверьте обновление ещё раз.").apply()
            Toast.makeText(context, "Загруженный APK не найден. Проверьте обновление ещё раз.", Toast.LENGTH_LONG).show()
            return
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val installIntent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_PENDING_INSTALL, false).apply()
        context.startActivity(installIntent)
    }
}

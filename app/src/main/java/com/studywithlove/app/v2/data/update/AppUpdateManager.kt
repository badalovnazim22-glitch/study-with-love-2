package com.studywithlove.app.v2.data.update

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
import java.security.MessageDigest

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
    private const val KEY_PENDING_INSTALL = "pending_install"
    private const val KEY_DOWNLOAD_ERROR = "download_error"
    private const val KEY_IS_DOWNLOADING = "is_downloading"
    private const val KEY_PROGRESS = "download_progress"
    private const val APK_NAME = "study-with-love-update.apk"

    fun checkAndDownload(context: Context, currentVersionCode: Int, onResult: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val connection = URL(RELEASE_URL).openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 20000
                connection.readTimeout = 20000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "StudyWithLove-Android")
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    connection.disconnect()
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
                    ?: throw IllegalStateException("В опубликованном релизе отсутствует номер версии.")
                if (versionCode <= currentVersionCode) {
                    withContext(Dispatchers.Main) { onResult("У вас установлена последняя версия.") }
                    return@launch
                }

                val assets = json.getJSONArray("assets")
                var apkUrl: String? = null
                var expectedDigest: String? = null
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    if (asset.optString("name") == "app-release.apk") {
                        apkUrl = asset.optString("browser_download_url")
                        expectedDigest = asset.optString("digest").takeIf { it.startsWith("sha256:") }
                        break
                    }
                }
                val downloadUrl = apkUrl?.takeIf { it.startsWith("https://github.com/") }
                    ?: throw IllegalStateException("В опубликованном релизе не найден APK-файл.")

                val appContext = context.applicationContext
                val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                prefs.edit()
                    .remove(KEY_DOWNLOAD_ERROR)
                    .putBoolean(KEY_PENDING_INSTALL, false)
                    .putBoolean(KEY_IS_DOWNLOADING, true)
                    .putInt(KEY_PROGRESS, 0)
                    .apply()
                withContext(Dispatchers.Main) {
                    onResult("Найдена версия $versionCode. Начинаю загрузку APK.")
                }

                downloadApk(appContext, downloadUrl, expectedDigest, prefs)
                prefs.edit()
                    .putBoolean(KEY_IS_DOWNLOADING, false)
                    .putInt(KEY_PROGRESS, 100)
                    .putBoolean(KEY_PENDING_INSTALL, true)
                    .apply()
                withContext(Dispatchers.Main) {
                    onResult("Обновление загружено. Нажмите «Установить обновление».")
                }
            } catch (error: Exception) {
                val message = error.message ?: "Неизвестная ошибка загрузки."
                context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_IS_DOWNLOADING, false)
                    .putString(KEY_DOWNLOAD_ERROR, message)
                    .apply()
                withContext(Dispatchers.Main) {
                    onResult("Не удалось загрузить обновление: $message")
                }
            }
        }
    }

    private fun downloadApk(
        context: Context,
        url: String,
        expectedDigest: String?,
        prefs: android.content.SharedPreferences
    ) {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: throw IllegalStateException("Android не предоставил папку для загрузки.")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Не удалось создать папку для загрузки.")
        }
        val target = File(directory, APK_NAME)
        val temporary = File(directory, "$APK_NAME.part")
        if (temporary.exists()) temporary.delete()

        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 30000
        connection.readTimeout = 30000
        connection.setRequestProperty("User-Agent", "StudyWithLove-Android")
        connection.setRequestProperty("Accept", "application/vnd.android.package-archive")
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Сервер APK вернул HTTP $code.")
            val total = connection.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var downloaded = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        if (total > 0L) {
                            val percent = ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                            prefs.edit().putInt(KEY_PROGRESS, percent).apply()
                        }
                    }
                    output.flush()
                }
            }
        } finally {
            connection.disconnect()
        }

        if (!temporary.exists() || temporary.length() < 100_000L) {
            temporary.delete()
            throw IllegalStateException("Сервер вернул пустой или неполный APK.")
        }
        if (expectedDigest != null) {
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(expectedDigest.removePrefix("sha256:"), ignoreCase = true)) {
                temporary.delete()
                throw IllegalStateException("Контрольная сумма APK не совпала. Повторите загрузку.")
            }
        }
        if (target.exists() && !target.delete()) {
            temporary.delete()
            throw IllegalStateException("Не удалось заменить предыдущий файл обновления.")
        }
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    fun getDownloadInfo(context: Context): UpdateDownloadInfo? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_DOWNLOAD_ERROR, null)?.let { return UpdateDownloadInfo(error = it) }
        if (prefs.getBoolean(KEY_IS_DOWNLOADING, false)) {
            return UpdateDownloadInfo(isDownloading = true, progress = prefs.getInt(KEY_PROGRESS, 0))
        }
        if (prefs.getBoolean(KEY_PENDING_INSTALL, false)) {
            return UpdateDownloadInfo(isReadyToInstall = true, progress = 100)
        }
        return null
    }

    // Kept for compatibility with the manifest receiver; direct downloads do not use DownloadManager.
    fun onDownloadComplete(context: Context, completedId: Long) = Unit

    fun resumePendingInstallation(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PENDING_INSTALL, false)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) return
        continueInstallation(context)
    }

    fun installDownloadedUpdate(context: Context) {
        val apk = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), APK_NAME)
        if (!apk.exists() || apk.length() < 100_000L) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PENDING_INSTALL, false)
                .putString(KEY_DOWNLOAD_ERROR, "Файл обновления не найден или повреждён. Скачайте его заново.")
                .apply()
            Toast.makeText(context, "Файл обновления не найден или повреждён.", Toast.LENGTH_LONG).show()
            return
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
                .edit().putBoolean(KEY_PENDING_INSTALL, false)
                .putString(KEY_DOWNLOAD_ERROR, "Загруженный APK не найден. Проверьте обновление ещё раз.").apply()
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

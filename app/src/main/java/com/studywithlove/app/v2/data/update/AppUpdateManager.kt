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
    private const val RELEASE_BASE_URL = "https://github.com/$REPOSITORY/releases/download/latest"
    private const val VERSION_URL = "$RELEASE_BASE_URL/version.txt"
    private const val APK_URL = "$RELEASE_BASE_URL/app-release.apk"
    private const val PREFS = "app_update"
    private const val KEY_PENDING_INSTALL = "pending_install"
    private const val KEY_DOWNLOAD_ERROR = "download_error"
    private const val KEY_IS_DOWNLOADING = "is_downloading"
    private const val KEY_PROGRESS = "download_progress"
    private const val APK_NAME = "study-with-love-update.apk"

    fun checkAndDownload(context: Context, currentVersionCode: Int, onResult: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Read the small version manifest from the release asset directly.
                // This avoids the GitHub REST API's unauthenticated rate limit.
                val versionConnection = URL("$VERSION_URL?cacheBust=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
                versionConnection.instanceFollowRedirects = true
                versionConnection.requestMethod = "GET"
                versionConnection.connectTimeout = 20000
                versionConnection.readTimeout = 20000
                versionConnection.setRequestProperty("User-Agent", "StudyWithLove-Android")
                versionConnection.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
                versionConnection.setRequestProperty("Pragma", "no-cache")
                val versionResponse = versionConnection.responseCode
                if (versionResponse !in 200..299) {
                    versionConnection.disconnect()
                    throw IllegalStateException(
                        when (versionResponse) {
                            404 -> "Релиз обновления ещё не опубликован."
                            403, 429 -> "GitHub временно ограничил загрузку. Попробуйте позже."
                            else -> "Не удалось проверить обновление (HTTP $versionResponse)."
                        }
                    )
                }
                val manifest = versionConnection.inputStream.bufferedReader().use { it.readText() }
                versionConnection.disconnect()

                val versionCode = Regex("""(?m)^versionCode\s*=\s*(\d+)\s*$""")
                    .find(manifest)?.groupValues?.get(1)?.toIntOrNull()
                    ?: throw IllegalStateException("В файле обновления отсутствует номер версии.")
                val versionName = Regex("""(?m)^versionName\s*=\s*(.+?)\s*$""")
                    .find(manifest)?.groupValues?.get(1)
                    ?: "новая версия"
                if (versionCode <= currentVersionCode) {
                    withContext(Dispatchers.Main) { onResult("У вас установлена последняя версия.") }
                    return@launch
                }
                val downloadUrl = "$APK_URL?versionCode=$versionCode&cacheBust=${System.currentTimeMillis()}"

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

                downloadApk(appContext, downloadUrl, null, prefs)
                prefs.edit()
                    .putBoolean(KEY_IS_DOWNLOADING, false)
                    .putInt(KEY_PROGRESS, 100)
                    .putBoolean(KEY_PENDING_INSTALL, true)
                    .apply()
                withContext(Dispatchers.Main) {
                    onResult("Обновление загружено. Открываю установщик Android.")
                    continueInstallation(appContext)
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
        connection.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
        connection.setRequestProperty("Pragma", "no-cache")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Сервер APK вернул HTTP $code.")
            val total = connection.contentLengthLong
            connection.inputStream.buffered(64 * 1024).use { input ->
                temporary.outputStream().buffered(64 * 1024).use { output ->
                    // Larger buffers reduce per-read overhead during large APK downloads.
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastReportedProgress = -1
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        if (total > 0L) {
                            val percent = ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                            // Persist progress only when the displayed percentage changes,
                            // rather than writing preferences for every small network read.
                            if (percent != lastReportedProgress) {
                                prefs.edit().putInt(KEY_PROGRESS, percent).apply()
                                lastReportedProgress = percent
                            }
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

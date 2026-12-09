package com.boardmaster.app.settings

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import com.boardmaster.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class BoardMasterUpdate(
    val versionName: String,
    val downloadUrl: String,
    val releasePage: String
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val update: BoardMasterUpdate) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

object AppUpdateManager {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Starfire-ai/Board-Master/releases/latest"
    private const val APK_ASSET_NAME = "BoardMaster.apk"
    private const val PREFS = "boardmaster_updates"
    private const val PENDING_DOWNLOAD_ID = "pending_download_id"

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "BoardMaster-Android")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult.Failed("Could not check for updates. Try again later.")
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = release.optString("tag_name").removePrefix("v")
            val assetList = release.optJSONArray("assets")
                ?: return@withContext UpdateCheckResult.Failed("The latest release has no APK asset.")
            var apkUrl: String? = null
            for (index in 0 until assetList.length()) {
                val asset = assetList.getJSONObject(index)
                if (asset.optString("name") == APK_ASSET_NAME) {
                    apkUrl = asset.optString("browser_download_url")
                    break
                }
            }
            if (apkUrl.isNullOrBlank()) {
                return@withContext UpdateCheckResult.Failed("The latest release does not contain the installable APK yet.")
            }
            if (compareVersions(tag, BuildConfig.VERSION_NAME) > 0) {
                UpdateCheckResult.Available(
                    BoardMasterUpdate(
                        versionName = tag,
                        downloadUrl = apkUrl,
                        releasePage = release.optString("html_url")
                    )
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (_: Exception) {
            UpdateCheckResult.Failed("Update check failed. Check your internet connection.")
        } finally {
            connection?.disconnect()
        }
    }

    fun downloadUpdate(context: Context, update: BoardMasterUpdate): Long {
        val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
            .setTitle("BoardMaster update ${update.versionName}")
            .setDescription("Downloading the latest BoardMaster version")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "BoardMaster-${update.versionName}.apk"
            )
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request).also { id ->
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(PENDING_DOWNLOAD_ID, id).apply()
        }
    }

    fun installDownloadedUpdate(context: Context): Boolean {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(PENDING_DOWNLOAD_ID, -1L)
        if (id < 0L) return false
        val query = manager.query(DownloadManager.Query().setFilterById(id))
        val completed = query.use {
            it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                DownloadManager.STATUS_SUCCESSFUL
        }
        if (!completed) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permissionIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permissionIntent)
            return false
        }

        val apkUri = manager.getUriForDownloadedFile(id) ?: return false
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    fun hasCompletedDownload(context: Context): Boolean {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(PENDING_DOWNLOAD_ID, -1L)
        if (id < 0L) return false
        return manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            cursor.moveToFirst() && cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                DownloadManager.STATUS_SUCCESSFUL
        }
    }

    fun registerDownloadCompletion(context: Context, onCompleted: (Boolean) -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                val expected = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getLong(PENDING_DOWNLOAD_ID, -1L)
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -2L) == expected) {
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val successful = manager.query(DownloadManager.Query().setFilterById(expected)).use { cursor ->
                        cursor.moveToFirst() && cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                            DownloadManager.STATUS_SUCCESSFUL
                    }
                    onCompleted(successful)
                }
            }
        }
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        return receiver
    }

    private fun compareVersions(left: String, right: String): Int {
        val a = left.split('.').map { it.toIntOrNull() ?: 0 }
        val b = right.split('.').map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(a.size, b.size)) {
            val difference = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (difference != 0) return difference
        }
        return 0
    }
}

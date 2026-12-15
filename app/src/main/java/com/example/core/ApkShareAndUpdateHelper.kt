package com.example.core

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ApkSignatureMismatchException(
    val installedSha256: String,
    val downloadedSha256: String
) : IllegalStateException("APK signature mismatch (installed=$installedSha256, downloaded=$downloadedSha256)")

data class FirestoreAppUpdateInfo(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val apkUrl: String = "",
    val apkDownloadUrl: String = "",
    val forceUpdate: Boolean = false,
    val updateMessage: String = "",
    val updateNotes: String = ""
) {
    fun effectiveApkUrl(): String = apkUrl.ifBlank { apkDownloadUrl }.trim()
    fun effectiveMessage(): String = updateMessage.ifBlank { updateNotes }.trim()
}

data class AppReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val releaseNotes: String,
    val assetSizeBytes: Long,
    val versionCode: Int = 0,
    val forceUpdate: Boolean = false
)

object UpdateVersionComparator {
    fun parseVersionTuple(versionStr: String, fallbackCode: Int? = null): List<Int> {
        val nums = Regex("\\d+")
            .findAll(versionStr)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
        return when {
            nums.isEmpty() && fallbackCode != null -> listOf(1, 0, fallbackCode)
            nums.size == 2 && fallbackCode != null -> listOf(nums[0], nums[1], fallbackCode)
            nums.size >= 3 -> nums.take(3)
            nums.size == 2 -> listOf(nums[0], nums[1], 0)
            nums.size == 1 -> listOf(1, 0, nums[0])
            else -> listOf(0, 0, 0)
        }
    }

    fun isRemoteNewer(
        remoteTag: String,
        remoteName: String,
        localVersionCode: Int,
        localVersionName: String,
        remoteVersionCode: Int = 0
    ): Boolean {
        if (remoteVersionCode > 0 && localVersionCode > 0) {
            if (remoteVersionCode != localVersionCode) {
                return remoteVersionCode > localVersionCode
            }
        }
        val remoteSource = if (Regex("\\d+").containsMatchIn(remoteTag)) remoteTag else remoteName
        val remoteTuple = parseVersionTuple(remoteSource)
        val localTuple = parseVersionTuple(localVersionName, fallbackCode = localVersionCode)
        for (i in 0 until 3) {
            val r = remoteTuple.getOrElse(i) { 0 }
            val l = localTuple.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}

object ApkShareAndUpdateHelper {

    const val SHARE_TEXT = "BaatKiya App Download Kore Chatting Shuru Koro!"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val MIN_VALID_APK_BYTES = 100_000L

    fun defaultReleaseApkUrl(githubRepo: String = BuildConfig.GITHUB_REPO): String =
        "https://github.com/$githubRepo/releases/latest/download/BaatKiya-Video-Chat.apk"

    fun isPlayStoreOrExternalPageUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        if (trimmed.isBlank()) return false
        if (trimmed.startsWith("market://") || trimmed.contains("play.google.com")) return true
        return !trimmed.endsWith(".apk") && !trimmed.contains("/releases/") && !trimmed.contains(".apk?")
    }

    suspend fun prepareAndShareApk(
        context: Context,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val apkUri = withContext(Dispatchers.IO) {
            val sourcePath = context.applicationInfo.sourceDir
                ?: error("APK source path unavailable")
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.canRead()) {
                error("Cannot read installed APK")
            }
            val shareDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
            val tempApk = File(shareDir, "BaatKiya-Video-Chat.apk.tmp")
            val destApk = File(shareDir, "BaatKiya-Video-Chat.apk")
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(tempApk).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (destApk.exists()) destApk.delete()
            if (!tempApk.renameTo(destApk)) {
                tempApk.copyTo(destApk, overwrite = true)
                tempApk.delete()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destApk
            )
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_TEXT, SHARE_TEXT)
            putExtra(Intent.EXTRA_SUBJECT, "BaatKiya - Video Chat")
            clipData = ClipData.newRawUri("BaatKiya APK", apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    suspend fun checkForAppUpdate(
        firestoreInfo: FirestoreAppUpdateInfo? = null,
        githubRepo: String = BuildConfig.GITHUB_REPO,
        localVersionCode: Int = BuildConfig.VERSION_CODE,
        localVersionName: String = BuildConfig.VERSION_NAME,
        checkGitHubFallback: Boolean = true
    ): AppReleaseInfo? {
        val ghRelease = if (checkGitHubFallback) {
            runCatching {
                fetchLatestGitHubReleaseRaw(githubRepo, localVersionName)
            }.getOrNull()
        } else {
            null
        }

        val firestoreNewer = firestoreInfo != null && UpdateVersionComparator.isRemoteNewer(
            remoteTag = firestoreInfo.latestVersionName,
            remoteName = firestoreInfo.latestVersionName,
            localVersionCode = localVersionCode,
            localVersionName = localVersionName,
            remoteVersionCode = firestoreInfo.latestVersionCode
        )

        val githubNewer = ghRelease != null && UpdateVersionComparator.isRemoteNewer(
            remoteTag = ghRelease.tagName,
            remoteName = ghRelease.releaseName,
            localVersionCode = localVersionCode,
            localVersionName = localVersionName,
            remoteVersionCode = ghRelease.versionCode
        )

        if (!firestoreNewer && !githubNewer) return null

        val releasesHtmlFallback = "https://github.com/$githubRepo/releases/latest"
        if (firestoreNewer) {
            val ghIsEvenNewerThanFirestore = ghRelease != null && UpdateVersionComparator.isRemoteNewer(
                remoteTag = ghRelease.tagName,
                remoteName = ghRelease.releaseName,
                localVersionCode = firestoreInfo.latestVersionCode.coerceAtLeast(localVersionCode),
                localVersionName = firestoreInfo.latestVersionName.ifBlank { localVersionName },
                remoteVersionCode = ghRelease.versionCode
            )
            if (ghIsEvenNewerThanFirestore) {
                return ghRelease.copy(forceUpdate = firestoreInfo.forceUpdate && firestoreInfo.latestVersionCode >= ghRelease.versionCode)
            }
            val directApkUrl = firestoreInfo.effectiveApkUrl()
                .takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("market://", ignoreCase = true) }
                ?: ghRelease?.downloadUrl?.takeIf { it.isNotBlank() }
                ?: defaultReleaseApkUrl(githubRepo)
            val versionLabel = firestoreInfo.latestVersionName.ifBlank {
                if (firestoreInfo.latestVersionCode > 0) "1.0.${firestoreInfo.latestVersionCode}" else ghRelease?.tagName.orEmpty()
            }.removePrefix("v").removePrefix("V")
            return AppReleaseInfo(
                tagName = "v$versionLabel",
                releaseName = "BaatKiya - Video Chat v$versionLabel",
                downloadUrl = directApkUrl,
                htmlUrl = ghRelease?.htmlUrl ?: releasesHtmlFallback,
                releaseNotes = firestoreInfo.effectiveMessage().ifBlank { ghRelease?.releaseNotes.orEmpty() },
                assetSizeBytes = ghRelease?.assetSizeBytes ?: 0L,
                versionCode = firestoreInfo.latestVersionCode,
                forceUpdate = firestoreInfo.forceUpdate
            )
        }

        return ghRelease
    }

    suspend fun checkLatestGitHubRelease(
        githubRepo: String = BuildConfig.GITHUB_REPO,
        localVersionCode: Int = BuildConfig.VERSION_CODE,
        localVersionName: String = BuildConfig.VERSION_NAME
    ): AppReleaseInfo? = checkForAppUpdate(
        firestoreInfo = null,
        githubRepo = githubRepo,
        localVersionCode = localVersionCode,
        localVersionName = localVersionName,
        checkGitHubFallback = true
    )

    private suspend fun fetchLatestGitHubReleaseRaw(
        githubRepo: String,
        localVersionName: String
    ): AppReleaseInfo? = withContext(Dispatchers.IO) {
        fun parseReleaseObject(json: JSONObject): AppReleaseInfo? {
            if (json.optBoolean("draft", false)) return null
            val tagName = json.optString("tag_name", "")
            val releaseName = json.optString("name", tagName)
            val htmlUrl = json.optString("html_url", "https://github.com/$githubRepo/releases/latest")
            val releaseNotes = json.optString("body", "")
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) return null
            val parsedCode = UpdateVersionComparator.parseVersionTuple(tagName.ifBlank { releaseName })
                .getOrNull(2) ?: 0
            return AppReleaseInfo(
                tagName = tagName,
                releaseName = releaseName,
                downloadUrl = apkUrl,
                htmlUrl = htmlUrl,
                releaseNotes = releaseNotes,
                assetSizeBytes = apkSize,
                versionCode = parsedCode,
                forceUpdate = false
            )
        }

        fun fetchJson(urlStr: String): String? {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "BaatKiya-Android/$localVersionName")
            }
            return try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else null
            } finally {
                conn.disconnect()
            }
        }

        val latestBody = fetchJson("https://api.github.com/repos/$githubRepo/releases/latest")
        if (!latestBody.isNullOrBlank()) {
            parseReleaseObject(JSONObject(latestBody))?.let { return@withContext it }
        }

        val listBody = fetchJson("https://api.github.com/repos/$githubRepo/releases?per_page=5")
        if (!listBody.isNullOrBlank()) {
            val arr = JSONArray(listBody)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseReleaseObject(obj)?.let { return@withContext it }
            }
        }
        null
    }

    suspend fun downloadUpdateApk(
        context: Context,
        downloadUrl: String,
        expectedSizeBytes: Long,
        onProgress: (Float?) -> Unit
    ): Result<File> = runCatching {
        withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "BaatKiya-Update.apk.tmp")
            val destFile = File(updatesDir, "BaatKiya-Update.apk")
            if (tempFile.exists()) tempFile.delete()

            var currentUrl = downloadUrl
            var redirects = 0
            var connection: HttpURLConnection
            while (true) {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "BaatKiya-Android/${BuildConfig.VERSION_NAME}")
                }
                val code = connection.responseCode
                if (code in 301..308 && redirects < 8) {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank()) error("Invalid redirect from release server")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                } else {
                    break
                }
            }

            try {
                if (connection.responseCode !in 200..299) {
                    error("Download failed (HTTP ${connection.responseCode})")
                }
                val totalBytes = connection.contentLengthLong.takeIf { it > 0 } ?: expectedSizeBytes
                var downloaded = 0L
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            } else {
                                onProgress(null)
                            }
                        }
                        output.flush()
                    }
                }
                if (downloaded < MIN_VALID_APK_BYTES || !isZipMagicHeader(tempFile)) {
                    tempFile.delete()
                    error("Invalid APK package received. Please try again.")
                }
                if (destFile.exists()) destFile.delete()
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }
                destFile
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun isZipMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(2)
                fis.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
    }

    fun needsInstallUnknownSourcesPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun sha256HexFromCertBytes(certBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString("") { "%02X".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun extractSigningSha256List(packageInfo: PackageInfo): List<String> {
        val certs = mutableListOf<ByteArray>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.let { signingInfo ->
                signingInfo.apkContentsSigners?.forEach { certs.add(it.toByteArray()) }
                signingInfo.signingCertificateHistory?.forEach { certs.add(it.toByteArray()) }
            }
        }
        if (certs.isEmpty()) {
            packageInfo.signatures?.forEach { certs.add(it.toByteArray()) }
        }
        return certs.map { sha256HexFromCertBytes(it) }.distinct()
    }

    @Suppress("DEPRECATION")
    fun verifyDownloadedApkForInPlaceUpdate(context: Context, apkFile: File): Result<Unit> = runCatching {
        if (!apkFile.exists() || apkFile.length() < MIN_VALID_APK_BYTES) {
            error("Downloaded APK file is incomplete.")
        }
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: error("Could not read downloaded APK package.")
        if (!archiveInfo.packageName.isNullOrBlank() && archiveInfo.packageName != context.packageName) {
            error("Package name mismatch (${archiveInfo.packageName}).")
        }
        val installedInfo = pm.getPackageInfo(context.packageName, flags)
        val installedSigs = extractSigningSha256List(installedInfo)
        val archiveSigs = extractSigningSha256List(archiveInfo)
        if (installedSigs.isNotEmpty() && archiveSigs.isNotEmpty() && installedSigs.none { it in archiveSigs }) {
            throw ApkSignatureMismatchException(
                installedSha256 = installedSigs.first(),
                downloadedSha256 = archiveSigs.first()
            )
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        verifyDownloadedApkForInPlaceUpdate(context, apkFile).getOrThrow()
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }
}

package io.github.swopnil.birthmark.core.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.swopnil.birthmark.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class AvailableUpdate(
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val releaseUrl: String,
)

class AppUpdater(
    private val context: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun checkForUpdate(): AvailableUpdate? = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "BirthMark/${BuildConfig.VERSION_NAME}")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }

        try {
            val status = connection.responseCode
            val response = (if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            })?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IOException("GitHub returned HTTP $status")
            }

            val releases = json.decodeFromString<List<GitHubRelease>>(response)
            releases
                .asSequence()
                .filterNot { it.draft }
                .mapNotNull { release ->
                    val versionName = release.tagName.removePrefix("v").trim()
                    if (versionName.isBlank() || compareVersions(versionName, BuildConfig.VERSION_NAME) <= 0) {
                        return@mapNotNull null
                    }
                    val apks = release.assets.filter {
                        it.name.endsWith(".apk", ignoreCase = true) &&
                            it.downloadUrl.isNotBlank()
                    }
                    val apk = apks.firstOrNull { it.name.contains("release", ignoreCase = true) }
                        ?: apks.firstOrNull()
                        ?: return@mapNotNull null
                    AvailableUpdate(
                        versionName = versionName,
                        releaseNotes = release.body
                            .orEmpty()
                            .trim()
                            .replace("\r\n", "\n")
                            .take(1_600),
                        apkUrl = apk.downloadUrl,
                        apkName = apk.name,
                        apkSizeBytes = apk.size,
                        releaseUrl = release.htmlUrl,
                    )
                }
                .maxWithOrNull { left, right ->
                    compareVersions(left.versionName, right.versionName)
                }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadApk(
        update: AvailableUpdate,
        onProgress: (Float?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, UPDATES_DIRECTORY).apply { mkdirs() }
        val safeName = update.apkName
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "-")
            .ifBlank { "birthmark-update.apk" }
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
        val destination = File(directory, safeName)
        if (destination.exists()) destination.delete()
        onProgress(null)

        val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BirthMark/${BuildConfig.VERSION_NAME}")
        }

        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("Download returned HTTP $status")
            }
            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0) {
                            onProgress(
                                (downloadedBytes.toDouble() / totalBytes.toDouble())
                                    .toFloat()
                                    .coerceIn(0f, 1f),
                            )
                        }
                    }
                }
            }
            if (downloadedBytes == 0L) {
                destination.delete()
                throw IOException("The update download was empty")
            }
            val archive = context.packageManager.getPackageArchiveInfo(
                destination.absolutePath,
                0,
            )
            if (archive?.packageName != context.packageName) {
                destination.delete()
                throw IOException("The downloaded file is not a BirthMark update")
            }
            onProgress(1f)
            destination
        } catch (error: Throwable) {
            destination.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    fun canInstallPackages(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings() {
        val packageUri = Uri.parse("package:${context.packageName}")
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private companion object {
        const val RELEASES_URL =
            "https://api.github.com/repos/swopnil7/BirthMark/releases?per_page=20"
        const val UPDATES_DIRECTORY = "updates"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val body: String? = null,
    val draft: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val size: Long = 0L,
)

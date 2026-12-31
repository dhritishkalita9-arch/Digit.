package io.github.dhritishkalita.digit.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object UpdateVersionComparator {
    private val NON_DIGIT = Regex("[^0-9.]")
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9](?:[A-Za-z0-9_-]{0,38})/[A-Za-z0-9._-]{1,100}$")

    fun isNewer(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = parseParts(remoteTag)
        val localParts = parseParts(localVersion)
        if (remoteParts.isEmpty()) return false
        val len = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until len) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun normalizeRepoSlug(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
            .trim()
        return cleaned
    }

    fun isValidRepoSlug(slug: String): Boolean {
        val trimmed = normalizeRepoSlug(slug)
        if (".." in trimmed || '?' in trimmed || '#' in trimmed || '\\' in trimmed) return false
        return REPO_SLUG_REGEX.matches(trimmed)
    }

    fun isAllowedDownloadUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            scheme == "https" && (
                host == "github.com" ||
                    host == "api.github.com" ||
                    host == "objects.githubusercontent.com" ||
                    host.endsWith(".githubusercontent.com")
                )
        } catch (_: Exception) {
            false
        }
    }

    private fun parseParts(version: String): List<Int> =
        version.trim().replace(NON_DIGIT, "").split('.').mapNotNull { it.toIntOrNull() }
}

@Immutable
data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkDownloadUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
    data object RepoNotConfigured : UpdateCheckResult
}

object GitHubUpdater {
    const val DEFAULT_GITHUB_REPO: String = "dhritishkalita9-arch/Digit."
    const val MIN_MANUAL_CHECK_MS: Long = 5_000L
    const val MIN_AUTO_CHECK_MS: Long = 12L * 60L * 60L * 1000L
    private const val MAX_REDIRECTS = 5
    private const val MAX_APK_BYTES = 120L * 1024L * 1024L

    fun getCurrentVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.3.0"
    }.getOrDefault("1.3.0")

    fun checkLatestRelease(context: Context, repoSlug: String): UpdateCheckResult {
        val slug = UpdateVersionComparator.normalizeRepoSlug(repoSlug).ifEmpty { DEFAULT_GITHUB_REPO }
        if (slug.isEmpty()) return UpdateCheckResult.RepoNotConfigured
        if (!UpdateVersionComparator.isValidRepoSlug(slug)) {
            return UpdateCheckResult.Error("Invalid GitHub repo format. Use owner/repo.")
        }

        val currentVersion = getCurrentVersionName(context)
        val endpoint = "https://api.github.com/repos/$slug/releases/latest"
        var conn: HttpURLConnection? = null
        return try {
            conn = openSafeApiGet(endpoint, currentVersion)
            when (val code = conn.responseCode) {
                404 -> UpdateCheckResult.Error("No public release found for $slug (repo may be private).")
                403, 429 -> UpdateCheckResult.Error("GitHub rate limit reached. Try again later.")
                !in 200..299 -> UpdateCheckResult.Error("GitHub returned HTTP $code.")
                else -> {
                    val json = JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                    val tagName = json.optString("tag_name", "").take(48)
                    val title = json.optString("name", tagName).ifBlank { tagName }.take(80)
                    val notes = json.optString("body", "").trim().take(2000)
                    val candidateHtml = json.optString("html_url", "https://github.com/$slug/releases")
                    val htmlUrl = if (UpdateVersionComparator.isAllowedDownloadUrl(candidateHtml)) candidateHtml
                    else "https://github.com/$slug/releases"

                    var apkUrl: String? = null
                    var apkName: String? = null
                    var apkSize = 0L
                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "")
                            val size = asset.optLong("size", 0L)
                            if (name.endsWith(".apk", ignoreCase = true) && size in 1..MAX_APK_BYTES) {
                                val candidate = asset.optString("browser_download_url", "")
                                if (UpdateVersionComparator.isAllowedDownloadUrl(candidate)) {
                                    apkUrl = candidate; apkName = name; apkSize = size; break
                                }
                            }
                        }
                    }

                    if (UpdateVersionComparator.isNewer(tagName, currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(
                            ReleaseInfo(tagName, title, notes.ifEmpty { "Improvements and bug fixes." }, apkUrl, apkName, apkSize, htmlUrl)
                        )
                    } else UpdateCheckResult.UpToDate(currentVersion)
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Unable to reach GitHub.")
        } finally {
            conn?.disconnect()
        }
    }

    private fun openSafeApiGet(startUrl: String, version: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateVersionComparator.isAllowedDownloadUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Digit-Android/$version")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header.")
                currentUrl = URI(currentUrl).resolve(loc).toString()
            } else return conn
        }
        throw IllegalStateException("Too many redirects while checking updates.")
    }

    private fun openSafeDownloadConnection(startUrl: String, version: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateVersionComparator.isAllowedDownloadUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Digit-Android/$version")
                setRequestProperty("Accept-Encoding", "identity")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header.")
                currentUrl = URI(currentUrl).resolve(loc).toString()
            } else return conn
        }
        throw IllegalStateException("Too many redirects while downloading update.")
    }

    fun downloadApk(context: Context, release: ReleaseInfo, onProgress: (Float) -> Unit): Result<File> {
        val urlStr = release.apkDownloadUrl
            ?: return Result.failure(IllegalStateException("This release does not include an APK asset."))
        if (!UpdateVersionComparator.isAllowedDownloadUrl(urlStr)) {
            return Result.failure(SecurityException("Only HTTPS GitHub release downloads are allowed."))
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { if (it.isFile && it.name.endsWith(".apk")) it.delete() }
        val safeName = (release.apkName ?: "digit-update.apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(updatesDir, safeName)

        var conn: HttpURLConnection? = null
        return try {
            conn = openSafeDownloadConnection(urlStr, getCurrentVersionName(context))
            val code = conn.responseCode
            if (code !in 200..299) return Result.failure(IllegalStateException("Download failed (HTTP $code)."))
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSizeBytes
            if (total > MAX_APK_BYTES) return Result.failure(IllegalStateException("APK exceeds size limit."))
            var downloaded = 0L
            var lastPct = -1
            conn.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) throw IllegalStateException("APK download exceeded size limit.")
                        output.write(buf, 0, read)
                        if (total > 0) {
                            val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPct) { lastPct = pct; onProgress(pct / 100f) }
                        }
                    }
                    output.flush()
                }
            }
            onProgress(1f)
            // Verify APK integrity (ZIP magic + matching package name) before handing to PackageInstaller
            val validZip = destFile.length() > 10_000L && destFile.inputStream().use { ins ->
                val hdr = ByteArray(4)
                ins.read(hdr) == 4 && hdr[0] == 0x50.toByte() && hdr[1] == 0x4B.toByte() &&
                    hdr[2] == 0x03.toByte() && hdr[3] == 0x04.toByte()
            }
            val pkgInfo = if (validZip) context.packageManager.getPackageArchiveInfo(destFile.absolutePath, 0) else null
            if (!validZip || pkgInfo == null || pkgInfo.packageName != context.packageName) {
                destFile.delete()
                return Result.failure(SecurityException("Downloaded file is not a valid Digit. APK."))
            }
            Result.success(destFile)
        } catch (e: Exception) {
            destFile.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun launchInstall(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openReleasePage(context: Context, url: String) {
        if (!UpdateVersionComparator.isAllowedDownloadUrl(url)) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

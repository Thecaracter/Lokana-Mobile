package id.lokana.mobile.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import id.lokana.mobile.agent.HttpException
import id.lokana.mobile.agent.HttpGet
import id.lokana.mobile.agent.HttpTransport
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import id.lokana.mobile.BuildConfig

/** Result of one update check against the GitHub Releases API. */
sealed interface CheckResult {
    data class UpToDate(val latest: AppUpdate.ReleaseInfo) : CheckResult
    data class Available(val latest: AppUpdate.ReleaseInfo) : CheckResult
    /** No release (or no release with an APK asset) was found. */
    data object NoReleases : CheckResult
    /** GitHub 403/429 — unauthenticated rate limit (60 req/jam/IP). */
    data object RateLimited : CheckResult
    data class Failed(val message: String) : CheckResult
}

data class DownloadProgress(
    val status: Int,
    val bytesSoFar: Long,
    val bytesTotal: Long,
) {
    /** 0..1, or null while the total size is still unknown. */
    val fraction: Float?
        get() = if (bytesTotal > 0) (bytesSoFar.toFloat() / bytesTotal.toFloat()).coerceIn(0f, 1f) else null
}

/**
 * Android side of in-app auto-update: check, download, verify,
 * install. The pure logic (semver, release parsing, URL allowlist)
 * lives in [AppUpdate] and is unit-tested on the JVM.
 *
 * The install is NEVER silent: Android requires the user to confirm
 * on the system installer screen, and this code only launches that
 * screen. The update is an install over the existing app — no
 * uninstall, no data wipe — so logins and services survive.
 */
object AppUpdater {

    private val HEADERS = mapOf(
        "Accept" to "application/vnd.github+json",
        "User-Agent" to "Lokana-Mobile",
    )

    fun check(
        httpGet: HttpGet = HttpTransport::get,
        currentVersion: String,
    ): CheckResult {
        val body = try {
            httpGet(AppUpdate.RELEASES_API_URL, HEADERS)
        } catch (e: HttpException) {
            return if (e.status == 403 || e.status == 429) {
                CheckResult.RateLimited
            } else {
                CheckResult.Failed("GitHub menjawab HTTP ${e.status} — coba lagi nanti.")
            }
        } catch (_: IOException) {
            return CheckResult.Failed("Tidak ada koneksi internet — coba lagi nanti.")
        } catch (e: Exception) {
            return CheckResult.Failed("Gagal memeriksa update: ${e.message ?: e.javaClass.simpleName}")
        }
        val latest = try {
            AppUpdate.latestRelease(body)
        } catch (_: Exception) {
            return CheckResult.Failed("Respons GitHub tidak valid — coba lagi nanti.")
        } ?: return CheckResult.NoReleases
        return if (AppUpdate.isNewer(latest.tag, currentVersion)) {
            CheckResult.Available(latest)
        } else {
            CheckResult.UpToDate(latest)
        }
    }

    /** File name inside the app-private Downloads folder. */
    fun downloadFileName(release: AppUpdate.ReleaseInfo): String {
        // Build metadata ("+...") is dropped so the file name stays
        // parseable by the cleanup rules.
        val safeTag = release.tag.substringBefore("+")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "lokana-update-$safeTag.apk"
    }

    fun downloadFile(context: Context, release: AppUpdate.ReleaseInfo): File =
        File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            downloadFileName(release),
        )

    private fun pendingMarker(context: Context): File =
        File(context.filesDir, "update-pending-cleanup.txt")

    /** Mark the update APK for deletion on the next app start. */
    fun markPendingCleanup(context: Context, release: AppUpdate.ReleaseInfo) {
        try { pendingMarker(context).writeText(release.tag) } catch (_: Exception) { }
    }

    fun clearPendingCleanup(context: Context) {
        try { pendingMarker(context).delete() } catch (_: Exception) { }
    }

    /**
     * Delete one update APK (cancel/failure/verification failure).
     * The pending marker is cleared only when the file is really
     * gone; if deletion fails the marker stays so the next start
     * retries instead of keeping a stale APK forever.
     */
    fun deleteUpdateFile(context: Context, release: AppUpdate.ReleaseInfo): Boolean {
        val file = downloadFile(context, release)
        val gone = try {
            !file.exists() || file.delete() || !file.exists()
        } catch (_: Exception) {
            !file.exists()
        }
        if (gone) clearPendingCleanup(context)
        return gone
    }

    /** Delete every update APK so at most one ever exists. */
    fun deleteAllUpdateFiles(context: Context): Boolean {
        var allGone = true
        try {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.listFiles()
                ?.filter { AppUpdate.isUpdateFileName(it.name) }
                ?.forEach { file ->
                    if (!file.delete() && file.exists()) allGone = false
                }
        } catch (_: Exception) {
            allGone = false
        }
        if (allGone) clearPendingCleanup(context)
        return allGone
    }

    /**
     * Start-of-app cleanup: remove update APKs that are installed
     * already, stale, or marked pending before the installer ran.
     * Never touches a newer unmarked file (ready to install) and
     * never runs while a download/installer is in flight in this
     * process, because it only runs once from ViewModel init.
     */
    fun cleanupOnStart(context: Context) {
        val pending = try {
            pendingMarker(context).takeIf { it.exists() }?.readText()?.trim()
        } catch (_: Exception) { null }
        var pendingGone = true
        try {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.listFiles()
                ?.filter {
                    AppUpdate.shouldDeleteUpdateFileOnStart(
                        it.name, BuildConfig.VERSION_NAME, pending,
                    )
                }
                ?.forEach { file ->
                    if (!file.delete() && file.exists()) pendingGone = false
                }
        } catch (_: Exception) {
            pendingGone = false
        }
        // Keep the marker when a delete failed: next start retries.
        if (pending != null && pendingGone) clearPendingCleanup(context)
    }

    /** Enqueue the APK download; returns the DownloadManager id, or -1 on failure. */
    fun enqueueDownload(context: Context, release: AppUpdate.ReleaseInfo): Long {
        if (!AppUpdate.isAllowedDownloadUrl(release.apkUrl)) return -1
        // Only one temporary update APK may exist at a time.
        deleteAllUpdateFiles(context)
        val request = DownloadManager.Request(Uri.parse(release.apkUrl))
            .setTitle("Update Lokana-Mobile ${release.displayVersion}")
            .setDescription("Mengunduh update — data dan login Anda tetap aman.")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                downloadFileName(release),
            )
        return try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
        } catch (_: Exception) {
            -1L
        }
    }

    fun queryDownload(context: Context, downloadId: Long): DownloadProgress? {
        return try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
            cursor.use {
                if (!it.moveToFirst()) return null
                val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val soFar = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                DownloadProgress(status, soFar, total)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Verify a downloaded APK before prompting install: size and
     * SHA-256 digest (when GitHub provides one) must match the API,
     * package must be `id.lokana.mobile`, versionCode must be newer,
     * and the signing certificate must match the installed app
     * (a wrong or tampered file is rejected here, never installed).
     */
    fun verifyDownload(context: Context, release: AppUpdate.ReleaseInfo): Boolean {
        val file = downloadFile(context, release)
        if (!file.exists() || !file.isFile) return false
        if (release.apkSize <= 0 || file.length() != release.apkSize) return false
        // SHA-256 digest from the GitHub API. Present but unusable
        // (wrong algorithm / malformed) fails closed; only a truly
        // absent digest falls back to size+package+cert checks.
        if (AppUpdate.hasUnusableDigest(release.apkDigest)) return false
        val expectedHash = AppUpdate.expectedSha256(release.apkDigest)
        if (expectedHash != null) {
            val actual = try {
                val digest = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (_: Exception) {
                return false
            }
            if (actual != expectedHash) return false
        }
        val pm = context.packageManager
        val useSigningInfo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        @Suppress("DEPRECATION")
        val flags = if (useSigningInfo) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, flags)
            }
        } catch (_: Exception) {
            null
        } ?: return false
        if (info.packageName != AppUpdate.APP_PACKAGE_NAME) return false
        // Must actually be a newer build than the installed one.
        val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION") info.versionCode.toLong()
        }
        if (archiveCode <= BuildConfig.VERSION_CODE) return false
        // Signing certificate must match the installed app, otherwise
        // Android would reject the update over the existing install.
        return try {
            val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }
            fun certHashes(packageInfo: android.content.pm.PackageInfo): Set<String> {
                val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.signingInfo?.apkContentsSigners?.toList().orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.signatures?.toList().orEmpty()
                }
                return signers.map { signature ->
                    MessageDigest.getInstance("SHA-256")
                        .digest(signature.toByteArray())
                        .joinToString("") { "%02x".format(it) }
                }.toSet()
            }
            val installedCerts = certHashes(installed)
            val archiveCerts = certHashes(info)
            // Exact signer-set equality (same debug key), not merely
            // one signer in common and never a 32-bit hashCode.
            installedCerts.isNotEmpty() && installedCerts == archiveCerts
        } catch (_: Exception) {
            false
        }
    }

    /** True when the app may ask the system to install unknown apps. */
    fun canRequestInstalls(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** System settings page where the user grants "install unknown apps". */
    fun installSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /** Intent that opens the system installer for the verified APK. */
    fun installIntent(context: Context, release: AppUpdate.ReleaseInfo): Intent? {
        val file = downloadFile(context, release)
        if (!file.exists()) return null
        val uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        } catch (_: Exception) {
            return null
        }
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

package id.lokana.mobile.update

import id.lokana.mobile.agent.Json

/**
 * In-app auto-update (v0.2.0): the app is distributed as a debug APK
 * from GitHub Releases, not from the Play Store, so Play in-app
 * updates (AppUpdateManager) do NOT apply yet — that is the gap for
 * when the app lands on Play. Instead this module checks the GitHub
 * Releases API, downloads the latest `app-debug.apk` with
 * DownloadManager, verifies it, and hands it to the system
 * installer. Updating never uninstalls and never wipes data — that
 * is the whole point of the feature.
 *
 * Pure Kotlin (no Android imports) so it is unit-testable on the JVM.
 * The Android parts (DownloadManager, FileProvider, installer
 * intent) live in [AppUpdater].
 */
object AppUpdate {

    const val RELEASES_API_URL =
        "https://api.github.com/repos/Thecaracter/Lokana-Mobile/releases?per_page=10"
    const val RELEASES_PAGE_URL =
        "https://github.com/Thecaracter/Lokana-Mobile/releases"
    /** Preferred asset first; older releases shipped app-debug.apk. */
    val APK_ASSET_NAMES = listOf("app-release.apk", "app-debug.apk")
    const val APP_PACKAGE_NAME = "id.lokana.mobile"

    /** Sanity cap: a Lokana update APK is ~2 MB; never fetch a huge file. */
    const val MAX_APK_BYTES = 100L * 1024L * 1024L

    /** Automatic checks: on app start, then at most every 6 hours while active. */
    const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L

    /** A dismissed update version stays quiet (dialog) for 24 hours; the red dot stays. */
    const val SNOOZE_MS = 24L * 60L * 60L * 1000L

    // --- Semantic version ---

    /**
     * Minimal semver: numeric dot segments, optional `-prerelease`.
     * Build metadata (`+...`) is ignored. A release is newer than
     * any prerelease of the same core version; two prereleases
     * compare identifier by identifier (numeric < alphanumeric,
     * numeric numerically, alphanumeric lexically).
     */
    data class SemVer(
        val segments: List<Int>,
        val prerelease: String?,
    ) : Comparable<SemVer> {

        override fun compareTo(other: SemVer): Int {
            val length = maxOf(segments.size, other.segments.size)
            for (i in 0 until length) {
                val a = segments.getOrElse(i) { 0 }
                val b = other.segments.getOrElse(i) { 0 }
                if (a != b) return a.compareTo(b)
            }
            // Same core: release > prerelease.
            if (prerelease == null && other.prerelease == null) return 0
            if (prerelease == null) return 1
            if (other.prerelease == null) return -1
            val aParts = prerelease.split(".")
            val bParts = other.prerelease.split(".")
            for (i in 0 until maxOf(aParts.size, bParts.size)) {
                val a = aParts.getOrNull(i) ?: return -1
                val b = bParts.getOrNull(i) ?: return 1
                if (a == b) continue
                val aNum = a.toIntOrNull()
                val bNum = b.toIntOrNull()
                return when {
                    aNum != null && bNum != null -> aNum.compareTo(bNum)
                    aNum != null -> -1 // numeric < alphanumeric
                    bNum != null -> 1
                    else -> a.compareTo(b)
                }
            }
            return 0
        }

        companion object {
            /** "v0.2.0", "0.2.0", "v0.2.0-beta.1" — null when unparsable. */
            fun parse(raw: String?): SemVer? {
                if (raw.isNullOrBlank()) return null
                var text = raw.trim().removePrefix("v").removePrefix("V")
                text = text.substringBefore("+") // build metadata
                val core = text.substringBefore("-")
                val pre = if ("-" in text) text.substringAfter("-") else null
                if (pre != null) {
                    // Identifiers: non-empty, [0-9A-Za-z-] only.
                    val parts = pre.split(".")
                    if (parts.any { part ->
                            part.isEmpty() || part.any { ch ->
                                !(ch.isLetterOrDigit() && ch.code < 128 || ch == '-')
                            }
                        }
                    ) return null
                }
                val segmentTexts = core.split(".")
                if (segmentTexts.any { it.isEmpty() || it.any { ch -> !ch.isDigit() } }) {
                    return null
                }
                val segments = segmentTexts.map { it.toIntOrNull() ?: return null }
                if (segments.isEmpty()) return null
                return SemVer(segments, pre)
            }
        }
    }

    /** True when [latest] is strictly newer than [current]. */
    fun isNewer(latest: String?, current: String?): Boolean {
        val l = SemVer.parse(latest) ?: return false
        val c = SemVer.parse(current) ?: return false
        return l > c
    }

    // --- GitHub Releases ---

    data class ReleaseInfo(
        val tag: String,
        val name: String,
        val publishedAt: String,
        val body: String,
        val apkUrl: String,
        val apkSize: Long,
        /** GitHub asset digest, e.g. "sha256:abc...", empty when absent. */
        val apkDigest: String = "",
    ) {
        /** Display version without the leading "v" ("0.2.0"). */
        val displayVersion: String get() = tag.trim().removePrefix("v").removePrefix("V")
    }

    /**
     * Parse the Releases API array. Prereleases are INCLUDED — v0.1.0
     * shipped as a prerelease, so filtering them out would hide real
     * updates. Releases without an `app-debug.apk` asset are skipped
     * (the caller reports "rilis ini tidak ada APK" instead).
     */
    fun parseReleases(json: String): List<ReleaseInfo> {
        val parsed = try {
            Json.parse(json)
        } catch (_: Exception) {
            return emptyList()
        }
        val out = ArrayList<ReleaseInfo>()
        for (item in Json.arr(parsed)) {
            val obj = Json.obj(item)
            // Drafts are never offered, even if a future authenticated
            // call could see them. Prereleases stay included.
            if (Json.bool(obj["draft"]) == true) continue
            val tag = Json.str(obj["tag_name"]) ?: continue
            if (SemVer.parse(tag) == null) continue
            var apkUrl: String? = null
            var apkSize = 0L
            var apkDigest = ""
            val assets = Json.arr(obj["assets"]).map { Json.obj(it) }
            for (wanted in APK_ASSET_NAMES) {
                val assetObj = assets.firstOrNull { Json.str(it["name"]) == wanted }
                    ?: continue
                apkUrl = Json.str(assetObj["browser_download_url"])
                apkSize = Json.num(assetObj["size"]) ?: 0L
                apkDigest = Json.str(assetObj["digest"]) ?: ""
                break
            }
            // Fail closed: only this repo's GitHub download URL with a
            // real size may ever reach DownloadManager.
            if (apkUrl.isNullOrBlank() || apkSize <= 0L || apkSize > MAX_APK_BYTES) continue
            if (!isAllowedDownloadUrl(apkUrl)) continue
            out.add(
                ReleaseInfo(
                    tag = tag,
                    name = Json.str(obj["name"]) ?: tag,
                    publishedAt = Json.str(obj["published_at"]) ?: "",
                    body = Json.str(obj["body"]) ?: "",
                    apkUrl = apkUrl,
                    apkSize = apkSize,
                    apkDigest = apkDigest,
                ),
            )
        }
        return out
    }

    /** The newest release (by semver) that has an APK asset, or null. */
    fun latestRelease(json: String): ReleaseInfo? =
        parseReleases(json).maxByOrNull { SemVer.parse(it.tag) ?: SemVer(listOf(0), null) }

    // --- Download safety ---

    /**
     * Only GitHub hosts for this repo may serve the APK. Asset URLs
     * come as `github.com/.../releases/download/...` or
     * `objects.githubusercontent.com/...`. Anything else (a lookalike
     * host, http, or another repo's path) is rejected.
     */
    fun isAllowedDownloadUrl(url: String): Boolean {
        val uri = try {
            java.net.URI(url)
        } catch (_: Exception) {
            return false
        }
        if (uri.scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        return when {
            host == "objects.githubusercontent.com" ||
                host.endsWith(".objects.githubusercontent.com") -> true
            host == "github.com" ->
                uri.path.startsWith("/Thecaracter/Lokana-Mobile/releases/download/")
            else -> false
        }
    }

    /**
     * Expected SHA-256 hex from a GitHub asset digest, or null when
     * there is no usable digest. A present-but-malformed or
     * non-SHA-256 digest also returns null here; callers must treat
     * "digest present but unusable" as verification failure, never
     * as "no digest to check" (see [hasUnusableDigest]).
     */
    fun expectedSha256(digest: String): String? {
        val trimmed = digest.trim()
        if (!trimmed.startsWith("sha256:", ignoreCase = true)) return null
        val hex = trimmed.substringAfter(":").trim()
        if (hex.length != 64 || hex.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) {
            return null
        }
        return hex.lowercase()
    }

    /** True when a digest was supplied but cannot be checked as SHA-256. */
    fun hasUnusableDigest(digest: String): Boolean =
        digest.isNotBlank() && expectedSha256(digest) == null

    /** Dialog prompt is due unless this exact tag was snoozed and the snooze is still running. */
    fun shouldPromptUpdate(tag: String, snoozedTag: String?, snoozeUntilMs: Long, nowMs: Long): Boolean =
        tag != snoozedTag || nowMs >= snoozeUntilMs

    // --- Update APK cleanup (temporary file, never accumulates) ---

    /** True for our temporary update APK names (any version text). */
    fun isUpdateFileName(fileName: String): Boolean =
        fileName.startsWith("lokana-update-") && fileName.endsWith(".apk") &&
            fileName.length > "lokana-update-.apk".length

    /** Version embedded in an update file name, or null for other files. */
    fun updateFileVersion(fileName: String): String? {
        if (!isUpdateFileName(fileName)) return null
        val tag = fileName.removePrefix("lokana-update-").removeSuffix(".apk")
        return if (SemVer.parse(tag) != null) tag else null
    }

    /**
     * On app start an update APK is deleted when its version is the
     * installed one or older (install finished, or a stale file), or
     * when it was marked pending-cleanup before the installer was
     * launched (installer done/cancelled by the next start). A newer
     * file with no pending mark is kept: it may be ready to install.
     */
    fun shouldDeleteUpdateFileOnStart(
        fileName: String,
        installedVersion: String,
        pendingTag: String?,
    ): Boolean {
        if (!isUpdateFileName(fileName)) return false
        // A lokana-update-*.apk whose version cannot be parsed (e.g.
        // a sanitised "+build" tag from an older build) can never be
        // a ready-to-install update; it is stale temp and goes.
        val version = updateFileVersion(fileName) ?: return true
        if (pendingTag != null && version == pendingTag.removePrefix("v").removePrefix("V")) return true
        if (pendingTag != null && version == pendingTag) return true
        val file = SemVer.parse(version) ?: return false
        val installed = SemVer.parse(installedVersion) ?: return false
        return file <= installed
    }

    /** Auto-check is due when enabled and the last check is 6h+ old (or never). */
    fun shouldAutoCheck(autoEnabled: Boolean, lastCheckMs: Long, nowMs: Long): Boolean {
        if (!autoEnabled) return false
        if (lastCheckMs <= 0L) return true
        // Clock moved backwards: treat as due rather than waiting forever.
        if (nowMs < lastCheckMs) return true
        return nowMs - lastCheckMs >= AUTO_CHECK_INTERVAL_MS
    }
}

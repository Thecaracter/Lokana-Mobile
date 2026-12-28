package id.lokana.mobile.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    // --- SemVer ---

    @Test
    fun semverNewer() {
        assertTrue(AppUpdate.isNewer("0.2.0", "0.1.0"))
        assertTrue(AppUpdate.isNewer("v0.2.0", "0.1.0"))
        assertTrue(AppUpdate.isNewer("0.10.0", "0.2.0"))
        assertTrue(AppUpdate.isNewer("1.0.0", "0.2.0"))
        assertTrue(AppUpdate.isNewer("0.2.1", "0.2.0"))
    }

    @Test
    fun semverNotNewer() {
        assertFalse(AppUpdate.isNewer("0.1.0", "0.2.0"))
        assertFalse(AppUpdate.isNewer("0.2.0", "0.2.0"))
        assertFalse(AppUpdate.isNewer("v0.2.0", "v0.2.0"))
        assertFalse(AppUpdate.isNewer("0.2.0", "1.0.0"))
        // Task's example: 1.0.0 is NOT older than 0.2.0.
        assertFalse(AppUpdate.isNewer("0.2.0", "1.0.0"))
    }

    @Test
    fun semverPrereleaseIsOlderThanRelease() {
        assertTrue(AppUpdate.isNewer("0.2.0", "0.2.0-beta.1"))
        assertFalse(AppUpdate.isNewer("0.2.0-beta.1", "0.2.0"))
        assertTrue(AppUpdate.isNewer("0.2.0-beta.2", "0.2.0-beta.1"))
        assertTrue(AppUpdate.isNewer("0.2.0-beta.10", "0.2.0-beta.2"))
        assertTrue(AppUpdate.isNewer("0.2.0-rc.1", "0.2.0-beta.9"))
    }

    @Test
    fun semverUnparsableIsNeverNewer() {
        assertFalse(AppUpdate.isNewer(null, "0.1.0"))
        assertFalse(AppUpdate.isNewer("garbage", "0.1.0"))
        assertFalse(AppUpdate.isNewer("0.2.0", null))
        assertFalse(AppUpdate.isNewer("0.2.0", "garbage"))
        assertNull(AppUpdate.SemVer.parse(""))
        assertNull(AppUpdate.SemVer.parse("v"))
        assertNull(AppUpdate.SemVer.parse("0.2.x"))
    }

    @Test
    fun semverBuildMetadataIgnored() {
        assertFalse(AppUpdate.isNewer("0.2.0+build.1", "0.2.0"))
        assertTrue(AppUpdate.isNewer("0.2.0+build.1", "0.1.0"))
    }

    // --- Release parsing ---

    private val releasesJson = """
        [
          {"tag_name":"v0.1.0","name":"v0.1.0","prerelease":true,
           "published_at":"2026-12-04T09:44:09Z","body":"first",
           "assets":[{"name":"app-debug.apk",
             "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.1.0/app-debug.apk",
             "size":18217772}]},
          {"tag_name":"v0.2.0","name":"v0.2.0","prerelease":true,
           "published_at":"2026-12-06T00:00:00Z","body":"second",
           "assets":[{"name":"app-debug.apk",
             "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk",
             "size":18547683}]},
          {"tag_name":"v0.3.0","name":"v0.3.0","prerelease":false,
           "published_at":"2026-12-07T00:00:00Z","body":"no apk here",
           "assets":[{"name":"notes.txt",
             "browser_download_url":"https://example.com/notes.txt","size":10}]}
        ]
    """.trimIndent()

    @Test
    fun parseReleasesIncludesPrereleasesSkipsNoApk() {
        val releases = AppUpdate.parseReleases(releasesJson)
        assertEquals(listOf("v0.1.0", "v0.2.0"), releases.map { it.tag })
        val v020 = releases[1]
        assertEquals("v0.2.0", v020.name)
        assertEquals("2026-12-06T00:00:00Z", v020.publishedAt)
        assertEquals(18547683L, v020.apkSize)
        assertEquals("0.2.0", v020.displayVersion)
    }

    @Test
    fun latestReleasePicksHighestSemverNotFirstInList() {
        val shuffled = """
            [
              {"tag_name":"v0.10.0","published_at":"2026-12-08T00:00:00Z",
               "assets":[{"name":"app-debug.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.10.0/app-debug.apk",
                 "size":19000000}]},
              {"tag_name":"v0.2.0","published_at":"2026-12-06T00:00:00Z",
               "assets":[{"name":"app-debug.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk",
                 "size":18547683}]}
            ]
        """.trimIndent()
        assertEquals("v0.10.0", AppUpdate.latestRelease(shuffled)?.tag)
        assertEquals("v0.2.0", AppUpdate.latestRelease(releasesJson)?.tag)
    }

    @Test
    fun parseReleasesHandlesGarbage() {
        assertTrue(AppUpdate.parseReleases("").isEmpty())
        assertTrue(AppUpdate.parseReleases("not json").isEmpty())
        assertTrue(AppUpdate.parseReleases("[]").isEmpty())
        assertNull(AppUpdate.latestRelease("[]"))
    }

    // --- Download URL allowlist ---

    @Test
    fun allowedDownloadUrls() {
        assertTrue(
            AppUpdate.isAllowedDownloadUrl(
                "https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk",
            ),
        )
        assertTrue(
            AppUpdate.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/abc/app-debug.apk",
            ),
        )
    }

    @Test
    fun rejectedDownloadUrls() {
        // Lookalike hosts and other repos must never serve the APK.
        assertFalse(AppUpdate.isAllowedDownloadUrl("https://github.com.evil.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk"))
        assertFalse(AppUpdate.isAllowedDownloadUrl("https://evilgithub.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk"))
        assertFalse(AppUpdate.isAllowedDownloadUrl("https://github.com/Other/Repo/releases/download/v1.0/app-debug.apk"))
        assertFalse(AppUpdate.isAllowedDownloadUrl("http://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.2.0/app-debug.apk"))
        assertFalse(AppUpdate.isAllowedDownloadUrl("https://example.com/app-debug.apk"))
        assertFalse(AppUpdate.isAllowedDownloadUrl("not a url"))
        assertFalse(AppUpdate.isAllowedDownloadUrl(""))
    }

    // --- Auto-check schedule ---

    @Test
    fun shouldAutoCheck() {
        val hour = 60L * 60L * 1000L
        val now = 1_700_000_000_000L
        assertTrue(AppUpdate.shouldAutoCheck(true, 0L, now))
        assertTrue(AppUpdate.shouldAutoCheck(true, now - 7 * hour, now))
        assertFalse(AppUpdate.shouldAutoCheck(true, now - 5 * hour, now))
        assertFalse(AppUpdate.shouldAutoCheck(true, now - 1 * hour, now))
        assertFalse(AppUpdate.shouldAutoCheck(false, 0L, now))
        assertFalse(AppUpdate.shouldAutoCheck(false, now - 7 * hour, now))
        // Clock moved backwards: due, rather than waiting forever.
        assertTrue(AppUpdate.shouldAutoCheck(true, now + hour, now))
    }
    @Test
    fun parseReleasesPrefersReleaseApkAndReadsDigest() {
        val json = """
            [{"tag_name":"v0.3.2","name":"v0.3.2","prerelease":true,
              "published_at":"2026-12-25T00:00:00Z","body":"auto-update",
              "assets":[
                {"name":"app-debug.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.3.2/app-debug.apk",
                 "size":100,"digest":"sha256:aaaa"},
                {"name":"app-release.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.3.2/app-release.apk",
                 "size":200,"digest":"sha256:bbbb"}]}]
        """.trimIndent()
        val release = AppUpdate.latestRelease(json)
        assertEquals(200L, release?.apkSize)
        assertEquals("sha256:bbbb", release?.apkDigest)
        assertTrue(release?.apkUrl?.endsWith("app-release.apk") == true)
    }

    @Test
    fun snoozedVersionStaysQuietUntilSnoozeEnds() {
        val now = 1_700_000_000_000L
        assertFalse(AppUpdate.shouldPromptUpdate("v0.3.2", "v0.3.2", now + 1000, now))
        assertTrue(AppUpdate.shouldPromptUpdate("v0.3.2", "v0.3.2", now - 1000, now))
        assertTrue(AppUpdate.shouldPromptUpdate("v0.3.3", "v0.3.2", now + 1000, now))
        assertTrue(AppUpdate.shouldPromptUpdate("v0.3.2", null, 0L, now))
    }

    @Test
    fun updateApkCleanupOnStart() {
        // Installed version or older: deleted (install finished/stale).
        assertTrue(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-v0.3.3.apk", "0.3.3", null))
        assertTrue(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-v0.3.2.apk", "0.3.3", null))
        // Newer and unmarked: kept, may be ready to install.
        assertFalse(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-v0.3.4.apk", "0.3.3", null))
        // Newer but marked pending before installer: deleted next start.
        assertTrue(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-v0.3.4.apk", "0.3.3", "v0.3.4"))
        // Other files are never touched.
        assertFalse(AppUpdate.shouldDeleteUpdateFileOnStart("app-release.apk", "0.3.3", "v0.3.4"))
        assertFalse(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-.apk", "0.3.3", null))
        // Our temp name but unparseable version (e.g. sanitised
        // "+build" tag): stale temp, deleted so it cannot pile up.
        assertTrue(AppUpdate.shouldDeleteUpdateFileOnStart("lokana-update-abc.apk", "0.3.3", null))
        assertTrue(
            AppUpdate.shouldDeleteUpdateFileOnStart(
                "lokana-update-v0.3.4_build.apk", "0.3.3", null,
            ),
        )
        assertEquals("v0.3.3", AppUpdate.updateFileVersion("lokana-update-v0.3.3.apk"))
    }

    @Test
    fun semverRejectsMalformed() {
        assertNull(AppUpdate.SemVer.parse("0..1"))
        assertNull(AppUpdate.SemVer.parse("0.1."))
        assertNull(AppUpdate.SemVer.parse("-1.0.0"))
        assertNull(AppUpdate.SemVer.parse("0.1.0-alpha..1"))
        assertNull(AppUpdate.SemVer.parse("0.1.0-alpha_1"))
        assertNull(AppUpdate.SemVer.parse("0.1.0-"))
        assertTrue(AppUpdate.isNewer("0.1.0-alpha-1", "0.1.0-alpha"))
    }

    @Test
    fun parseReleasesSkipsDraftForeignUrlAndZeroSize() {
        val json = """
            [
              {"tag_name":"v0.9.0","draft":true,"prerelease":true,
               "assets":[{"name":"app-release.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.9.0/app-release.apk",
                 "size":100}]},
              {"tag_name":"v0.8.0","prerelease":true,
               "assets":[{"name":"app-release.apk",
                 "browser_download_url":"https://example.com/app-release.apk",
                 "size":100}]},
              {"tag_name":"v0.7.0","prerelease":true,
               "assets":[{"name":"app-release.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.7.0/app-release.apk",
                 "size":0}]},
              {"tag_name":"v0.3.4","prerelease":true,
               "assets":[{"name":"app-release.apk",
                 "browser_download_url":"https://github.com/Thecaracter/Lokana-Mobile/releases/download/v0.3.4/app-release.apk",
                 "size":1700000}]}
            ]
        """.trimIndent()
        assertEquals(listOf("v0.3.4"), AppUpdate.parseReleases(json).map { it.tag })
        assertEquals("v0.3.4", AppUpdate.latestRelease(json)?.tag)
    }

    @Test
    fun digestParsingFailsClosed() {
        val hex = "a".repeat(64)
        assertEquals(hex, AppUpdate.expectedSha256("sha256:$hex"))
        assertEquals(hex, AppUpdate.expectedSha256("SHA256:${hex.uppercase()}"))
        assertFalse(AppUpdate.hasUnusableDigest(""))
        assertFalse(AppUpdate.hasUnusableDigest("sha256:$hex"))
        // Present but unusable: must fail verification, not skip it.
        assertTrue(AppUpdate.hasUnusableDigest("sha512:$hex"))
        assertTrue(AppUpdate.hasUnusableDigest("sha256:xyz"))
        assertTrue(AppUpdate.hasUnusableDigest("sha256:${"a".repeat(63)}"))
        assertNull(AppUpdate.expectedSha256(""))
    }
}

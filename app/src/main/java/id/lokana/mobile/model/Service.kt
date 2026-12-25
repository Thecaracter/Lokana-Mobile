package id.lokana.mobile.model

/**
 * A service in the Sodium rail. Mirrors Sodium desktop (`ui/main.js`):
 * a service has an id, name, URL, brand colour tile, and can be pinned,
 * disabled, duplicated (multi-account) and zoomed per service.
 *
 * `zoom` is a multiplier (1.0 = 100%), persisted per service like
 * desktop's `sodium.zoomByService`.
 */
data class Service(
    val id: String,
    val name: String,
    val url: String,
    val colorHex: String,
    val pinned: Boolean = false,
    val enabled: Boolean = true,
    val zoom: Float = 1f,
    /**
     * Per-service YouTube Adblock opt-in (default off). Effective only
     * together with the global Adblock switch; see [Adblock].
     */
    val adblock: Boolean = false,
    /** Service group label ("Chat", "Kerja", …); empty = ungrouped. */
    val group: String = "",
)

object Services {

    /**
     * The 5 services v0.1.0 shipped with, now in desktop colours
     * (desktop CATALOG: WhatsApp `#1faa55`, Telegram `#229ed9`,
     * Instagram `#c13584`, Messenger `#0084ff`, X `#14171a`).
     */
    val defaults: List<Service> = listOf(
        Service(id = "whatsapp", name = "WhatsApp", url = "https://web.whatsapp.com", colorHex = "#1FAA55", group = "Chat"),
        Service(id = "telegram", name = "Telegram", url = "https://web.telegram.org/k/", colorHex = "#229ED9", group = "Chat"),
        Service(id = "instagram", name = "Instagram", url = "https://www.instagram.com", colorHex = "#C13584", group = "Sosial"),
        Service(id = "messenger", name = "Messenger", url = "https://www.messenger.com", colorHex = "#0084FF", group = "Chat"),
        Service(id = "x", name = "X (Twitter)", url = "https://x.com", colorHex = "#14171A", group = "Sosial"),
    )

    /**
     * Full desktop picker catalog (`ui/main.js` CATALOG, 31 entries),
     * copied verbatim (names, URLs, colours). The 5 defaults above are
     * the same entries with Android-stable ids (`x` instead of
     * desktop's `twitter`).
     */
    val catalog: List<Service> = listOf(
        Service(id = "whatsapp", name = "WhatsApp", url = "https://web.whatsapp.com/", colorHex = "#1FAA55", group = "Chat"),
        Service(id = "telegram", name = "Telegram", url = "https://web.telegram.org/k/", colorHex = "#229ED9", group = "Chat"),
        Service(id = "instagram", name = "Instagram", url = "https://www.instagram.com/", colorHex = "#C13584", group = "Sosial"),
        Service(id = "messenger", name = "Messenger", url = "https://www.messenger.com/", colorHex = "#0084FF", group = "Chat"),
        Service(id = "discord", name = "Discord", url = "https://discord.com/channels/@me", colorHex = "#5865F2", group = "Chat"),
        Service(id = "gmail", name = "Gmail", url = "https://mail.google.com/", colorHex = "#D93025", group = "Kerja"),
        Service(id = "facebook", name = "Facebook", url = "https://www.facebook.com/", colorHex = "#1877F2", group = "Sosial"),
        Service(id = "tiktok", name = "TikTok", url = "https://www.tiktok.com/", colorHex = "#161823", group = "Sosial"),
        Service(id = "youtube", name = "YouTube", url = "https://www.youtube.com/", colorHex = "#FF0000", group = "Media"),
        Service(id = "x", name = "X (Twitter)", url = "https://x.com/", colorHex = "#14171A", group = "Sosial"),
        Service(id = "slack", name = "Slack", url = "https://app.slack.com/client", colorHex = "#611F69", group = "Kerja"),
        Service(id = "teams", name = "Microsoft Teams", url = "https://teams.microsoft.com/", colorHex = "#4B53BC", group = "Kerja"),
        Service(id = "gcal", name = "Google Calendar", url = "https://calendar.google.com/", colorHex = "#4285F4", group = "Kerja"),
        Service(id = "spotify", name = "Spotify", url = "https://open.spotify.com/", colorHex = "#1DB954", group = "Media"),
        Service(id = "github", name = "GitHub", url = "https://github.com/", colorHex = "#24292E", group = "Kerja"),
        Service(id = "linkedin", name = "LinkedIn", url = "https://www.linkedin.com/", colorHex = "#0A66C2", group = "Kerja"),
        Service(id = "reddit", name = "Reddit", url = "https://www.reddit.com/", colorHex = "#FF4500", group = "Sosial"),
        Service(id = "pinterest", name = "Pinterest", url = "https://www.pinterest.com/", colorHex = "#E60023", group = "Sosial"),
        Service(id = "netflix", name = "Netflix", url = "https://www.netflix.com/", colorHex = "#B20710", group = "Media"),
        Service(id = "tokopedia", name = "Tokopedia", url = "https://www.tokopedia.com/", colorHex = "#42B549", group = "Belanja"),
        Service(id = "shopee", name = "Shopee", url = "https://shopee.co.id/", colorHex = "#EE4D2D", group = "Belanja"),
        Service(id = "lazada", name = "Lazada", url = "https://www.lazada.co.id/", colorHex = "#0F146D", group = "Belanja"),
        Service(id = "blibli", name = "Blibli", url = "https://www.blibli.com/", colorHex = "#0072FF", group = "Belanja"),
        Service(id = "bukalapak", name = "Bukalapak", url = "https://www.bukalapak.com/", colorHex = "#E31E52", group = "Belanja"),
        Service(id = "threads", name = "Threads", url = "https://www.threads.net/", colorHex = "#14171A", group = "Sosial"),
        Service(id = "chatgpt", name = "ChatGPT", url = "https://chatgpt.com/", colorHex = "#10A37F", group = "AI"),
        Service(id = "gemini", name = "Google Gemini", url = "https://gemini.google.com/", colorHex = "#8E75B2", group = "AI"),
        Service(id = "claude", name = "Claude", url = "https://claude.ai/", colorHex = "#D97757", group = "AI"),
        Service(id = "notion", name = "Notion", url = "https://www.notion.so/", colorHex = "#14161A", group = "Kerja"),
        Service(id = "zoom", name = "Zoom", url = "https://zoom.us/", colorHex = "#2D8CFF", group = "Kerja"),
        Service(id = "gdrive", name = "Google Drive", url = "https://drive.google.com/", colorHex = "#0066DA", group = "Kerja"),
    )
}

package id.lokana.mobile

import android.app.Application
import id.lokana.mobile.agent.AgentEngine
import id.lokana.mobile.agent.AndroidKeyStoreCodec
import id.lokana.mobile.agent.SecretCodec
import id.lokana.mobile.data.SettingsRepository
import id.lokana.mobile.data.settingsDataStore
import id.lokana.mobile.notifications.AppLifecycle
import id.lokana.mobile.notifications.UnreadNotifier
import id.lokana.mobile.webview.WebViewManager

class LokanaApplication : Application() {

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(applicationContext.settingsDataStore)
    }

    val webViewManager: WebViewManager
        get() = _webViewManager

    // Initialised in onCreate (not lazy) so onTrimMemory can check
    // whether it exists yet without creating it just to evict nothing.
    private lateinit var _webViewManager: WebViewManager

    /** Secrets (LLM key, Telegram token) — AndroidKeyStore AES-256-GCM. */
    val secretCodec: SecretCodec by lazy { AndroidKeyStoreCodec() }

    /**
     * The AI Agent engine is process-scoped (like desktop's Agent
     * Core): the in-app panel and the Telegram poller share the same
     * engine, history and confirmation state.
     */
    val agentEngine: AgentEngine by lazy {
        AgentEngine(applicationContext, settingsRepository, secretCodec)
    }

    /**
     * In-memory unlock state (PIN lock). True once the user unlocked
     * with the PIN in this process; resets on process death (correct —
     * a cold start must ask again). The Telegram poller reads this:
     * it never executes commands while the app is locked.
     */
    @Volatile
    var agentUnlocked: Boolean = false

    override fun onCreate() {
        super.onCreate()
        _webViewManager = WebViewManager(applicationContext)
        AppLifecycle.init(this)
        UnreadNotifier.createChannel(this)
    }

    /**
     * Evicts inactive WebViews under memory pressure (v0.2.0 Fase 1).
     * No-op before the manager exists; see [WebViewManager.onTrimMemory]
     * for the eviction rules.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::_webViewManager.isInitialized) {
            _webViewManager.onTrimMemory(level)
        }
    }
}

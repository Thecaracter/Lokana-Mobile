package id.lokana.mobile.webview

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface

/**
 * JavaScript bridge exposed to service WebViews as "Lokana".
 *
 * [onTitle] is invoked from a WebView background thread, so it is always
 * posted to the main thread before the callback runs.
 */
class LokanaJsBridge(private val onTitle: (String) -> Unit) {

    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onTitle(title: String) {
        mainHandler.post { onTitle(title) }
    }
}

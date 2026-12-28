package id.lokana.mobile.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import id.lokana.mobile.model.Service
import id.lokana.mobile.ui.theme.LkAccent
import id.lokana.mobile.ui.theme.LkBg
import id.lokana.mobile.ui.theme.LkBorder
import id.lokana.mobile.ui.theme.LkBorderStrong
import id.lokana.mobile.ui.theme.LkChrome
import id.lokana.mobile.ui.theme.LkMuted
import id.lokana.mobile.ui.theme.LkPanel
import id.lokana.mobile.ui.theme.LkRaised
import id.lokana.mobile.ui.theme.LkText

/**
 * Muse AI sheet (burger AI, like Lokana desktop): official muse.ai
 * in a WebView created LAZILY on first open (v0.3.4 — before, this
 * composable is always in the tree, so the WebView was created and
 * muse.ai loaded on every cold start even if the panel was never
 * opened) and then retained in memory while the sheet is closed.
 * It is NOT composed at 1dp when closed (veto Ima: a parked 1dp
 * WebView can leak touch/focus/keyboard). Closing detaches and
 * pauses it, flushes cookies, and removes it from composition fully;
 * reopening re-attaches the same instance, so login/chat survive
 * without a reload. Password is never read or stored by Lokana.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MusePanel(visible: Boolean, onClose: () -> Unit, onOpenAgent: () -> Unit) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            if (webView == null) {
                webView = WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.setSupportMultipleWindows(false)
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) loadFailed = true
                        }

                    }
                    webChromeClient = WebChromeClient()
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    loadUrl("https://muse.ai/")
                }
            }
            webView?.onResume()
        } else {
            webView?.clearFocus()
            webView?.onPause()
            if (webView != null) CookieManager.getInstance().flush()
        }
    }
    if (!visible) return
    BackHandler { onClose() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable { onClose() },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.96f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .background(LkChrome)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        "Muse AI",
                        color = LkText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Login resmi muse.ai, tetap masuk setelah ditutup",
                        color = LkMuted,
                        fontSize = 11.sp,
                    )
                }
                TextButton(onClick = onOpenAgent) {
                    Text("Agent", color = LkAccent, fontSize = 13.sp)
                }
                IconButton(onClick = {
                    CookieManager.getInstance().flush()
                    onClose()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup panel Muse", tint = LkMuted)
                }
            }
            val currentWebView = webView
            if (currentWebView == null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(LkBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Membuka Muse…", color = LkText, fontSize = 14.sp)
                        Text(
                            "Sebentar ya, menyiapkan panel untuk pertama kali.",
                            color = LkMuted, fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            } else if (loadFailed) {
                Box(
                    modifier = Modifier.fillMaxSize().background(LkBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Muse belum bisa dibuka", color = LkText, fontSize = 14.sp)
                        Text(
                            "Periksa koneksi lalu coba lagi.",
                            color = LkMuted, fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                        )
                        Row {
                            TextButton(onClick = {
                                loadFailed = false
                                currentWebView.reload()
                            }) { Text("Coba lagi", color = LkAccent) }
                            TextButton(onClick = onClose) {
                                Text("Tutup", color = LkText)
                            }
                        }
                    }
                }
            } else {
                AndroidView(
                    factory = { currentWebView },
                    modifier = Modifier.fillMaxSize().background(LkBg),
                    onRelease = { view ->
                        view.clearFocus()
                        view.onPause()
                        (view.parent as? android.view.ViewGroup)?.removeView(view)
                    },
                )
            }
        }
    }
}

/**
 * Service list grouped like desktop's collapsible group list.
 * Ungrouped services sit under "Layanan". Tap a row to open it.
 */
@Composable
fun ServiceGroupDialog(
    services: List<Service>,
    currentServiceId: String,
    unread: Map<String, Int>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val grouped = remember(services) {
        services.groupBy { it.group.ifBlank { "Layanan" } }
            .entries.sortedWith(compareBy({ it.key == "Layanan" }, { it.key }))
    }
    var collapsed by remember { mutableStateOf<Set<String>>(emptySet()) }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Layanan",
                        color = LkText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah layanan", tint = LkAccent)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (services.isEmpty()) {
                    Text(
                        "Belum ada layanan. Tambah layanan pertama untuk mulai.",
                        color = LkMuted,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onAdd) {
                        Text("Tambah layanan pertama", color = LkAccent, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for ((group, items) in grouped) {
                        val isCollapsed = group in collapsed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    collapsed = if (isCollapsed) collapsed - group else collapsed + group
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                group.uppercase(),
                                color = LkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = if (isCollapsed) "Buka grup $group" else "Tutup grup $group",
                                tint = LkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (!isCollapsed) {
                            for (service in items) {
                                val active = service.id == currentServiceId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) LkRaised else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (active) LkBorderStrong else Color.Transparent,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelect(service.id) }
                                        .padding(vertical = 10.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ServiceTileIcon(service = service, iconSizePx = 36)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        service.name,
                                        color = LkText,
                                        fontSize = 14.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    val count = unread[service.id] ?: 0
                                    if (count > 0) {
                                        Text(
                                            if (count > 99) "99+" else count.toString(),
                                            color = LkAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

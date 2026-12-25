package id.lokana.mobile.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.lokana.mobile.agent.AgentChatMessage
import id.lokana.mobile.ui.theme.LkAccent
import id.lokana.mobile.ui.theme.LkAccentDim
import id.lokana.mobile.ui.theme.LkBg
import id.lokana.mobile.ui.theme.LkBorderStrong
import id.lokana.mobile.ui.theme.LkDangerBg
import id.lokana.mobile.ui.theme.LkDangerText
import id.lokana.mobile.ui.theme.LkMuted
import id.lokana.mobile.ui.theme.LkOnAccent
import id.lokana.mobile.ui.theme.LkPanel
import id.lokana.mobile.ui.theme.LkRaised
import id.lokana.mobile.ui.theme.LkText
import androidx.compose.foundation.Image

/**
 * In-app Agent panel — the Android port of desktop's agent drawer
 * (`PLAN-AI-AGENT.md` §3): chat bubbles (user right / agent left),
 * tool-call rows, status line, confirmation card, input + send,
 * stop button while running, clear-history action.
 *
 * No emoji in the app UI (desktop rule — the lightning icon is the
 * agent mark, and Telegram messages may keep emoji). When the LLM
 * is not configured, the panel shows a setup state, never a fake
 * working chat.
 */
@Composable
fun AgentPanel(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val engine = viewModel.agentEngine
    val messages by engine.messages.collectAsStateWithLifecycle()
    val status by engine.status.collectAsStateWithLifecycle()
    val pendingConfirm by engine.pendingConfirm.collectAsStateWithLifecycle()
    val running by engine.running.collectAsStateWithLifecycle()
    val agentConfig by viewModel.agentConfig.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val configured = agentConfig.enabled &&
        agentConfig.apiBase.isNotBlank() &&
        agentConfig.model.isNotBlank() &&
        agentConfig.apiKeySet

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Agent", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearAgentHistory() }) {
                        Text("Bersihkan", color = LkMuted, fontSize = 12.sp)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = LkAccent, fontSize = 12.sp)
                    }
                }
                Text(
                    text = when {
                        running && status.startsWith("executing:") ->
                            "Mengeksekusi ${status.removePrefix("executing:")}…"
                        running && status == "waiting_confirm" -> "Menunggu konfirmasi…"
                        running -> "Berpikir…"
                        else -> "Menunggu perintah"
                    },
                    color = LkMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(8.dp))

                if (!configured) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LkRaised)
                            .padding(14.dp),
                    ) {
                        Text(
                            "Agent belum diatur",
                            color = LkText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Aktifkan Agent dan isi API Base URL, Model, dan API Key di Pengaturan → Agent. Tanpa itu agent tidak bisa menjawab.",
                            color = LkMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LkAccent,
                                contentColor = LkOnAccent,
                            ),
                        ) { Text("Buka Pengaturan Agent", fontWeight = FontWeight.Bold) }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(messages) { message ->
                        AgentBubble(message = message)
                    }
                }

                pendingConfirm?.let { confirm ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LkDangerBg)
                            .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Text("Konfirmasi diperlukan", color = LkText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(confirm.description, color = LkText, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        if (confirm.details.isNotBlank()) {
                            Text(confirm.details, color = LkMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                        Text("Jawaban juga bisa dari Telegram (YA / TIDAK). Kadaluarsa 60 detik.", color = LkMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            Button(
                                onClick = { viewModel.answerAgentConfirm(confirm.id, true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LkAccent,
                                    contentColor = LkOnAccent,
                                ),
                            ) { Text("Ya, lakukan", fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { viewModel.answerAgentConfirm(confirm.id, false) }) {
                                Text("Batalkan", color = LkDangerText)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                AgentInputRow(
                    running = running,
                    onSend = { viewModel.sendAgentMessage(it) },
                    onAbort = viewModel::abortAgent,
                )
            }
        }
    }
}

@Composable
private fun AgentBubble(message: AgentChatMessage) {
    when (message.role) {
        "user" -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LkAccentDim)
                    .padding(10.dp),
            ) {
                Text(message.text, color = LkText, fontSize = 13.sp)
            }
        }
        "tool" -> Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                (message.toolName?.let { "[$it] " } ?: "") + message.text,
                color = LkMuted,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(LkBg)
                    .padding(10.dp),
            )
        }
        else -> Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LkRaised)
                    .padding(10.dp),
            ) {
                Text(message.text, color = LkText, fontSize = 13.sp)
            }
            message.imagePath?.let { path ->
                val bitmap = remember(path) {
                    try {
                        BitmapFactory.decodeFile(path)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bitmap != null) {
                    Spacer(Modifier.height(6.dp))
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Screenshot layanan",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
            }
        }
    }
}

@Composable
private fun AgentInputRow(
    running: Boolean,
    onSend: (String) -> Unit,
    onAbort: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("Ketik perintah…") },
            singleLine = true,
            enabled = !running,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LkAccent,
                unfocusedBorderColor = LkBorderStrong,
                focusedTextColor = LkText,
                unfocusedTextColor = LkText,
                cursorColor = LkAccent,
                focusedPlaceholderColor = LkMuted,
                unfocusedPlaceholderColor = LkMuted,
                disabledTextColor = LkMuted,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        if (running) {
            Button(
                onClick = onAbort,
                colors = ButtonDefaults.buttonColors(containerColor = LkDangerBg, contentColor = LkDangerText),
            ) { Text("Hentikan") }
        } else {
            Button(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        input = ""
                        onSend(text)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
                modifier = Modifier.size(48.dp),
            ) { Text("→", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

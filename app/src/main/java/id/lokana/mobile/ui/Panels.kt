package id.lokana.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.lokana.mobile.model.DownloadRecord
import id.lokana.mobile.model.MuteLogic
import id.lokana.mobile.model.PinLock
import id.lokana.mobile.model.Service
import id.lokana.mobile.model.Services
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** OutlinedTextField colours in Sodium tokens. Must be @Composable: the
 *  Material 3 `colors()` factory it calls is @Composable itself. */
@Composable
private fun lokanaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LkAccent,
    unfocusedBorderColor = LkBorderStrong,
    focusedTextColor = LkText,
    unfocusedTextColor = LkText,
    cursorColor = LkAccent,
    focusedPlaceholderColor = LkMuted,
    unfocusedPlaceholderColor = LkMuted,
)

private fun timeText(ms: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

/** Human size: 512 B, 1,2 MB, … (Indonesian decimal comma). */
private fun formatSize(bytes: Long): String {
    if (bytes < 0) return "?"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB")
    var value = bytes.toDouble() / 1024.0
    var unit = 0
    while (value >= 1024 && unit < units.size - 1) {
        value /= 1024
        unit++
    }
    val text = if (value >= 100) value.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", value).replace('.', ',')
    return "$text ${units[unit]}"
}

/** Desktop service picker: catalog grid + custom URL, searchable. */
@Composable
fun AddServiceDialog(
    onDismiss: () -> Unit,
    onAdd: (Service) -> Unit,
    onSkip: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var customError by remember { mutableStateOf<String?>(null) }
    val filtered = Services.catalog.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true)
    }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Pilih layanan", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari layanan…") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(108.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                ) {
                    items(filtered) { service ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(LkRaised)
                                .clickable { onAdd(if (groupName.isBlank()) service else service.copy(group = groupName.trim())) }
                                .padding(vertical = 14.dp, horizontal = 6.dp),
                        ) {
                            ServiceTileIcon(service = service, iconSizePx = 48)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                service.name,
                                color = LkText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    placeholder = { Text("Grup (opsional), mis. Chat / Kerja") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Atau tambah custom URL", color = LkMuted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    placeholder = { Text("Nama, mis. WhatsApp 2") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (customError != null) {
                    Text(customError!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    // "Lewati" is a real choice, not just dismiss: it marks
                    // onboarding done so a fresh install stays empty.
                    TextButton(onClick = { onSkip(); onDismiss() }) { Text("Lewati", color = LkText) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val name = customName.trim()
                            val url = customUrl.trim()
                            when {
                                name.isEmpty() -> customError = "Nama layanan wajib diisi."
                                !url.startsWith("https://") || "." !in url.removePrefix("https://") ->
                                    customError = "URL harus diawali https:// dan punya domain."
                                else -> {
                                    val id = "custom-" + name.lowercase()
                                        .filter { it.isLetterOrDigit() }.take(20)
                                        .ifEmpty { System.currentTimeMillis().toString() }
                                    onAdd(Service(id = id, name = name, url = url, colorHex = "#C46A35", group = groupName.trim()))
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
                    ) { Text("Tambah custom", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Small brand-colour tile with initials (used inside the picker grid). */
@Composable
fun ServiceTileIcon(service: Service, iconSizePx: Int) {
    Box(
        modifier = Modifier
            .size(iconSizePx.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                try {
                    Color(("FF" + service.colorHex.removePrefix("#")).toLong(16))
                } catch (_: Exception) {
                    LkRaised
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            service.name.take(2).trim().ifEmpty { "?" },
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Mode Senyap menu (desktop mute menu): durations + end-now. */
@Composable
fun MuteDialog(
    isMuted: Boolean,
    muteUntilMs: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column {
                Text("Mode Senyap", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                if (isMuted) {
                    Text(
                        MuteLogic.statusText(muteUntilMs, System.currentTimeMillis()),
                        color = LkMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                val options = listOf(
                    "30 menit" to 30L * 60_000L,
                    "1 jam" to 60L * 60_000L,
                    "2 jam" to 120L * 60_000L,
                    "Sampai dimatikan" to MuteLogic.UNTIL_TURNED_OFF,
                )
                for ((label, durationMs) in options) {
                    TextButton(
                        onClick = {
                            onSelect(
                                if (durationMs == MuteLogic.UNTIL_TURNED_OFF) {
                                    MuteLogic.UNTIL_TURNED_OFF
                                } else {
                                    System.currentTimeMillis() + durationMs
                                },
                            )
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(label, color = LkText, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (isMuted) {
                    TextButton(
                        onClick = { onSelect(MuteLogic.OFF); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Akhiri sekarang", color = LkAccent, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** Inbox drawer (desktop): unread events from all services. */
@Composable
fun InboxDialog(
    items: List<InboxItem>,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onMarkRead: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column {
                Text("Notifikasi", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                if (items.isEmpty()) {
                    Text("Belum ada notifikasi.", color = LkMuted, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                        items(items) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LkRaised)
                                    .clickable { onOpen(item.serviceId); onDismiss() }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.serviceName, color = LkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text(item.title, color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${item.count} pesan belum dibaca · ${timeText(item.timeMs)}",
                                        color = LkMuted,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onMarkRead) { Text("Tandai dibaca", color = LkText) }
                    TextButton(onClick = onDismiss) { Text("Tutup", color = LkAccent) }
                }
            }
        }
    }
}

/**
 * Downloads panel (desktop): files the app pulled straight from the
 * link itself into the app cache (temporary). Total cache size +
 * "Hapus semua" on top; per file: progress while downloading, Buka /
 * Bagikan / Simpan ke Unduhan / Hapus when finished, "Unduh lagi"
 * when the file is gone (failed, cancelled, or auto-deleted — the
 * record is kept, so it can always be fetched again). No button here
 * opens the system Downloads folder: the only way a file becomes
 * permanent there is the explicit "Simpan ke Unduhan" action.
 */
@Composable
fun DownloadsDialog(
    records: List<DownloadRecord>,
    totalBytes: Long,
    notice: String?,
    onDismiss: () -> Unit,
    onOpen: (DownloadRecord) -> Unit,
    onShare: (DownloadRecord) -> Unit,
    onSaveToSystem: (DownloadRecord) -> Unit,
    onDelete: (DownloadRecord) -> Unit,
    onCancel: (DownloadRecord) -> Unit,
    onRedownload: (DownloadRecord) -> Unit,
    onDeleteAll: () -> Unit,
    onClearNotice: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column {
                Text("Unduhan", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "File sementara di cache aplikasi — terhapus otomatis setelah dibuka atau setelah 12 jam. Unduh lagi kapan pun dari tautan aslinya.",
                    color = LkMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Total cache: ${formatSize(totalBytes)}",
                        color = LkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (records.any { it.localPath != null }) {
                        TextButton(onClick = onDeleteAll) {
                            Text("Hapus semua", color = LkDangerText, fontSize = 12.sp)
                        }
                    }
                }
                if (notice != null) {
                    Text(
                        notice,
                        color = LkAccent,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                if (records.isEmpty()) {
                    Text("Belum ada unduhan.", color = LkMuted, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                        items(records) { record ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LkRaised)
                                    .padding(10.dp),
                            ) {
                                Text(record.fileName, color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val statusText = when (record.status) {
                                    "Mengunduh" -> {
                                        val total = if (record.sizeBytes > 0) " / ${formatSize(record.sizeBytes)}" else ""
                                        "Mengunduh ${formatSize(record.downloadedBytes)}$total"
                                    }
                                    "Selesai" -> "Selesai · ${formatSize(record.sizeBytes)} · ${timeText(record.timeMs)}"
                                    "Gagal" -> "Gagal${record.error?.let { ": $it" } ?: ""}"
                                    "Dibatalkan" -> "Dibatalkan"
                                    "Dihapus" -> "File dihapus (sementara) · ${timeText(record.timeMs)}"
                                    else -> record.status
                                }
                                Text(statusText, color = LkMuted, fontSize = 12.sp)
                                if (record.isDownloading) {
                                    Spacer(Modifier.height(6.dp))
                                    if (record.progress != null) {
                                        LinearProgressIndicator(
                                            progress = { record.progress!! },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = LkAccent,
                                            trackColor = LkBorderStrong,
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = LkAccent,
                                            trackColor = LkBorderStrong,
                                        )
                                    }
                                }
                                if (record.isDone && record.deleteAfterUse) {
                                    Text(
                                        "Akan dihapus otomatis saat app dibuka lagi.",
                                        color = LkMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    when {
                                        record.isDownloading -> {
                                            TextButton(onClick = { onCancel(record) }) {
                                                Text("Batalkan", color = LkDangerText, fontSize = 12.sp)
                                            }
                                        }
                                        record.isDone && record.localPath != null -> {
                                            TextButton(onClick = { onOpen(record) }) {
                                                Text("Buka", color = LkAccent, fontSize = 12.sp)
                                            }
                                            TextButton(onClick = { onShare(record) }) {
                                                Text("Bagikan", color = LkText, fontSize = 12.sp)
                                            }
                                            TextButton(onClick = { onSaveToSystem(record) }) {
                                                Text("Simpan ke Unduhan", color = LkText, fontSize = 12.sp)
                                            }
                                            TextButton(onClick = { onDelete(record) }) {
                                                Text("Hapus", color = LkDangerText, fontSize = 12.sp)
                                            }
                                        }
                                        else -> {
                                            TextButton(onClick = { onRedownload(record) }) {
                                                Text("Unduh lagi", color = LkAccent, fontSize = 12.sp)
                                            }
                                            if (record.localPath == null && record.status != "Dihapus") {
                                                TextButton(onClick = { onDelete(record) }) {
                                                    Text("Hapus", color = LkDangerText, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (notice != null) {
                        TextButton(onClick = onClearNotice) { Text("OK", color = LkText) }
                    }
                    TextButton(onClick = onDismiss) { Text("Tutup", color = LkAccent) }
                }
            }
        }
    }
}

/** PIN lock screen shown on cold start when a PIN is set. */
@Composable
fun PinLockScreen(onUnlock: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    // Full-screen lock screen must also respect the system bars
    // (edge-to-edge): otherwise the button can sit under 3-button nav.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LkBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(LkAccent),
                contentAlignment = Alignment.Center,
            ) {
                Text("Na", color = LkOnAccent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(16.dp))
            Text("Lokana terkunci", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Masukkan PIN untuk membuka", color = LkMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 12 && it.all { c -> c.isDigit() }) pin = it },
                placeholder = { Text("PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                colors = lokanaTextFieldColors(),
            )
            if (error != null) {
                Text(error!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (onUnlock(pin)) {
                        error = null
                    } else {
                        error = "PIN salah, coba lagi."
                        pin = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
            ) { Text("Buka", fontWeight = FontWeight.Bold) }
        }
    }
}

/** Set / change PIN dialog (Keamanan settings). */
@Composable
fun PinSetupDialog(onDismiss: () -> Unit, onSetPin: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column {
                Text("Atur PIN", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("PIN minimal 4 angka. Disimpan sebagai hash, bukan teks biasa.", color = LkMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 12 && it.all { c -> c.isDigit() }) pin = it },
                    placeholder = { Text("PIN baru") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { if (it.length <= 12 && it.all { c -> c.isDigit() }) confirm = it },
                    placeholder = { Text("Ulangi PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal", color = LkText) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            when {
                                !PinLock.isValidPin(pin) -> error = "PIN minimal 4 angka."
                                pin != confirm -> error = "PIN tidak sama, cek lagi."
                                !onSetPin(pin) -> error = "PIN tidak valid."
                                else -> onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
                    ) { Text("Simpan PIN", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Edit service dialog (Kelola layanan): name + URL. */
@Composable
fun EditServiceDialog(
    service: Service,
    onDismiss: () -> Unit,
    onSave: (Service) -> Unit,
) {
    var name by remember { mutableStateOf(service.name) }
    var url by remember { mutableStateOf(service.url) }
    var group by remember { mutableStateOf(service.group) }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Column {
                Text("Edit layanan", color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    placeholder = { Text("Grup (opsional), mis. Chat / Kerja") },
                    singleLine = true,
                    colors = lokanaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal", color = LkText) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val n = name.trim()
                            val u = url.trim()
                            when {
                                n.isEmpty() -> error = "Nama layanan wajib diisi."
                                !u.startsWith("https://") || "." !in u.removePrefix("https://") ->
                                    error = "URL harus diawali https:// dan punya domain."
                                else -> onSave(service.copy(name = n, url = u, group = group.trim()))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
                    ) { Text("Simpan", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

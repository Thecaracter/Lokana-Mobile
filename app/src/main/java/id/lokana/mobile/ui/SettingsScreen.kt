package id.lokana.mobile.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.lokana.mobile.BuildConfig
import id.lokana.mobile.model.MuteLogic
import id.lokana.mobile.model.Service
import id.lokana.mobile.ui.theme.LkAccent
import id.lokana.mobile.ui.theme.LkAccentDim
import id.lokana.mobile.ui.theme.LkBg
import id.lokana.mobile.ui.theme.LkBorderStrong
import id.lokana.mobile.ui.theme.LkChrome
import id.lokana.mobile.ui.theme.LkDangerBg
import id.lokana.mobile.ui.theme.LkDangerText
import id.lokana.mobile.ui.theme.LkMuted
import id.lokana.mobile.ui.theme.LkOnAccent
import id.lokana.mobile.ui.theme.LkPanel
import id.lokana.mobile.ui.theme.LkRaised
import id.lokana.mobile.ui.theme.LkText
import id.lokana.mobile.webview.Adblock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings in Sodium panel style (desktop sections: Layanan, Umum,
 * Keamanan, Tampilan, Data & Tentang). Primary button = yellow with
 * dark text, ghost = raised, danger = red tint.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var editService by remember { mutableStateOf<Service?>(null) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showMute by remember { mutableStateOf(false) }
    var clearAllConfirming by remember { mutableStateOf(false) }
    val agentConfig by viewModel.agentConfig.collectAsStateWithLifecycle()
    val agentModels by viewModel.agentModels.collectAsStateWithLifecycle()
    val agentModelsError by viewModel.agentModelsError.collectAsStateWithLifecycle()
    val agentBotName by viewModel.agentBotName.collectAsStateWithLifecycle()
    val adblockStatus by viewModel.adblockUpdateStatus.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    var apiBaseText by remember(agentConfig.apiBase) { mutableStateOf(agentConfig.apiBase) }
    var modelText by remember(agentConfig.model) { mutableStateOf(agentConfig.model) }
    var apiKeyText by remember { mutableStateOf("") }
    var apiKeyError by remember { mutableStateOf<String?>(null) }
    var tgTokenText by remember { mutableStateOf("") }
    var tgTokenError by remember { mutableStateOf<String?>(null) }
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = LkOnAccent,
        checkedTrackColor = LkAccent,
        uncheckedThumbColor = LkMuted,
        uncheckedTrackColor = LkRaised,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", color = LkText, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = LkMuted)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LkChrome),
            )
        },
        containerColor = LkBg,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionTitle("Layanan") }
            item {
                Button(
                    onClick = { showAdd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Tambah layanan", fontWeight = FontWeight.Bold) }
            }
            items(uiState.services) { service ->
                ManageRow(
                    service = service,
                    enabled = service.enabled,
                    onToggleEnabled = { viewModel.toggleService(service.id, it) },
                    onTogglePin = { viewModel.togglePin(service.id, !service.pinned) },
                    onMoveUp = { viewModel.moveService(service.id, up = true) },
                    onMoveDown = { viewModel.moveService(service.id, up = false) },
                    onDuplicate = { viewModel.duplicateService(service.id) },
                    onEdit = { editService = service },
                    onDelete = {
                        if (deleteConfirmId == service.id) {
                            deleteConfirmId = null
                            viewModel.deleteService(service.id)
                        } else {
                            deleteConfirmId = service.id
                        }
                    },
                    deleteConfirming = deleteConfirmId == service.id,
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            // Reset to empty (user request 2026-12-06): a fresh install
            // starts with zero services, and an existing user can get
            // back to that state here. Two-step confirm, like delete.
            // This also clears cookies (all logins), see ViewModel.
            item {
                SettingRow(
                    title = "Hapus semua layanan",
                    subtitle = if (clearAllConfirming) {
                        "Ketuk sekali lagi untuk menghapus SEMUA layanan dan keluar dari semua akun."
                    } else {
                        "Kosongkan daftar layanan dan keluar dari semua akun"
                    },
                    trailing = {
                        TextButton(
                            onClick = {
                                if (clearAllConfirming) {
                                    clearAllConfirming = false
                                    viewModel.clearAllServices()
                                } else {
                                    clearAllConfirming = true
                                }
                            },
                        ) {
                            Text(
                                if (clearAllConfirming) "Ketuk lagi untuk hapus semua" else "Hapus semua",
                                color = LkDangerText,
                            )
                        }
                    },
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Umum") }
            item {
                SettingRow(
                    title = "Notifikasi",
                    subtitle = "Beri tahu saat jumlah belum dibaca naik ketika app di background",
                    trailing = {
                        Switch(
                            checked = uiState.notificationsEnabled,
                            onCheckedChange = {
                                viewModel.setNotificationsEnabled(it)
                                if (it && !uiState.hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LkOnAccent,
                                checkedTrackColor = LkAccent,
                                uncheckedThumbColor = LkMuted,
                                uncheckedTrackColor = LkRaised,
                            ),
                        )
                    },
                )
            }
            item {
                SettingRow(
                    title = "Mode Senyap",
                    subtitle = if (uiState.isMuted) {
                        MuteLogic.statusText(uiState.muteUntilMs, System.currentTimeMillis())
                    } else {
                        "Matikan notifikasi sementara"
                    },
                    trailing = {
                        TextButton(onClick = { showMute = true }) {
                            Text(if (uiState.isMuted) "Akhiri" else "Atur", color = LkAccent)
                        }
                    },
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Keamanan") }
            item {
                SettingRow(
                    title = "Kunci PIN",
                    subtitle = if (uiState.pinSet) {
                        "PIN aktif — app meminta PIN saat dibuka"
                    } else {
                        "Minta PIN saat app dibuka (opsional)"
                    },
                    trailing = {
                        if (uiState.pinSet) {
                            Row {
                                TextButton(onClick = { showPinSetup = true }) {
                                    Text("Ubah", color = LkText)
                                }
                                TextButton(onClick = { viewModel.clearPin() }) {
                                    Text("Hapus", color = LkDangerText)
                                }
                            }
                        } else {
                            TextButton(onClick = { showPinSetup = true }) {
                                Text("Atur PIN", color = LkAccent)
                            }
                        }
                    },
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Tampilan") }
            item {
                SettingRow(
                    title = "Tampilkan nama layanan",
                    subtitle = "Nama di bawah ikon di rail / bar",
                    trailing = {
                        Switch(
                            checked = uiState.showNames,
                            onCheckedChange = viewModel::setShowNames,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LkOnAccent,
                                checkedTrackColor = LkAccent,
                                uncheckedThumbColor = LkMuted,
                                uncheckedTrackColor = LkRaised,
                            ),
                        )
                    },
                )
            }
            item {
                SettingRow(
                    title = "Ukuran ikon",
                    subtitle = "${uiState.iconSizePx}px — geser untuk mengatur",
                    trailing = {
                        Slider(
                            value = uiState.iconSizePx.toFloat(),
                            onValueChange = { viewModel.setIconSizePx(it.toInt()) },
                            valueRange = 32f..56f,
                            steps = 23,
                            modifier = Modifier.width(160.dp),
                        )
                    },
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Adblock") }
            item {
                SettingRow(
                    title = "Adblock YouTube",
                    subtitle = "Script v${uiState.adblockVersion} · Terakhir diperiksa: " +
                        if (uiState.adblockLastCheck == 0L) {
                            "Belum pernah"
                        } else {
                            SimpleDateFormat("d MMM yyyy HH:mm", Locale("id")).format(Date(uiState.adblockLastCheck))
                        },
                    trailing = {
                        Switch(
                            checked = uiState.adblockEnabled,
                            onCheckedChange = viewModel::setAdblockEnabled,
                            colors = switchColors,
                        )
                    },
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.checkAdblockUpdate() }) {
                        Text("Periksa update script", color = LkAccent)
                    }
                }
                if (adblockStatus != null) {
                    Text(adblockStatus!!, color = LkMuted, fontSize = 12.sp)
                }
            }
            val youTubeServices = uiState.services.filter { Adblock.isYouTubeService(it) }
            if (youTubeServices.isEmpty()) {
                item {
                    Text(
                        "Tambah layanan YouTube dulu untuk mengaktifkan Adblock per layanan.",
                        color = LkMuted,
                        fontSize = 12.sp,
                    )
                }
            } else {
                items(youTubeServices) { service ->
                    SettingRow(
                        title = "Adblock: ${service.name}",
                        subtitle = "Sembunyikan / percepat iklan YouTube di layanan ini (best-effort)",
                        trailing = {
                            Switch(
                                checked = service.adblock,
                                onCheckedChange = { viewModel.toggleServiceAdblock(service.id, it) },
                                colors = switchColors,
                            )
                        },
                    )
                }
            }
            item {
                Text(
                    "Best-effort: YouTube sering mengubah iklannya, jadi tidak semua iklan bisa diblokir. Adblock hanya jalan di layanan YouTube yang diaktifkan di atas.",
                    color = LkMuted,
                    fontSize = 12.sp,
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Agent") }
            item {
                SettingRow(
                    title = "Aktifkan Lokana Agent",
                    subtitle = "Chat AI di dalam app + perintah lewat Telegram",
                    trailing = {
                        Switch(
                            checked = agentConfig.enabled,
                            onCheckedChange = viewModel::setAgentEnabled,
                            colors = switchColors,
                        )
                    },
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LkRaised)
                        .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Text("Model AI", color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiBaseText,
                        onValueChange = { apiBaseText = it },
                        placeholder = { Text("API Base URL, mis. https://api.9router.com/v1") },
                        singleLine = true,
                        colors = lokanaFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        TextButton(onClick = { viewModel.setAgentApiBase(apiBaseText) }) {
                            Text("Simpan URL", color = LkAccent)
                        }
                    }
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it; apiKeyError = null },
                        placeholder = {
                            Text(if (agentConfig.apiKeySet) "API Key tersimpan — isi untuk mengganti" else "API Key")
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = lokanaFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (apiKeyError != null) {
                        Text(apiKeyError!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        TextButton(
                            onClick = {
                                if (apiKeyText.isNotBlank()) {
                                    if (!viewModel.setAgentApiKey(apiKeyText)) {
                                        apiKeyError = "Gagal mengenkripsi kunci — KeyStore tidak tersedia di perangkat ini."
                                    } else {
                                        apiKeyText = ""
                                    }
                                }
                            },
                        ) { Text("Simpan API Key", color = LkAccent) }
                    }
                    Text(
                        "Kunci disimpan terenkripsi (AndroidKeyStore), tidak pernah tersimpan sebagai teks biasa.",
                        color = LkMuted,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = modelText,
                        onValueChange = { modelText = it },
                        placeholder = { Text("Model, mis. gpt-4o-mini") },
                        singleLine = true,
                        colors = lokanaFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        TextButton(onClick = { viewModel.setAgentModel(modelText) }) {
                            Text("Simpan model", color = LkAccent)
                        }
                        TextButton(onClick = { viewModel.fetchAgentModels() }) {
                            Text("Muat model", color = LkAccent)
                        }
                    }
                    if (agentModelsError != null) {
                        Text(agentModelsError!!, color = LkDangerText, fontSize = 12.sp)
                    }
                    for (model in agentModels) {
                        TextButton(onClick = { viewModel.setAgentModel(model); modelText = model }) {
                            Text(model, color = LkText, fontSize = 12.sp)
                        }
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LkRaised)
                        .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Text("Telegram", color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Bot menjawab hanya dari satu chat pemilik. Kirim /start ke bot untuk mengikat chat ini.",
                        color = LkMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tgTokenText,
                        onValueChange = { tgTokenText = it; tgTokenError = null },
                        placeholder = {
                            Text(if (agentConfig.tgTokenSet) "Bot token tersimpan — isi untuk mengganti" else "Bot token")
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = lokanaFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (tgTokenError != null) {
                        Text(tgTokenError!!, color = LkDangerText, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        TextButton(
                            onClick = {
                                if (tgTokenText.isNotBlank()) {
                                    if (!viewModel.setAgentTgToken(tgTokenText)) {
                                        tgTokenError = "Gagal mengenkripsi token — KeyStore tidak tersedia di perangkat ini."
                                    } else {
                                        tgTokenText = ""
                                    }
                                }
                            },
                        ) { Text("Simpan token", color = LkAccent) }
                        TextButton(onClick = { viewModel.refreshAgentBotName() }) {
                            Text("Cek bot", color = LkAccent)
                        }
                    }
                    Text(
                        "Status: " + when {
                            agentBotName != null -> "Terhubung $agentBotName"
                            agentConfig.tgTokenSet -> "Token tersimpan, bot belum dicek"
                            else -> "Belum diatur"
                        },
                        color = LkMuted,
                        fontSize = 12.sp,
                    )
                    Text(
                        "Chat pemilik: " + (agentConfig.tgChatId?.toString() ?: "Belum terikat"),
                        color = LkMuted,
                        fontSize = 12.sp,
                    )
                    if (agentConfig.tgChatId != null) {
                        TextButton(onClick = { viewModel.unbindAgentTelegram() }) {
                            Text("Putuskan chat pemilik", color = LkDangerText)
                        }
                    }
                    Text(
                        "Saat app terkunci PIN, perintah Telegram tidak dieksekusi.",
                        color = LkMuted,
                        fontSize = 12.sp,
                    )
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LkRaised)
                        .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Memori agent", color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        if (agentConfig.memories.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearAgentMemories() }) {
                                Text("Hapus semua", color = LkDangerText)
                            }
                        }
                    }
                    Text(
                        "Fakta yang agent ingat (disimpan lewat tool remember, selalu dengan konfirmasi). Ketuk ikon hapus untuk melupakan satu fakta.",
                        color = LkMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (agentConfig.memories.isEmpty()) {
                        Text("Belum ada fakta yang tersimpan.", color = LkMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    } else {
                        for (memory in agentConfig.memories) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(memory.text, color = LkText, fontSize = 13.sp)
                                    Text(
                                        "dari ${memory.source} · " +
                                            SimpleDateFormat("d MMM yyyy HH:mm", Locale("id")).format(Date(memory.createdMs)),
                                        color = LkMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteAgentMemory(memory.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Lupakan", tint = LkMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Belum ada di Android: polling pesanan otomatis 10 menit dan read_sheet (Google Sheets). Tool agent hanya mengakses layanan yang sedang aktif.",
                    color = LkMuted,
                    fontSize = 12.sp,
                )
            }
            item { HorizontalDivider(color = LkBorderStrong, modifier = Modifier.padding(vertical = 8.dp)) }

            item { SectionTitle("Data & Tentang") }
            item {
                SettingRow(
                    title = "Lokana-Mobile ${BuildConfig.VERSION_NAME}",
                    subtitle = "Lokana Mobile — ruang kerja admin di HP: WA pelanggan dan layanan lain dalam satu aplikasi ringan.",
                    trailing = {},
                )
            }
            item {
                SettingRow(
                    title = "Periksa update otomatis",
                    subtitle = "Diperiksa max 1x sehari saat app dibuka; hanya memberi tahu bila ada update — tidak pernah memaksa, tidak pernah mengunduh sendiri.",
                    trailing = {
                        Switch(
                            checked = uiState.autoUpdateEnabled,
                            onCheckedChange = viewModel::setAutoUpdateEnabled,
                            colors = switchColors,
                        )
                    },
                )
            }
            item {
                SettingRow(
                    title = "Hapus unduhan otomatis setelah dibuka",
                    subtitle = "File unduhan itu sementara (cache): terhapus saat app dibuka lagi setelah dipakai, atau setelah 12 jam. Matikan bila ingin file tetap tersimpan — atau pakai \"Simpan ke Unduhan\" di panel Unduhan.",
                    trailing = {
                        Switch(
                            checked = uiState.autoDeleteDownloads,
                            onCheckedChange = viewModel::setAutoDeleteDownloads,
                            colors = switchColors,
                        )
                    },
                )
            }
            item {
                // Real in-app update check (v0.2.0): the old button
                // only opened the releases page in the browser.
                val statusText = when (val s = updateState) {
                    UpdateState.Idle -> if (uiState.updateLastCheck > 0L) {
                        "Terakhir diperiksa: ${updateDateText(uiState.updateLastCheck)}."
                    } else {
                        "Belum pernah diperiksa di perangkat ini."
                    }
                    UpdateState.Checking -> "Memeriksa update…"
                    is UpdateState.UpToDate -> "Anda memakai versi terbaru"
                    is UpdateState.Available -> "Update versi ${s.release.displayVersion} tersedia"

                    is UpdateState.Failed -> "Belum bisa memeriksa. Periksa koneksi lalu coba lagi."
                    is UpdateState.NeedInstallPermission -> "Izinkan pemasangan update dari aplikasi ini."
                    is UpdateState.Downloading -> "Mengunduh v${s.release.displayVersion}… " +
                        (s.progress?.let { "${(it * 100).toInt()}%" } ?: "")
                    is UpdateState.ReadyToInstall -> "Update v${s.release.displayVersion} siap dipasang."
                    is UpdateState.Cancelled -> "Unduhan dibatalkan. Belum ada yang dipasang."
                }
                Text(statusText, color = LkMuted, fontSize = 12.sp)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.checkAppUpdate() }) {
                        Text("Cek update", color = LkAccent)
                    }
                    when (val s = updateState) {
                        is UpdateState.Available -> {
                            Button(
                                onClick = viewModel::downloadAppUpdate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LkAccent,
                                    contentColor = LkOnAccent,
                                ),
                                shape = RoundedCornerShape(8.dp),
                            ) { Text("Unduh & pasang", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        is UpdateState.ReadyToInstall -> {
                            Button(
                                onClick = viewModel::startAppUpdateInstall,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LkAccent,
                                    contentColor = LkOnAccent,
                                ),
                                shape = RoundedCornerShape(8.dp),
                            ) { Text("Pasang update", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        is UpdateState.NeedInstallPermission -> {
                            Button(
                                onClick = viewModel::openAppInstallSettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LkAccent,
                                    contentColor = LkOnAccent,
                                ),
                                shape = RoundedCornerShape(8.dp),
                            ) { Text("Buka pengaturan", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        is UpdateState.Downloading -> {
                            TextButton(onClick = viewModel::cancelUpdateDownload) {
                                Text("Batalkan unduhan", color = LkText)
                            }
                        }
                        is UpdateState.Cancelled -> {
                            Button(
                                onClick = viewModel::downloadAppUpdate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LkAccent,
                                    contentColor = LkOnAccent,
                                ),
                                shape = RoundedCornerShape(8.dp),
                            ) { Text("Unduh lagi", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        else -> {}
                    }
                    TextButton(onClick = { viewModel.openReleasesPage(context) }) {
                        Text("Halaman rilis", color = LkMuted)
                    }
                }
            }
            item {
                Text(
                    "Update menimpa aplikasi yang ada, tanpa uninstall. " +
                        "Pemasangan selalu meminta konfirmasi Anda di layar pemasangan Android.",
                    color = LkMuted,
                    fontSize = 12.sp,
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Thecaracter/Lokana-Mobile")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        },
                    ) { Text("Kode sumber", color = LkAccent) }
                }
            }
            item {
                Text(
                    "Catatan: split view belum ada di Android; AI Agent dan Adblock YouTube ada di v0.2.0 (lihat CHANGELOG untuk statusnya). " +
                        "Update di dalam app memakai GitHub Releases — update Play Store (AppUpdateManager) baru berlaku bila app sudah ada di Play Store.",
                    color = LkMuted,
                    fontSize = 12.sp,
                )
            }
        }
    }

    if (showAdd) {
        AddServiceDialog(
            onDismiss = { showAdd = false },
            onAdd = { service ->
                showAdd = false
                viewModel.addService(service)
            },
            onSkip = viewModel::markOnboardingComplete,
        )
    }
    if (showMute) {
        MuteDialog(
            isMuted = uiState.isMuted,
            muteUntilMs = uiState.muteUntilMs,
            onDismiss = { showMute = false },
            onSelect = viewModel::setMuteUntil,
        )
    }
    if (showPinSetup) {
        PinSetupDialog(
            onDismiss = { showPinSetup = false },
            onSetPin = viewModel::setPin,
        )
    }
    editService?.let { service ->
        EditServiceDialog(
            service = service,
            onDismiss = { editService = null },
            onSave = {
                editService = null
                viewModel.updateService(it)
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = LkText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

/** "2026-12-06" from an ISO timestamp, or the raw string when short. */
private fun releaseDateText(iso: String): String =
    if (iso.length >= 10) iso.substring(0, 10) else iso.ifBlank { "tanggal tidak diketahui" }

/** "6 Des 2026 07:54" from epoch-ms. */
private fun updateDateText(epochMs: Long): String =
    SimpleDateFormat("d MMM yyyy HH:mm", Locale("id")).format(Date(epochMs))

@Composable
private fun lokanaFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LkAccent,
    unfocusedBorderColor = LkBorderStrong,
    focusedTextColor = LkText,
    unfocusedTextColor = LkText,
    cursorColor = LkAccent,
    focusedPlaceholderColor = LkMuted,
    unfocusedPlaceholderColor = LkMuted,
)

@Composable
private fun SettingRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LkRaised)
            .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LkText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = LkMuted, fontSize = 12.sp)
        }
        trailing()
    }
}

/** Desktop Kelola row: icon, name/URL, status pill, icon actions. */
@Composable
private fun ManageRow(
    service: Service,
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePin: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    deleteConfirming: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LkRaised)
            .border(1.dp, LkBorderStrong, RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceTileIcon(service = service, iconSizePx = 36)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    service.name,
                    color = LkText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    service.url,
                    color = LkMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (service.pinned) {
                Text(
                    "Dipin",
                    color = LkAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(LkAccentDim)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            if (!enabled) {
                Text(
                    "Nonaktif",
                    color = LkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(LkPanel)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.ArrowUpward, contentDescription = "Naik", tint = LkMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.ArrowDownward, contentDescription = "Turun", tint = LkMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.PushPin, contentDescription = "Pin", tint = if (service.pinned) LkAccent else LkMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Duplikat", tint = LkMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = LkMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp).background(
                    if (deleteConfirming) LkDangerBg else LkRaised,
                    RoundedCornerShape(8.dp),
                ),
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = if (deleteConfirming) "Ketuk lagi untuk hapus" else "Hapus",
                    tint = if (deleteConfirming) LkDangerText else LkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = LkOnAccent,
                    checkedTrackColor = LkAccent,
                    uncheckedThumbColor = LkMuted,
                    uncheckedTrackColor = LkPanel,
                ),
            )
        }
        if (deleteConfirming) {
            Text(
                "Ketuk ikon hapus sekali lagi untuk menghapus layanan ini.",
                color = LkDangerText,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}

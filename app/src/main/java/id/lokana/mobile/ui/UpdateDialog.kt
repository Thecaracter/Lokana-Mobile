package id.lokana.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.lokana.mobile.ui.theme.LkAccent
import id.lokana.mobile.ui.theme.LkBorderStrong
import id.lokana.mobile.ui.theme.LkMuted
import id.lokana.mobile.ui.theme.LkOnAccent
import id.lokana.mobile.ui.theme.LkPanel
import id.lokana.mobile.ui.theme.LkText

/**
 * In-app auto-update dialog (Obsidian Na, same style as the other
 * panels). Every state is explicit — the dialog never pretends an
 * update exists, and installing is always the user's tap: the
 * system installer asks for the final confirmation.
 */
@Composable
fun UpdateDialog(
    state: UpdateState,
    currentVersion: String,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onOpenReleasesPage: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LkPanel)
                .border(1.dp, LkBorderStrong, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Text(
                when (state) {
                    is UpdateState.Available -> "Update Lokana tersedia"
                    is UpdateState.Downloading -> "Mengunduh update"
                    is UpdateState.Cancelled -> "Unduhan dibatalkan"
                    is UpdateState.ReadyToInstall -> "Update siap dipasang"
                    is UpdateState.NeedInstallPermission -> "Izinkan pemasangan update"
                    is UpdateState.Failed -> "Update belum selesai"
                    else -> "Update Lokana Mobile"
                },
                color = LkText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Versi terpasang: v$currentVersion",
                color = LkMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            when (state) {
                UpdateState.Idle, UpdateState.Checking -> {
                    CircularProgressIndicator(color = LkAccent)
                    Spacer(Modifier.height(12.dp))
                    Text("Memeriksa update…", color = LkText, fontSize = 13.sp)
                }
                is UpdateState.UpToDate -> {
                    Text(
                        "Lokana Mobile sudah versi terbaru (v${state.latestVersion}).",
                        color = LkText,
                        fontSize = 13.sp,
                    )
                }
                is UpdateState.Available -> {
                    val release = state.release
                    Text(
                        "Versi ${release.displayVersion} siap diunduh " +
                            "(${formatBytes(release.apkSize)}). Pasang sekarang atau nanti?",
                        color = LkText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (release.publishedAt.length >= 10) {
                        Text(
                            "Dirilis ${release.publishedAt.substring(0, 10)}",
                            color = LkMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    val notes = release.body.lineSequence()
                        .map { it.trim().removePrefix("- ").removePrefix("#").trim() }
                        .filter { it.isNotBlank() }
                        .take(4)
                        .joinToString("\n") { "• $it" }
                    if (notes.isNotBlank()) {
                        Text(
                            notes,
                            color = LkMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Text(
                        "Update menimpa aplikasi yang ada, tanpa uninstall. " +
                            "Android akan meminta konfirmasi pemasangan, tidak bisa diam-diam.",
                        color = LkMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                is UpdateState.Failed -> {
                    Text(state.message, color = LkText, fontSize = 13.sp)
                }
                is UpdateState.NeedInstallPermission -> {
                    Text(
                        "Android meminta izin agar Lokana bisa memasang update dari aplikasi ini. " +
                            "Aktifkan 'Izinkan dari sumber ini', lalu kembali ke Lokana.",
                        color = LkText,
                        fontSize = 13.sp,
                    )
                }
                is UpdateState.Downloading -> {
                    val release = state.release
                    Text(
                        "Mengunduh v${release.displayVersion}. " +
                            "Jangan tutup aplikasi sampai selesai. Unduhan bisa dibatalkan.",
                        color = LkText,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.progress != null) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = LkAccent,
                            trackColor = LkBorderStrong,
                        )
                        Text(
                            "${formatBytes(state.downloadedBytes)} / ${formatBytes(state.totalBytes)}",
                            color = LkMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = LkAccent,
                            trackColor = LkBorderStrong,
                        )
                    }
                }
                is UpdateState.Cancelled -> {
                    Text(
                        "Belum ada yang dipasang. Anda bisa mencoba lagi kapan saja.",
                        color = LkText,
                        fontSize = 13.sp,
                    )
                }
                is UpdateState.ReadyToInstall -> {
                    Text(
                        "Ketuk Pasang, lalu setujui di layar pemasangan Android. " +
                            "Aplikasi akan tertutup sebentar.",
                        color = LkText,
                        fontSize = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                when (state) {
                    is UpdateState.Available -> {
                        PrimaryButton("Update sekarang", onClick = onDownload)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Nanti", color = LkText) }
                    }
                    is UpdateState.Failed -> {
                        PrimaryButton("Coba lagi", onClick = onCheck)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onOpenReleasesPage) { Text("Halaman rilis", color = LkAccent) }
                        TextButton(onClick = onDismiss) { Text("Tutup", color = LkText) }
                    }
                    is UpdateState.NeedInstallPermission -> {
                        PrimaryButton("Buka pengaturan", onClick = onOpenInstallSettings)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Batal", color = LkText) }
                    }
                    is UpdateState.Cancelled -> {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Tutup", color = LkAccent) }
                    }
                    is UpdateState.Downloading -> {
                        TextButton(onClick = onCancelDownload) { Text("Batal", color = LkText) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Tutup", color = LkAccent) }
                    }
                    is UpdateState.ReadyToInstall -> {
                        PrimaryButton("Pasang", onClick = onInstall)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Nanti", color = LkText) }
                    }
                    else -> {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Tutup", color = LkAccent) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = LkAccent, contentColor = LkOnAccent),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 0 -> "?"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

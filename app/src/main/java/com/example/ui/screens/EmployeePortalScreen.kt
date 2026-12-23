package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ArticleStatus
import com.example.data.AttendanceLog
import com.example.data.BroadcastStatus
import com.example.data.LiveBroadcast
import com.example.data.NewsArticle
import com.example.data.PortalMenu
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.UserRole
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.formatTimestampId
import com.example.ui.theme.NewsCrimson600
import com.example.ui.theme.StatusEmerald
import com.example.viewmodel.AiDraftUiState
import com.example.viewmodel.AiTextUiState

@Composable
fun EmployeePortalScreen(
    userEmail: String,
    userName: String,
    userId: String,
    role: UserRole,
    myArticlesState: UiState<List<NewsArticle>>,
    allNewsAdminState: UiState<List<NewsArticle>>,
    liveState: UiState<List<LiveBroadcast>>,
    menusState: UiState<List<PortalMenu>>,
    attendanceState: UiState<List<AttendanceLog>>,
    systemConfig: SystemConfig?,
    onSaveArticle: (String?, String, String, String, String, String, String, String) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onSaveBroadcast: (String?, String, String, String, String, String, String) -> Unit,
    onSaveMenu: (String?, String, String, String, String, String, Boolean, Long) -> Unit,
    onUpdateTicker: (String, String, String) -> Unit,
    onRecordAttendance: (String, String, String) -> Unit,
    onOpenRecruitmentForm: () -> Unit,
    draftState: AiDraftUiState = AiDraftUiState.Idle,
    tickerAiState: AiTextUiState = AiTextUiState.Idle,
    onGenerateDraft: (String, String) -> Unit = { _, _ -> },
    onResetDraft: () -> Unit = {},
    onGenerateTicker: (List<String>, (String) -> Unit) -> Unit = { _, _ -> },
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val canEditContent = role == UserRole.EMPLOYEE || role == UserRole.ADMIN

    var shiftNote by remember { mutableStateOf("") }
    var shiftLocation by remember { mutableStateOf("Kantor Redaksi Gunungsitoli") }
    var tickerDraft by remember(systemConfig) { mutableStateOf(systemConfig?.breakingTicker.orEmpty()) }
    var streamUrlDraft by remember(systemConfig) { mutableStateOf(systemConfig?.defaultStreamUrl.orEmpty()) }
    var announcementDraft by remember(systemConfig) { mutableStateOf(systemConfig?.announcement.orEmpty()) }

    var showArticleDialog by remember { mutableStateOf(false) }
    var editingArticle by remember { mutableStateOf<NewsArticle?>(null) }

    var showBroadcastDialog by remember { mutableStateOf(false) }
    var editingBroadcast by remember { mutableStateOf<LiveBroadcast?>(null) }

    var showMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<PortalMenu?>(null) }

    val articles = if (role == UserRole.ADMIN) {
        (allNewsAdminState as? UiState.Success)?.data ?: emptyList()
    } else {
        (myArticlesState as? UiState.Success)?.data ?: emptyList()
    }
    val broadcasts = (liveState as? UiState.Success)?.data ?: emptyList()
    val editableMenus = (menusState as? UiState.Success)?.data
        ?.filter { role == UserRole.ADMIN || it.portalTarget != "ADMIN" }
        ?: emptyList()
    val attendanceLogs = (attendanceState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EditorialMasthead(
                mediaName = "Portal Karyawan & Redaksi",
                tagline = "$userName • $userEmail",
                role = role
            )
        }

        // Email-linked Attendance Check-in / Check-out
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitleRow(
                        title = "Absensi Masuk & Keluar Email",
                        subtitle = "Terhubung otomatis ke $userEmail"
                    )
                    OutlinedTextField(
                        value = shiftLocation,
                        onValueChange = { shiftLocation = it },
                        label = { Text("Lokasi Tugas / Liputan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shiftNote,
                        onValueChange = { shiftNote = it },
                        label = { Text("Catatan Shift (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onRecordAttendance("CHECK_IN", shiftNote, shiftLocation)
                                shiftNote = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("check_in_button")
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Masuk")
                        }
                        Button(
                            onClick = {
                                onRecordAttendance("CHECK_OUT", shiftNote, shiftLocation)
                                shiftNote = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NewsCrimson600),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("check_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keluar")
                        }
                    }

                    if (attendanceLogs.isNotEmpty()) {
                        val latest = attendanceLogs.first()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Terakhir: ${if (latest.actionType == "CHECK_IN") "MASUK" else "KELUAR"} • ${formatTimestampId(latest.createdAt)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!canEditContent) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyEditorialState(
                        icon = Icons.Rounded.Badge,
                        title = "Akses Editor Redaksi Terbatas",
                        subtitle = "Akun Anda berstatus Publik. Untuk mengedit berita, siaran live, dan menu portal secara otomatis, silakan ajukan diri melalui Formulir Penerimaan Karyawan Baru atau hubungi Admin.\n\nUID Anda: $userId",
                        action = {
                            Button(onClick = onOpenRecruitmentForm) {
                                Text("Buka Formulir Karyawan (HTML)")
                            }
                        }
                    )
                }
            }
        } else {
            // News Editorial CRUD
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionTitleRow(
                        title = "Redaksi & Publikasi Berita",
                        subtitle = "Tersambung langsung ke Portal Publik",
                        trailing = {
                            Button(
                                onClick = {
                                    editingArticle = null
                                    showArticleDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("add_article_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Berita")
                            }
                        }
                    )
                }
            }

            if (articles.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmptyEditorialState(
                            icon = Icons.Rounded.Newspaper,
                            title = "Belum ada berita yang ditulis",
                            subtitle = "Tekan + Berita untuk menerbitkan berita atau Breaking News secara real-time."
                        )
                    }
                }
            } else {
                items(articles.take(8), key = { it.id }) { art ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ArticleStatus.safeValueOf(art.status).label.uppercase()} • ${art.publishedLocation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (art.status == "BREAKING") NewsCrimson600 else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(art.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            }
                            IconButton(onClick = {
                                editingArticle = art
                                showArticleDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit berita")
                            }
                            IconButton(onClick = { onDeleteArticle(art.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus berita", tint = NewsCrimson600)
                            }
                        }
                    }
                }
            }

            // Live Berita Control
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitleRow(
                        title = "Kontrol Live Berita",
                        subtitle = "Otomatis siaran langsung ke seluruh pembaca",
                        trailing = {
                            Button(
                                onClick = {
                                    editingBroadcast = null
                                    showBroadcastDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NewsCrimson600),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("add_live_button")
                            ) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Live")
                            }
                        }
                    )
                    broadcasts.take(4).forEach { b ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    if (b.status == "LIVE") LivePulseBadge(label = "ON AIR")
                                    else Text(BroadcastStatus.safeValueOf(b.status).label, style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(b.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${b.location} • ${b.viewerCount} penonton", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    editingBroadcast = b
                                    showBroadcastDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Atur siaran live")
                                }
                            }
                        }
                    }
                }
            }

            // Quick Ticker & Announcement Updater
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitleRow(
                            title = "Update Cepat Ticker & Pengumuman",
                            subtitle = "Langsung tayang di Portal Publik"
                        )
                        OutlinedTextField(
                            value = tickerDraft,
                            onValueChange = { tickerDraft = it },
                            label = { Text("Teks Breaking Ticker") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = streamUrlDraft,
                            onValueChange = { streamUrlDraft = it },
                            label = { Text("URL Stream Default (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = announcementDraft,
                            onValueChange = { announcementDraft = it },
                            label = { Text("Pengumuman Redaksi") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                onGenerateTicker(articles.map { it.title }) { generated ->
                                    tickerDraft = generated
                                }
                            },
                            enabled = tickerAiState !is AiTextUiState.Loading && tickerAiState !is AiTextUiState.Streaming,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (tickerAiState is AiTextUiState.Loading || tickerAiState is AiTextUiState.Streaming)
                                    "Menyusun Ticker..."
                                else "Buat Breaking Ticker Otomatis"
                            )
                        }
                        if (tickerAiState is AiTextUiState.Error) {
                            Text(
                                text = tickerAiState.message,
                                color = NewsCrimson600,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Button(
                            onClick = { onUpdateTicker(tickerDraft, streamUrlDraft, announcementDraft) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = systemConfig != null
                        ) { Text("Perbarui Ticker Real-Time") }
                    }
                }
            }

            // Manual Menu & Feature Editor
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitleRow(
                        title = "Edit Manual Menu & Fitur",
                        subtitle = "Atur shortcut yang tampil di portal",
                        trailing = {
                            OutlinedButton(onClick = {
                                editingMenu = null
                                showMenuDialog = true
                            }) {
                                Text("+ Menu")
                            }
                        }
                    )
                    editableMenus.forEach { menu ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${menu.label} (${menu.portalTarget})", style = MaterialTheme.typography.titleMedium)
                                    Text(menu.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = menu.enabled,
                                    onCheckedChange = { checked ->
                                        onSaveMenu(menu.id, menu.label, menu.subtitle, menu.portalTarget, menu.routeKey, menu.iconName, checked, menu.sortOrder)
                                    }
                                )
                                IconButton(onClick = {
                                    editingMenu = menu
                                    showMenuDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit menu")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Security, Password Recovery & Sign-Out Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Keamanan Akun & Kata Sandi Google", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Untuk melindungi akun karyawan & admin, ubah kata sandi atau pemulihan lupa password dikelola langsung melalui pusat keamanan Google Anda ($userEmail).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ubah / Lupa Sandi")
                        }
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = NewsCrimson600, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keluar Akun")
                        }
                    }
                }
            }
        }
    }

    if (showArticleDialog) {
        ArticleEditorDialog(
            existing = editingArticle,
            draftState = draftState,
            onGenerateDraft = onGenerateDraft,
            onResetDraft = onResetDraft,
            onDismiss = { showArticleDialog = false },
            onSave = onSaveArticle
        )
    }
    if (showBroadcastDialog) {
        BroadcastEditorDialog(
            existing = editingBroadcast,
            onDismiss = { showBroadcastDialog = false },
            onSave = onSaveBroadcast
        )
    }
    if (showMenuDialog) {
        MenuEditorDialog(
            existing = editingMenu,
            allowAdminTarget = role == UserRole.ADMIN,
            onDismiss = { showMenuDialog = false },
            onSave = onSaveMenu
        )
    }
}

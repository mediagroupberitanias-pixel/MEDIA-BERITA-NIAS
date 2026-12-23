package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ApplicationStatus
import com.example.data.AttendanceLog
import com.example.data.EmployeeRecord
import com.example.data.NewsArticle
import com.example.data.PortalMenu
import com.example.data.RecruitmentApplication
import com.example.data.RecruitmentDivision
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.UserRole
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.formatTimestampId
import com.example.ui.theme.NewsCrimson600
import com.example.ui.theme.NiasGold500
import com.example.ui.theme.NiasNavy900
import com.example.ui.theme.StatusEmerald

@Composable
fun AdminPortalScreen(
    role: UserRole,
    adminEmail: String,
    systemConfig: SystemConfig?,
    newsState: UiState<List<NewsArticle>>,
    menusState: UiState<List<PortalMenu>>,
    employeesState: UiState<List<EmployeeRecord>>,
    applicationsState: UiState<List<RecruitmentApplication>>,
    attendanceState: UiState<List<AttendanceLog>>,
    onSaveSystemConfig: (String, String, String, String, String, Boolean, Boolean, String) -> Unit,
    onSaveMenu: (String?, String, String, String, String, String, Boolean, Long) -> Unit,
    onDeleteMenu: (String) -> Unit,
    onSaveEmployee: (String, String, String, String, String, String) -> Unit,
    onRemoveEmployee: (String) -> Unit,
    onReviewApplication: (String, String, String) -> Unit,
    onOpenRecruitmentHtml: () -> Unit,
    onSeedInitialData: () -> Unit
) {
    if (role != UserRole.ADMIN) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            EditorialMasthead(
                mediaName = "Panel Kontrol Admin",
                tagline = "Area terbatas administrator terverifikasi",
                role = role
            )
            Column(modifier = Modifier.padding(16.dp)) {
                EmptyEditorialState(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Akses Khusus Admin Utama",
                    subtitle = "Panel kontrol penuh hanya dapat dibuka oleh akun Google Admin Media Group Berita Nias yang telah diverifikasi."
                )
            }
        }
        return
    }

    var mediaName by remember(systemConfig) { mutableStateOf(systemConfig?.mediaName ?: "Media Group Berita Nias") }
    var tagline by remember(systemConfig) { mutableStateOf(systemConfig?.tagline ?: "Cepat, Akurat & Terpercaya dari Kepulauan Nias") }
    var breakingTicker by remember(systemConfig) { mutableStateOf(systemConfig?.breakingTicker ?: "Liputan real-time Kepulauan Nias tayang setiap hari.") }
    var officialEmail by remember(systemConfig) { mutableStateOf(systemConfig?.officialEmail ?: adminEmail) }
    var defaultStreamUrl by remember(systemConfig) { mutableStateOf(systemConfig?.defaultStreamUrl.orEmpty()) }
    var announcement by remember(systemConfig) { mutableStateOf(systemConfig?.announcement.orEmpty()) }
    var recruitmentOpen by remember(systemConfig) { mutableStateOf(systemConfig?.recruitmentOpen ?: true) }
    var maintenanceMode by remember(systemConfig) { mutableStateOf(systemConfig?.maintenanceMode ?: false) }

    var showMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<PortalMenu?>(null) }

    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<EmployeeRecord?>(null) }
    var prefillEmpUid by remember { mutableStateOf("") }
    var prefillEmpName by remember { mutableStateOf("") }
    var prefillEmpEmail by remember { mutableStateOf("") }

    val newsCount = (newsState as? UiState.Success)?.data?.size ?: 0
    val menus = (menusState as? UiState.Success)?.data ?: emptyList()
    val employees = (employeesState as? UiState.Success)?.data ?: emptyList()
    val applications = (applicationsState as? UiState.Success)?.data ?: emptyList()
    val attendanceLogs = (attendanceState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EditorialMasthead(
                mediaName = "Admin Command Center",
                tagline = "Kendali penuh • $adminEmail",
                role = role
            )
        }

        // KPI Overview
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile("Berita", "$newsCount", Icons.Rounded.Newspaper, Modifier.weight(1f))
                KpiTile("Karyawan", "${employees.size}", Icons.Rounded.Groups, Modifier.weight(1f))
                KpiTile("Pelamar", "${applications.size}", Icons.Rounded.Badge, Modifier.weight(1f))
                KpiTile("Menu", "${menus.size}", Icons.Rounded.Settings, Modifier.weight(1f))
            }
        }

        // Quick Seed & Standalone HTML Recruitment Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NiasNavy900)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Formulir Penerimaan Karyawan Baru (HTML Terpisah)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NiasGold500
                    )
                    Text(
                        "Tampilkan, uji kirim real-time ke database cloud, atau bagikan file HTML mandiri kepada calon karyawan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD5E1ED)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenRecruitmentHtml,
                            colors = ButtonDefaults.buttonColors(containerColor = NiasGold500, contentColor = NiasNavy900),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_open_html_form_button")
                        ) { Text("Buka Form HTML") }
                        OutlinedButton(
                            onClick = onSeedInitialData,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_seed_button")
                        ) { Text("Muat Data Awal") }
                    }
                }
            }
        }

        // Global System Configuration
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
                        title = "Pengaturan Sistem Media Group",
                        subtitle = "Otomatis diterapkan ke semua portal secara real-time"
                    )
                    OutlinedTextField(value = mediaName, onValueChange = { mediaName = it }, label = { Text("Nama Media Group") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline Resmi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = officialEmail, onValueChange = { officialEmail = it }, label = { Text("Email Resmi Admin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = breakingTicker, onValueChange = { breakingTicker = it }, label = { Text("Breaking News Ticker") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = defaultStreamUrl, onValueChange = { defaultStreamUrl = it }, label = { Text("URL Default Live Stream (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Pengumuman Global") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Buka Pendaftaran Karyawan")
                        Switch(checked = recruitmentOpen, onCheckedChange = { recruitmentOpen = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mode Pemeliharaan (Maintenance)")
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                    Button(
                        onClick = {
                            onSaveSystemConfig(mediaName, tagline, breakingTicker, officialEmail, defaultStreamUrl, recruitmentOpen, maintenanceMode, announcement)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_system_config_button")
                    ) { Text("Simpan Konfigurasi Sistem") }
                }
            }
        }

        // Full Menu & Feature Management
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitleRow(
                    title = "Manajemen Menu Semua Portal",
                    subtitle = "Tambah, ubah, atau nonaktifkan fitur secara manual",
                    trailing = {
                        Button(
                            onClick = {
                                editingMenu = null
                                showMenuDialog = true
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Menu")
                        }
                    }
                )
                menus.forEach { m ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.label} • [${m.portalTarget}]", style = MaterialTheme.typography.titleMedium)
                                Text(m.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = m.enabled,
                                onCheckedChange = { checked ->
                                    onSaveMenu(m.id, m.label, m.subtitle, m.portalTarget, m.routeKey, m.iconName, checked, m.sortOrder)
                                }
                            )
                            IconButton(onClick = {
                                editingMenu = m
                                showMenuDialog = true
                            }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit menu") }
                            IconButton(onClick = { onDeleteMenu(m.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus menu", tint = NewsCrimson600)
                            }
                        }
                    }
                }
            }
        }

        // Recruitment Applications Review
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionTitleRow(
                    title = "Lamaran Karyawan Baru",
                    subtitle = "Data langsung dari formulir HTML & portal karir"
                )
            }
        }

        if (applications.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyEditorialState(
                        icon = Icons.Rounded.Badge,
                        title = "Belum ada lamaran masuk",
                        subtitle = "Lamaran yang dikirim lewat Formulir HTML akan tampil otomatis di sini secara real-time."
                    )
                }
            }
        } else {
            items(applications, key = { it.id }) { app ->
                ApplicationReviewCard(
                    application = app,
                    onSetStatus = { status, note -> onReviewApplication(app.id, status, note) },
                    onPromoteToEmployee = {
                        editingEmployee = null
                        prefillEmpUid = app.applicantUid
                        prefillEmpName = app.fullName
                        prefillEmpEmail = app.email
                        showEmployeeDialog = true
                    }
                )
            }
        }

        // Employee Roster
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitleRow(
                    title = "Manajemen Karyawan Aktif",
                    subtitle = "Berikan akses edit ke Portal Karyawan",
                    trailing = {
                        OutlinedButton(onClick = {
                            editingEmployee = null
                            prefillEmpUid = ""
                            prefillEmpName = ""
                            prefillEmpEmail = ""
                            showEmployeeDialog = true
                        }) { Text("+ Karyawan") }
                    }
                )
                if (employees.isEmpty()) {
                    EmptyEditorialState(
                        icon = Icons.Rounded.Groups,
                        title = "Belum ada karyawan terdaftar",
                        subtitle = "Terima pelamar atau tambahkan UID karyawan Google secara manual."
                    )
                } else {
                    employees.forEach { emp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${emp.fullName} (${emp.status})", style = MaterialTheme.typography.titleMedium)
                                    Text("${emp.position} • ${emp.email}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    editingEmployee = emp
                                    showEmployeeDialog = true
                                }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit karyawan") }
                                IconButton(onClick = { onRemoveEmployee(emp.userId) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus karyawan", tint = NewsCrimson600)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real-Time Attendance Audit Log
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitleRow(
                    title = "Log Absensi Masuk / Keluar (Email)",
                    subtitle = "Rekam jejak kehadiran karyawan secara real-time"
                )
                if (attendanceLogs.isEmpty()) {
                    EmptyEditorialState(
                        icon = Icons.Rounded.Schedule,
                        title = "Belum ada log absensi",
                        subtitle = "Log absensi masuk/keluar karyawan akan tampil di sini secara otomatis."
                    )
                } else {
                    attendanceLogs.take(15).forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.employeeName} • ${log.email}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${log.location} • ${formatTimestampId(log.createdAt)}${if (log.shiftNote.isNotBlank()) " — ${log.shiftNote}" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (log.actionType == "CHECK_IN") StatusEmerald else NewsCrimson600,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (log.actionType == "CHECK_IN") "MASUK" else "KELUAR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMenuDialog) {
        MenuEditorDialog(
            existing = editingMenu,
            allowAdminTarget = true,
            onDismiss = { showMenuDialog = false },
            onSave = onSaveMenu
        )
    }

    if (showEmployeeDialog) {
        EmployeeEditorDialog(
            existing = editingEmployee,
            prefillUid = prefillEmpUid,
            prefillName = prefillEmpName,
            prefillEmail = prefillEmpEmail,
            onDismiss = { showEmployeeDialog = false },
            onSave = onSaveEmployee
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ApplicationReviewCard(
    application: RecruitmentApplication,
    onSetStatus: (String, String) -> Unit,
    onPromoteToEmployee: () -> Unit
) {
    val statusObj = ApplicationStatus.safeValueOf(application.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(application.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    color = when (statusObj) {
                        ApplicationStatus.ACCEPTED -> StatusEmerald
                        ApplicationStatus.REJECTED -> NewsCrimson600
                        ApplicationStatus.REVIEWED -> NiasGold500
                        ApplicationStatus.NEW -> MaterialTheme.colorScheme.primary
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        statusObj.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text("${RecruitmentDivision.safeValueOf(application.division).label} • ${application.education}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            Text("${application.email} • ${application.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(application.motivation, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onSetStatus("REVIEWED", "Sedang ditinjau oleh tim HRD Redaksi.") },
                    modifier = Modifier.weight(1f)
                ) { Text("Tinjau") }
                Button(
                    onClick = {
                        onSetStatus("ACCEPTED", "Selamat, lamaran Anda diterima. Silakan konfirmasi jadwal orientasi.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Terima")
                }
                OutlinedButton(
                    onClick = { onSetStatus("REJECTED", "Terima kasih atas minat Anda pada Media Group Berita Nias.") },
                    modifier = Modifier.weight(1f)
                ) { Text("Tolak") }
            }
            if (statusObj == ApplicationStatus.ACCEPTED) {
                OutlinedButton(onClick = onPromoteToEmployee, modifier = Modifier.fillMaxWidth()) {
                    Text("Aktifkan Akses Portal Karyawan")
                }
            }
        }
    }
}

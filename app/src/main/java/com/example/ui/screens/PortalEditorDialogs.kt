package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.ArticleStatus
import com.example.data.BroadcastStatus
import com.example.data.EmployeeRecord
import com.example.data.LiveBroadcast
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.PortalMenu
import com.example.data.PortalTarget
import com.example.data.RecruitmentDivision
import com.example.viewmodel.AiDraftUiState

@Composable
fun ArticleEditorDialog(
    existing: NewsArticle?,
    draftState: AiDraftUiState = AiDraftUiState.Idle,
    onGenerateDraft: (notes: String, location: String) -> Unit = { _, _ -> },
    onResetDraft: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        summary: String,
        body: String,
        category: String,
        imageKey: String,
        status: String,
        location: String
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var summary by remember(existing) { mutableStateOf(existing?.summary.orEmpty()) }
    var body by remember(existing) { mutableStateOf(existing?.body.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "NIAS") }
    var imageKey by remember(existing) { mutableStateOf(existing?.imageKey ?: "hero") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "PUBLISHED") }
    var location by remember(existing) { mutableStateOf(existing?.publishedLocation ?: "Gunungsitoli") }
    var aiNotes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(draftState) {
        if (draftState is AiDraftUiState.Success) {
            title = draftState.draft.title
            summary = draftState.draft.summary
            body = draftState.draft.body
            category = draftState.draft.category
            onResetDraft()
        }
    }

    AlertDialog(
        onDismissRequest = {
            onResetDraft()
            onDismiss()
        },
        shape = RoundedCornerShape(20.dp),
        title = { Text(if (existing == null) "Tulis Berita Baru" else "Edit Berita") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Asisten Draf Redaksi (Gemini)", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedTextField(
                            value = aiNotes,
                            onValueChange = { aiNotes = it },
                            label = { Text("Catatan lapangan singkat") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { onGenerateDraft(aiNotes, location) },
                            enabled = draftState !is AiDraftUiState.Loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (draftState is AiDraftUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Menyusun draf berita...")
                            } else {
                                Text("Susun Draf Berita Otomatis")
                            }
                        }
                        if (draftState is AiDraftUiState.Error) {
                            Text(
                                text = draftState.message,
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Berita") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Ringkasan / Lead") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Isi Lengkap Berita") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Lokasi Liputan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NewsCategory.entries.take(4).forEach { cat ->
                        FilterChip(
                            selected = category == cat.name,
                            onClick = { category = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NewsCategory.entries.drop(4).forEach { cat ->
                        FilterChip(
                            selected = category == cat.name,
                            onClick = { category = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Text("Status Tayang", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArticleStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
                Text("Foto Liputan", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("hero" to "Kota", "culture" to "Budaya", "community" to "Lapangan", "studio" to "Studio").forEach { (key, label) ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (validationError != null) {
                    Text(validationError.orEmpty(), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 3 || summary.trim().length < 3 || body.trim().length < 5) {
                        validationError = "Judul, ringkasan, dan isi berita wajib diisi lengkap."
                        return@Button
                    }
                    onSave(existing?.id, title, summary, body, category, imageKey, status, location)
                    onDismiss()
                }
            ) { Text("Simpan & Tayangkan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun BroadcastEditorDialog(
    existing: LiveBroadcast?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        description: String,
        streamUrl: String,
        category: String,
        status: String,
        location: String
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var streamUrl by remember(existing) { mutableStateOf(existing?.streamUrl ?: "https://www.youtube.com") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "BERITA UTAMA") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "LIVE") }
    var location by remember(existing) { mutableStateOf(existing?.location ?: "Studio Gunungsitoli") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(if (existing == null) "Mulai Live Berita Baru" else "Atur Siaran Live") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Siaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Deskripsi / Rundown") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("URL Streaming (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Segmen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokasi Siaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Status Siaran", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BroadcastStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
                if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.secondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedUrl = streamUrl.trim()
                    if (title.trim().length < 3 || description.trim().length < 3) {
                        error = "Judul & deskripsi wajib diisi."
                        return@Button
                    }
                    if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://")) {
                        error = "URL siaran harus diawali https://"
                        return@Button
                    }
                    onSave(existing?.id, title, description, trimmedUrl, category, status, location)
                    onDismiss()
                }
            ) { Text("Simpan Live") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun MenuEditorDialog(
    existing: PortalMenu?,
    allowAdminTarget: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        label: String,
        subtitle: String,
        portalTarget: String,
        routeKey: String,
        iconName: String,
        enabled: Boolean,
        sortOrder: Long
    ) -> Unit
) {
    var label by remember(existing) { mutableStateOf(existing?.label.orEmpty()) }
    var subtitle by remember(existing) { mutableStateOf(existing?.subtitle.orEmpty()) }
    var target by remember(existing) { mutableStateOf(existing?.portalTarget ?: "PUBLIK") }
    var routeKey by remember(existing) { mutableStateOf(existing?.routeKey ?: "public") }
    var iconName by remember(existing) { mutableStateOf(existing?.iconName ?: "newspaper") }
    var enabled by remember(existing) { mutableStateOf(existing?.enabled ?: true) }
    var sortOrderText by remember(existing) { mutableStateOf((existing?.sortOrder ?: 1L).toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    val targets = if (allowAdminTarget) PortalTarget.entries else PortalTarget.entries.filter { it != PortalTarget.ADMIN }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(if (existing == null) "Tambah Menu / Fitur Portal" else "Edit Menu / Fitur") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nama Menu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Deskripsi Singkat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it.filter { c -> c.isDigit() } }, label = { Text("Urutan Tampil") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Target Portal", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    targets.forEach { t ->
                        FilterChip(
                            selected = target == t.name,
                            onClick = { target = t.name },
                            label = { Text(t.name) }
                        )
                    }
                }
                Text("Tujuan Aksi", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public" to "Berita", "live" to "Live", "recruitment" to "Karir HTML", "employee" to "Karyawan").forEach { (rk, lbl) ->
                        FilterChip(
                            selected = routeKey == rk,
                            onClick = { routeKey = rk },
                            label = { Text(lbl) }
                        )
                    }
                }
                Text("Ikon", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("live_tv" to "Live", "badge" to "Karir", "bolt" to "Cepat", "newspaper" to "Berita").forEach { (ic, lbl) ->
                        FilterChip(
                            selected = iconName == ic,
                            onClick = { iconName = ic },
                            label = { Text(lbl) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aktifkan Menu", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.secondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.trim().length < 2 || subtitle.trim().length < 2) {
                        error = "Nama dan deskripsi menu wajib diisi."
                        return@Button
                    }
                    onSave(
                        existing?.id,
                        label,
                        subtitle,
                        target,
                        routeKey,
                        iconName,
                        enabled,
                        sortOrderText.toLongOrNull() ?: 1L
                    )
                    onDismiss()
                }
            ) { Text("Simpan Menu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun EmployeeEditorDialog(
    existing: EmployeeRecord?,
    prefillUid: String = "",
    prefillName: String = "",
    prefillEmail: String = "",
    onDismiss: () -> Unit,
    onSave: (uid: String, fullName: String, email: String, division: String, position: String, status: String) -> Unit
) {
    var uid by remember(existing, prefillUid) { mutableStateOf(existing?.userId ?: prefillUid) }
    var fullName by remember(existing, prefillName) { mutableStateOf(existing?.fullName ?: prefillName) }
    var email by remember(existing, prefillEmail) { mutableStateOf(existing?.email ?: prefillEmail) }
    var division by remember(existing) { mutableStateOf(existing?.division ?: "REPORTER") }
    var position by remember(existing) { mutableStateOf(existing?.position ?: "Reporter Lapangan") }
    var isActive by remember(existing) { mutableStateOf((existing?.status ?: "ACTIVE") == "ACTIVE") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(if (existing == null) "Daftarkan Karyawan Baru" else "Kelola Akses Karyawan") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("UID Akun Google") },
                    enabled = existing == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Google Karyawan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Jabatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Divisi", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecruitmentDivision.entries.take(3).forEach { d ->
                        FilterChip(
                            selected = division == d.name,
                            onClick = { division = d.name },
                            label = { Text(d.name) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status Aktif")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Spacer(Modifier.height(2.dp))
                if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.secondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (uid.trim().length < 3 || fullName.trim().length < 2 || !email.contains("@")) {
                        error = "UID, nama, dan email karyawan wajib valid."
                        return@Button
                    }
                    onSave(uid.trim(), fullName, email, division, position, if (isActive) "ACTIVE" else "INACTIVE")
                    onDismiss()
                }
            ) { Text("Simpan Karyawan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

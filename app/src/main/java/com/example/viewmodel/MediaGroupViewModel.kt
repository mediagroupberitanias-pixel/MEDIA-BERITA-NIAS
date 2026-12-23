package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminEmails
import com.example.data.AttendanceLog
import com.example.data.EmployeeRecord
import com.example.data.LiveBroadcast
import com.example.data.MediaGroupRepository
import com.example.data.NewsArticle
import com.example.data.PortalMenu
import com.example.data.RecruitmentApplication
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MediaGroupViewModel(
    private val repository: MediaGroupRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val emailVerified: Boolean
) : ViewModel() {

    val isVerifiedAdmin: Boolean = AdminEmails.isBootstrapAdmin(userEmail, emailVerified)

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MediaGroupVM", "Error observing $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat data $tag."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profil")

    val ownEmployeeRecord: StateFlow<UiState<EmployeeRecord?>> =
        repository.observeOwnEmployeeRecord(currentUserId).toUiStateFlow("status karyawan")

    val publicNews: StateFlow<UiState<List<NewsArticle>>> =
        repository.observePublicNews(currentUserId).toUiStateFlow("berita publik")

    val myArticles: StateFlow<UiState<List<NewsArticle>>> =
        repository.observeMyArticles(currentUserId).toUiStateFlow("artikel saya")

    val adminAllNews: StateFlow<UiState<List<NewsArticle>>> =
        if (isVerifiedAdmin) repository.observeAllNewsAdmin(currentUserId).toUiStateFlow("semua berita")
        else MutableStateFlow<UiState<List<NewsArticle>>>(UiState.Success(emptyList())).asStateFlow()

    val liveBroadcasts: StateFlow<UiState<List<LiveBroadcast>>> =
        repository.observeLiveBroadcasts(currentUserId).toUiStateFlow("siaran langsung")

    val portalMenus: StateFlow<UiState<List<PortalMenu>>> =
        repository.observePortalMenus(currentUserId).toUiStateFlow("menu portal")

    val systemConfig: StateFlow<UiState<SystemConfig?>> =
        repository.observeSystemConfig(currentUserId).toUiStateFlow("konfigurasi sistem")

    val myAttendance: StateFlow<UiState<List<AttendanceLog>>> =
        repository.observeMyAttendance(currentUserId).toUiStateFlow("absensi saya")

    val adminAllAttendance: StateFlow<UiState<List<AttendanceLog>>> =
        if (isVerifiedAdmin) repository.observeAllAttendanceAdmin(currentUserId).toUiStateFlow("semua absensi")
        else MutableStateFlow<UiState<List<AttendanceLog>>>(UiState.Success(emptyList())).asStateFlow()

    val myApplications: StateFlow<UiState<List<RecruitmentApplication>>> =
        repository.observeMyApplications(currentUserId).toUiStateFlow("lamaran saya")

    val adminAllApplications: StateFlow<UiState<List<RecruitmentApplication>>> =
        if (isVerifiedAdmin) repository.observeAllApplicationsAdmin(currentUserId).toUiStateFlow("semua lamaran")
        else MutableStateFlow<UiState<List<RecruitmentApplication>>>(UiState.Success(emptyList())).asStateFlow()

    val adminAllEmployees: StateFlow<UiState<List<EmployeeRecord>>> =
        if (isVerifiedAdmin) repository.observeAllEmployees(currentUserId).toUiStateFlow("daftar karyawan")
        else MutableStateFlow<UiState<List<EmployeeRecord>>>(UiState.Success(emptyList())).asStateFlow()

    val adminAllUsers: StateFlow<UiState<List<UserProfile>>> =
        if (isVerifiedAdmin) repository.observeAllUsers(currentUserId).toUiStateFlow("daftar pengguna")
        else MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName)
        }
    }

    fun effectiveRole(profile: UserProfile?, empRecord: EmployeeRecord?): UserRole = when {
        isVerifiedAdmin || profile?.role == "ADMIN" -> UserRole.ADMIN
        empRecord?.status == "ACTIVE" || profile?.role == "EMPLOYEE" -> UserRole.EMPLOYEE
        else -> UserRole.PUBLIC
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun postMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                _feedbackMessage.value = if (res.isSuccess) {
                    successMessage
                } else {
                    res.exceptionOrNull()?.message ?: "Terjadi kesalahan saat menyimpan data."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveArticle(
        articleId: String?,
        title: String,
        summary: String,
        body: String,
        category: String,
        imageKey: String,
        status: String,
        location: String
    ) = runMutation("Berita berhasil disimpan & disinkronkan.") {
        repository.saveArticle(
            articleId = articleId,
            authorName = userDisplayName.ifBlank { userEmail },
            title = title,
            summary = summary,
            body = body,
            category = category,
            imageKey = imageKey,
            status = status,
            location = location
        )
    }

    fun deleteArticle(articleId: String) = runMutation("Berita berhasil dihapus.") {
        repository.deleteArticle(articleId)
    }

    fun incrementArticleViews(articleId: String) {
        viewModelScope.launch {
            repository.incrementArticleViews(articleId)
        }
    }

    fun saveBroadcast(
        broadcastId: String?,
        title: String,
        description: String,
        streamUrl: String,
        category: String,
        status: String,
        location: String
    ) = runMutation("Siaran Live Berita berhasil diperbarui.") {
        repository.saveBroadcast(
            broadcastId = broadcastId,
            hostName = userDisplayName.ifBlank { userEmail },
            title = title,
            description = description,
            streamUrl = streamUrl,
            category = category,
            status = status,
            location = location
        )
    }

    fun deleteBroadcast(broadcastId: String) = runMutation("Siaran berhasil dihapus.") {
        repository.deleteBroadcast(broadcastId)
    }

    fun incrementBroadcastViewer(broadcastId: String) {
        viewModelScope.launch {
            repository.incrementBroadcastViewer(broadcastId)
        }
    }

    fun savePortalMenu(
        menuId: String?,
        label: String,
        subtitle: String,
        portalTarget: String,
        routeKey: String,
        iconName: String,
        enabled: Boolean,
        sortOrder: Long
    ) = runMutation("Menu & fitur portal berhasil diperbarui real-time.") {
        repository.savePortalMenu(
            menuId = menuId,
            label = label,
            subtitle = subtitle,
            portalTarget = portalTarget,
            routeKey = routeKey,
            iconName = iconName,
            enabled = enabled,
            sortOrder = sortOrder
        )
    }

    fun deletePortalMenu(menuId: String) = runMutation("Menu portal dihapus.") {
        repository.deletePortalMenu(menuId)
    }

    fun saveSystemConfigAdmin(
        mediaName: String,
        tagline: String,
        breakingTicker: String,
        officialEmail: String,
        defaultStreamUrl: String,
        recruitmentOpen: Boolean,
        maintenanceMode: Boolean,
        announcement: String
    ) = runMutation("Konfigurasi sistem berhasil disimpan.") {
        repository.saveSystemConfigAdmin(
            mediaName = mediaName,
            tagline = tagline,
            breakingTicker = breakingTicker,
            officialEmail = officialEmail,
            defaultStreamUrl = defaultStreamUrl,
            recruitmentOpen = recruitmentOpen,
            maintenanceMode = maintenanceMode,
            announcement = announcement
        )
    }

    fun updateTickerStaff(breakingTicker: String, defaultStreamUrl: String, announcement: String) =
        runMutation("Ticker berita & pengumuman berhasil diperbarui.") {
            repository.updateTickerStaff(breakingTicker, defaultStreamUrl, announcement)
        }

    fun recordAttendance(actionType: String, shiftNote: String, location: String) =
        runMutation(if (actionType == "CHECK_IN") "Absensi MASUK berhasil dicatat." else "Absensi KELUAR berhasil dicatat.") {
            repository.recordAttendance(
                employeeName = userDisplayName.ifBlank { userEmail },
                actionType = actionType,
                shiftNote = shiftNote,
                location = location
            )
        }

    fun saveEmployee(
        targetUid: String,
        fullName: String,
        email: String,
        division: String,
        position: String,
        status: String
    ) = runMutation("Data karyawan berhasil disimpan.") {
        repository.saveEmployeeRecord(targetUid, fullName, email, division, position, status)
    }

    fun removeEmployee(targetUid: String) = runMutation("Akses karyawan dinonaktifkan & dihapus.") {
        repository.removeEmployeeRecord(targetUid)
    }

    fun submitApplication(
        fullName: String,
        email: String,
        phone: String,
        division: String,
        education: String,
        experience: String,
        portfolioUrl: String,
        motivation: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitApplication(
                    fullName, email, phone, division, education, experience, portfolioUrl, motivation
                )
                if (res.isSuccess) {
                    val msg = "Lamaran berhasil terkirim ke Admin Media Group Berita Nias!"
                    _feedbackMessage.value = msg
                    onResult(true, msg)
                } else {
                    val msg = res.exceptionOrNull()?.message ?: "Gagal mengirim lamaran."
                    _feedbackMessage.value = msg
                    onResult(false, msg)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewApplication(applicationId: String, status: String, reviewNote: String) =
        runMutation("Status lamaran berhasil diperbarui.") {
            repository.reviewApplication(applicationId, status, reviewNote)
        }

    fun seedInitialData() = runMutation("Data awal redaksi Berita Nias berhasil dimuat!") {
        repository.seedInitialData(userDisplayName.ifBlank { "Admin Utama" }, userEmail)
    }
}

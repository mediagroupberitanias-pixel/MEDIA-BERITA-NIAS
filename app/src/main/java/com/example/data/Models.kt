package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String) {
    PUBLIC("Publik"),
    EMPLOYEE("Karyawan"),
    ADMIN("Admin");

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class NewsCategory(val label: String) {
    TERKINI("Terkini"),
    NIAS("Seputar Nias"),
    PEMERINTAHAN("Pemerintahan"),
    EKONOMI("Ekonomi"),
    BUDAYA("Budaya"),
    OLAHRAGA("Olahraga"),
    OPINI("Opini");

    companion object {
        fun safeValueOf(raw: String?): NewsCategory =
            entries.firstOrNull { it.name == raw } ?: TERKINI
    }
}

enum class ArticleStatus(val label: String) {
    DRAFT("Draf"),
    PUBLISHED("Tayang"),
    BREAKING("Breaking News");

    companion object {
        fun safeValueOf(raw: String?): ArticleStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class BroadcastStatus(val label: String) {
    SCHEDULED("Terjadwal"),
    LIVE("LIVE"),
    ENDED("Selesai");

    companion object {
        fun safeValueOf(raw: String?): BroadcastStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class PortalTarget(val label: String) {
    PUBLIK("Portal Publik"),
    KARYAWAN("Portal Karyawan"),
    ADMIN("Panel Admin");

    companion object {
        fun safeValueOf(raw: String?): PortalTarget =
            entries.firstOrNull { it.name == raw } ?: PUBLIK
    }
}

enum class RecruitmentDivision(val label: String) {
    REPORTER("Reporter / Wartawan"),
    EDITOR("Editor Berita"),
    KAMERAMEN("Kameramen & Video"),
    PRESENTER("Presenter Live"),
    DIGITAL_MEDIA("Media Sosial & Digital"),
    IT_SISTEM("IT & Sistem Portal"),
    ADMINISTRASI("Administrasi & Keuangan");

    companion object {
        fun safeValueOf(raw: String?): RecruitmentDivision =
            entries.firstOrNull { it.name == raw } ?: REPORTER
    }
}

enum class ApplicationStatus(val label: String) {
    NEW("Baru"),
    REVIEWED("Ditinjau"),
    ACCEPTED("Diterima"),
    REJECTED("Ditolak");

    companion object {
        fun safeValueOf(raw: String?): ApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmployeeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val division: String = "REPORTER",
    val position: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NewsArticle(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = "TERKINI",
    val imageKey: String = "hero",
    val status: String = "PUBLISHED",
    val views: Long = 0L,
    val publishedLocation: String = "Gunungsitoli",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveBroadcast(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val title: String = "",
    val description: String = "",
    val streamUrl: String = "",
    val category: String = "BERITA UTAMA",
    val status: String = "LIVE",
    val viewerCount: Long = 0L,
    val location: String = "Studio Gunungsitoli",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortalMenu(
    @DocumentId val id: String = "",
    val updatedByUid: String = "",
    val label: String = "",
    val subtitle: String = "",
    val portalTarget: String = "PUBLIK",
    val routeKey: String = "news",
    val iconName: String = "newspaper",
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemConfig(
    @DocumentId val id: String = "",
    val updatedByUid: String = "",
    val mediaName: String = "Media Group Berita Nias",
    val tagline: String = "Cepat, Akurat & Terpercaya dari Kepulauan Nias",
    val breakingTicker: String = "Selamat datang di Portal Resmi Media Group Berita Nias.",
    val officialEmail: String = "Andyzebua45@gmail.com",
    val defaultStreamUrl: String = "",
    val recruitmentOpen: Boolean = true,
    val maintenanceMode: Boolean = false,
    val announcement: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeName: String = "",
    val email: String = "",
    val actionType: String = "CHECK_IN",
    val shiftNote: String = "",
    val location: String = "Kantor Redaksi",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecruitmentApplication(
    @DocumentId val id: String = "",
    val applicantUid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val division: String = "REPORTER",
    val education: String = "",
    val experience: String = "",
    val portfolioUrl: String = "",
    val motivation: String = "",
    val status: String = "NEW",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AdminEmails {
    private val verifiedAdmins = setOf(
        "andyzebua45@gmail.com",
        "sobatjek2025nias@gmail.com"
    )

    fun isBootstrapAdmin(email: String?, emailVerified: Boolean): Boolean =
        emailVerified && !email.isNullOrBlank() && email.lowercase() in verifiedAdmins
}

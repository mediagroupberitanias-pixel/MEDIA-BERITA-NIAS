package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MediaGroupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

    private fun requireEmail(): String =
        auth.currentUser?.email?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Email akun Google tidak tersedia.")

    private fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        require(trimmed.startsWith("https://") && trimmed.length <= 500) {
            "Tautan harus dimulai dengan https:// (maksimal 500 karakter)."
        }
        return trimmed
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ---- User & RBAC ----
    suspend fun ensureUserProfile(displayName: String): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum masuk."))
        val path = "users/$uid"
        return try {
            val user = auth.currentUser ?: error("Belum masuk.")
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val isBootstrapAdmin = AdminEmails.isBootstrapAdmin(user.email, user.isEmailVerified)
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    if (isBootstrapAdmin && existing.role != "ADMIN") {
                        docRef.update(
                            mapOf("role" to "ADMIN", "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                        return Result.success(existing.copy(role = "ADMIN"))
                    }
                    return Result.success(existing)
                }
            }
            val safeName = displayName.trim().ifBlank { "Pembaca Nias" }.take(100)
            val email = user.email?.trim().orEmpty().ifBlank { "pengguna@beritanias.local" }
            val assignedRole = if (isBootstrapAdmin) "ADMIN" else "PUBLIC"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email,
                    "role" to assignedRole,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(UserProfile(id = uid, userId = uid, displayName = safeName, email = email, role = assignedRole))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeOwnEmployeeRecord(uid: String): Flow<EmployeeRecord?> =
        db.collection("employees").document(uid).snapshots()
            .map { it.toObject(EmployeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "employees/$uid", uid)

    fun observeAllEmployees(uid: String): Flow<List<EmployeeRecord>> =
        db.collection("employees").snapshots()
            .map { it.toObjects(EmployeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "employees", uid)

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    suspend fun saveEmployeeRecord(
        targetUid: String,
        fullName: String,
        email: String,
        division: String,
        position: String,
        status: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "employees/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{3,128}$"))) { "UID karyawan tidak valid." }
            require(fullName.trim().length in 2..100) { "Nama karyawan minimal 2 karakter." }
            require(email.trim().length in 3..160 && email.contains("@")) { "Email karyawan tidak valid." }
            val ref = db.collection("employees").document(cleanUid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "fullName" to fullName.trim().take(100),
                        "email" to email.trim().take(160),
                        "division" to division.trim().take(80),
                        "position" to position.trim().take(80),
                        "status" to if (status == "INACTIVE") "INACTIVE" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to cleanUid,
                        "fullName" to fullName.trim().take(100),
                        "email" to email.trim().take(160),
                        "division" to division.trim().take(80),
                        "position" to position.trim().take(80),
                        "status" to if (status == "INACTIVE") "INACTIVE" else "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeEmployeeRecord(targetUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("employees").document(targetUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "employees/$targetUid")
        Result.failure(e)
    }

    // ---- News Articles ----
    fun observePublicNews(uid: String): Flow<List<NewsArticle>> =
        db.collection("news_articles")
            .whereIn("status", listOf("PUBLISHED", "BREAKING"))
            .snapshots()
            .map { snap ->
                snap.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<NewsArticle> { it.status == "BREAKING" }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "news_articles", uid)

    fun observeMyArticles(uid: String): Flow<List<NewsArticle>> =
        db.collection("news_articles")
            .whereEqualTo("authorUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "news_articles", uid)

    fun observeAllNewsAdmin(uid: String): Flow<List<NewsArticle>> =
        db.collection("news_articles")
            .snapshots()
            .map { snap ->
                snap.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "news_articles", uid)

    suspend fun saveArticle(
        articleId: String?,
        authorName: String,
        title: String,
        summary: String,
        body: String,
        category: String,
        imageKey: String,
        status: String,
        location: String
    ): Result<Unit> {
        val docPath = if (articleId.isNullOrBlank()) "news_articles" else "news_articles/$articleId"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..180) { "Judul berita minimal 3 karakter." }
            require(summary.trim().length in 3..400) { "Ringkasan berita minimal 3 karakter." }
            require(body.trim().length in 5..10000) { "Isi berita minimal 5 karakter." }
            require(location.trim().length in 2..100) { "Lokasi liputan minimal 2 karakter." }
            val safeCat = NewsCategory.safeValueOf(category).name
            val safeStatus = ArticleStatus.safeValueOf(status).name
            val safeImg = if (imageKey in setOf("hero", "studio", "culture", "community")) imageKey else "hero"

            if (articleId.isNullOrBlank()) {
                val ref = db.collection("news_articles").document()
                ref.set(
                    mapOf(
                        "authorUid" to uid,
                        "authorName" to authorName.trim().ifBlank { "Redaksi Nias" }.take(100),
                        "title" to title.trim(),
                        "summary" to summary.trim(),
                        "body" to body.trim(),
                        "category" to safeCat,
                        "imageKey" to safeImg,
                        "status" to safeStatus,
                        "views" to 0L,
                        "publishedLocation" to location.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("news_articles").document(articleId).update(
                    mapOf(
                        "title" to title.trim(),
                        "summary" to summary.trim(),
                        "body" to body.trim(),
                        "category" to safeCat,
                        "imageKey" to safeImg,
                        "status" to safeStatus,
                        "publishedLocation" to location.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementArticleViews(articleId: String): Result<Unit> = try {
        requireUserId()
        db.collection("news_articles").document(articleId)
            .update(mapOf("views" to FieldValue.increment(1L)))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "news_articles/$articleId")
        Result.failure(e)
    }

    suspend fun deleteArticle(articleId: String): Result<Unit> = try {
        requireUserId()
        db.collection("news_articles").document(articleId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "news_articles/$articleId")
        Result.failure(e)
    }

    // ---- Live Broadcasts ----
    fun observeLiveBroadcasts(uid: String): Flow<List<LiveBroadcast>> =
        db.collection("live_broadcasts")
            .whereIn("status", listOf("LIVE", "SCHEDULED", "ENDED"))
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveBroadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<LiveBroadcast> {
                            when (it.status) {
                                "LIVE" -> 0
                                "SCHEDULED" -> 1
                                else -> 2
                            }
                        }.thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "live_broadcasts", uid)

    suspend fun saveBroadcast(
        broadcastId: String?,
        hostName: String,
        title: String,
        description: String,
        streamUrl: String,
        category: String,
        status: String,
        location: String
    ): Result<Unit> {
        val path = if (broadcastId.isNullOrBlank()) "live_broadcasts" else "live_broadcasts/$broadcastId"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..160) { "Judul siaran minimal 3 karakter." }
            require(description.trim().length in 3..1000) { "Deskripsi siaran minimal 3 karakter." }
            val safeUrl = sanitizeHttpsUrl(streamUrl)
            val safeStatus = BroadcastStatus.safeValueOf(status).name
            if (broadcastId.isNullOrBlank()) {
                db.collection("live_broadcasts").document().set(
                    mapOf(
                        "hostUid" to uid,
                        "hostName" to hostName.trim().ifBlank { "Studio Nias" }.take(100),
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "streamUrl" to safeUrl,
                        "category" to category.trim().ifBlank { "BERITA UTAMA" }.take(60),
                        "status" to safeStatus,
                        "viewerCount" to 0L,
                        "location" to location.trim().ifBlank { "Studio Gunungsitoli" }.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("live_broadcasts").document(broadcastId).update(
                    mapOf(
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "streamUrl" to safeUrl,
                        "category" to category.trim().ifBlank { "BERITA UTAMA" }.take(60),
                        "status" to safeStatus,
                        "location" to location.trim().ifBlank { "Studio Gunungsitoli" }.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementBroadcastViewer(broadcastId: String): Result<Unit> = try {
        requireUserId()
        db.collection("live_broadcasts").document(broadcastId)
            .update(mapOf("viewerCount" to FieldValue.increment(1L)))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "live_broadcasts/$broadcastId")
        Result.failure(e)
    }

    suspend fun deleteBroadcast(broadcastId: String): Result<Unit> = try {
        requireUserId()
        db.collection("live_broadcasts").document(broadcastId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "live_broadcasts/$broadcastId")
        Result.failure(e)
    }

    // ---- Dynamic Editable Portal Menus ----
    fun observePortalMenus(uid: String): Flow<List<PortalMenu>> =
        db.collection("portal_menus")
            .whereIn("portalTarget", listOf("PUBLIK", "KARYAWAN", "ADMIN"))
            .snapshots()
            .map { snap ->
                snap.toObjects(PortalMenu::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "portal_menus", uid)

    suspend fun savePortalMenu(
        menuId: String?,
        label: String,
        subtitle: String,
        portalTarget: String,
        routeKey: String,
        iconName: String,
        enabled: Boolean,
        sortOrder: Long
    ): Result<Unit> {
        val path = if (menuId.isNullOrBlank()) "portal_menus" else "portal_menus/$menuId"
        return try {
            val uid = requireUserId()
            require(label.trim().length in 2..60) { "Nama menu minimal 2 karakter." }
            require(subtitle.trim().length in 2..160) { "Deskripsi menu minimal 2 karakter." }
            val safeTarget = PortalTarget.safeValueOf(portalTarget).name
            val safeOrder = sortOrder.coerceIn(0L, 999L)
            if (menuId.isNullOrBlank()) {
                db.collection("portal_menus").document().set(
                    mapOf(
                        "updatedByUid" to uid,
                        "label" to label.trim(),
                        "subtitle" to subtitle.trim(),
                        "portalTarget" to safeTarget,
                        "routeKey" to routeKey.trim().ifBlank { "public" }.take(60),
                        "iconName" to iconName.trim().ifBlank { "newspaper" }.take(40),
                        "enabled" to enabled,
                        "sortOrder" to safeOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("portal_menus").document(menuId).update(
                    mapOf(
                        "updatedByUid" to uid,
                        "label" to label.trim(),
                        "subtitle" to subtitle.trim(),
                        "portalTarget" to safeTarget,
                        "routeKey" to routeKey.trim().ifBlank { "public" }.take(60),
                        "iconName" to iconName.trim().ifBlank { "newspaper" }.take(40),
                        "enabled" to enabled,
                        "sortOrder" to safeOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePortalMenu(menuId: String): Result<Unit> = try {
        requireUserId()
        db.collection("portal_menus").document(menuId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "portal_menus/$menuId")
        Result.failure(e)
    }

    // ---- System Config ----
    fun observeSystemConfig(uid: String): Flow<SystemConfig?> =
        db.collection("system_config").document("media_group_main").snapshots()
            .map { it.toObject(SystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "system_config/media_group_main", uid)

    suspend fun saveSystemConfigAdmin(
        mediaName: String,
        tagline: String,
        breakingTicker: String,
        officialEmail: String,
        defaultStreamUrl: String,
        recruitmentOpen: Boolean,
        maintenanceMode: Boolean,
        announcement: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeUrl = sanitizeHttpsUrl(defaultStreamUrl)
        val ref = db.collection("system_config").document("media_group_main")
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "updatedByUid" to uid,
                    "mediaName" to mediaName.trim().take(100),
                    "tagline" to tagline.trim().take(200),
                    "breakingTicker" to breakingTicker.trim().take(300),
                    "officialEmail" to officialEmail.trim().take(160),
                    "defaultStreamUrl" to safeUrl,
                    "recruitmentOpen" to recruitmentOpen,
                    "maintenanceMode" to maintenanceMode,
                    "announcement" to announcement.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "updatedByUid" to uid,
                    "mediaName" to mediaName.trim().take(100),
                    "tagline" to tagline.trim().take(200),
                    "breakingTicker" to breakingTicker.trim().take(300),
                    "officialEmail" to officialEmail.trim().take(160),
                    "defaultStreamUrl" to safeUrl,
                    "recruitmentOpen" to recruitmentOpen,
                    "maintenanceMode" to maintenanceMode,
                    "announcement" to announcement.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "system_config/media_group_main")
        Result.failure(e)
    }

    suspend fun updateTickerStaff(
        breakingTicker: String,
        defaultStreamUrl: String,
        announcement: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeUrl = sanitizeHttpsUrl(defaultStreamUrl)
        db.collection("system_config").document("media_group_main").update(
            mapOf(
                "updatedByUid" to uid,
                "breakingTicker" to breakingTicker.trim().take(300),
                "defaultStreamUrl" to safeUrl,
                "announcement" to announcement.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "system_config/media_group_main")
        Result.failure(e)
    }

    // ---- Attendance Logs ----
    fun observeMyAttendance(uid: String): Flow<List<AttendanceLog>> =
        db.collection("attendance_logs")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "attendance_logs", uid)

    fun observeAllAttendanceAdmin(uid: String): Flow<List<AttendanceLog>> =
        db.collection("attendance_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "attendance_logs", uid)

    suspend fun recordAttendance(
        employeeName: String,
        actionType: String,
        shiftNote: String,
        location: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val email = requireEmail()
        val safeAction = if (actionType == "CHECK_OUT") "CHECK_OUT" else "CHECK_IN"
        db.collection("attendance_logs").document().set(
            mapOf(
                "userId" to uid,
                "employeeName" to employeeName.trim().ifBlank { "Karyawan Nias" }.take(100),
                "email" to email,
                "actionType" to safeAction,
                "shiftNote" to shiftNote.trim().take(240),
                "location" to location.trim().ifBlank { "Kantor Redaksi" }.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "attendance_logs")
        Result.failure(e)
    }

    // ---- Recruitment Applications ----
    fun observeMyApplications(uid: String): Flow<List<RecruitmentApplication>> =
        db.collection("recruitment_applications")
            .whereEqualTo("applicantUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RecruitmentApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "recruitment_applications", uid)

    fun observeAllApplicationsAdmin(uid: String): Flow<List<RecruitmentApplication>> =
        db.collection("recruitment_applications")
            .snapshots()
            .map { snap ->
                snap.toObjects(RecruitmentApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "recruitment_applications", uid)

    suspend fun submitApplication(
        fullName: String,
        email: String,
        phone: String,
        division: String,
        education: String,
        experience: String,
        portfolioUrl: String,
        motivation: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(fullName.trim().length in 2..100) { "Nama lengkap wajib diisi (minimal 2 karakter)." }
        require(email.trim().length in 3..160 && email.contains("@")) { "Email aktif tidak valid." }
        require(phone.trim().length in 6..30) { "Nomor telepon/WhatsApp tidak valid." }
        require(education.trim().length in 2..120) { "Pendidikan terakhir wajib diisi." }
        require(motivation.trim().length in 5..1500) { "Motivasi melamar minimal 5 karakter." }
        val safeUrl = sanitizeHttpsUrl(portfolioUrl)
        val safeDivision = RecruitmentDivision.safeValueOf(division).name

        db.collection("recruitment_applications").document().set(
            mapOf(
                "applicantUid" to uid,
                "fullName" to fullName.trim(),
                "email" to email.trim(),
                "phone" to phone.trim(),
                "division" to safeDivision,
                "education" to education.trim(),
                "experience" to experience.trim().take(1000),
                "portfolioUrl" to safeUrl,
                "motivation" to motivation.trim(),
                "status" to "NEW",
                "reviewNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "recruitment_applications")
        Result.failure(e)
    }

    suspend fun reviewApplication(
        applicationId: String,
        status: String,
        reviewNote: String
    ): Result<Unit> = try {
        requireUserId()
        val safeStatus = ApplicationStatus.safeValueOf(status).name
        db.collection("recruitment_applications").document(applicationId).update(
            mapOf(
                "status" to safeStatus,
                "reviewNote" to reviewNote.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "recruitment_applications/$applicationId")
        Result.failure(e)
    }

    suspend fun seedInitialData(adminName: String, adminEmail: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum masuk."))
        return EditorialSeedHelper.seedInitialData(db, uid, adminName, adminEmail)
    }
}

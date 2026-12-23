package com.example.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object EditorialSeedHelper {

    suspend fun seedInitialData(
        db: FirebaseFirestore,
        adminUid: String,
        adminName: String,
        adminEmail: String
    ): Result<Unit> = try {
        val batch = db.batch()
        val now = FieldValue.serverTimestamp()

        val configRef = db.collection("system_config").document("media_group_main")
        batch.set(
            configRef,
            mapOf(
                "updatedByUid" to adminUid,
                "mediaName" to "Media Group Berita Nias",
                "tagline" to "Cepat, Akurat & Terpercaya dari Kepulauan Nias",
                "breakingTicker" to "BREAKING: Pengembangan pelabuhan Gunungsitoli dipercepat • Festival Budaya Bawömataluo dibuka akhir pekan ini • Pendaftaran karyawan baru resmi dibuka.",
                "officialEmail" to adminEmail,
                "defaultStreamUrl" to "https://www.youtube.com",
                "recruitmentOpen" to true,
                "maintenanceMode" to false,
                "announcement" to "Redaksi Media Group Berita Nias menerima kontributor & karyawan baru melalui formulir HTML resmi.",
                "createdAt" to now,
                "updatedAt" to now
            )
        )

        val articles = listOf(
            "berita_pelabuhan_nias" to mapOf(
                "authorUid" to adminUid,
                "authorName" to adminName,
                "title" to "Percepatan Dermaga Gunungsitoli Dorong Arus Logistik Kepulauan Nias",
                "summary" to "Fasilitas dermaga baru ditargetkan memangkas waktu sandar kapal penumpang dan distribusi barang antar pulau.",
                "body" to "GUNUNGSITOLI — Upaya modernisasi infrastruktur maritim di Kepulauan Nias kembali menunjukkan kemajuan signifikan. Perluasan dermaga utama di Pelabuhan Gunungsitoli memasuki tahap penyempurnaan area bongkar muat dan ruang tunggu penumpang.\n\nMenurut pantauan tim redaksi Media Group Berita Nias di lapangan, jalur logistik bahan pokok serta hasil komoditas unggulan daerah seperti karet dan kelapa diharapkan menjadi lebih efisien.\n\nPelaku usaha lokal menyambut positif langkah ini karena kestabilan distribusi sangat menentukan harga kebutuhan masyarakat di seluruh kabupaten dan kota se-Kepulauan Nias.",
                "category" to "NIAS",
                "imageKey" to "hero",
                "status" to "BREAKING",
                "views" to 128L,
                "publishedLocation" to "Gunungsitoli",
                "createdAt" to now,
                "updatedAt" to now
            ),
            "berita_budaya_bawomataluo" to mapOf(
                "authorUid" to adminUid,
                "authorName" to adminName,
                "title" to "Pesona Omo Hada & Lompat Batu Bawömataluo Siap Sambut Wisatawan",
                "summary" to "Pelestarian arsitektur adat Nias dan pertunjukan budaya kembali menjadi daya tarik utama pariwisata Nusantara.",
                "body" to "NIAS SELATAN — Desa adat Bawömataluo kembali bersiap menggelar rangkaian agenda budaya tahunan yang menampilkan tradisi Fahombo (Lompat Batu) serta tarian Maena kolosal.\n\nPara tokoh adat dan pemuda desa bekerja sama menjaga kebersihan pelataran batu bersejarah sekaligus memastikan kenyamanan pengunjung domestik maupun mancanegara.\n\nKehadiran liputan langsung dari Media Group Berita Nias diharapkan memperluas promosi warisan budaya Nias ke tingkat nasional.",
                "category" to "BUDAYA",
                "imageKey" to "culture",
                "status" to "PUBLISHED",
                "views" to 86L,
                "publishedLocation" to "Nias Selatan",
                "createdAt" to now,
                "updatedAt" to now
            ),
            "berita_liputan_komunitas" to mapOf(
                "authorUid" to adminUid,
                "authorName" to adminName,
                "title" to "Kolaborasi Jurnalis & Masyarakat Perkuat Transparansi Informasi Daerah",
                "summary" to "Forum dialog publik di lapangan membuka ruang aspirasi langsung warga bersama redaksi berita lokal.",
                "body" to "NIAS — Tim reporter lapangan Media Group Berita Nias menghadiri agenda diskusi terbuka bersama tokoh masyarakat dan komunitas pemuda guna menyerap isu-isu prioritas pelayanan publik.\n\nMelalui fitur pelaporan cepat dan siaran langsung terintegrasi, redaksi berkomitmen menghadirkan berita berimbang, faktual, dan mudah diakses oleh seluruh masyarakat dari ponsel.",
                "category" to "PEMERINTAHAN",
                "imageKey" to "community",
                "status" to "PUBLISHED",
                "views" to 54L,
                "publishedLocation" to "Nias Utara",
                "createdAt" to now,
                "updatedAt" to now
            )
        )
        articles.forEach { (docId, payload) ->
            batch.set(db.collection("news_articles").document(docId), payload)
        }

        val liveRef = db.collection("live_broadcasts").document("live_studio_utama")
        batch.set(
            liveRef,
            mapOf(
                "hostUid" to adminUid,
                "hostName" to adminName,
                "title" to "Live Berita Nias Malam: Sorotan Utama Kepulauan",
                "description" to "Siaran langsung dari Studio Redaksi Gunungsitoli membahas perkembangan infrastruktur, ekonomi daerah, dan laporan cuaca maritim.",
                "streamUrl" to "https://www.youtube.com",
                "category" to "BERITA UTAMA",
                "status" to "LIVE",
                "viewerCount" to 42L,
                "location" to "Studio Gunungsitoli",
                "createdAt" to now,
                "updatedAt" to now
            )
        )

        val menus = listOf(
            "menu_pub_live" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Live Berita",
                "subtitle" to "Siaran langsung studio & reporter lapangan",
                "portalTarget" to "PUBLIK",
                "routeKey" to "live",
                "iconName" to "live_tv",
                "enabled" to true,
                "sortOrder" to 1L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_pub_karir" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Penerimaan Karyawan",
                "subtitle" to "Formulir HTML resmi bergabung ke redaksi",
                "portalTarget" to "PUBLIK",
                "routeKey" to "recruitment",
                "iconName" to "badge",
                "enabled" to true,
                "sortOrder" to 2L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_pub_terkini" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Breaking News",
                "subtitle" to "Sorotan berita tercepat Pulau Nias",
                "portalTarget" to "PUBLIK",
                "routeKey" to "public",
                "iconName" to "bolt",
                "enabled" to true,
                "sortOrder" to 3L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_staff_absen" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Absensi Email",
                "subtitle" to "Catat masuk & keluar shift redaksi",
                "portalTarget" to "KARYAWAN",
                "routeKey" to "employee_attendance",
                "iconName" to "schedule",
                "enabled" to true,
                "sortOrder" to 1L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_staff_editor" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Redaksi Berita",
                "subtitle" to "Tulis, ubah & tayangkan berita real-time",
                "portalTarget" to "KARYAWAN",
                "routeKey" to "employee_news",
                "iconName" to "edit_note",
                "enabled" to true,
                "sortOrder" to 2L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_admin_system" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Kontrol Sistem",
                "subtitle" to "Atur ticker, status live & konfigurasi portal",
                "portalTarget" to "ADMIN",
                "routeKey" to "admin_config",
                "iconName" to "settings",
                "enabled" to true,
                "sortOrder" to 1L,
                "createdAt" to now,
                "updatedAt" to now
            ),
            "menu_admin_hr" to mapOf(
                "updatedByUid" to adminUid,
                "label" to "Seleksi Pelamar",
                "subtitle" to "Tinjau lamaran dari formulir HTML",
                "portalTarget" to "ADMIN",
                "routeKey" to "admin_recruitment",
                "iconName" to "groups",
                "enabled" to true,
                "sortOrder" to 2L,
                "createdAt" to now,
                "updatedAt" to now
            )
        )
        menus.forEach { (docId, payload) ->
            batch.set(db.collection("portal_menus").document(docId), payload)
        }

        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "seedInitialData")
        Result.failure(e)
    }
}

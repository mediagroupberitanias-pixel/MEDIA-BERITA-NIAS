package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.NiasGold500
import com.example.ui.theme.NiasNavy900
import org.json.JSONObject

class RecruitmentJsBridge(
    private val isSignedIn: Boolean,
    private val onSubmit: (
        fullName: String,
        email: String,
        phone: String,
        division: String,
        education: String,
        experience: String,
        portfolioUrl: String,
        motivation: String
    ) -> Unit,
    private val onRequireAuth: () -> Unit
) {
    @JavascriptInterface
    fun submitApplicationJson(rawJson: String): String {
        if (!isSignedIn) {
            onRequireAuth()
            return JSONObject().apply {
                put("ok", false)
                put("message", "Silakan masuk dengan akun Google terlebih dahulu untuk mengirim lamaran secara real-time.")
            }.toString()
        }
        return try {
            val json = JSONObject(rawJson)
            val fullName = json.optString("fullName").trim()
            val email = json.optString("email").trim()
            val phone = json.optString("phone").trim()
            val division = json.optString("division").trim()
            val education = json.optString("education").trim()
            val experience = json.optString("experience").trim()
            val portfolioUrl = json.optString("portfolioUrl").trim()
            val motivation = json.optString("motivation").trim()

            if (fullName.length < 2 || !email.contains("@") || phone.length < 6 || education.length < 2 || motivation.length < 5) {
                return JSONObject().apply {
                    put("ok", false)
                    put("message", "Mohon lengkapi semua kolom wajib dengan benar.")
                }.toString()
            }
            if (portfolioUrl.isNotEmpty() && !portfolioUrl.startsWith("https://")) {
                return JSONObject().apply {
                    put("ok", false)
                    put("message", "Tautan portofolio harus dimulai dengan https://")
                }.toString()
            }

            onSubmit(fullName, email, phone, division, education, experience, portfolioUrl, motivation)
            JSONObject().apply {
                put("ok", true)
                put("message", "Lamaran terkirim real-time ke Admin Media Group Berita Nias!")
            }.toString()
        } catch (_: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("message", "Format data formulir tidak valid.")
            }.toString()
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecruitmentWebViewScreen(
    isSignedIn: Boolean,
    prefillName: String,
    prefillEmail: String,
    onBack: () -> Unit,
    onSubmitApplication: (
        fullName: String,
        email: String,
        phone: String,
        division: String,
        education: String,
        experience: String,
        portfolioUrl: String,
        motivation: String
    ) -> Unit,
    onRequireAuth: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    val bridge = remember(isSignedIn, onSubmitApplication, onRequireAuth) {
        RecruitmentJsBridge(
            isSignedIn = isSignedIn,
            onSubmit = onSubmitApplication,
            onRequireAuth = onRequireAuth
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NiasNavy900,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column {
                        Text("Formulir Karyawan Baru", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "HTML Terpisah • Media Group Berita Nias",
                            style = MaterialTheme.typography.labelSmall,
                            color = NiasGold500
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val htmlContent = try {
                                context.assets.open("formulir_penerimaan_karyawan.html").bufferedReader().use { it.readText() }
                            } catch (_: Exception) {
                                "Formulir Penerimaan Karyawan Baru Media Group Berita Nias"
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "formulir_penerimaan_karyawan.html — Media Group Berita Nias")
                                putExtra(Intent.EXTRA_TEXT, htmlContent)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan File HTML Formulir"))
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan file HTML")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isSignedIn) {
                Surface(color = NiasGold500.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "Mode Pratinjau: Masuk dengan Google di beranda untuk mengirim langsung ke Admin.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                }
            }
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = false
                        settings.allowContentAccess = false
                        settings.allowFileAccess = false
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        addJavascriptInterface(bridge, "BeritaNiasApp")
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                return !url.startsWith("file:///android_asset/")
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val safeName = JSONObject.quote(prefillName)
                                val safeEmail = JSONObject.quote(prefillEmail)
                                view?.evaluateJavascript(
                                    "if(window.prefillApplicant){window.prefillApplicant($safeName, $safeEmail);}",
                                    null
                                )
                            }
                        }
                        loadUrl("file:///android_asset/formulir_penerimaan_karyawan.html")
                    }
                }
            )
        }
    }
}

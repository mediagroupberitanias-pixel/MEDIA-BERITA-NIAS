package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BroadcastStatus
import com.example.data.LiveBroadcast
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.PortalMenu
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.UserRole
import com.example.ui.components.AiSummarySection
import com.example.ui.components.BreakingTickerBanner
import com.example.viewmodel.AiTextUiState
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.formatTimestampId
import com.example.ui.components.resolveArticleImage
import com.example.ui.components.resolveMenuIcon
import com.example.ui.theme.NewsCrimson600
import com.example.ui.theme.NiasGold500
import com.example.ui.theme.NiasNavy900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicPortalScreen(
    newsState: UiState<List<NewsArticle>>,
    liveState: UiState<List<LiveBroadcast>>,
    menusState: UiState<List<PortalMenu>>,
    systemConfig: SystemConfig?,
    role: UserRole,
    liveFocusOnly: Boolean,
    onNavigateRoute: (String) -> Unit,
    onArticleOpened: (NewsArticle) -> Unit,
    onWatchLive: (LiveBroadcast) -> Unit,
    summaryState: AiTextUiState = AiTextUiState.Idle,
    onSummarizeArticle: (NewsArticle) -> Unit = {},
    onResetSummary: () -> Unit = {},
    onSeedRequested: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<String>("SEMUA") }
    var readingArticle by remember { mutableStateOf<NewsArticle?>(null) }

    val publicMenus = (menusState as? UiState.Success)?.data
        ?.filter { it.portalTarget == "PUBLIK" && it.enabled }
        ?: emptyList()

    val broadcasts = (liveState as? UiState.Success)?.data ?: emptyList()
    val activeLive = broadcasts.firstOrNull { it.status == "LIVE" } ?: broadcasts.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                EditorialMasthead(
                    mediaName = systemConfig?.mediaName ?: "Media Group Berita Nias",
                    tagline = systemConfig?.tagline ?: "Cepat, Akurat & Terpercaya dari Kepulauan Nias",
                    role = role
                )
                BreakingTickerBanner(
                    tickerText = systemConfig?.breakingTicker
                        ?: "Liputan real-time Kepulauan Nias tayang setiap hari.",
                    onClick = { onNavigateRoute("live") }
                )
            }
        }

        if (systemConfig?.maintenanceMode == true) {
            item {
                Surface(
                    color = NiasGold500.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = NiasGold500)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Mode pemeliharaan sedang aktif oleh Admin. Beberapa pembaruan sementara ditunda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        if (!systemConfig?.announcement.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Campaign,
                            contentDescription = "Pengumuman",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = systemConfig?.announcement.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Dynamic Editable Menu Strip
        if (!liveFocusOnly && publicMenus.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(publicMenus, key = { it.id }) { menu ->
                        Surface(
                            modifier = Modifier
                                .width(172.dp)
                                .clickable { onNavigateRoute(menu.routeKey) }
                                .testTag("menu_card_${menu.routeKey}"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = resolveMenuIcon(menu.iconName),
                                        contentDescription = menu.label,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = menu.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = menu.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // LIVE Berita Feature Section
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionTitleRow(
                    title = if (liveFocusOnly) "Studio Live Berita Nias" else "Siaran Langsung",
                    subtitle = "Terhubung real-time dari studio & reporter lapangan"
                )
                Spacer(Modifier.height(12.dp))
                when (liveState) {
                    is UiState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }

                    is UiState.Error -> EmptyEditorialState(
                        icon = Icons.Rounded.LiveTv,
                        title = "Siaran belum dapat dimuat",
                        subtitle = liveState.message
                    )

                    is UiState.Success -> {
                        if (activeLive == null) {
                            EmptyEditorialState(
                                icon = Icons.Rounded.LiveTv,
                                title = "Belum ada jadwal Live Berita",
                                subtitle = "Karyawan atau Admin dapat menyalakan siaran langsung dari Portal Karyawan.",
                                action = if (onSeedRequested != null) {
                                    {
                                        Button(onClick = onSeedRequested) {
                                            Text("Muat Data Awal Redaksi")
                                        }
                                    }
                                } else null
                            )
                        } else {
                            LiveHeroCard(
                                broadcast = activeLive,
                                onWatchClick = {
                                    onWatchLive(activeLive)
                                    val url = activeLive.streamUrl
                                    if (url.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (liveFocusOnly && broadcasts.size > 1) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Jadwal & Arsip Siaran", style = MaterialTheme.typography.titleMedium)
                    broadcasts.drop(1).forEach { b ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onWatchLive(b)
                                    if (b.streamUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(b.streamUrl)))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (b.status == "LIVE") NewsCrimson600 else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LiveTv,
                                        contentDescription = null,
                                        tint = if (b.status == "LIVE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${BroadcastStatus.safeValueOf(b.status).label} • ${b.location} • ${b.viewerCount} penonton",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // News Feed Section
        if (!liveFocusOnly) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionTitleRow(
                        title = "Berita Utama & Terkini",
                        subtitle = "Otomatis tersinkronisasi dari redaksi Berita Nias"
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val categories = listOf("SEMUA") + NewsCategory.entries.map { it.name }
                        items(categories) { cat ->
                            val label = if (cat == "SEMUA") "Semua" else NewsCategory.safeValueOf(cat).label
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            when (newsState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }

                is UiState.Error -> item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmptyEditorialState(
                            icon = Icons.Rounded.Newspaper,
                            title = "Berita belum dapat dimuat",
                            subtitle = newsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    val filtered = newsState.data.filter {
                        selectedCategory == "SEMUA" || it.category == selectedCategory
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                EmptyEditorialState(
                                    icon = Icons.Rounded.Newspaper,
                                    title = "Belum ada berita di kategori ini",
                                    subtitle = if (onSeedRequested != null) {
                                        "Tekan tombol di bawah untuk memuat contoh berita resmi awal ke cloud database."
                                    } else {
                                        "Nantikan liputan terbaru dari tim redaksi Media Group Berita Nias."
                                    },
                                    action = if (onSeedRequested != null && newsState.data.isEmpty()) {
                                        {
                                            Button(
                                                onClick = onSeedRequested,
                                                modifier = Modifier.testTag("seed_editorial_button")
                                            ) {
                                                Text("Muat Data Awal Redaksi")
                                            }
                                        }
                                    } else null
                                )
                            }
                        }
                    } else {
                        item {
                            val headline = filtered.first()
                            HeadlineArticleCard(
                                article = headline,
                                onClick = {
                                    readingArticle = headline
                                    onArticleOpened(headline)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        items(filtered.drop(1), key = { it.id }) { article ->
                            CompactArticleCard(
                                article = article,
                                onClick = {
                                    readingArticle = article
                                    onArticleOpened(article)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val sheetArticle = readingArticle
    if (sheetArticle != null) {
        ModalBottomSheet(
            onDismissRequest = {
                readingArticle = null
                onResetSummary()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (sheetArticle.status == "BREAKING") NewsCrimson600 else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (sheetArticle.status == "BREAKING") "BREAKING • ${NewsCategory.safeValueOf(sheetArticle.category).label}"
                            else NewsCategory.safeValueOf(sheetArticle.category).label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sheetArticle.status == "BREAKING") Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = {
                        readingArticle = null
                        onResetSummary()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup artikel")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Image(
                    painter = painterResource(resolveArticleImage(sheetArticle.imageKey)),
                    contentDescription = sheetArticle.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = sheetArticle.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${sheetArticle.authorName} • ${sheetArticle.publishedLocation} • ${formatTimestampId(sheetArticle.createdAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                AiSummarySection(
                    state = summaryState,
                    onSummarizeClick = { onSummarizeArticle(sheetArticle) }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = sheetArticle.summary,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = sheetArticle.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun LiveHeroCard(
    broadcast: LiveBroadcast,
    onWatchClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onWatchClick() }
            .testTag("live_hero_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NiasNavy900),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_live_studio),
                contentDescription = broadcast.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                NiasNavy900.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LivePulseBadge(
                    label = if (broadcast.status == "LIVE") "LIVE ON AIR" else BroadcastStatus.safeValueOf(broadcast.status).label.uppercase()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Visibility,
                            contentDescription = "Penonton",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${broadcast.viewerCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = broadcast.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${broadcast.hostName} • ${broadcast.location}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD5E1ED)
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onWatchClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NewsCrimson600),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tonton Live Berita")
                }
            }
        }
    }
}

@Composable
private fun HeadlineArticleCard(
    article: NewsArticle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("headline_article_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Image(
                    painter = painterResource(resolveArticleImage(article.imageKey)),
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (article.status == "BREAKING") {
                        LivePulseBadge(label = "BREAKING")
                    }
                    Surface(
                        color = NiasNavy900.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = NewsCategory.safeValueOf(article.category).label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${article.publishedLocation} • ${article.authorName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Visibility,
                            contentDescription = "Dilihat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${article.views}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactArticleCard(
    article: NewsArticle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(resolveArticleImage(article.imageKey)),
                contentDescription = article.title,
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = NewsCategory.safeValueOf(article.category).label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${article.publishedLocation} • ${article.views}x dibaca",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

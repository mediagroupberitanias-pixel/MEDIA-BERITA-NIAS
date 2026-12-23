package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.MediaGroupRepository
import com.example.data.UiState
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EmployeePortalScreen
import com.example.ui.screens.PublicPortalScreen
import com.example.ui.screens.RecruitmentWebViewScreen
import com.example.viewmodel.MediaGroupViewModel
import com.example.viewmodel.NewsroomAiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class PortalTab(
    val routeKey: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PUBLIC("public", "Publik", Icons.Rounded.Newspaper, Icons.Outlined.Newspaper),
    LIVE("live", "Live", Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
    EMPLOYEE("employee", "Karyawan", Icons.Rounded.Badge, Icons.Outlined.Badge),
    ADMIN("admin", "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
    RECRUITMENT("recruitment", "Karir", Icons.Rounded.Work, Icons.Outlined.WorkOutline)
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var showPreAuthRecruitment by remember { mutableStateOf(false) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        if (showPreAuthRecruitment) {
            RecruitmentWebViewScreen(
                isSignedIn = false,
                prefillName = "",
                prefillEmail = "",
                onBack = { showPreAuthRecruitment = false },
                onSubmitApplication = { _, _, _, _, _, _, _, _ -> },
                onRequireAuth = { showPreAuthRecruitment = false }
            )
        } else {
            AuthScreen(
                onAuthSuccess = { currentUser = auth.currentUser },
                onOpenRecruitmentPreview = { showPreAuthRecruitment = true }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedMediaGroupShell(
                user = user,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedMediaGroupShell(
    user: FirebaseUser,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: MediaGroupViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MediaGroupViewModel(
                    repository = MediaGroupRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Pengguna Nias",
                    emailVerified = user.isEmailVerified
                )
            }
        }
    )

    val userProfileState by vm.userProfile.collectAsStateWithLifecycle()
    val ownEmployeeState by vm.ownEmployeeRecord.collectAsStateWithLifecycle()
    val publicNewsState by vm.publicNews.collectAsStateWithLifecycle()
    val myArticlesState by vm.myArticles.collectAsStateWithLifecycle()
    val adminAllNewsState by vm.adminAllNews.collectAsStateWithLifecycle()
    val liveBroadcastsState by vm.liveBroadcasts.collectAsStateWithLifecycle()
    val portalMenusState by vm.portalMenus.collectAsStateWithLifecycle()
    val systemConfigState by vm.systemConfig.collectAsStateWithLifecycle()
    val myAttendanceState by vm.myAttendance.collectAsStateWithLifecycle()
    val adminAttendanceState by vm.adminAllAttendance.collectAsStateWithLifecycle()
    val adminApplicationsState by vm.adminAllApplications.collectAsStateWithLifecycle()
    val adminEmployeesState by vm.adminAllEmployees.collectAsStateWithLifecycle()
    val aiVm: NewsroomAiViewModel = viewModel(key = "ai_${user.uid}")
    val aiSummaryState by aiVm.summaryState.collectAsStateWithLifecycle()
    val aiDraftState by aiVm.draftState.collectAsStateWithLifecycle()
    val aiTickerState by aiVm.tickerState.collectAsStateWithLifecycle()

    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    val profile = (userProfileState as? UiState.Success)?.data
    val empRecord = (ownEmployeeState as? UiState.Success)?.data
    val systemConfig = (systemConfigState as? UiState.Success)?.data
    val role = vm.effectiveRole(profile, empRecord)

    var activeTab by remember { mutableStateOf(PortalTab.PUBLIC) }

    if (activeTab != PortalTab.PUBLIC) {
        BackHandler { activeTab = PortalTab.PUBLIC }
    }

    fun navigateByRouteKey(routeKey: String) {
        activeTab = when (routeKey) {
            "live" -> PortalTab.LIVE
            "employee", "employee_attendance", "employee_news" -> PortalTab.EMPLOYEE
            "admin", "admin_config", "admin_recruitment" -> PortalTab.ADMIN
            "recruitment" -> PortalTab.RECRUITMENT
            else -> PortalTab.PUBLIC
        }
    }

    if (activeTab == PortalTab.RECRUITMENT) {
        RecruitmentWebViewScreen(
            isSignedIn = true,
            prefillName = vm.userDisplayName,
            prefillEmail = vm.userEmail,
            onBack = { activeTab = PortalTab.PUBLIC },
            onSubmitApplication = { fullName, email, phone, division, education, experience, portfolioUrl, motivation ->
                vm.submitApplication(fullName, email, phone, division, education, experience, portfolioUrl, motivation)
            },
            onRequireAuth = {}
        )
        return
    }

    val navTabs = listOf(PortalTab.PUBLIC, PortalTab.LIVE, PortalTab.EMPLOYEE, PortalTab.ADMIN, PortalTab.RECRUITMENT)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                modifier = Modifier.testTag("nav_${tab.routeKey}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        PortalTab.PUBLIC -> PublicPortalScreen(
                            newsState = publicNewsState,
                            liveState = liveBroadcastsState,
                            menusState = portalMenusState,
                            systemConfig = systemConfig,
                            role = role,
                            liveFocusOnly = false,
                            onNavigateRoute = ::navigateByRouteKey,
                            onArticleOpened = { vm.incrementArticleViews(it.id) },
                            onWatchLive = { vm.incrementBroadcastViewer(it.id) },
                            summaryState = aiSummaryState,
                            onSummarizeArticle = { article ->
                                aiVm.summarizeArticle(article.title, article.body)
                            },
                            onResetSummary = aiVm::resetSummary,
                            onSeedRequested = if (vm.isVerifiedAdmin) { { vm.seedInitialData() } } else null
                        )

                        PortalTab.LIVE -> PublicPortalScreen(
                            newsState = publicNewsState,
                            liveState = liveBroadcastsState,
                            menusState = portalMenusState,
                            systemConfig = systemConfig,
                            role = role,
                            liveFocusOnly = true,
                            onNavigateRoute = ::navigateByRouteKey,
                            onArticleOpened = { vm.incrementArticleViews(it.id) },
                            onWatchLive = { vm.incrementBroadcastViewer(it.id) },
                            summaryState = aiSummaryState,
                            onSummarizeArticle = { article ->
                                aiVm.summarizeArticle(article.title, article.body)
                            },
                            onResetSummary = aiVm::resetSummary,
                            onSeedRequested = if (vm.isVerifiedAdmin) { { vm.seedInitialData() } } else null
                        )

                        PortalTab.EMPLOYEE -> EmployeePortalScreen(
                            userEmail = vm.userEmail,
                            userName = vm.userDisplayName,
                            userId = vm.currentUserId,
                            role = role,
                            myArticlesState = myArticlesState,
                            allNewsAdminState = adminAllNewsState,
                            liveState = liveBroadcastsState,
                            menusState = portalMenusState,
                            attendanceState = myAttendanceState,
                            systemConfig = systemConfig,
                            onSaveArticle = vm::saveArticle,
                            onDeleteArticle = vm::deleteArticle,
                            onSaveBroadcast = vm::saveBroadcast,
                            onSaveMenu = vm::savePortalMenu,
                            onUpdateTicker = vm::updateTickerStaff,
                            onRecordAttendance = vm::recordAttendance,
                            onOpenRecruitmentForm = { activeTab = PortalTab.RECRUITMENT },
                            draftState = aiDraftState,
                            tickerAiState = aiTickerState,
                            onGenerateDraft = aiVm::generateArticleDraft,
                            onResetDraft = aiVm::resetDraft,
                            onGenerateTicker = aiVm::generateBreakingTicker,
                            onSignOut = {
                                signOutUser(credentialManager, scope, onSignedOut)
                            }
                        )

                        PortalTab.ADMIN -> AdminPortalScreen(
                            role = role,
                            adminEmail = vm.userEmail,
                            systemConfig = systemConfig,
                            newsState = adminAllNewsState,
                            menusState = portalMenusState,
                            employeesState = adminEmployeesState,
                            applicationsState = adminApplicationsState,
                            attendanceState = adminAttendanceState,
                            onSaveSystemConfig = vm::saveSystemConfigAdmin,
                            onSaveMenu = vm::savePortalMenu,
                            onDeleteMenu = vm::deletePortalMenu,
                            onSaveEmployee = vm::saveEmployee,
                            onRemoveEmployee = vm::removeEmployee,
                            onReviewApplication = vm::reviewApplication,
                            onOpenRecruitmentHtml = { activeTab = PortalTab.RECRUITMENT },
                            onSeedInitialData = vm::seedInitialData
                        )

                        PortalTab.RECRUITMENT -> Unit
                    }
                }
            }
        }
    }
}

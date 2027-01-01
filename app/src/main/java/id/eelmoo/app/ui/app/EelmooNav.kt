package id.eelmoo.app.ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.academic.AcademicHistoryRoute
import id.eelmoo.app.ui.academic.AcademicRoute
import id.eelmoo.app.ui.announcements.AnnouncementDetailDialog
import id.eelmoo.app.ui.announcements.AnnouncementBanner
import id.eelmoo.app.ui.announcements.AnnouncementDialog
import id.eelmoo.app.ui.announcements.AnnouncementUiState
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.FeedbackHost
import id.eelmoo.app.ui.components.OfflineBanner
import id.eelmoo.app.ui.home.BerandaRoute
import id.eelmoo.app.ui.krs.KrsImportRoute
import id.eelmoo.app.ui.legal.LegalDocument
import id.eelmoo.app.ui.legal.LegalScreen
import id.eelmoo.app.ui.legal.legalDocumentFromRoute
import id.eelmoo.app.ui.portal.PortalRequest
import id.eelmoo.app.ui.portal.PortalRoute
import id.eelmoo.app.ui.portal.PortalViewModel
import id.eelmoo.app.ui.portal.PortalWebView
import id.eelmoo.app.ui.profile.ProfileRoute
import id.eelmoo.app.ui.roadmap.RoadmapRoute
import id.eelmoo.app.ui.schedule.ScheduleEditorRoute
import id.eelmoo.app.ui.schedule.SchedulePage
import id.eelmoo.app.ui.schedule.ScheduleRoute
import id.eelmoo.app.ui.schedule.TaskWebViewScreen
import id.eelmoo.app.ui.semester.ArchiveRoute
import id.eelmoo.app.ui.semester.SemesterWizardRoute
import id.eelmoo.app.ui.settings.AboutScreen
import id.eelmoo.app.ui.settings.DeveloperLogScreen
import id.eelmoo.app.ui.settings.SettingsRoute
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.MotionTokens
import id.eelmoo.app.ui.theme.eelmooHardShadow
import id.eelmoo.app.ui.theme.rememberReducedMotion
import java.net.URLDecoder
import java.net.URLEncoder

object EelmooRoutes {
    const val SETTINGS = "pengaturan"
    const val ABOUT = "pengaturan/tentang"
    const val DEVELOPER_LOG = "pengaturan/log-debug"
    const val KRS_IMPORT = "krs-import"
    const val SCHEDULE_EDITOR = "jadwal/edit/{courseId}"
    const val PORTAL_REQUEST = "portal/request/{request}"
    const val PROFILE = "akademik/profil"
    const val ROADMAP = "akademik/roadmap"
    const val ARCHIVE = "akademik/arsip"
    const val ACADEMIC_HISTORY = "akademik/riwayat"
    const val SEMESTER_WIZARD = "semester-baru?target={target}"
    const val TASK_WEBVIEW = "tugas/buka?url={url}&title={title}"

    fun scheduleEditor(courseId: Long?): String = "jadwal/edit/${courseId ?: 0L}"

    fun taskWebView(url: String, title: String): String =
        "tugas/buka?url=${URLEncoder.encode(url, "UTF-8")}&title=${URLEncoder.encode(title, "UTF-8")}"
    fun portalRequest(request: PortalRequest): String = "portal/request/${request.name}"

    fun legal(doc: LegalDocument): String = "legal/${doc.route}"

    fun semesterWizard(target: RolloverTarget?): String =
        "semester-baru?target=${encodeTarget(target)}"

    private fun encodeTarget(target: RolloverTarget?): String {
        if (target == null) return ""
        return URLEncoder.encode("${target.academicYear}|${target.term.name}|${target.number}", "UTF-8")
    }

    fun decodeTarget(raw: String?): RolloverTarget? {
        if (raw.isNullOrBlank()) return null
        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        val parts = decoded.split("|")
        if (parts.size != 3) return null
        val year = parts[0]
        val term = runCatching { Term.valueOf(parts[1]) }.getOrNull() ?: return null
        val number = parts[2].toIntOrNull() ?: return null
        if (!Regex("^\\d{4}/\\d{4}$").matches(year) || number !in 1..14) return null
        return RolloverTarget(year, term, number)
    }
}

private data class Tab(
    val route: String,
    val labelRes: Int,
    val icon: EelmooIcon,
)

private val tabs = listOf(
    Tab(EelmooDestinations.BERANDA, R.string.nav_beranda, EelmooIcon.HOME),
    Tab(EelmooDestinations.JADWAL, R.string.nav_jadwal, EelmooIcon.CALENDAR),
    Tab(EelmooDestinations.PORTAL, R.string.nav_portal, EelmooIcon.PORTAL),
    Tab(EelmooDestinations.AKADEMIK, R.string.nav_akademik, EelmooIcon.ACADEMIC),
)

private fun normalizeDestination(value: String): String =
    tabs.firstOrNull { it.route == value }?.route ?: EelmooDestinations.BERANDA

@Composable
fun EelmooRoot(
    container: AppContainer,
    startDestination: String,
    appState: AppUiState,
    announcementState: AnnouncementUiState = AnnouncementUiState(),
    onDismissAnnouncement: () -> Unit = {},
    onOpenAnnouncementDetail: (String) -> Unit = {},
    onDismissAnnouncementDetail: () -> Unit = {},
    feedbackBus: FeedbackBus = Feedback.bus,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val navController = rememberNavController()
    val initial = rememberSaveable { normalizeDestination(startDestination) }
    var schedulePage by rememberSaveable { mutableStateOf(SchedulePage.KULIAH) }
    LaunchedEffect(startDestination) {
        val target = normalizeDestination(startDestination)
        if (navController.currentDestination != null && navController.currentDestination?.route != target) {
            navController.navigateTopLevel(target)
        }
    }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val reducedMotion = rememberReducedMotion()
    val activeTopLevelRoute = when (currentRoute) {
        EelmooRoutes.PORTAL_REQUEST -> EelmooDestinations.PORTAL
        else -> currentRoute
    }
    val isTopLevel = tabs.any { it.route == activeTopLevelRoute }
    val portalViewModel: PortalViewModel = viewModel(factory = PortalViewModel.factory(container))
    val portalState by portalViewModel.uiState.collectAsStateWithLifecycle()
    val onPortalRoute = currentRoute == EelmooDestinations.PORTAL ||
        currentRoute == EelmooRoutes.PORTAL_REQUEST
    val openPortalRequest: (PortalRequest) -> Unit = { request ->
        portalViewModel.startRequest(request)
        navController.navigate(EelmooRoutes.portalRequest(request))
    }
    LaunchedEffect(portalState.krsReady) {
        if (!portalState.krsReady) return@LaunchedEffect
        portalViewModel.consumeKrsReady()
        if (onPortalRoute) {
            if (currentRoute == EelmooRoutes.PORTAL_REQUEST) {
                navController.navigate(EelmooRoutes.KRS_IMPORT) {
                    popUpTo(EelmooRoutes.PORTAL_REQUEST) { inclusive = true }
                }
            } else {
                navController.navigate(EelmooRoutes.KRS_IMPORT)
            }
        } else {
            feedbackBus.info(
                text = "Hasil impor KRS siap",
                actionLabel = "Buka",
                onAction = { navController.navigate(EelmooRoutes.KRS_IMPORT) },
            )
        }
    }
    LaunchedEffect(portalState.profileReady) {
        if (!portalState.profileReady) return@LaunchedEffect
        val fromProfileShortcut = portalState.request == PortalRequest.PROFILE
        portalViewModel.consumeProfileReady()
        if (onPortalRoute) {
            if (fromProfileShortcut) {
                navController.popBackStack()
            } else if (currentRoute == EelmooRoutes.PORTAL_REQUEST) {
                navController.navigate(EelmooRoutes.PROFILE) {
                    popUpTo(EelmooRoutes.PORTAL_REQUEST) { inclusive = true }
                }
            } else {
                navController.navigate(EelmooRoutes.PROFILE)
            }
        } else {
            feedbackBus.info(
                text = "Data profil SIAMIK siap",
                actionLabel = "Buka",
                onAction = { navController.navigate(EelmooRoutes.PROFILE) },
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            FeedbackHost(
                bus = feedbackBus,
                modifier = if (isTopLevel) Modifier else Modifier.navigationBarsPadding(),
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isTopLevel,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(MotionTokens.FAST_MS, easing = MotionTokens.StandardEasing)) +
                        expandVertically(
                            animationSpec = tween(
                                MotionTokens.STANDARD_MS,
                                easing = MotionTokens.StandardEasing,
                            ),
                            expandFrom = Alignment.Bottom,
                        )
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(MotionTokens.FAST_MS, easing = MotionTokens.ExitEasing)) +
                        shrinkVertically(
                            animationSpec = tween(
                                MotionTokens.FAST_MS,
                                easing = MotionTokens.ExitEasing,
                            ),
                            shrinkTowards = Alignment.Bottom,
                        )
                },
            ) {
                BottomBar(
                    currentRoute = activeTopLevelRoute,
                    schedulePage = schedulePage,
                    onSelect = { route ->
                        if (route == EelmooDestinations.JADWAL &&
                            activeTopLevelRoute == EelmooDestinations.JADWAL
                        ) {
                            schedulePage = if (schedulePage == SchedulePage.KULIAH) {
                                SchedulePage.TUGAS
                            } else {
                                SchedulePage.KULIAH
                            }
                        } else {
                            if (currentRoute == EelmooRoutes.PORTAL_REQUEST) {
                                navController.popBackStack()
                            }
                            if (route == EelmooDestinations.PORTAL) {
                                portalViewModel.showLanding()
                            }
                            navController.navigateTopLevel(route)
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            OfflineBanner(visible = appState.offline)
            if (portalState.isSyncing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = colors.accentFill,
                    trackColor = colors.surface,
                )
            }
            if (currentRoute == EelmooDestinations.BERANDA && announcementState.banner != null) {
                Box(
                    modifier = Modifier.padding(
                        horizontal = design.spacing.screen,
                        vertical = design.spacing.top,
                    ),
                ) {
                    AnnouncementBanner(
                        announcement = announcementState.banner,
                        onStartNewSemester = {
                            navController.navigate(EelmooRoutes.semesterWizard(announcementState.bannerTarget))
                        },
                    )
                }
            }
            NavHost(
                navController = navController,
                startDestination = initial,
                modifier = Modifier.fillMaxWidth().weight(1f),
                enterTransition = {
                    if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(
                            tween(MotionTokens.STANDARD_MS, easing = MotionTokens.StandardEasing),
                        ) + slideInHorizontally(
                            animationSpec = tween(
                                MotionTokens.STANDARD_MS,
                                easing = MotionTokens.StandardEasing,
                            ),
                            initialOffsetX = { width -> width / 10 },
                        )
                    }
                },
                exitTransition = {
                    if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(
                            tween(MotionTokens.FAST_MS, easing = MotionTokens.ExitEasing),
                        ) + slideOutHorizontally(
                            animationSpec = tween(
                                MotionTokens.FAST_MS,
                                easing = MotionTokens.ExitEasing,
                            ),
                            targetOffsetX = { width -> -width / 12 },
                        )
                    }
                },
                popEnterTransition = {
                    if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(
                            tween(MotionTokens.STANDARD_MS, easing = MotionTokens.StandardEasing),
                        ) + slideInHorizontally(
                            animationSpec = tween(
                                MotionTokens.STANDARD_MS,
                                easing = MotionTokens.StandardEasing,
                            ),
                            initialOffsetX = { width -> -width / 10 },
                        )
                    }
                },
                popExitTransition = {
                    if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(
                            tween(MotionTokens.FAST_MS, easing = MotionTokens.ExitEasing),
                        ) + slideOutHorizontally(
                            animationSpec = tween(
                                MotionTokens.FAST_MS,
                                easing = MotionTokens.ExitEasing,
                            ),
                            targetOffsetX = { width -> width / 12 },
                        )
                    }
                },
            ) {
                composable(EelmooDestinations.BERANDA) {
                    BerandaRoute(
                        container = container,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenJadwal = {
                            schedulePage = SchedulePage.KULIAH
                            navController.navigateTopLevel(EelmooDestinations.JADWAL)
                        },
                        onOpenTasks = {
                            schedulePage = SchedulePage.TUGAS
                            navController.navigateTopLevel(EelmooDestinations.JADWAL)
                        },
                        onOpenTaskUrl = { url, title ->
                            navController.navigate(EelmooRoutes.taskWebView(url, title))
                        },
                        onOpenAkademik = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                        onOpenPortal = { navController.navigateTopLevel(EelmooDestinations.PORTAL) },
                        onOpenAnnouncement = onOpenAnnouncementDetail,
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                    )
                }
                composable(EelmooDestinations.JADWAL) {
                    ScheduleRoute(
                        container = container,
                        page = schedulePage,
                        onPageChange = { schedulePage = it },
                        onOpenEditor = { courseId ->
                            navController.navigate(EelmooRoutes.scheduleEditor(courseId))
                        },
                        onImportKrs = {
                            openPortalRequest(PortalRequest.KRS)
                        },
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                        onOpenTask = { url, title ->
                            navController.navigate(
                                EelmooRoutes.taskWebView(
                                    url ?: "https://ilmu2.upnjatim.ac.id/my/courses.php",
                                    title,
                                ),
                            )
                        },
                    )
                }
                composable(EelmooDestinations.PORTAL) {
                    PortalRoute(
                        viewModel = portalViewModel,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenWizard = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                    )
                }
                composable(EelmooRoutes.PORTAL_REQUEST) {
                    PortalRoute(
                        viewModel = portalViewModel,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenWizard = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                    )
                }
                composable(EelmooDestinations.AKADEMIK) {
                    AcademicRoute(
                        container = container,
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                        onOpenRoadmap = { navController.navigate(EelmooRoutes.ROADMAP) },
                        onStartNewSemester = { navController.navigate(EelmooRoutes.semesterWizard(null)) },
                        onOpenArchive = { navController.navigate(EelmooRoutes.ARCHIVE) },
                        onImportKrs = { navController.navigate(EelmooRoutes.KRS_IMPORT) },
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenHistory = { navController.navigate(EelmooRoutes.ACADEMIC_HISTORY) },
                    )
                }
                composable(EelmooRoutes.ACADEMIC_HISTORY) {
                    AcademicHistoryRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onSyncSiamik = {
                            openPortalRequest(PortalRequest.SYNC_SIAMIK)
                        },
                    )
                }
                composable(EelmooRoutes.PROFILE) {
                    ProfileRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onFetchFromSiamik = {
                            openPortalRequest(PortalRequest.PROFILE)
                        },
                    )
                }
                composable(EelmooRoutes.ROADMAP) {
                    RoadmapRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { navController.navigate(EelmooRoutes.PROFILE) },
                    )
                }
                composable(EelmooRoutes.ARCHIVE) {
                    ArchiveRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = EelmooRoutes.SEMESTER_WIZARD,
                    arguments = listOf(
                        navArgument("target") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val target = EelmooRoutes.decodeTarget(entry.arguments?.getString("target"))
                    SemesterWizardRoute(
                        container = container,
                        initialTarget = target,
                        onBack = { navController.popBackStack() },
                        onOpenImportKrs = {
                            openPortalRequest(PortalRequest.KRS)
                        },
                        onSyncIlmu2 = {
                            openPortalRequest(PortalRequest.SYNC)
                        },
                    )
                }
                composable(EelmooRoutes.SETTINGS) {
                    SettingsRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenDebugLog = { navController.navigate(EelmooRoutes.DEVELOPER_LOG) },
                        onOpenAbout = { navController.navigate(EelmooRoutes.ABOUT) },
                    )
                }
                composable(EelmooRoutes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(EelmooRoutes.DEVELOPER_LOG) {
                    DeveloperLogScreen(onBack = { navController.popBackStack() })
                }
                composable(EelmooDestinations.LEGAL) { entry ->
                    val document = legalDocumentFromRoute(entry.arguments?.getString("doc"))
                        ?: LegalDocument.PRIVACY_POLICY
                    LegalScreen(
                        document = document,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(EelmooRoutes.KRS_IMPORT) {
                    KrsImportRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenSiamik = {
                            openPortalRequest(PortalRequest.KRS)
                        },
                    )
                }
                composable(
                    route = EelmooRoutes.TASK_WEBVIEW,
                    arguments = listOf(
                        navArgument("url") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("title") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val rawUrl = entry.arguments?.getString("url").orEmpty()
                    val url = runCatching { URLDecoder.decode(rawUrl, "UTF-8") }.getOrDefault(rawUrl)
                    val rawTitle = entry.arguments?.getString("title").orEmpty()
                    val title = runCatching { URLDecoder.decode(rawTitle, "UTF-8") }.getOrDefault(rawTitle)
                    TaskWebViewScreen(
                        url = url.ifBlank { "https://ilmu2.upnjatim.ac.id/my/courses.php" },
                        title = title.ifBlank { "Ilmu 2" },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(EelmooRoutes.SCHEDULE_EDITOR) { entry ->
                    val courseId = entry.arguments?.getString("courseId")?.toLongOrNull()?.takeIf { it > 0 }
                    ScheduleEditorRoute(
                        container = container,
                        courseId = courseId,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            if (portalState.isSyncing && !portalState.showWebView) {
                // Hidden WebView keeps background sync alive across tab switches.
                Box(modifier = Modifier.size(1.dp)) {
                    PortalWebView(
                        url = portalState.startUrl,
                        urlToken = portalState.urlToken,
                        reloadSignal = portalState.reloadSignal,
                        tab = portalState.tab,
                        request = portalState.request,
                        onPayload = portalViewModel::onPayload,
                        onPageVisited = portalViewModel::onPageVisited,
                        onWebError = portalViewModel::onWebError,
                        autofillScriptFor = portalViewModel::autofillScriptFor,
                        autofillEnabled = portalState.autofillEnabled,
                        modifier = Modifier.size(1.dp),
                    )
                }
            }
        }
    }

    announcementState.rolloverPopup?.let { announcement ->
        AnnouncementDialog(
            announcement = announcement,
            onStartNewSemester = {
                navController.navigate(EelmooRoutes.semesterWizard(announcementState.rolloverTarget))
            },
            onLater = onDismissAnnouncement,
        )
    }
    announcementState.detail?.let { announcement ->
        AnnouncementDetailDialog(
            announcement = announcement,
            onDismiss = onDismissAnnouncementDetail,
        )
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(
    currentRoute: String?,
    schedulePage: SchedulePage,
    onSelect: (String) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Column(modifier = Modifier.background(colors.surface)) {
        HorizontalDivider(
            color = colors.navLine,
            thickness = if (design.isNeo) design.border.width else 1.dp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .then(
                    if (design.isNeo) {
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    } else {
                        Modifier.height(EelmooSize.bottomBar)
                    },
                ),
            horizontalArrangement = Arrangement.spacedBy(if (design.isNeo) 8.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val isScheduleTab = tab.route == EelmooDestinations.JADWAL
                val rawLabel = if (isScheduleTab) {
                    stringResource(
                        if (schedulePage == SchedulePage.KULIAH) R.string.nav_jadwal else R.string.nav_tugas,
                    )
                } else {
                    stringResource(tab.labelRes)
                }
                val label = rawLabel
                val shape = RoundedCornerShape(design.radius.segment)
                val tint = when {
                    selected && design.isNeo -> colors.onAccent
                    selected -> colors.accentText
                    else -> if (design.isNeo) colors.ink else colors.muted
                }
                val itemModifier = Modifier
                    .weight(1f)
                    .then(
                        if (selected && design.isNeo) {
                            Modifier
                                .eelmooHardShadow(design, shape = shape)
                                .clip(shape)
                                .background(colors.segmentActive, shape)
                                .border(design.border.width, design.border.color, shape)
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (design.isNeo) Modifier.height(56.dp) else Modifier.fillMaxHeight(),
                    )
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(tab.route) },
                    )
                    .semantics { contentDescription = label }
                Column(
                    modifier = itemModifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    EelmooIcon(
                        icon = tab.icon,
                        tint = tint,
                        selected = selected,
                    )
                    val shown = if (design.isNeo) label.uppercase(java.util.Locale.ROOT) else label
                    if (isScheduleTab && selected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(top = design.spacing.micro / 2),
                        ) {
                            Text(text = "<", style = design.type.micro, color = tint)
                            Text(text = shown, style = design.type.micro, color = tint)
                            Text(text = ">", style = design.type.micro, color = tint)
                        }
                    } else {
                        Text(
                            text = shown,
                            style = design.type.micro,
                            color = tint,
                            modifier = Modifier.padding(top = design.spacing.micro / 2),
                        )
                    }
                }
            }
        }
    }
}

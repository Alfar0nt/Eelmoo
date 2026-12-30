package id.eelmoo.app.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.eelmoo.app.AppContainer
import id.eelmoo.app.R
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.OfflineBanner
import id.eelmoo.app.ui.home.BerandaRoute
import id.eelmoo.app.ui.krs.KrsImportRoute
import id.eelmoo.app.ui.portal.PortalRequest
import id.eelmoo.app.ui.portal.PortalRoute
import id.eelmoo.app.ui.schedule.ScheduleEditorRoute
import id.eelmoo.app.ui.schedule.ScheduleRoute
import id.eelmoo.app.ui.settings.SettingsRoute
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

object EelmooRoutes {
    const val SETTINGS = "pengaturan"
    const val KRS_IMPORT = "krs-import"
    const val SCHEDULE_EDITOR = "jadwal/edit/{courseId}"
    const val PORTAL_REQUEST = "portal/request/{request}"

    fun scheduleEditor(courseId: Long?): String = "jadwal/edit/${courseId ?: 0L}"
    fun portalRequest(request: PortalRequest): String = "portal/request/${request.name}"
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
) {
    val colors = LocalEelmooColors.current
    val navController = rememberNavController()
    val initial = rememberSaveable { normalizeDestination(startDestination) }
    LaunchedEffect(startDestination) {
        val target = normalizeDestination(startDestination)
        if (navController.currentDestination != null && navController.currentDestination?.route != target) {
            navController.navigateTopLevel(target)
        }
    }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val isTopLevel = tabs.any { it.route == currentRoute }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isTopLevel) {
                BottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route -> navController.navigateTopLevel(route) },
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
            NavHost(
                navController = navController,
                startDestination = initial,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                composable(EelmooDestinations.BERANDA) {
                    BerandaRoute(
                        container = container,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenJadwal = { navController.navigateTopLevel(EelmooDestinations.JADWAL) },
                        onOpenAkademik = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                    )
                }
                composable(EelmooDestinations.JADWAL) {
                    ScheduleRoute(
                        container = container,
                        onOpenEditor = { courseId ->
                            navController.navigate(EelmooRoutes.scheduleEditor(courseId))
                        },
                        onImportKrs = { navController.navigate(EelmooRoutes.KRS_IMPORT) },
                    )
                }
                composable(EelmooDestinations.PORTAL) {
                    PortalRoute(
                        container = container,
                        initialRequest = PortalRequest.NONE,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenWizard = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                        onKrsReady = { navController.navigate(EelmooRoutes.KRS_IMPORT) },
                        onProfileReady = {},
                    )
                }
                composable(EelmooRoutes.PORTAL_REQUEST) { entry ->
                    val request = entry.arguments?.getString("request")
                        ?.let { name -> PortalRequest.entries.firstOrNull { it.name == name } }
                        ?: PortalRequest.NONE
                    PortalRoute(
                        container = container,
                        initialRequest = request,
                        onOpenSettings = { navController.navigate(EelmooRoutes.SETTINGS) },
                        onOpenWizard = { navController.navigateTopLevel(EelmooDestinations.AKADEMIK) },
                        onKrsReady = { navController.navigate(EelmooRoutes.KRS_IMPORT) },
                        onProfileReady = { navController.popBackStack() },
                    )
                }
                composable(EelmooDestinations.AKADEMIK) {
                    PlaceholderScreen(
                        title = stringResource(R.string.akademik_title),
                        body = stringResource(R.string.akademik_placeholder),
                    )
                }
                composable(EelmooRoutes.SETTINGS) {
                    SettingsRoute(container = container, onBack = { navController.popBackStack() })
                }
                composable(EelmooRoutes.KRS_IMPORT) {
                    KrsImportRoute(
                        container = container,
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
        }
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
    onSelect: (String) -> Unit,
) {
    val colors = LocalEelmooColors.current
    Column {
        HorizontalDivider(color = colors.navLine, thickness = 1.dp)
        NavigationBar(
            containerColor = colors.surface,
            tonalElevation = 0.dp,
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val label = stringResource(tab.labelRes)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab.route) },
                    icon = {
                        EelmooIcon(
                            icon = tab.icon,
                            tint = if (selected) colors.accent else colors.muted,
                            selected = selected,
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = EelmooType.micro,
                            color = if (selected) colors.accent else colors.muted,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = colors.muted,
                        unselectedTextColor = colors.muted,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, body: String) {
    val colors = LocalEelmooColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EelmooLargeTitle(title = title)
        EelmooCard {
            Text(text = body, style = EelmooType.body, color = colors.muted)
        }
    }
}

package id.eelmoo.app.ui.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.ui.announcements.AnnouncementViewModel
import id.eelmoo.app.ui.components.LocalFeedbackBus
import id.eelmoo.app.ui.legal.LegalDocument
import id.eelmoo.app.ui.legal.LegalScreen
import id.eelmoo.app.ui.legal.legalDocumentFromRoute
import id.eelmoo.app.ui.onboarding.OnboardingScreen
import id.eelmoo.app.ui.theme.EelmooTheme
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.updates.UpdateDialog
import id.eelmoo.app.ui.updates.UpdateViewModel

@Composable
fun EelmooApp(
    container: AppContainer,
    startDestination: String = EelmooDestinations.BERANDA,
) {
    val context = LocalContext.current
    val viewModel: AppViewModel = viewModel(factory = AppViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val announcementViewModel: AnnouncementViewModel = viewModel(
        factory = AnnouncementViewModel.factory(container),
    )
    val announcementState by announcementViewModel.uiState.collectAsStateWithLifecycle()
    val updateViewModel: UpdateViewModel = viewModel(
        factory = UpdateViewModel.factory(container) { url ->
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        },
    )
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    var openLegal by rememberSaveable { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalFeedbackBus provides Feedback.bus) {
        EelmooTheme(
            style = state.visualStyle,
            mode = state.themeMode,
            dynamicColor = state.dynamicColor,
        ) {
            when {
                !state.onboardingResolved -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LocalEelmooDesign.current.colors.background),
                )
                !state.onboardingSeen || !state.legalAccepted -> {
                    Box(Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            onFinish = {
                                openLegal = null
                                viewModel.completeOnboarding()
                            },
                            onOpenLegal = { openLegal = it.route },
                            startAtLegal = state.onboardingSeen,
                        )
                        val legalDocument = legalDocumentFromRoute(openLegal)
                        if (legalDocument != null) {
                            BackHandler { openLegal = null }
                            LegalScreen(
                                document = legalDocument,
                                onBack = { openLegal = null },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(LocalEelmooDesign.current.colors.background)
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .pointerInput(Unit) { detectTapGestures { } },
                            )
                        }
                    }
                }
                else -> {
                    EelmooRoot(
                        container = container,
                        startDestination = startDestination,
                        appState = state,
                        announcementState = announcementState,
                        onDismissAnnouncement = announcementViewModel::dismissRollover,
                        onOpenAnnouncementDetail = announcementViewModel::openDetail,
                        onDismissAnnouncementDetail = announcementViewModel::dismissDetail,
                        feedbackBus = Feedback.bus,
                    )
                    UpdateDialog(
                        state = updateState,
                        onDismiss = updateViewModel::dismiss,
                        onOpen = updateViewModel::openUpdate,
                    )
                }
            }
        }
    }
}

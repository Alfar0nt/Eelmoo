package id.eelmoo.app.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.ui.theme.EelmooTheme

@Composable
fun EelmooApp(
    container: AppContainer,
    startDestination: String = EelmooDestinations.BERANDA,
) {
    val viewModel: AppViewModel = viewModel(factory = AppViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    EelmooTheme(mode = state.themeMode, dynamicColor = state.dynamicColor) {
        EelmooRoot(
            container = container,
            startDestination = startDestination,
            appState = state,
        )
    }
}

package id.eelmoo.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.core.feedback.FeedbackTone
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import kotlinx.coroutines.flow.collectLatest

val LocalFeedbackBus = staticCompositionLocalOf { Feedback.bus }

/**
 * Root snackbar host. Only one snackbar is active; a newer emission replaces it.
 * Success/info use short auto-dismiss; errors stay longer with a dismiss icon and
 * optional retry action.
 */
@Composable
fun FeedbackHost(
    modifier: Modifier = Modifier,
    bus: FeedbackBus = LocalFeedbackBus.current,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val hostState = remember { SnackbarHostState() }
    var activeTone by remember { mutableStateOf(FeedbackTone.INFO) }
    val shape = RoundedCornerShape(design.radius.button)

    LaunchedEffect(bus) {
        bus.messages.collectLatest { message ->
            activeTone = message.tone
            val result = hostState.showSnackbar(
                message = message.text,
                actionLabel = message.action?.label,
                withDismissAction = message.isError,
                duration = if (message.isError) {
                    SnackbarDuration.Long
                } else {
                    SnackbarDuration.Short
                },
            )
            if (result == SnackbarResult.ActionPerformed) {
                message.action?.onClick?.invoke()
            }
        }
    }

    SnackbarHost(
        hostState = hostState,
        modifier = modifier.padding(horizontal = design.spacing.screen),
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = shape,
            modifier = if (design.border.width.value > 0f) {
                Modifier.border(design.border.width, design.border.color, shape)
            } else {
                Modifier
            },
            containerColor = colors.elevated,
            contentColor = colors.ink,
            actionColor = if (activeTone == FeedbackTone.ERROR) colors.errorInk else colors.accentText,
            dismissActionContentColor = colors.muted,
        )
    }
}

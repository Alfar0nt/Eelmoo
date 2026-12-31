package id.eelmoo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.core.feedback.FeedbackBus
import id.eelmoo.app.core.feedback.FeedbackMessage
import id.eelmoo.app.core.feedback.FeedbackTone
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.eelmooHardShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

val LocalFeedbackBus = staticCompositionLocalOf { Feedback.bus }

/**
 * Root toast host. Only one toast is active; a newer emission replaces it.
 * Styled from the active design tokens (accent fill for success/info, error fill
 * for errors) and lifted above the bottom navigation bar.
 */
@Composable
fun FeedbackHost(
    modifier: Modifier = Modifier,
    bus: FeedbackBus = LocalFeedbackBus.current,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val shape = RoundedCornerShape(design.radius.button)
    var current by remember { mutableStateOf<FeedbackMessage?>(null) }

    LaunchedEffect(bus) {
        bus.messages.collectLatest { message ->
            current = message
            val duration = if (message.action != null) {
                maxOf(message.autoDismissMillis, 4_500L)
            } else {
                message.autoDismissMillis
            }
            delay(duration)
            if (current?.id == message.id) current = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = design.spacing.screen, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
        ) {
            val message = current ?: return@AnimatedVisibility
            val container = when (message.tone) {
                FeedbackTone.ERROR -> colors.error
                FeedbackTone.SUCCESS, FeedbackTone.INFO -> colors.accentFill
            }
            val content = when (message.tone) {
                FeedbackTone.ERROR -> colors.onStatus
                FeedbackTone.SUCCESS, FeedbackTone.INFO -> colors.onAccent
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .eelmooHardShadow(design, shape = shape)
                    .clip(shape)
                    .background(container, shape)
                    .then(
                        if (design.border.width > 0.dp) {
                            Modifier.border(design.border.width, design.border.color, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = design.spacing.cardPadding, vertical = design.spacing.row),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
            ) {
                Text(
                    text = message.text,
                    style = design.type.calloutMedium,
                    color = content,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val action = message.action
                if (action != null) {
                    Text(
                        text = if (design.isNeo) action.label.uppercase(java.util.Locale.ROOT) else action.label,
                        style = design.type.micro,
                        color = content,
                        modifier = Modifier
                            .clip(RoundedCornerShape(design.radius.segment))
                            .clickable {
                                current = null
                                action.onClick()
                            }
                            .padding(horizontal = design.spacing.tight, vertical = design.spacing.micro),
                    )
                } else if (message.isError) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { current = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        EelmooIcon(
                            icon = EelmooIcon.CLOSE,
                            tint = content,
                            contentDescription = "Tutup notifikasi",
                        )
                    }
                }
            }
        }
    }
}

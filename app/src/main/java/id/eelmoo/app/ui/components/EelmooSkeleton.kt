package id.eelmoo.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
private fun rememberSkeletonAlpha(): Float {
    val reduceMotion = remember { !ValueAnimator.areAnimatorsEnabled() }
    if (reduceMotion) return 0.35f
    val transition = rememberInfiniteTransition(label = "eelmoo-skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eelmoo-skeleton-alpha",
    )
    return alpha
}

/** Single placeholder block; callers supply size/shape for their layout. */
@Composable
fun EelmooSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
) {
    val design = LocalEelmooDesign.current
    val resolvedShape = shape ?: RoundedCornerShape(design.radius.segment)
    val alpha = rememberSkeletonAlpha()
    Box(
        modifier = modifier.background(
            color = design.colors.separator.copy(alpha = alpha),
            shape = resolvedShape,
        ),
    )
}

/**
 * List of placeholder slots. Each item gets a caller-provided placeholder slot; the
 * container exposes one accessibility label and hides individual placeholder blocks.
 */
@Composable
fun EelmooSkeletonList(
    modifier: Modifier = Modifier,
    label: String? = null,
    itemCount: Int = 3,
    itemSpacing: Dp? = null,
    itemContent: @Composable (index: Int) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val resolvedLabel = label ?: stringResource(R.string.loading_skeleton)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = resolvedLabel },
        verticalArrangement = Arrangement.spacedBy(itemSpacing ?: design.spacing.contentGap),
    ) {
        repeat(itemCount.coerceAtLeast(0)) { index -> itemContent(index) }
    }
}

/** Non-interactive placeholder overlay for a loading WebView page. */
@Composable
fun EelmooWebViewSkeleton(
    visible: Boolean,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    if (!visible) return
    val design = LocalEelmooDesign.current
    val resolvedLabel = label ?: stringResource(R.string.loading_webview_skeleton)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(design.colors.background)
            .clearAndSetSemantics { contentDescription = resolvedLabel },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(design.spacing.screen),
            verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
        ) {
            EelmooSkeleton(
                modifier = Modifier.fillMaxWidth(0.55f).height(28.dp),
                shape = RoundedCornerShape(design.radius.segment),
            )
            EelmooSkeleton(
                modifier = Modifier.fillMaxWidth().height(96.dp),
                shape = RoundedCornerShape(design.radius.card),
            )
            repeat(3) {
                EelmooSkeleton(
                    modifier = Modifier.fillMaxWidth().height(20.dp),
                    shape = RoundedCornerShape(design.radius.segment),
                )
            }
            Text(
                text = resolvedLabel,
                style = design.type.subhead,
                color = design.colors.muted,
                modifier = Modifier.padding(top = design.spacing.micro),
            )
        }
    }
}

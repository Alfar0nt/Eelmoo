package id.eelmoo.app.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Shared motion contract for navigation/screen transitions. Keep call sites in sync
 * with MotionTokens so bottom-bar visibility and NavHost content move together.
 */
object MotionTokens {
    const val FAST_MS = 140
    const val STANDARD_MS = 220
    const val SLOW_MS = 300
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val ExitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

fun isReducedMotion(): Boolean = !ValueAnimator.areAnimatorsEnabled()

@Composable
fun rememberReducedMotion(): Boolean = remember { isReducedMotion() }

package id.eelmoo.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * Shared async loading contract. Screens expose these three booleans so skeleton
 * rendering never covers usable cached/offline content.
 */
data class LoadingState(
    val isInitialLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val hasCachedContent: Boolean = false,
) {
    val shouldShowSkeleton: Boolean get() = isInitialLoading && !isRefreshing && !hasCachedContent

    fun loaded(hasContent: Boolean): LoadingState = copy(
        isInitialLoading = false,
        isRefreshing = false,
        hasCachedContent = hasContent,
    )
}

/** Delay skeleton visibility ~150ms so fast local Room/DataStore emissions do not flash. */
@Composable
fun rememberSkeletonVisible(loading: LoadingState, delayMillis: Long = 150L): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(loading.shouldShowSkeleton, delayMillis) {
        if (loading.shouldShowSkeleton) {
            delay(delayMillis)
            visible = true
        } else {
            visible = false
        }
    }
    return visible && loading.shouldShowSkeleton
}

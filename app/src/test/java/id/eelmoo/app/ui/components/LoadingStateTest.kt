package id.eelmoo.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadingStateTest {
    @Test
    fun skeletonRequiresInitialLoadAndNoCachedContent() {
        assertTrue(LoadingState(isInitialLoading = true).shouldShowSkeleton)
        assertFalse(LoadingState(isInitialLoading = true, hasCachedContent = true).shouldShowSkeleton)
        assertFalse(LoadingState(isInitialLoading = false).shouldShowSkeleton)
    }

    @Test
    fun refreshAndLoadedStatesNeverShowSkeleton() {
        assertFalse(
            LoadingState(isInitialLoading = true, isRefreshing = true).shouldShowSkeleton,
        )
        assertFalse(LoadingState(isInitialLoading = true).loaded(hasContent = false).shouldShowSkeleton)
        assertFalse(LoadingState(isInitialLoading = true).loaded(hasContent = true).shouldShowSkeleton)
    }
}

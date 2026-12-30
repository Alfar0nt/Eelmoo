package id.eelmoo.app.ui.updates

import id.eelmoo.app.data.dao.AppMetaDao
import id.eelmoo.app.data.entity.AppMetaEntity
import id.eelmoo.app.data.remote.UpdatesDto
import id.eelmoo.app.data.repository.UpdateRepository
import id.eelmoo.app.ui.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class UpdateViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun blockingUpdateIsVisibleAndNotDismissible() = runTest(mainDispatcher.testDispatcher) {
        val repo = UpdateRepository(FakeAppMetaDao())
        repo.save(updates(latest = 5, min = 4))
        val vm = UpdateViewModel(updateRepository = repo, currentVersionCode = 3, openUrl = {})
        advanceUntilIdle()

        assertTrue(vm.uiState.value.visible)
        assertTrue(vm.uiState.value.isBlocking)
        vm.dismiss()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.visible)
    }

    @Test
    fun optionalUpdateCanBeDismissed() = runTest(mainDispatcher.testDispatcher) {
        val repo = UpdateRepository(FakeAppMetaDao())
        repo.save(updates(latest = 5, min = 1))
        val vm = UpdateViewModel(updateRepository = repo, currentVersionCode = 3, openUrl = {})
        advanceUntilIdle()

        assertTrue(vm.uiState.value.visible)
        assertTrue(vm.uiState.value.isOptional)
        vm.dismiss()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.visible)
    }

    @Test
    fun noneUpdateHidesDialog() = runTest(mainDispatcher.testDispatcher) {
        val repo = UpdateRepository(FakeAppMetaDao())
        repo.save(updates(latest = 3, min = 1))
        val vm = UpdateViewModel(updateRepository = repo, currentVersionCode = 3, openUrl = {})
        advanceUntilIdle()

        assertFalse(vm.uiState.value.visible)
    }

    @Test
    fun openInvokesExternalHandlerOnlyWhenTapped() = runTest(mainDispatcher.testDispatcher) {
        val opened = mutableListOf<String>()
        val repo = UpdateRepository(FakeAppMetaDao())
        repo.save(updates(latest = 5, min = 1, apk = "https://example.com/eelmoo.apk"))
        val vm = UpdateViewModel(
            updateRepository = repo,
            currentVersionCode = 3,
            openUrl = { opened += it },
        )
        advanceUntilIdle()

        assertTrue(opened.isEmpty())
        vm.openUpdate()
        advanceUntilIdle()

        assertEquals(listOf("https://example.com/eelmoo.apk"), opened)
    }

    @Test
    fun openRejectsNonHttpsUrl() = runTest(mainDispatcher.testDispatcher) {
        val opened = mutableListOf<String>()
        val repo = UpdateRepository(FakeAppMetaDao())
        repo.save(updates(latest = 5, min = 1, apk = "http://example.com/eelmoo.apk"))
        val vm = UpdateViewModel(
            updateRepository = repo,
            currentVersionCode = 3,
            openUrl = { opened += it },
        )
        advanceUntilIdle()

        vm.openUpdate()
        advanceUntilIdle()

        assertTrue(opened.isEmpty())
    }

    private fun updates(latest: Int, min: Int, apk: String = "https://example.com/eelmoo.apk") = UpdatesDto(
        latestVersionCode = latest,
        latestVersionName = "1.0.0",
        minSupportedVersionCode = min,
        apkUrl = apk,
        changelogId = "changelog-1",
    )
}

private class FakeAppMetaDao : AppMetaDao {
    private val data = MutableStateFlow<Map<String, String>>(emptyMap())
    override suspend fun get(key: String): String? = data.value[key]
    override fun observe(key: String): Flow<String?> = data.map { it[key] }
    override suspend fun upsert(meta: AppMetaEntity) {
        data.value = data.value + (meta.key to meta.value)
    }
}


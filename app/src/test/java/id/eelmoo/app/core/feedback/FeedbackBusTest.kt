package id.eelmoo.app.core.feedback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackBusTest {
    @Test
    fun successAndInfoUseShortDurationsAndErrorUsesLongDuration() {
        val success = FeedbackMessage(id = 1, text = "Tersimpan", tone = FeedbackTone.SUCCESS)
        val info = FeedbackMessage(id = 2, text = "Info", tone = FeedbackTone.INFO)
        val error = FeedbackMessage(id = 3, text = "Gagal", tone = FeedbackTone.ERROR)

        assertEquals(3_000L, success.autoDismissMillis)
        assertEquals(3_000L, info.autoDismissMillis)
        assertEquals(6_000L, error.autoDismissMillis)
        assertTrue(error.isError)
    }

    @Test
    fun busEmitsSuccessInfoAndErrorWithAction() = runTest {
        val bus = FeedbackBus()
        val received = mutableListOf<FeedbackMessage>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.messages.collect { received += it }
        }

        bus.success("Profil tersimpan")
        bus.info("Memuat data")
        var retried = false
        bus.error("Gagal menyimpan", retryLabel = "Coba lagi", onRetry = { retried = true })
        bus.error("Gagal tanpa retry")
        advanceUntilIdle()

        assertEquals(4, received.size)
        assertEquals(FeedbackTone.SUCCESS, received[0].tone)
        assertEquals("Profil tersimpan", received[0].text)
        assertNull(received[0].action)
        assertEquals(FeedbackTone.INFO, received[1].tone)
        assertEquals(FeedbackTone.ERROR, received[2].tone)
        assertEquals("Coba lagi", received[2].action?.label)
        received[2].action?.onClick?.invoke()
        assertTrue(retried)
        assertNull(received[3].action)
        job.cancel()
    }

    @Test
    fun errorWithoutRetryHasNoAction() = runTest {
        val bus = FeedbackBus()
        val received = mutableListOf<FeedbackMessage>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.messages.collect { received += it }
        }

        bus.error("Jaringan terputus", retryLabel = "Coba lagi")
        advanceUntilIdle()

        assertEquals(1, received.size)
        assertNull(received.single().action)
        job.cancel()
    }
}

package id.eelmoo.app.core.feedback

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class FeedbackTone {
    SUCCESS,
    INFO,
    ERROR,
}

data class FeedbackAction(
    val label: String,
    val onClick: () -> Unit,
)

data class FeedbackMessage(
    val id: Long,
    val text: String,
    val tone: FeedbackTone,
    val action: FeedbackAction? = null,
) {
    val autoDismissMillis: Long
        get() = if (tone == FeedbackTone.ERROR) ERROR_DURATION_MS else DEFAULT_DURATION_MS

    val isError: Boolean
        get() = tone == FeedbackTone.ERROR

    companion object {
        const val DEFAULT_DURATION_MS = 3_000L
        const val ERROR_DURATION_MS = 6_000L
    }
}

/**
 * Shared one-shot feedback contract. Screens and ViewModels emit here; the root
 * FeedbackHost is the only collector and replaces the active snackbar.
 */
class FeedbackBus {
    private val ids = AtomicLong(0)
    private val _messages = MutableSharedFlow<FeedbackMessage>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val messages: SharedFlow<FeedbackMessage> = _messages.asSharedFlow()

    fun success(
        text: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) = emit(text, FeedbackTone.SUCCESS, actionLabel, onAction)

    fun info(
        text: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) = emit(text, FeedbackTone.INFO, actionLabel, onAction)

    fun error(
        text: String,
        retryLabel: String? = null,
        onRetry: (() -> Unit)? = null,
    ) = emit(text, FeedbackTone.ERROR, retryLabel, onRetry)

    private fun emit(
        text: String,
        tone: FeedbackTone,
        actionLabel: String?,
        onAction: (() -> Unit)?,
    ) {
        val action = if (actionLabel != null && onAction != null) {
            FeedbackAction(actionLabel, onAction)
        } else {
            null
        }
        _messages.tryEmit(
            FeedbackMessage(
                id = ids.incrementAndGet(),
                text = text,
                tone = tone,
                action = action,
            ),
        )
    }
}

object Feedback {
    val bus: FeedbackBus = FeedbackBus()
}

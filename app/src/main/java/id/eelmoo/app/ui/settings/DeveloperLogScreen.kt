package id.eelmoo.app.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.eelmoo.app.R
import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.core.debug.DebugLogEntry
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooPushedHeader
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EmptyState
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DeveloperLogScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val entries by DebugLog.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val clipboard = context.getSystemService(ClipboardManager::class.java)

    fun exportText(): String = entries.joinToString("\n") { entry ->
        "${timeFormat.format(entry.timestamp)} [${entry.category}] ${entry.message}"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = design.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            EelmooPushedHeader(
                title = stringResource(R.string.developer_log_title),
                backContentDescription = stringResource(R.string.developer_log_back_desc),
                onBack = onBack,
            )
        }
        if (entries.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EelmooCard {
                    EmptyState(title = stringResource(R.string.developer_log_empty))
                }
            }
        } else {
            item(key = "actions", contentType = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
                ) {
                    EelmooPrimaryButton(
                        text = stringResource(R.string.developer_log_copy),
                        onClick = {
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("Eelmoo debug log", exportText()),
                            )
                            Feedback.bus.success("Log debug disalin")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    EelmooSecondaryButton(
                        text = stringResource(R.string.developer_log_clear),
                        onClick = {
                            DebugLog.clear()
                            Feedback.bus.info("Log debug dibersihkan")
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            itemsIndexed(
                items = entries,
                key = { index, entry -> "${entry.timestamp}-$index" },
                contentType = { _, _ -> "log_entry" },
            ) { _, entry ->
                DebugLogCard(entry = entry, timeFormat = timeFormat)
            }
        }
    }
}

@Composable
private fun DebugLogCard(
    entry: DebugLogEntry,
    timeFormat: SimpleDateFormat,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    EelmooCard(contentPadding = PaddingValues(design.spacing.row)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = design.spacing.micro),
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            Text(
                text = timeFormat.format(entry.timestamp),
                style = design.type.micro,
                color = colors.muted,
            )
            Text(
                text = entry.category,
                style = design.type.micro,
                color = colors.accentInk,
            )
        }
        Text(
            text = entry.message,
            style = design.type.callout,
            color = colors.ink,
        )
    }
}

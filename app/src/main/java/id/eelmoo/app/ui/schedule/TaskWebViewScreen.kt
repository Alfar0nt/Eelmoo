package id.eelmoo.app.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.ui.components.EelmooIcon
import id.eelmoo.app.ui.components.EelmooIconButton
import id.eelmoo.app.ui.portal.PortalRequest
import id.eelmoo.app.ui.portal.PortalWebView
import id.eelmoo.app.ui.theme.LocalEelmooDesign

/** Fullscreen Ilmu 2 WebView for opening a single Moodle task/assignment from Tugas. */
@Composable
fun TaskWebViewScreen(
    url: String,
    title: String,
    onBack: () -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    var reload by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = design.spacing.tight,
                    end = design.spacing.screen,
                    top = design.spacing.tight,
                    bottom = design.spacing.micro,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.micro),
        ) {
            EelmooIconButton(
                icon = EelmooIcon.BACK,
                contentDescription = "Kembali ke Tugas",
                tint = if (design.isNeo) colors.ink else colors.accentInk,
                onClick = onBack,
            )
            Text(
                text = title,
                style = design.type.headline,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            EelmooIconButton(
                icon = EelmooIcon.REFRESH,
                contentDescription = "Muat ulang halaman",
                tint = if (design.isNeo) colors.ink else colors.accentInk,
                onClick = { reload++ },
            )
        }
        PortalWebView(
            url = url,
            urlToken = 0,
            reloadSignal = reload,
            tab = PortalTab.ILMU2,
            request = PortalRequest.NONE,
            onPayload = {},
            onPageVisited = {},
            onWebError = {},
            autofillScriptFor = { _, _ -> null },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

package id.eelmoo.app.ui.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPushedHeader
import id.eelmoo.app.ui.theme.LocalEelmooDesign

@Composable
fun LegalScreen(
    document: LegalDocument,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = design.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            EelmooPushedHeader(
                title = stringResource(legalTitleRes(document)),
                backContentDescription = stringResource(R.string.legal_back_desc),
                eyebrow = stringResource(R.string.legal_eyebrow),
                onBack = onBack,
            )
        }
        item(key = "body", contentType = "section") {
            EelmooCard {
                Text(
                    text = stringResource(legalBodyRes(document)),
                    style = design.type.body,
                    color = colors.ink,
                    modifier = Modifier.padding(design.spacing.micro),
                )
            }
        }
    }
}

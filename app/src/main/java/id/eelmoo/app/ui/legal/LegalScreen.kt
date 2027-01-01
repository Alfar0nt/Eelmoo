package id.eelmoo.app.ui.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(design.screenPadding()),
    ) {
        EelmooPushedHeader(
            title = stringResource(legalTitleRes(document)),
            backContentDescription = stringResource(R.string.legal_back_desc),
            eyebrow = stringResource(R.string.legal_eyebrow),
            onBack = onBack,
        )
        Spacer(Modifier.height(design.spacing.contentGap))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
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

package id.eelmoo.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooPushedHeader
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.SectionHeader
import id.eelmoo.app.ui.theme.LocalEelmooDesign

const val ABOUT_GITHUB_URL = "https://github.com/Alfar0nt/Eelmoo"
const val ABOUT_INSTAGRAM_URL = "https://instagram.com/dhiarharianto"
const val ABOUT_SAWERIA_URL = "https://saweria.co/"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = design.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(design.spacing.contentGap),
    ) {
        item(key = "header", contentType = "header") {
            EelmooPushedHeader(
                title = stringResource(R.string.about_title),
                backContentDescription = stringResource(R.string.about_back_desc),
                eyebrow = stringResource(R.string.settings_section_about),
                onBack = onBack,
            )
        }
        item(key = "story", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.about_story_title))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.about_story_body),
                        style = design.type.body,
                        color = colors.ink,
                    )
                }
            }
        }
        item(key = "creator", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.about_creator_title))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.about_creator_body),
                        style = design.type.headline,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(design.spacing.tight))
                    Text(
                        text = stringResource(R.string.about_support_body),
                        style = design.type.callout,
                        color = colors.muted,
                    )
                }
            }
        }
        item(key = "links", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.about_links_title))
                EelmooCard {
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                        EelmooSecondaryButton(
                            text = stringResource(R.string.about_github),
                            onClick = { uriHandler.openUri(ABOUT_GITHUB_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.about_instagram),
                            onClick = { uriHandler.openUri(ABOUT_INSTAGRAM_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.about_saweria),
                            onClick = { uriHandler.openUri(ABOUT_SAWERIA_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item(key = "license", contentType = "section") {
            Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                SectionHeader(title = stringResource(R.string.about_license_title))
                EelmooCard {
                    Text(
                        text = stringResource(R.string.about_license_body),
                        style = design.type.callout,
                        color = colors.muted,
                    )
                }
            }
        }
    }
}

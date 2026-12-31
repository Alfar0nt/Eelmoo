package id.eelmoo.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EelmooTextButton
import id.eelmoo.app.ui.theme.LocalEelmooDesign

const val EELMOO_REPO_URL = "https://github.com/Alfar0nt/Eelmoo"
const val EELMOO_INSTAGRAM_URL = "https://instagram.com/dhiarharianto"
const val EELMOO_SAWERIA_URL = "https://saweria.co/"
const val ONBOARDING_PAGE_COUNT = 4

/**
 * Four-page first-run welcome. `onError`/persistence live in AppViewModel; this
 * screen only advances pages and reports finish/skip to the caller.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onOpenRepo: ((String) -> Unit)? = null,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val uriHandler = LocalUriHandler.current
    val openUrl = { url: String ->
        if (onOpenRepo != null) onOpenRepo(url) else uriHandler.openUri(url)
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val repoDescription = stringResource(R.string.onboarding_repo_desc)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = design.spacing.screen)
            .padding(top = design.spacing.top, bottom = design.spacing.bottom),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.onboarding_eyebrow),
                style = design.type.micro,
                color = colors.accentText,
            )
            Text(
                text = stringResource(
                    R.string.onboarding_step,
                    page + 1,
                    ONBOARDING_PAGE_COUNT,
                ),
                style = design.type.micro,
                color = colors.muted,
            )
        }
        Spacer(Modifier.height(design.spacing.row))
        EelmooLargeTitle(
            title = stringResource(
                when (page) {
                    0 -> R.string.onboarding_title_welcome
                    1 -> R.string.onboarding_title_features
                    2 -> R.string.onboarding_title_creator
                    else -> R.string.onboarding_title_disclaimer
                },
            ),
            eyebrow = stringResource(R.string.onboarding_eyebrow),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = design.spacing.tight),
            contentAlignment = Alignment.TopStart,
        ) {
            EelmooCard {
                Text(
                    text = stringResource(
                        when (page) {
                            0 -> R.string.onboarding_body_welcome
                            1 -> R.string.onboarding_body_features
                            2 -> R.string.onboarding_body_creator
                            else -> R.string.onboarding_body_disclaimer
                        },
                    ),
                    style = design.type.body,
                    color = colors.ink,
                )
                if (page == 2) {
                    Spacer(Modifier.height(design.spacing.contentGap))
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_repo),
                            onClick = { openUrl(EELMOO_REPO_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = repoDescription },
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_instagram),
                            onClick = { openUrl(EELMOO_INSTAGRAM_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_saweria),
                            onClick = { openUrl(EELMOO_SAWERIA_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (page == 3) {
                    Spacer(Modifier.height(design.spacing.contentGap))
                    Column(verticalArrangement = Arrangement.spacedBy(design.spacing.tight)) {
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_repo),
                            onClick = { openUrl(EELMOO_REPO_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_instagram),
                            onClick = { openUrl(EELMOO_INSTAGRAM_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        EelmooSecondaryButton(
                            text = stringResource(R.string.onboarding_saweria),
                            onClick = { openUrl(EELMOO_SAWERIA_URL) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            if (page < ONBOARDING_PAGE_COUNT - 1) {
                EelmooTextButton(
                    text = stringResource(R.string.onboarding_skip),
                    onClick = onFinish,
                    modifier = Modifier.weight(1f),
                )
                EelmooPrimaryButton(
                    text = stringResource(R.string.onboarding_next),
                    onClick = { page += 1 },
                    modifier = Modifier.weight(1f),
                )
            } else {
                EelmooPrimaryButton(
                    text = stringResource(R.string.onboarding_start),
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

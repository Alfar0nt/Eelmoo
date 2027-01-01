package id.eelmoo.app.ui.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.ui.components.EelmooCard
import id.eelmoo.app.ui.components.EelmooLargeTitle
import id.eelmoo.app.ui.components.EelmooPrimaryButton
import id.eelmoo.app.ui.components.EelmooSecondaryButton
import id.eelmoo.app.ui.components.EelmooTextButton
import id.eelmoo.app.ui.legal.LegalDocument
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.MotionTokens
import id.eelmoo.app.ui.theme.rememberReducedMotion

const val EELMOO_REPO_URL = "https://github.com/Alfar0nt/Eelmoo"
const val EELMOO_INSTAGRAM_URL = "https://instagram.com/dhiarharianto"
const val EELMOO_SAWERIA_URL = "https://saweria.co/"
const val ONBOARDING_PAGE_COUNT = 4

/**
 * Five-page first-run welcome ending with the legal consent page. Persistence
 * lives in AppViewModel; this screen only advances pages and reports finish.
 * `startAtLegal` opens the last page directly for existing users who never
 * accepted the legal documents.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onOpenRepo: ((String) -> Unit)? = null,
    onOpenLegal: (LegalDocument) -> Unit = {},
    startAtLegal: Boolean = false,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val uriHandler = LocalUriHandler.current
    val openUrl = { url: String ->
        if (onOpenRepo != null) onOpenRepo(url) else uriHandler.openUri(url)
    }
    var page by rememberSaveable {
        mutableIntStateOf(if (startAtLegal) ONBOARDING_PAGE_COUNT - 1 else 0)
    }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    val repoDescription = stringResource(R.string.onboarding_repo_desc)
    val legalPage = page == ONBOARDING_PAGE_COUNT - 1
    val reducedMotion = rememberReducedMotion()
    val pageAnimation = if (reducedMotion) {
        tween<Float>(0)
    } else {
        tween<Float>(MotionTokens.STANDARD_MS, easing = MotionTokens.StandardEasing)
    }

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
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
        Crossfade(
            targetState = page,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            animationSpec = pageAnimation,
            label = "onboardingPage",
        ) { current ->
            if (current == 0) {
                WelcomePage()
            } else {
                OnboardingDetailPage(
                    page = current,
                    repoDescription = repoDescription,
                    openUrl = openUrl,
                    onOpenLegal = onOpenLegal,
                    privacyAccepted = privacyAccepted,
                    onPrivacyChange = { privacyAccepted = it },
                    termsAccepted = termsAccepted,
                    onTermsChange = { termsAccepted = it },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            when {
                legalPage -> {
                    EelmooSecondaryButton(
                        text = stringResource(R.string.common_back),
                        onClick = { page -= 1 },
                        modifier = Modifier.weight(1f),
                    )
                    EelmooPrimaryButton(
                        text = stringResource(R.string.onboarding_start),
                        onClick = onFinish,
                        enabled = privacyAccepted && termsAccepted,
                        modifier = Modifier.weight(1f),
                    )
                }
                page == 0 -> {
                    EelmooTextButton(
                        text = stringResource(R.string.onboarding_skip),
                        onClick = { page = ONBOARDING_PAGE_COUNT - 1 },
                        modifier = Modifier.weight(1f),
                    )
                    EelmooPrimaryButton(
                        text = stringResource(R.string.onboarding_next),
                        onClick = { page += 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
                else -> {
                    EelmooSecondaryButton(
                        text = stringResource(R.string.common_back),
                        onClick = { page -= 1 },
                        modifier = Modifier.weight(1f),
                    )
                    EelmooPrimaryButton(
                        text = stringResource(R.string.onboarding_next),
                        onClick = { page += 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = design.spacing.tight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.onboarding_title_welcome),
            style = design.type.largeTitle,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(design.spacing.section))
        OnboardingIllustration(
            page = 0,
            modifier = Modifier.size(160.dp),
        )
        Spacer(Modifier.height(design.spacing.section))
        Text(
            text = stringResource(R.string.onboarding_body_welcome),
            style = design.type.body,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingDetailPage(
    page: Int,
    repoDescription: String,
    openUrl: (String) -> Unit,
    onOpenLegal: (LegalDocument) -> Unit,
    privacyAccepted: Boolean,
    onPrivacyChange: (Boolean) -> Unit,
    termsAccepted: Boolean,
    onTermsChange: (Boolean) -> Unit,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val legalPage = page == ONBOARDING_PAGE_COUNT - 1
    Column(modifier = Modifier.fillMaxSize()) {
        EelmooLargeTitle(
            title = stringResource(
                when (page) {
                    1 -> R.string.onboarding_title_features
                    2 -> R.string.onboarding_title_notice
                    else -> R.string.onboarding_title_legal
                },
            ),
            eyebrow = stringResource(R.string.onboarding_eyebrow),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = design.spacing.tight),
            verticalArrangement = if (legalPage) Arrangement.Center else Arrangement.Top,
            horizontalAlignment = if (legalPage) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            EelmooCard {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OnboardingIllustration(
                        page = page,
                        modifier = Modifier.size(if (legalPage) 96.dp else 120.dp),
                    )
                }
                Spacer(Modifier.height(design.spacing.contentGap))
                when (page) {
                    1 -> Text(
                        text = stringResource(R.string.onboarding_body_features),
                        style = design.type.body,
                        color = colors.ink,
                    )
                    2 -> {
                        Text(
                            text = stringResource(R.string.onboarding_body_disclaimer),
                            style = design.type.body,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(design.spacing.row))
                        Text(
                            text = stringResource(R.string.onboarding_body_creator),
                            style = design.type.callout,
                            color = colors.muted,
                        )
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
                    else -> {
                        Text(
                            text = stringResource(R.string.onboarding_body_legal),
                            style = design.type.body,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(design.spacing.contentGap))
                        LegalConsentRow(
                            checked = privacyAccepted,
                            onCheckedChange = onPrivacyChange,
                            title = stringResource(R.string.legal_privacy_title),
                            large = true,
                            onOpenLegal = { onOpenLegal(LegalDocument.PRIVACY_POLICY) },
                        )
                        LegalConsentRow(
                            checked = termsAccepted,
                            onCheckedChange = onTermsChange,
                            title = stringResource(R.string.legal_terms_title),
                            large = true,
                            onOpenLegal = { onOpenLegal(LegalDocument.TERMS_OF_SERVICE) },
                        )
                    }
                }
            }
            if (page == 2) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.onboarding_title_creator),
                    style = design.type.subhead,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = design.spacing.row),
                )
            }
        }
    }
}

@Composable
private fun LegalConsentRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    onOpenLegal: () -> Unit,
    large: Boolean = false,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val prefix = stringResource(R.string.onboarding_legal_prefix)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (large) design.spacing.row else design.spacing.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(design.spacing.row),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .then(if (large) Modifier.scale(1.3f) else Modifier)
                .semantics {
                    contentDescription = "$prefix $title"
                },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accentFill,
                checkmarkColor = colors.onAccent,
                uncheckedColor = colors.check,
            ),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = prefix,
                style = if (large) design.type.bodyMedium else design.type.callout,
                color = colors.ink,
            )
            Text(
                text = title,
                style = design.type.calloutMedium,
                color = colors.accentText,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenLegal),
            )
        }
    }
}

@Composable
private fun OnboardingIllustration(page: Int, modifier: Modifier = Modifier) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val accent = colors.accentFill
    val ink = colors.ink
    val muted = colors.muted
    val elevated = colors.elevated
    val onAccent = colors.onAccent
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = 2.dp.toPx()
        val glowRadius = minOf(h * 0.44f, w * 0.28f)
        val cardW = minOf(w * 0.46f, h * 1.1f)
        val cardH = h * 0.62f
        val left = cx - cardW / 2f
        val top = cy - cardH / 2f
        val radius = CornerRadius(h * 0.12f)

        drawCircle(color = accent.copy(alpha = 0.16f), radius = glowRadius, center = Offset(cx, cy))

        when (page) {
            0 -> {
                drawRoundRect(
                    color = elevated,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                    style = Stroke(stroke),
                )
                drawLine(
                    color = accent,
                    start = Offset(cx, top + cardH * 0.1f),
                    end = Offset(cx, top + cardH * 0.9f),
                    strokeWidth = stroke,
                )
                for (i in 0..2) {
                    val y = top + cardH * (0.26f + i * 0.2f)
                    drawLine(
                        color = muted,
                        start = Offset(left + cardW * 0.12f, y),
                        end = Offset(cx - cardW * 0.1f, y),
                        strokeWidth = stroke,
                    )
                    drawLine(
                        color = muted,
                        start = Offset(cx + cardW * 0.1f, y),
                        end = Offset(left + cardW * 0.88f, y),
                        strokeWidth = stroke,
                    )
                }
            }
            1 -> {
                drawRoundRect(
                    color = elevated,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                    style = Stroke(stroke),
                )
                val cell = cardW * 0.28f
                val gap = cardW * 0.1f
                val gx = left + cardW * 0.12f
                val gy = top + cardH * 0.16f
                for (col in 0..1) {
                    for (row in 0..1) {
                        drawRoundRect(
                            color = if (col == 0 && row == 0) accent else muted.copy(alpha = 0.45f),
                            topLeft = Offset(
                                gx + col * (cell + gap),
                                gy + row * (cell + cardH * 0.12f),
                            ),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell * 0.24f),
                        )
                    }
                }
            }
            2 -> {
                val triangle = Path().apply {
                    moveTo(cx, top + cardH * 0.06f)
                    lineTo(left + cardW, top + cardH * 0.86f)
                    lineTo(left, top + cardH * 0.86f)
                    close()
                }
                drawPath(triangle, color = elevated)
                drawPath(triangle, color = ink, style = Stroke(stroke))
                drawLine(
                    color = accent,
                    start = Offset(cx, top + cardH * 0.34f),
                    end = Offset(cx, top + cardH * 0.62f),
                    strokeWidth = stroke * 1.4f,
                )
                drawCircle(
                    color = accent,
                    radius = stroke,
                    center = Offset(cx, top + cardH * 0.74f),
                )
            }
            else -> {
                drawRoundRect(
                    color = elevated,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                    style = Stroke(stroke),
                )
                for (i in 0..2) {
                    val y = top + cardH * (0.24f + i * 0.18f)
                    drawLine(
                        color = muted,
                        start = Offset(left + cardW * 0.14f, y),
                        end = Offset(left + cardW * 0.72f, y),
                        strokeWidth = stroke,
                    )
                }
                val checkCenter = Offset(left + cardW * 0.78f, top + cardH * 0.76f)
                drawCircle(color = accent, radius = cardW * 0.15f, center = checkCenter)
                drawLine(
                    color = onAccent,
                    start = Offset(checkCenter.x - cardW * 0.08f, checkCenter.y),
                    end = Offset(checkCenter.x - cardW * 0.01f, checkCenter.y + cardW * 0.06f),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = onAccent,
                    start = Offset(checkCenter.x - cardW * 0.01f, checkCenter.y + cardW * 0.06f),
                    end = Offset(checkCenter.x + cardW * 0.09f, checkCenter.y - cardW * 0.06f),
                    strokeWidth = stroke,
                )
            }
        }
    }
}

package id.eelmoo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.LocalEelmooDesign
import id.eelmoo.app.ui.theme.NoBorder
import id.eelmoo.app.ui.theme.eelmooSurface

@Composable
fun OfflineBanner(visible: Boolean, modifier: Modifier = Modifier) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = expandVertically(),
        exit = shrinkVertically(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .eelmooSurface(
                    design = design,
                    background = colors.accentSurface,
                    shape = RectangleShape,
                    border = if (design.isNeo) design.border else NoBorder,
                    shadow = id.eelmoo.app.ui.theme.NoShadow,
                )
                .padding(
                    horizontal = design.spacing.screen,
                    vertical = design.spacing.buttonVertical,
                )
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.spacing.tight),
        ) {
            Box(
                modifier = Modifier
                    .size(EelmooSize.offlineDot)
                    .background(colors.accentFill, CircleShape),
            )
            Text(
                text = stringResource(R.string.offline_banner),
                style = design.type.subheadMedium,
                color = if (design.isNeo) colors.accentText else colors.accentInk,
            )
        }
    }
}

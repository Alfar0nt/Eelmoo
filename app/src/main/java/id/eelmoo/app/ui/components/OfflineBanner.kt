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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.EelmooSpacing
import id.eelmoo.app.ui.theme.EelmooType
import id.eelmoo.app.ui.theme.LocalEelmooColors

@Composable
fun OfflineBanner(visible: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalEelmooColors.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = expandVertically(),
        exit = shrinkVertically(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.accentSurface)
                .padding(horizontal = EelmooSpacing.screen, vertical = EelmooSpacing.buttonVertical)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EelmooSpacing.tight),
        ) {
            Box(
                modifier = Modifier
                    .size(EelmooSize.offlineDot)
                    .background(colors.accent, CircleShape),
            )
            Text(
                text = stringResource(R.string.offline_banner),
                style = EelmooType.subheadMedium,
                color = colors.accentInk,
            )
        }
    }
}

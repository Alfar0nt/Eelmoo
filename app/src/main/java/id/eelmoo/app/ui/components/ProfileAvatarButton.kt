package id.eelmoo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import id.eelmoo.app.R
import id.eelmoo.app.ui.theme.EelmooSize
import id.eelmoo.app.ui.theme.LocalEelmooDesign

private val AvatarWhitespace = Regex("\\s+")

/** Initials-only avatar text; returns up to the first two word initials in uppercase. */
fun profileInitials(name: String): String {
    val words = name.trim().split(AvatarWhitespace).filter { it.isNotBlank() }
    if (words.isEmpty()) return "?"
    return words
        .take(2)
        .mapNotNull { word -> word.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }
}

@Composable
fun ProfileAvatarButton(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val design = LocalEelmooDesign.current
    val colors = design.colors
    val description = contentDescription ?: if (name.isBlank()) {
        stringResource(R.string.profile_avatar_desc)
    } else {
        stringResource(R.string.profile_avatar_desc_named, name.trim())
    }
    val initials = remember(name) { profileInitials(name) }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = EelmooSize.touch, minHeight = EelmooSize.touch)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .semantics { this.contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(EelmooSize.avatar)
                .clip(CircleShape)
                .background(colors.elevated)
                .then(
                    if (design.isNeo) {
                        Modifier.border(design.border.width, design.border.color, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = design.type.calloutMedium,
                color = if (design.isNeo) colors.ink else colors.accentText,
            )
        }
    }
}

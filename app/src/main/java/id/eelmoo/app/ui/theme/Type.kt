package id.eelmoo.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.eelmoo.app.R

private val Sans = FontFamily.SansSerif

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

val SpaceMono = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold),
)

object EelmooType {
    val largeTitle = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp,
    )
    val bigTime = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.0).sp,
    )
    val title = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
    )
    val headline = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp,
    )
    val body = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )
    val bodyMedium = body.copy(fontWeight = FontWeight.Medium)
    val callout = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    )
    val calloutMedium = callout.copy(fontWeight = FontWeight.Medium)
    val subhead = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    )
    val subheadMedium = subhead.copy(fontWeight = FontWeight.Medium)
    val micro = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 14.sp,
    )
}

val EelmooTypography = Typography(
    headlineLarge = EelmooType.largeTitle,
    headlineMedium = EelmooType.title,
    titleLarge = EelmooType.title,
    titleMedium = EelmooType.headline,
    titleSmall = EelmooType.headline,
    bodyLarge = EelmooType.body,
    bodyMedium = EelmooType.callout,
    bodySmall = EelmooType.subhead,
    labelLarge = EelmooType.calloutMedium,
    labelMedium = EelmooType.subheadMedium,
    labelSmall = EelmooType.micro,
)

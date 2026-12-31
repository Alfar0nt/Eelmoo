package id.eelmoo.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val EelmooShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(EelmooRadius.segment),
    medium = RoundedCornerShape(EelmooRadius.button),
    large = RoundedCornerShape(EelmooRadius.card),
    extraLarge = RoundedCornerShape(EelmooRadius.modal),
)

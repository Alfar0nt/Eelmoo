package id.eelmoo.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.eelmoo.app.ui.theme.EelmooSize
import kotlin.math.cos
import kotlin.math.sin

enum class EelmooIcon {
    BACK,
    SETTINGS,
    REFRESH,
    SYNC,
    HOME,
    CALENDAR,
    PORTAL,
    ACADEMIC,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    ARROW_UP_RIGHT,
    CLOSE,
}

@Composable
fun EelmooIconButton(
    icon: EelmooIcon,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minWidth = EelmooSize.touch, minHeight = EelmooSize.touch),
        enabled = enabled,
    ) {
        EelmooIcon(icon = icon, tint = tint, contentDescription = contentDescription)
    }
}

@Composable
fun EelmooIcon(
    icon: EelmooIcon,
    tint: Color,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val semantics = if (contentDescription == null) {
        modifier
    } else {
        modifier.semantics { this.contentDescription = contentDescription }
    }
    Canvas(semantics.size(EelmooSize.icon)) {
        val w = size.width
        val h = size.height
        val sw = (if (selected) 2.4f else 1.9f).dp.toPx()
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (icon) {
            EelmooIcon.BACK, EelmooIcon.CHEVRON_LEFT -> {
                drawLine(tint, Offset(w * 0.62f, h * 0.24f), Offset(w * 0.36f, h * 0.5f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.5f), Offset(w * 0.62f, h * 0.76f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.CHEVRON_RIGHT -> {
                drawLine(tint, Offset(w * 0.38f, h * 0.24f), Offset(w * 0.64f, h * 0.5f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.64f, h * 0.5f), Offset(w * 0.38f, h * 0.76f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.ARROW_UP_RIGHT -> {
                drawLine(tint, Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.28f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.42f, h * 0.28f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.72f, h * 0.58f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.CLOSE -> {
                drawLine(tint, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.SETTINGS -> {
                drawCircle(tint, radius = w * 0.16f, center = Offset(w / 2, h / 2), style = stroke)
                drawCircle(tint, radius = w * 0.31f, center = Offset(w / 2, h / 2), style = stroke)
                for (i in 0 until 8) {
                    val angle = Math.PI * i / 4.0
                    val r1 = w * 0.35f
                    val r2 = w * 0.45f
                    drawLine(
                        tint,
                        Offset(w / 2 + cos(angle).toFloat() * r1, h / 2 + sin(angle).toFloat() * r1),
                        Offset(w / 2 + cos(angle).toFloat() * r2, h / 2 + sin(angle).toFloat() * r2),
                        sw,
                        cap = StrokeCap.Round,
                    )
                }
            }
            EelmooIcon.REFRESH -> {
                drawArc(
                    color = tint,
                    startAngle = -55f,
                    sweepAngle = 295f,
                    useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.2f),
                    size = Size(w * 0.6f, h * 0.6f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.55f, h * 0.16f), Offset(w * 0.7f, h * 0.3f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.7f, h * 0.3f), Offset(w * 0.52f, h * 0.34f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.SYNC -> {
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.24f),
                    size = Size(w * 0.6f, h * 0.52f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.24f),
                    size = Size(w * 0.6f, h * 0.52f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.68f, h * 0.18f), Offset(w * 0.8f, h * 0.3f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.8f, h * 0.3f), Offset(w * 0.64f, h * 0.34f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.82f), Offset(w * 0.2f, h * 0.7f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.2f, h * 0.7f), Offset(w * 0.36f, h * 0.66f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.5f, h * 0.17f)
                    lineTo(w * 0.86f, h * 0.48f)
                }
                drawPath(roof, tint, style = stroke)
                drawLine(tint, Offset(w * 0.24f, h * 0.45f), Offset(w * 0.24f, h * 0.83f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.45f), Offset(w * 0.76f, h * 0.83f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, h * 0.83f), Offset(w * 0.76f, h * 0.83f), sw, cap = StrokeCap.Round)
            }
            EelmooIcon.CALENDAR -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.26f),
                    size = Size(w * 0.72f, h * 0.58f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.43f), Offset(w * 0.86f, h * 0.43f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.34f, h * 0.3f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.66f, h * 0.3f), sw, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.38f, h * 0.6f))
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.52f, h * 0.6f))
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.66f, h * 0.6f))
            }
            EelmooIcon.PORTAL -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(w / 2, h / 2), style = stroke)
                drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), sw, cap = StrokeCap.Round)
                drawArc(
                    color = tint,
                    startAngle = 270f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.29f, h * 0.14f),
                    size = Size(w * 0.42f, h * 0.72f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.29f, h * 0.14f),
                    size = Size(w * 0.42f, h * 0.72f),
                    style = stroke,
                )
            }
            EelmooIcon.ACADEMIC -> {
                val cap = Path().apply {
                    moveTo(w * 0.1f, h * 0.35f)
                    lineTo(w * 0.5f, h * 0.17f)
                    lineTo(w * 0.9f, h * 0.35f)
                    lineTo(w * 0.5f, h * 0.53f)
                    close()
                }
                drawPath(cap, tint, style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.6f), Offset(w * 0.28f, h * 0.78f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.6f), Offset(w * 0.72f, h * 0.78f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.78f), Offset(w * 0.5f, h * 0.86f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.86f), Offset(w * 0.72f, h * 0.78f), sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.39f), Offset(w * 0.84f, h * 0.66f), sw, cap = StrokeCap.Round)
            }
        }
    }
}

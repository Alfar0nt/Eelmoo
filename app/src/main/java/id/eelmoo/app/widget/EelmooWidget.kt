package id.eelmoo.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import id.eelmoo.app.MainActivity
import id.eelmoo.app.R
import id.eelmoo.app.core.navigation.EelmooDestinations
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition

class EelmooWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataProvider.load(context)
        provideContent {
            WidgetContent(context = context, data = data)
        }
    }
}

@Composable
private fun WidgetContent(context: Context, data: WidgetData) {
    val colors = GlanceTheme.colors
    val destination = if (data.nextClass != null) EelmooDestinations.JADWAL else EelmooDestinations.BERANDA
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra(EelmooDestinations.EXTRA_DESTINATION, destination)
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(12.dp)
            .clickable(actionStartActivity(intent)),
    ) {
        Text(
            text = context.getString(R.string.widget_next_class),
            style = TextStyle(color = colors.onBackground, fontSize = 11.sp, fontWeight = FontWeight.Medium),
        )
        if (data.nextClass != null) {
            Text(
                text = data.nextClass.courseName,
                style = TextStyle(color = colors.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = listOf(data.nextClass.time, data.nextClass.room)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = TextStyle(color = colors.onBackground, fontSize = 12.sp),
            )
        } else {
            Text(
                text = context.getString(R.string.widget_no_class),
                style = TextStyle(color = colors.onBackground, fontSize = 12.sp),
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = context.getString(R.string.widget_nearest_deadline),
            style = TextStyle(color = colors.onBackground, fontSize = 11.sp, fontWeight = FontWeight.Medium),
        )
        if (data.nearestDeadline != null) {
            Text(
                text = data.nearestDeadline.title,
                style = TextStyle(color = colors.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = data.nearestDeadline.dueLabel,
                style = TextStyle(color = colors.onBackground, fontSize = 12.sp),
            )
        } else {
            Text(
                text = context.getString(R.string.widget_no_deadline),
                style = TextStyle(color = colors.onBackground, fontSize = 12.sp),
            )
        }
    }
}

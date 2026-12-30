package id.eelmoo.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        EelmooWidget().updateAll(context.applicationContext)
    }
}

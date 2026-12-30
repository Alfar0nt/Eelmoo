package id.eelmoo.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import id.eelmoo.app.R

object NotificationChannels {
    const val KELAS = "kelas"
    const val TENGGAT = "tenggat"
    const val PENGUMUMAN = "pengumuman"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(KELAS, context.getString(R.string.notif_channel_kelas), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.notif_channel_kelas_desc)
            },
            NotificationChannel(TENGGAT, context.getString(R.string.notif_channel_tenggat), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.notif_channel_tenggat_desc)
            },
            NotificationChannel(PENGUMUMAN, context.getString(R.string.notif_channel_pengumuman), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.notif_channel_pengumuman_desc)
            },
        )
        manager.createNotificationChannels(channels)
    }
}

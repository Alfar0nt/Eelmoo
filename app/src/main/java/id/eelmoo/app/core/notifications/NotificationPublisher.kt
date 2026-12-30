package id.eelmoo.app.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.eelmoo.app.MainActivity
import id.eelmoo.app.R
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.domain.model.ScheduleItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

interface AnnouncementNotifier {
    fun notify(announcement: AnnouncementEntity)
}

class NotificationPublisher(private val context: Context) : AnnouncementNotifier {
    override fun notify(announcement: AnnouncementEntity) {
        show(
            notificationId = 300_000 + (announcement.id.hashCode() and 0x0FFF),
            channelId = NotificationChannels.PENGUMUMAN,
            title = announcement.title,
            body = announcement.body,
            destination = EelmooDestinations.BERANDA,
        )
    }

    fun notifyClass(slot: ScheduleItem) {
        val time = formatTime(slot.startMinutes)
        val body = if (slot.room.isBlank()) {
            context.getString(R.string.notif_class_body_no_room, slot.courseName, time)
        } else {
            context.getString(R.string.notif_class_body, slot.courseName, time, slot.room)
        }
        show(
            notificationId = 100_000 + (slot.slotId % 100_000).toInt(),
            channelId = NotificationChannels.KELAS,
            title = context.getString(R.string.notif_class_title),
            body = body,
            destination = EelmooDestinations.JADWAL,
        )
    }

    fun notifyDeadline(deadline: DeadlineEntity, overdue: Boolean) {
        val whenLabel = formatDue(deadline.dueAt)
        val title = if (overdue) context.getString(R.string.notif_overdue_title) else context.getString(R.string.notif_deadline_title)
        val body = if (overdue) {
            context.getString(R.string.notif_overdue_body, deadline.title)
        } else {
            context.getString(R.string.notif_deadline_body, deadline.title, whenLabel)
        }
        show(
            notificationId = 200_000 + (deadline.id % 100_000).toInt(),
            channelId = NotificationChannels.TENGGAT,
            title = title,
            body = body,
            destination = EelmooDestinations.BERANDA,
        )
    }

    private fun show(notificationId: Int, channelId: String, title: String, body: String, destination: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EelmooDestinations.EXTRA_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_eelmoo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }

    private fun formatTime(minutes: Int): String =
        String.format(Locale.US, "%02d.%02d", minutes / 60, minutes % 60)

    private fun formatDue(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM, HH.mm", Locale("id", "ID")))
}

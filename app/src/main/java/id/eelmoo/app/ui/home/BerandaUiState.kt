package id.eelmoo.app.ui.home

import id.eelmoo.app.ui.components.LoadingState

enum class TodayClassStatus { ONGOING, NEXT, UPCOMING }

data class TodayClassUi(
    val courseName: String,
    val timeLabel: String,
    val room: String,
    val startsAtMinutes: Int,
    val sks: Int?,
    val status: TodayClassStatus,
)

data class DeadlineUi(
    val id: Long,
    val title: String,
    val courseName: String,
    val dueLabel: String,
    val timeLabel: String,
    val url: String?,
    val overdue: Boolean,
)

data class AnnouncementUi(
    val id: String,
    val title: String,
    val body: String,
    val publishedAt: Long,
)

data class BerandaUiState(
    val todayClasses: List<TodayClassUi> = emptyList(),
    val todayClassTotal: Int = 0,
    val nearestDeadline: DeadlineUi? = null,
    val openDeadlineCount: Int = 0,
    val announcements: List<AnnouncementUi> = emptyList(),
    val offline: Boolean = false,
    val profileName: String = "",
    val profilePrompt: Boolean = true,
    val setup: List<SetupItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val loading: LoadingState = LoadingState(),
    val nextClassEmptyMessage: String = "Tidak ada kelas hari ini",
    val deadlineEmptyMessage: String = "Belum ada tenggat",
    val announcementEmptyMessage: String = "Belum ada pengumuman",
)

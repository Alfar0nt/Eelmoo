package id.eelmoo.app.domain.model

data class ScheduleItem(
    val slotId: Long,
    val courseId: Long,
    val courseName: String,
    val room: String,
    val lecturer: String?,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val sks: Int? = null,
)

package id.eelmoo.app.ui.home

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.domain.model.ScheduleItem

data class SetupItem(
    val key: String,
    val title: String,
    val done: Boolean,
    val hint: String? = null,
)

/** Pure reducer for the Beranda "Mulai dari sini" checklist; returns pending items only. */
object SetupChecklist {
    const val SIAMIK_LOGIN_SYNC = "siamik_login_sync"
    const val ILMU2_LOGIN_SYNC = "ilmu2_login_sync"
    const val PROFILE = "profile"
    const val SCHEDULE = "schedule"

    const val SCHEDULE_HINT =
        "Ada mata kuliah yang belum punya jadwal. Buka Jadwal lalu pilih Atur jadwal."

    fun from(
        profile: ProfileEntity?,
        courses: List<CourseEntity>,
        slots: List<ScheduleItem>,
        ilmu2Courses: Int,
        siamikKrs: Int,
    ): List<SetupItem> {
        val scheduledCourseIds = slots.mapTo(HashSet()) { it.courseId }
        val unscheduled = courses.count { it.id !in scheduledCourseIds }
        val profileDone = profile != null &&
            listOf(profile.nama, profile.npm, profile.prodi).none { it.isBlank() }
        val items = listOf(
            SetupItem(SIAMIK_LOGIN_SYNC, "Login & sinkron SIAMIK", siamikKrs > 0),
            SetupItem(ILMU2_LOGIN_SYNC, "Login & sinkron Ilmu2", ilmu2Courses > 0),
            SetupItem(PROFILE, "Lengkapi profil", profileDone),
            SetupItem(
                SCHEDULE,
                "Atur jadwal kuliah",
                done = courses.isNotEmpty() && unscheduled == 0,
                hint = if (courses.isNotEmpty() && unscheduled > 0) SCHEDULE_HINT else null,
            ),
        )
        return items.filterNot { it.done }
    }
}

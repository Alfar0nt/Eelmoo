package id.eelmoo.app.portal

import kotlinx.serialization.Serializable

@Serializable
data class Ilmu2CourseDto(
    val id: Long,
    val title: String,
)

@Serializable
data class Ilmu2CoursesPayload(
    val courses: List<Ilmu2CourseDto>,
)

@Serializable
data class Ilmu2DeadlineDto(
    val id: String,
    val title: String,
    val timestart: Long,
    val url: String? = null,
    val component: String,
    val eventtype: String,
    val courseId: Long? = null,
    val courseName: String? = null,
    val submitted: Boolean? = null,
)

@Serializable
data class Ilmu2DeadlinesPayload(
    val deadlines: List<Ilmu2DeadlineDto>,
)

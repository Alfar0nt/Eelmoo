package id.eelmoo.app.domain.model

data class Ilmu2CoursePayload(
    val courseId: Long,
    val title: String,
    val lecturer: String? = null,
)

data class Ilmu2DeadlinePayload(
    val externalId: String,
    val title: String,
    val dueAt: Long,
    val component: String,
    val eventType: String,
    val url: String?,
    val courseId: Long?,
    val courseName: String?,
    val isDone: Boolean? = null,
)

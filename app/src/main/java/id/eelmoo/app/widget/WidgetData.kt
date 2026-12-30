package id.eelmoo.app.widget

data class WidgetData(
    val nextClass: WidgetClass?,
    val nearestDeadline: WidgetDeadline?,
)

data class WidgetClass(
    val courseName: String,
    val time: String,
    val room: String,
)

data class WidgetDeadline(
    val title: String,
    val dueLabel: String,
    val overdue: Boolean,
)

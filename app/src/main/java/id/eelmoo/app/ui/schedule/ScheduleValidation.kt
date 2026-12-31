package id.eelmoo.app.ui.schedule

/** Empty schedule is valid; any present schedule field requires a complete valid weekday/time. */
fun validSchedule(day: Int?, start: Int?, end: Int?): Boolean {
    if (day == null && start == null && end == null) return true
    if (day == null || start == null || end == null) return false
    return day in 1..5 &&
        start in 0..1439 &&
        end in 0..1439 &&
        start < end
}

/** Inclusive interval overlap: a class ending at 13.00 conflicts with one starting at 13.00. */
fun scheduleOverlaps(startA: Int, endA: Int, startB: Int, endB: Int): Boolean =
    startA <= endB && startB <= endA

fun formatMinutes(minutes: Int): String =
    "%02d.%02d".format(minutes / 60, minutes % 60)

fun parseMinutes(text: String): Int? {
    val normalized = text.trim().replace(':', '.').replace(' ', '.')
    val parts = normalized.split('.').filter { it.isNotEmpty() }
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

fun dayLabel(day: Int): String = when (day) {
    1 -> "Senin"
    2 -> "Selasa"
    3 -> "Rabu"
    4 -> "Kamis"
    5 -> "Jumat"
    6 -> "Sabtu"
    7 -> "Minggu"
    else -> "-"
}

fun weekdayOf(date: java.time.LocalDate): Int = date.dayOfWeek.value.coerceIn(1, 5)

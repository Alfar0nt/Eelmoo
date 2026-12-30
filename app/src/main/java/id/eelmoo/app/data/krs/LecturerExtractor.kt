package id.eelmoo.app.data.krs

object LecturerExtractor {
    private val termSegment = Regex("(?i)^(TA|Tahun Akademik|Semester)\\b")
    private val termWithYear = Regex("(?i)\\b(Gasal|Genap)\\b.*\\d{2,4}")
    private val kelasSegment = Regex("(?i)^Kelas\\b")
    private val honorific = Regex("(?i)(^|[\\s.(])(bu|pak|ibu|bapak|dr|prof|drs|dra|ir)([\\s.)]|$)")
    private val separator = Regex("\\s+[-–—]\\s+")

    fun extractLecturer(courseTitle: String): String? {
        if (courseTitle.isBlank()) return null
        val segments = courseTitle.split(separator)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()

        while (segments.isNotEmpty() && isLeadingTerm(segments.first())) {
            segments.removeAt(0)
        }
        while (segments.isNotEmpty() && isTrailingNoise(segments.last())) {
            segments.removeAt(segments.size - 1)
        }
        if (segments.isEmpty()) return null

        val mkuIndex = segments.indexOfFirst { Regex("(?i)(^|[^A-Za-z])MKU([^A-Za-z]|$)").containsMatchIn(it) }
        if (mkuIndex >= 0) {
            val next = segments.getOrNull(mkuIndex + 1)?.trim().orEmpty()
            if (next.isNotEmpty() && looksLikeLecturer(next)) return next
        }

        val lecturer = segments.firstOrNull { looksLikeLecturer(it) }
        return lecturer?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun isLeadingTerm(segment: String): Boolean =
        termSegment.containsMatchIn(segment) || termWithYear.containsMatchIn(segment)

    private fun isTrailingNoise(segment: String): Boolean =
        kelasSegment.containsMatchIn(segment) || termWithYear.containsMatchIn(segment)

    private fun looksLikeLecturer(segment: String): Boolean =
        honorific.containsMatchIn(segment) || segment.contains('&')
}

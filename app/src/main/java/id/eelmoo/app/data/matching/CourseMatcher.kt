package id.eelmoo.app.data.matching

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import kotlin.math.round

data class CourseMatch(
    val courseId: Long,
    val ilmu2CourseId: Long,
    val confidence: Double,
)

object CourseMatcher {
    private val separator = Regex("\\s+[-–—]\\s+")
    private val honorific = Regex("(?i)(^|[\\s.(])(bu|pak|ibu|bapak|dr|prof|drs|dra|ir)([\\s.)]|$)")
    private val kelasSegment = Regex("(?i)^Kelas\\b")
    private val termSegment = Regex("(?i)^(TA|Tahun Akademik|Semester)\\b")
    private val termWithYear = Regex("(?i)\\b(Gasal|Genap)\\b.*\\d{2,4}")
    private val stopwords = setOf(
        "dan", "di", "ke", "dari", "untuk", "pada", "yang", "atau", "dengan",
        "the", "of", "and", "a", "an", "to", "for", "in", "on",
        "gasal", "genap", "semester", "ta", "tahun", "akademik", "kelas", "mku",
    )

    fun suggest(local: List<CourseEntity>, ilmu2: List<Ilmu2CoursePayload>): List<CourseMatch> {
        if (local.isEmpty() || ilmu2.isEmpty()) return emptyList()
        val result = mutableListOf<CourseMatch>()
        for (course in local) {
            val localTokens = tokens(course.nama)
            if (localTokens.isEmpty()) continue
            val best = ilmu2.asSequence()
                .mapNotNull { payload ->
                    val remoteTokens = tokens(payload.title)
                    if (remoteTokens.isEmpty()) return@mapNotNull null
                    val intersection = localTokens.intersect(remoteTokens).size
                    val union = localTokens.union(remoteTokens).size
                    if (union == 0) return@mapNotNull null
                    val confidence = intersection.toDouble() / union.toDouble()
                    if (confidence >= 0.5) CourseMatch(course.id, payload.courseId, confidence) else null
                }
                .maxByOrNull { it.confidence }
            if (best != null) result += best
        }
        return result
            .sortedByDescending { it.confidence }
            .map { it.copy(confidence = round(it.confidence * 1000.0) / 1000.0) }
    }

    private fun tokens(name: String): Set<String> {
        val segments = name.split(separator).map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return emptySet()
        val useful = segments.filterNot { segment ->
            termSegment.containsMatchIn(segment) ||
                termWithYear.containsMatchIn(segment) ||
                kelasSegment.containsMatchIn(segment) ||
                honorific.containsMatchIn(segment) ||
                segment.equals("MKU", ignoreCase = true)
        }
        val text = (useful.ifEmpty { segments }).joinToString(" ")
        return text.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .split(' ')
            .map { it.trim() }
            .filter { it.length > 1 && it !in stopwords && !it.matches(Regex("\\d+")) }
            .toSet()
    }
}

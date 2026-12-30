package id.eelmoo.app.ui.krs

import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsHeader

data class PairingSuggestionUi(
    val courseId: Long,
    val courseName: String,
    val ilmu2CourseId: Long,
    val ilmu2Title: String,
    val confidence: Double,
    val lecturer: String?,
)

data class KrsImportUiState(
    val rows: List<KrsCourseRow> = emptyList(),
    val header: KrsHeader = KrsHeader(),
    val added: Int = 0,
    val updated: Int = 0,
    val error: String? = null,
    val saved: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val resultMessage: String? = null,
    val rowErrors: Map<Int, String> = emptyMap(),
    val pairingSuggestions: List<PairingSuggestionUi> = emptyList(),
)

package id.eelmoo.app.ui.krs

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.krs.KrsExtractException
import id.eelmoo.app.data.krs.KrsOcrExtractor
import id.eelmoo.app.data.krs.KrsTextParser
import id.eelmoo.app.data.krs.LecturerExtractor
import id.eelmoo.app.data.matching.CourseMatcher
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.data.repository.KrsDraftStore
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsImportDraft
import id.eelmoo.app.ui.schedule.validSchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KrsImportViewModel(
    private val ocrExtractor: KrsOcrExtractor,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository,
    private val draftStore: KrsDraftStore,
    private val ilmu2SyncRepository: Ilmu2SyncRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(KrsImportUiState())
    val uiState: StateFlow<KrsImportUiState> = _uiState.asStateFlow()

    init {
        draftStore.draft.value?.let(::applyDraft)
    }

    fun importDocument(uri: Uri) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null, saved = false) }
        viewModelScope.launch {
            try {
                val text = ocrExtractor.extractText(uri)
                val parsed = KrsTextParser.parse(text)
                if (parsed.rows.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Tidak ada baris KRS yang dikenali. Pastikan berkas berisi tabel KRS.",
                        )
                    }
                    return@launch
                }
                draftStore.set(parsed)
                _uiState.update {
                    it.copy(
                        rows = parsed.rows,
                        header = parsed.header,
                        isLoading = false,
                        error = null,
                        saved = false,
                        rowErrors = emptyMap(),
                        resultMessage = null,
                    )
                }
            } catch (e: KrsExtractException) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "Berkas KRS tidak dapat dibaca") }
            }
        }
    }

    fun updateRow(index: Int, row: KrsCourseRow) {
        _uiState.update { state ->
            if (index !in state.rows.indices) return@update state
            val rows = state.rows.toMutableList().apply { this[index] = row }
            val draft = KrsImportDraft(rows = rows, header = state.header)
            draftStore.set(draft)
            state.copy(
                rows = rows,
                rowErrors = state.rowErrors - index,
                error = null,
                saved = false,
                resultMessage = null,
            )
        }
    }

    fun addRow() {
        _uiState.update { state ->
            val rows = state.rows + KrsCourseRow(nama = "")
            draftStore.set(KrsImportDraft(rows = rows, header = state.header))
            state.copy(rows = rows, error = null, saved = false, resultMessage = null)
        }
    }

    fun removeRow(index: Int) {
        _uiState.update { state ->
            if (index !in state.rows.indices) return@update state
            val rows = state.rows.toMutableList().apply { removeAt(index) }
            draftStore.set(KrsImportDraft(rows = rows, header = state.header))
            state.copy(
                rows = rows,
                rowErrors = emptyMap(),
                error = null,
                saved = false,
                resultMessage = null,
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null, rowErrors = emptyMap()) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.saved) return
        if (state.rows.isEmpty()) {
            _uiState.update { it.copy(error = "Belum ada mata kuliah untuk disimpan.") }
            return
        }
        val errors = validate(state.rows)
        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    rowErrors = errors,
                    error = "Periksa data KRS yang ditandai.",
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val semester = semesterRepository.getActive()
                    ?: semesterRepository.ensureInitial(nowProvider())
                val result = courseRepository.importCourses(semester.id, state.rows)
                Feedback.bus.success("${result.added} mata kuliah baru")
                draftStore.clear()
                val suggestions = pairingSuggestions(semester.id)
                _uiState.update {
                    it.copy(
                        added = result.added,
                        updated = result.updated,
                        saved = true,
                        isSaving = false,
                        resultMessage = "${result.added} baru, ${result.updated} diperbarui",
                        pairingSuggestions = suggestions,
                    )
                }
            } catch (e: Exception) {
                Feedback.bus.error("KRS gagal disimpan")
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = e.message ?: "KRS gagal disimpan.",
                    )
                }
            }
        }
    }

    fun confirmPairing(selectedCourseIds: Set<Long>) {
        val selected = _uiState.value.pairingSuggestions.filter { it.courseId in selectedCourseIds }
        _uiState.update { it.copy(pairingSuggestions = emptyList()) }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            selected.forEach { suggestion ->
                courseRepository.linkIlmuCourse(
                    courseId = suggestion.courseId,
                    ilmuCourseId = suggestion.ilmu2CourseId,
                    lecturer = suggestion.lecturer,
                )
            }
        }
    }

    fun dismissPairing() {
        _uiState.update { it.copy(pairingSuggestions = emptyList()) }
    }

    private fun applyDraft(draft: KrsImportDraft) {
        _uiState.update {
            it.copy(
                rows = draft.rows,
                header = draft.header,
                saved = false,
                error = null,
                rowErrors = emptyMap(),
            )
        }
    }

    private fun validate(rows: List<KrsCourseRow>): Map<Int, String> {
        val errors = mutableMapOf<Int, String>()
        rows.forEachIndexed { index, row ->
            errors[index] = when {
                row.nama.isBlank() -> "Nama mata kuliah wajib diisi"
                row.sks != null && row.sks !in 1..24 -> "SKS harus antara 1 dan 24"
                !validSchedule(row.dayOfWeek, row.startMinutes, row.endMinutes) ->
                    "Jadwal tidak lengkap atau tidak valid"
                else -> null
            } ?: return@forEachIndexed
        }
        return errors
    }

    private suspend fun pairingSuggestions(semesterId: Long): List<PairingSuggestionUi> {
        val cache = ilmu2SyncRepository.observeCachedCourses().first()
        if (cache.isEmpty()) return emptyList()
        val local = courseRepository.observeCourses(semesterId).first()
        val localById = local.associateBy { it.id }
        val remoteById = cache.associateBy { it.courseId }
        return CourseMatcher.suggest(local, cache).mapNotNull { match ->
            val localCourse = localById[match.courseId] ?: return@mapNotNull null
            val remote = remoteById[match.ilmu2CourseId] ?: return@mapNotNull null
            PairingSuggestionUi(
                courseId = match.courseId,
                courseName = localCourse.nama,
                ilmu2CourseId = match.ilmu2CourseId,
                ilmu2Title = remote.title,
                confidence = match.confidence,
                lecturer = LecturerExtractor.extractLecturer(remote.title),
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = KrsImportViewModel(
                ocrExtractor = container.krsOcrExtractor,
                courseRepository = container.courseRepository,
                semesterRepository = container.semesterRepository,
                draftStore = container.krsDraftStore,
                ilmu2SyncRepository = container.ilmu2SyncRepository,
            ) as T
        }
    }
}

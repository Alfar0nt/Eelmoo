package id.eelmoo.app.ui.academic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.data.repository.SiamikAcademicSummaryCalculator
import java.util.Locale
import kotlin.math.round
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AcademicSummaryUi(
    val ipk: String? = null,
    val totalSks: String? = null,
    val averageAttendance: String? = null,
)

data class TranscriptRowUi(
    val key: String,
    val code: String?,
    val courseName: String,
    val sks: String?,
    val grade: String?,
    val semester: String,
    val credit: String?,
    val weighted: String?,
    val note: String?,
)

data class KhsSemesterUi(
    val semester: String,
    val ips: String?,
    val totalSks: String,
    val rows: List<TranscriptRowUi>,
)

data class PresensiRowUi(
    val key: String,
    val code: String?,
    val courseName: String,
    val sks: String?,
    val className: String?,
    val attendance: String?,
)

data class AcademicHistoryUiState(
    val summary: AcademicSummaryUi = AcademicSummaryUi(),
    val khs: List<KhsSemesterUi> = emptyList(),
    val transcript: List<TranscriptRowUi> = emptyList(),
    val presensi: List<PresensiRowUi> = emptyList(),
) {
    val hasData: Boolean get() = transcript.isNotEmpty() || presensi.isNotEmpty()
}

fun buildAcademicHistoryUiState(
    transcript: List<SiamikTranscriptEntity>,
    presensi: List<SiamikPresensiEntity>,
): AcademicHistoryUiState {
    val summary = SiamikAcademicSummaryCalculator.calculate(transcript)
    val transcriptRows = transcript.map(::toTranscriptRowUi)
    val presensiRows = presensi.map(::toPresensiRowUi)
    val attendanceValues = presensi.mapNotNull { it.attendancePercent }

    return AcademicHistoryUiState(
        summary = AcademicSummaryUi(
            ipk = summary.ipk?.let(::formatGpa),
            totalSks = transcriptRows.takeIf { it.isNotEmpty() }?.let { formatCompact(summary.totalSks, 2) },
            averageAttendance = attendanceValues.takeIf { it.isNotEmpty() }?.average()?.let(::formatPercent),
        ),
        khs = summary.semesters.map { semester ->
            KhsSemesterUi(
                semester = semester.semester,
                ips = semester.ips?.let(::formatGpa),
                totalSks = formatCompact(semester.totalSks, 2),
                rows = semester.rows.map(::toTranscriptRowUi),
            )
        },
        transcript = transcriptRows,
        presensi = presensiRows,
    )
}

private fun toTranscriptRowUi(row: SiamikTranscriptEntity) = TranscriptRowUi(
    key = row.key,
    code = row.code,
    courseName = row.courseName,
    sks = row.sks?.let { formatCompact(it, 2) },
    grade = row.grade,
    semester = row.semester,
    credit = row.credit?.let { formatCompact(it, 2) },
    weighted = row.weighted?.let { formatCompact(it, 2) },
    note = row.note,
)

private fun toPresensiRowUi(row: SiamikPresensiEntity) = PresensiRowUi(
    key = row.key,
    code = row.code,
    courseName = row.courseName,
    sks = row.sks?.let { formatCompact(it, 2) },
    className = row.className,
    attendance = row.attendanceText?.takeIf { it.isNotBlank() }
        ?: row.attendancePercent?.let(::formatPercent),
)

private val IndonesianLocale = Locale.forLanguageTag("id-ID")

private fun formatGpa(value: Double): String = String.format(IndonesianLocale, "%.2f", value)

private fun formatCompact(value: Double, decimals: Int): String {
    val formatted = String.format(IndonesianLocale, "%.${decimals}f", value)
    return formatted.trimEnd('0').trimEnd(',').ifEmpty { "0" }
}

private fun formatPercent(value: Double): String {
    val rounded = round(value * 10.0) / 10.0
    return "${formatCompact(rounded, 1)}%"
}

class AcademicHistoryViewModel(
    repository: SiamikAcademicRepository,
) : ViewModel() {
    val uiState: StateFlow<AcademicHistoryUiState> = combine(
        repository.observeTranscript(),
        repository.observePresensi(),
    ) { transcript, presensi ->
        buildAcademicHistoryUiState(transcript, presensi)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AcademicHistoryUiState(),
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AcademicHistoryViewModel(container.siamikAcademicRepository) as T
        }
    }
}

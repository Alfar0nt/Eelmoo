package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import id.eelmoo.app.domain.model.SiamikPresensiRow
import id.eelmoo.app.domain.model.SiamikTranscriptRow
import java.util.Locale
import kotlinx.coroutines.flow.Flow

interface SiamikAcademicRepository {
    fun observeTranscript(): Flow<List<SiamikTranscriptEntity>>
    fun observePresensi(): Flow<List<SiamikPresensiEntity>>
    suspend fun replaceTranscript(rows: List<SiamikTranscriptRow>, syncedAt: Long)
    suspend fun replacePresensi(rows: List<SiamikPresensiRow>, syncedAt: Long)
}

class SiamikAcademicRepositoryImpl(private val db: AppDatabase) : SiamikAcademicRepository {
    private val dao = db.siamikAcademicDao()

    override fun observeTranscript(): Flow<List<SiamikTranscriptEntity>> = dao.observeTranscript()

    override fun observePresensi(): Flow<List<SiamikPresensiEntity>> = dao.observePresensi()

    override suspend fun replaceTranscript(rows: List<SiamikTranscriptRow>, syncedAt: Long) {
        db.withTransaction {
            dao.clearTranscript()
            if (rows.isNotEmpty()) {
                val seen = mutableMapOf<String, Int>()
                dao.insertTranscript(
                    rows.map { row ->
                        val key = stableKey(
                            parts = listOf(row.semester, row.code, row.courseName),
                            seen = seen,
                        )
                        SiamikTranscriptEntity(
                            key = key,
                            semester = row.semester.trim(),
                            code = row.code?.trim()?.takeIf { it.isNotBlank() },
                            courseName = row.courseName.trim(),
                            sks = row.sks,
                            grade = row.grade?.trim()?.takeIf { it.isNotBlank() },
                            credit = row.credit,
                            weighted = row.weighted,
                            note = row.note?.trim()?.takeIf { it.isNotBlank() },
                            syncedAt = syncedAt,
                        )
                    },
                )
            }
        }
    }

    override suspend fun replacePresensi(rows: List<SiamikPresensiRow>, syncedAt: Long) {
        db.withTransaction {
            dao.clearPresensi()
            if (rows.isNotEmpty()) {
                val seen = mutableMapOf<String, Int>()
                dao.insertPresensi(
                    rows.map { row ->
                        val key = stableKey(
                            parts = listOf(row.code, row.className, row.courseName),
                            seen = seen,
                        )
                        SiamikPresensiEntity(
                            key = key,
                            code = row.code?.trim()?.takeIf { it.isNotBlank() },
                            courseName = row.courseName.trim(),
                            sks = row.sks,
                            className = row.className?.trim()?.takeIf { it.isNotBlank() },
                            attendanceText = row.attendanceText?.trim()?.takeIf { it.isNotBlank() },
                            attendancePercent = row.attendancePercent,
                            syncedAt = syncedAt,
                        )
                    },
                )
            }
        }
    }

    private fun stableKey(parts: List<String?>, seen: MutableMap<String, Int>): String {
        val base = parts.joinToString("|") { part ->
            part.orEmpty().trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        }
        val index = seen.getOrPut(base) { 0 } + 1
        seen[base] = index
        return if (index == 1) base else "$base#$index"
    }
}

data class SiamikSemesterGradeSummary(
    val semester: String,
    val rows: List<SiamikTranscriptEntity>,
    val ips: Double?,
    val totalSks: Double,
)

data class SiamikAcademicSummary(
    val semesters: List<SiamikSemesterGradeSummary>,
    val ipk: Double?,
    val totalSks: Double,
)

object SiamikAcademicSummaryCalculator {
    private val gradePoints = mapOf(
        "A" to 4.0,
        "A-" to 3.7,
        "AB" to 3.5,
        "B+" to 3.3,
        "B" to 3.0,
        "B-" to 2.7,
        "BC" to 2.5,
        "C+" to 2.3,
        "C" to 2.0,
        "C-" to 1.7,
        "CD" to 1.5,
        "D" to 1.0,
        "DE" to 0.5,
        "E" to 0.0,
    )

    fun calculate(rows: List<SiamikTranscriptEntity>): SiamikAcademicSummary {
        val semesters = rows
            .filter { it.semester.isNotBlank() && it.sks != null && it.sks > 0.0 }
            .groupBy { it.semester.trim() }
            .toSortedMap(compareBy { it.toIntOrNull() ?: Int.MAX_VALUE })
            .map { (semester, semesterRows) ->
                val points = semesterRows.sumOf { weightedPoint(it) ?: 0.0 }
                val sks = semesterRows.sumOf { it.sks ?: 0.0 }
                SiamikSemesterGradeSummary(
                    semester = semester,
                    rows = semesterRows,
                    ips = if (sks > 0.0 && points > 0.0) round2(points / sks) else null,
                    totalSks = sks,
                )
            }
        val totalSks = semesters.sumOf { it.totalSks }
        val totalPoints = rows.sumOf { weightedPoint(it) ?: 0.0 }
        return SiamikAcademicSummary(
            semesters = semesters,
            ipk = if (totalSks > 0.0 && totalPoints > 0.0) round2(totalPoints / totalSks) else null,
            totalSks = totalSks,
        )
    }

    private fun weightedPoint(row: SiamikTranscriptEntity): Double? {
        val sks = row.sks ?: return null
        if (sks <= 0.0) return null
        row.weighted?.let { return it }
        row.credit?.let { return it * sks }
        val grade = row.grade?.trim()?.uppercase(Locale.ROOT)?.replace(" ", "") ?: return null
        return gradePoints[grade]?.times(sks)
    }

    private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0
}
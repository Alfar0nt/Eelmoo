package id.eelmoo.app.data.krs

import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsHeader
import id.eelmoo.app.domain.model.KrsImportDraft

object KrsTextParser {
    private val npmRegex = Regex("(?i)\\bNPM\\s*[=:]\\s*([0-9]+)")
    private val semesterRegex = Regex("(?i)\\bSemester\\s*[=:]\\s*([0-9]{1,2})")
    private val namaRegex = Regex("(?i)\\bNama\\s*[=:]\\s*(.{1,120})")
    private val codeRegex = Regex("(?i)^[A-Z]{2,}\\d{4,}$")
    private val sksRegex = Regex("^\\d{1,3}$")
    private val dateRegex = Regex("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}")

    private data class MutableRow(
        var kode: String,
        var nama: String,
        var sks: Int?,
        var kelas: String?,
        var ruang: String?,
    ) {
        fun toRow() = KrsCourseRow(
            kode = kode,
            nama = nama.trim(),
            sks = sks,
            kelas = kelas,
            ruang = ruang,
            dosen = null,
            dayOfWeek = null,
            startMinutes = null,
            endMinutes = null,
        )
    }

    fun parse(rawText: String): KrsImportDraft {
        val lines = rawText.replace("\r\n", "\n").replace('\r', '\n')
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val header = KrsHeader(
            nama = lines.firstNotNullOfOrNull { namaRegex.find(it)?.groupValues?.get(1)?.cleanName() },
            npm = lines.firstNotNullOfOrNull { npmRegex.find(it)?.groupValues?.get(1)?.trim() },
            semester = lines.firstNotNullOfOrNull { semesterRegex.find(it)?.groupValues?.get(1)?.toIntOrNull() },
        )

        val rows = mutableListOf<MutableRow>()
        var lastRow: MutableRow? = null

        for (line in lines) {
            if (isHeaderOrFooter(line)) {
                lastRow = null
                continue
            }

            val row = parseRow(line)
            if (row != null) {
                rows += row
                lastRow = row
                continue
            }

            // Continuation of a wrapped row name, optionally carrying remaining columns.
            val previous = lastRow
            if (previous != null) {
                val cells = splitCells(line)
                if (cells.size > 1) {
                    val continuation = cells.first().trim()
                    if (continuation.isNotEmpty() && !looksLikeDate(continuation)) {
                        previous.nama = listOf(previous.nama, continuation)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                    }
                    applyOptionalColumns(previous, cells.drop(1))
                } else if (line.any { it.isLetter() } && !looksLikeDate(line)) {
                    previous.nama = listOf(previous.nama, line).filter { it.isNotBlank() }.joinToString(" ")
                }
            }
        }

        return KrsImportDraft(
            rows = rows.map { it.toRow() },
            header = header,
        )
    }

    private fun parseRow(line: String): MutableRow? {
        val cells = splitCells(line)
        if (cells.isNotEmpty()) {
            val codeIndex = cells.indexOfFirst { codeRegex.matches(it) }
            if (codeIndex >= 0) {
                val afterCode = cells.drop(codeIndex + 1).map { it.trim() }
                if (afterCode.isEmpty()) return null
                val name = afterCode.first()
                if (name.isBlank()) return null
                val row = MutableRow(
                    kode = cells[codeIndex].uppercase(),
                    nama = name,
                    sks = null,
                    kelas = null,
                    ruang = null,
                )
                applyOptionalColumns(row, afterCode.drop(1))
                return row
            }
        }

        // Fallback for OCR that drops pipe separators.
        val match = Regex("^\\s*\\d+\\s+([A-Za-z]{2,}\\d{4,})\\s+(.+?)\\s+(\\d{1,3})(?:\\s+(.*))?$")
            .matchEntire(line)
        if (match != null) {
            val row = MutableRow(
                kode = match.groupValues[1].uppercase(),
                nama = match.groupValues[2].trim(),
                sks = match.groupValues[3].toIntOrNull(),
                kelas = null,
                ruang = null,
            )
            val tail = match.groupValues[4].trim()
            if (tail.isNotEmpty()) {
                val tailCells = tail.split(Regex("\\s{2,}|\\t")).map { it.trim() }.filter { it.isNotEmpty() }
                applyOptionalColumns(row, tailCells)
            }
            return row
        }
        return null
    }

    private fun applyOptionalColumns(row: MutableRow, rawCells: List<String>) {
        val cells = rawCells.map { it.trim() }.filter { it.isNotEmpty() }
        var index = 0
        if (row.sks == null) {
            while (index < cells.size && !sksRegex.matches(cells[index])) index++
            if (index < cells.size) {
                row.sks = cells[index].toIntOrNull()
                index++
            }
        }
        val remaining = cells.drop(index).filterNot { looksLikeDate(it) }
        if (row.kelas == null) row.kelas = remaining.getOrNull(0)?.takeIf { it.isNotEmpty() }
        if (row.ruang == null) row.ruang = remaining.getOrNull(1)?.takeIf { it.isNotEmpty() }
    }

    private fun splitCells(line: String): List<String> {
        val normalized = line
            .replace('│', '|')
            .replace('¦', '|')
            .replace('｜', '|')
        if (!normalized.contains('|')) return emptyList()
        return normalized.split('|').map { it.trim() }
    }

    private fun isHeaderOrFooter(line: String): Boolean {
        val lower = line.lowercase()
        if (npmRegex.containsMatchIn(line) || semesterRegex.containsMatchIn(line) || namaRegex.containsMatchIn(line)) return true
        if (lower.contains("kode") && lower.contains("nama kuliah")) return true
        if (lower.startsWith("no ") && lower.contains("sks")) return true
        if (lower.startsWith("halaman ") || lower.startsWith("dicetak") || lower.startsWith("total sks")) return true
        return false
    }

    private fun looksLikeDate(value: String): Boolean = dateRegex.containsMatchIn(value)

    private fun String.cleanName(): String = trim().trimEnd('|').trim()
}

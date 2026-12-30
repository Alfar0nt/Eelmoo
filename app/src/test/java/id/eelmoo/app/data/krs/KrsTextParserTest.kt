package id.eelmoo.app.data.krs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KrsTextParserTest {
    @Test
    fun parsesSiamikLayoutIgnoringTimestampColumn() {
        val parsed = KrsTextParser.parse(readResource("krs/siamik_sample.txt"))
        assertEquals(2, parsed.rows.size)
        assertEquals("21083010001", parsed.header.npm)
        assertEquals(5, parsed.header.semester)
        assertEquals("Mahasiswa Contoh", parsed.header.nama)
        val first = parsed.rows.first()
        assertEquals("SI231110", first.kode)
        assertEquals("Sistem Informasi", first.nama)
        assertEquals(3, first.sks)
        assertEquals("A", first.kelas)
        assertEquals("G215", first.ruang)
        assertNull(first.dayOfWeek)
        assertNull(first.startMinutes)
        assertNull(first.endMinutes)
        assertNull(first.dosen)
    }

    @Test
    fun toleratesNoisyOcrAndWrappedNames() {
        val parsed = KrsTextParser.parse(readResource("krs/ocr_noisy_sample.txt"))
        assertEquals(2, parsed.rows.size)
        assertEquals("Pemrograman Web", parsed.rows[0].nama)
        assertEquals(3, parsed.rows[0].sks)
        assertEquals("Basis Data", parsed.rows[1].nama)
        assertEquals(2, parsed.rows[1].sks)
    }

    @Test
    fun ignoresUnparseableLinesAndReturnsEmptyForGarbage() {
        assertTrue(KrsTextParser.parse("ini bukan KRS sama sekali").rows.isEmpty())
        assertTrue(KrsTextParser.parse("").rows.isEmpty())
        val parsed = KrsTextParser.parse(
            "NPM = 123\nSemester = 4\n1 | SI231110 | Sistem Informasi | 3 | A | G215 | 2026-08-12 09:00:00\nfooter acak",
        )
        assertEquals(1, parsed.rows.size)
    }

    @Test
    fun keepsCourseWithoutScheduleFields() {
        val parsed = KrsTextParser.parse(readResource("krs/siamik_sample.txt"))
        parsed.rows.forEach {
            assertNull(it.dayOfWeek)
            assertNull(it.startMinutes)
            assertNull(it.endMinutes)
        }
    }

    private fun readResource(path: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(path)) { "missing $path" }
            .bufferedReader().use { it.readText() }

    private fun assertTrue(value: Boolean) = org.junit.Assert.assertTrue(value)
}

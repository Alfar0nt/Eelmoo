package id.eelmoo.app.portal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PortalPayloadValidatorTest {
    private val coursesJson = """{"courses":[{"id":10,"title":"Sistem Informasi"}]}"""
    private val krsJson = """{"rows":[{"kode":"SI231110","nama":"Sistem Informasi","sks":3}]}"""
    private val profileJson = """{"nama":"Mahasiswa Contoh","npm":"21083010001","prodi":"Informatika"}"""
    private val errorJson = """{"message":"Gagal memuat data"}"""

    @Test
    fun hostAndTypeMustMatch() {
        assertNotNull(
            PortalPayloadValidator.parse(
                "ILMU2_COURSES",
                coursesJson,
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "ILMU2_COURSES",
                coursesJson,
                "https://siamik.upnjatim.ac.id/html/siamik/main2.asp",
            ),
        )
        assertNotNull(
            PortalPayloadValidator.parse(
                "SIAMIK_PROFILE",
                profileJson,
                "https://siamik.upnjatim.ac.id/html/siamik/main2.asp",
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_PROFILE",
                profileJson,
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
    }

    @Test
    fun siamikKrsOnlyOnExactCetakKrsPath() {
        assertNotNull(
            PortalPayloadValidator.parse(
                "SIAMIK_KRS",
                krsJson,
                "https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp",
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_KRS",
                krsJson,
                "https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp/extra",
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_KRS",
                krsJson,
                "https://siamik.upnjatim.ac.id/html/siamik/main2.asp",
            ),
        )
    }

    @Test
    fun rejectsMalformedUnknownAndOversizedPayloads() {
        val url = "https://ilmu2.upnjatim.ac.id/my/courses.php"
        assertNull(PortalPayloadValidator.parse("ILMU2_COURSES", "{not-json", url))
        assertNull(PortalPayloadValidator.parse("UNKNOWN_TYPE", coursesJson, url))
        val huge = """{"courses":[{"id":1,"title":"${"x".repeat(65 * 1024)}"}]}"""
        assertNull(PortalPayloadValidator.parse("ILMU2_COURSES", huge, url))
    }

    @Test
    fun syncErrorOnlyOnAllowlistedPortalPages() {
        assertEquals(
            PayloadType.SYNC_ERROR,
            PortalPayloadValidator.parse("SYNC_ERROR", errorJson, "https://ilmu2.upnjatim.ac.id/my/courses.php")?.type,
        )
        assertNotNull(
            PortalPayloadValidator.parse(
                "SYNC_ERROR",
                errorJson,
                "https://siamik.upnjatim.ac.id/html/siamik/login2023.asp",
            ),
        )
        assertNull(PortalPayloadValidator.parse("SYNC_ERROR", errorJson, "https://example.com/"))
        assertNull(
            PortalPayloadValidator.parse(
                "SYNC_ERROR",
                errorJson,
                "https://ilmu2.upnjatim.ac.id.evil.com/my/courses.php",
            ),
        )
    }
}

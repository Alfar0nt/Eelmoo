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

    private val fullSyncJson = """
        {
          "profile": {"nama":"Mahasiswa Contoh","npm":"21083010001","prodi":"Informatika"},
          "krs": [{"kode":"SI231110","nama":"Sistem Informasi","sks":3,"kelas":"A","ruang":"G215"}],
          "presensi": [{"kode":"SI231110","nama":"Sistem Informasi","sks":3,"kelas":"A","kehadiran":"85%","persentase":85}],
          "transkrip": [{"semester":"1","kode":"SI231110","nama":"Sistem Informasi","sks":3,"nilai":"A","kredit":4,"nTimesK":12,"keterangan":"Lulus"}]
        }
    """.trimIndent()

    @Test
    fun fullSiamikSyncOnlyOnAuthenticatedMainPageAndValidatesBounds() {
        val mainUrl = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"
        assertEquals(
            PayloadType.SIAMIK_SYNC,
            PortalPayloadValidator.parse("SIAMIK_SYNC", fullSyncJson, mainUrl)?.type,
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_SYNC",
                fullSyncJson,
                "https://siamik.upnjatim.ac.id/html/siamik/login2023.asp",
            ),
        )
        assertNull(
            PortalPayloadValidator.parse("SIAMIK_SYNC", fullSyncJson, "https://evil.example/main2.asp"),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_SYNC",
                """{"krs":[{"kode":"SI1","nama":"A","sks":99}]}""",
                mainUrl,
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_SYNC",
                """{"presensi":[{"nama":"A","persentase":101}]}""",
                mainUrl,
            ),
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_SYNC",
                """{"transkrip":[{"semester":"1","nama":"A","nTimesK":-1}]}""",
                mainUrl,
            ),
        )
        assertNull(PortalPayloadValidator.parse("SIAMIK_SYNC", """{"profile":null}""", mainUrl))
    }

    @Test
    fun authRequiredPayloadsAreSeparateFromEmpty() {
        val empty = "{}"
        assertEquals(
            PayloadType.SIAMIK_AUTH_REQUIRED,
            PortalPayloadValidator.parse(
                "SIAMIK_AUTH_REQUIRED",
                empty,
                "https://siamik.upnjatim.ac.id/html/siamik/main2.asp",
            )?.type,
        )
        assertNull(
            PortalPayloadValidator.parse(
                "SIAMIK_AUTH_REQUIRED",
                empty,
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            ),
        )
        assertEquals(
            PayloadType.ILMU2_AUTH_REQUIRED,
            PortalPayloadValidator.parse(
                "ILMU2_AUTH_REQUIRED",
                empty,
                "https://ilmu2.upnjatim.ac.id/login/index.php",
            )?.type,
        )
        assertEquals(
            PayloadType.ILMU2_EMPTY,
            PortalPayloadValidator.parse(
                "ILMU2_EMPTY",
                empty,
                "https://ilmu2.upnjatim.ac.id/my/courses.php",
            )?.type,
        )
        assertNull(
            PortalPayloadValidator.parse(
                "ILMU2_EMPTY",
                empty,
                "https://siamik.upnjatim.ac.id/html/siamik/main2.asp",
            ),
        )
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

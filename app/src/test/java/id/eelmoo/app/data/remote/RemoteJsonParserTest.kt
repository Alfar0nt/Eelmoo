package id.eelmoo.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteJsonParserTest {
    @Test
    fun parsesAnnouncementsAndKeepsOnlyValidSemesterActions() {
        val raw = """
        {"announcements":[
          {"id":"a1","type":"info","title":"Valid","body":"b","published_at":"2026-12-30T00:00:00+07:00",
           "action":{"type":"start_new_semester","academic_year":"2026/2027","term":"Genap","semester":6},
           "unknown_field":"ignored"},
          {"id":"a2","title":"Unknown action","body":"b","published_at":"2026-12-30T00:00:00+07:00",
           "action":{"type":"open_url","academic_year":"2026/2027","term":"Genap","semester":6}},
          {"id":"a3","title":"Bad year","body":"b","published_at":"2026-12-30T00:00:00+07:00",
           "action":{"type":"start_new_semester","academic_year":"2026-27","term":"Genap","semester":6}},
          {"id":"a4","title":"Bad term","body":"b","published_at":"2026-12-30T00:00:00+07:00",
           "action":{"type":"start_new_semester","academic_year":"2026/2027","term":"Summer","semester":6}},
          {"id":"a5","title":"Bad semester","body":"b","published_at":"2026-12-30T00:00:00+07:00",
           "action":{"type":"start_new_semester","academic_year":"2026/2027","term":"Genap","semester":99}}
        ]}
        """.trimIndent()
        val dto = RemoteJsonParser.parseAnnouncements(raw)
        assertEquals(5, dto.announcements.size)
        assertNotNull(dto.announcements[0].action)
        assertEquals("2026/2027", dto.announcements[0].action?.academicYear)
        assertNull(dto.announcements[1].action)
        assertNull(dto.announcements[2].action)
        assertNull(dto.announcements[3].action)
        assertNull(dto.announcements[4].action)
    }

    @Test
    fun malformedJsonThrows() {
        var threw = false
        try {
            RemoteJsonParser.parseAnnouncements("{not json")
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun rejectsNonHttpsApkUrlAndInvalidVersions() {
        val badUrl = """{"latest_version_code":2,"latest_version_name":"2","min_supported_version_code":1,"apk_url":"http://example.com/app.apk","changelog_id":"x"}"""
        var threwUrl = false
        try { RemoteJsonParser.parseUpdates(badUrl) } catch (e: IllegalArgumentException) { threwUrl = true }
        assertTrue(threwUrl)

        val badMin = """{"latest_version_code":1,"latest_version_name":"1","min_supported_version_code":2,"apk_url":"https://example.com/app.apk","changelog_id":"x"}"""
        var threwMin = false
        try { RemoteJsonParser.parseUpdates(badMin) } catch (e: IllegalArgumentException) { threwMin = true }
        assertTrue(threwMin)
    }

    @Test
    fun parsesValidUpdatesAndRoadmap() {
        val updates = RemoteJsonParser.parseUpdates(
            """{"latest_version_code":2,"latest_version_name":"2.0","min_supported_version_code":1,"apk_url":"https://example.com/app.apk","changelog_id":"x"}""",
        )
        assertEquals(2, updates.latestVersionCode)
        val roadmap = RemoteJsonParser.parseRoadmap(
            """{"prodi_list":[{"prodi_id":"informatika","prodi_name":"Informatika","milestones":[{"type":"PKL","semester_range":"5-6","summary":"s"}]}]}""",
        )
        assertEquals(1, roadmap.prodi_list.size)
        assertEquals("PKL", roadmap.prodi_list[0].milestones[0].type)
    }
}

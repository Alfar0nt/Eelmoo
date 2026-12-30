package id.eelmoo.app.data.remote

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object RemoteJsonParser {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = false
        explicitNulls = false
    }

    fun parseUpdates(raw: String): UpdatesDto {
        val updates = try {
            json.decodeFromString(UpdatesDto.serializer(), raw)
        } catch (e: Exception) {
            throw IllegalArgumentException("Payload updates tidak valid", e)
        }
        require(updates.minSupportedVersionCode <= updates.latestVersionCode) {
            "min_supported_version_code tidak boleh melebihi latest_version_code"
        }
        require(updates.apkUrl.startsWith("https://")) { "apk_url harus HTTPS" }
        return updates
    }

    fun parseAnnouncements(raw: String): AnnouncementsDto {
        val dto = try {
            json.decodeFromString(AnnouncementsDto.serializer(), raw)
        } catch (e: Exception) {
            throw IllegalArgumentException("Payload pengumuman tidak valid", e)
        }
        return dto.copy(
            announcements = dto.announcements.map { item ->
                item.copy(action = validActionOrNull(item.action))
            },
        )
    }

    fun parseRoadmap(raw: String): RoadmapDto =
        try {
            json.decodeFromString(RoadmapDto.serializer(), raw)
        } catch (e: Exception) {
            throw IllegalArgumentException("Payload roadmap tidak valid", e)
        }

    fun validActionOrNull(action: RemoteActionDto?): RemoteActionDto? {
        if (action == null) return null
        if (action.type != "start_new_semester") return null
        val year = action.academicYear ?: return null
        val term = action.term ?: return null
        val semester = action.semester ?: return null
        if (!Regex("^\\d{4}/\\d{4}$").matches(year)) return null
        if (term != "Ganjil" && term != "Genap") return null
        if (semester !in 1..14) return null
        return action
    }

    fun encodeUpdates(updates: UpdatesDto): String = json.encodeToString(UpdatesDto.serializer(), updates)
}

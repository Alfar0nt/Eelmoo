package id.eelmoo.app.portal

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

data class PortalPayload(
    val type: PayloadType,
    val json: String,
)

enum class PayloadType {
    ILMU2_COURSES,
    ILMU2_DEADLINES,
    SIAMIK_KRS,
    SIAMIK_PROFILE,
    SYNC_ERROR,
}

object PortalPayloadValidator {
    private const val MAX_JSON_BYTES = 64 * 1024
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(type: String, jsonText: String, pageUrl: String?): PortalPayload? {
        val payloadType = PayloadType.entries.firstOrNull { it.name == type } ?: return null
        if (jsonText.toByteArray(Charsets.UTF_8).size > MAX_JSON_BYTES) return null
        val element = runCatching { json.parseToJsonElement(jsonText) }.getOrNull() as? JsonObject ?: return null

        val valid = when (payloadType) {
            PayloadType.ILMU2_COURSES -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<Ilmu2CoursesPayload>(jsonText) }.isSuccess
            PayloadType.ILMU2_DEADLINES -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<Ilmu2DeadlinesPayload>(jsonText) }.isSuccess
            PayloadType.SIAMIK_KRS -> PortalOriginGuard.isSiamikPath(
                pageUrl,
                PortalOriginGuard.SIAMIK_KRS_PATH,
            ) && runCatching { json.decodeFromString<SiamikKrsPayload>(jsonText) }.isSuccess
            PayloadType.SIAMIK_PROFILE -> PortalOriginGuard.isSiamikPath(
                pageUrl,
                PortalOriginGuard.SIAMIK_PROFILE_PATH,
            ) && runCatching { json.decodeFromString<SiamikProfilePayloadDto>(jsonText) }.isSuccess
            PayloadType.SYNC_ERROR -> (PortalOriginGuard.isIlmu2(pageUrl) || PortalOriginGuard.isSiamik(pageUrl)) &&
                runCatching { json.decodeFromString<SyncErrorPayload>(jsonText) }.isSuccess
        }
        if (!valid) return null
        return PortalPayload(type = payloadType, json = element.toString())
    }
}

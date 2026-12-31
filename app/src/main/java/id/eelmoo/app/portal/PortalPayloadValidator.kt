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
    ILMU2_EMPTY,
    ILMU2_AUTH_REQUIRED,
    SIAMIK_KRS,
    SIAMIK_PROFILE,
    SIAMIK_SYNC,
    SIAMIK_AUTH_REQUIRED,
    SYNC_ERROR,
}

object PortalPayloadValidator {
    private const val MAX_JSON_BYTES = 64 * 1024
    private const val MAX_SYNC_JSON_BYTES = 256 * 1024
    private const val MAX_ROWS = 500
    private const val MAX_TEXT = 200
    private const val MAX_NOTE = 300
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(type: String, jsonText: String, pageUrl: String?): PortalPayload? {
        val payloadType = PayloadType.entries.firstOrNull { it.name == type } ?: return null
        val limit = if (payloadType == PayloadType.SIAMIK_SYNC) MAX_SYNC_JSON_BYTES else MAX_JSON_BYTES
        if (jsonText.toByteArray(Charsets.UTF_8).size > limit) return null
        val element = runCatching { json.parseToJsonElement(jsonText) }.getOrNull() as? JsonObject ?: return null

        val valid = when (payloadType) {
            PayloadType.ILMU2_COURSES -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<Ilmu2CoursesPayload>(jsonText) }.isSuccess
            PayloadType.ILMU2_DEADLINES -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<Ilmu2DeadlinesPayload>(jsonText) }.isSuccess
            PayloadType.ILMU2_EMPTY -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<AuthRequiredPayload>(jsonText) }.isSuccess
            PayloadType.ILMU2_AUTH_REQUIRED -> PortalOriginGuard.isIlmu2(pageUrl) &&
                runCatching { json.decodeFromString<AuthRequiredPayload>(jsonText) }.isSuccess
            PayloadType.SIAMIK_KRS -> PortalOriginGuard.isSiamikPath(
                pageUrl,
                PortalOriginGuard.SIAMIK_KRS_PATH,
            ) && runCatching { json.decodeFromString<SiamikKrsPayload>(jsonText) }.isSuccess
            PayloadType.SIAMIK_PROFILE -> PortalOriginGuard.isSiamikPath(
                pageUrl,
                PortalOriginGuard.SIAMIK_PROFILE_PATH,
            ) && runCatching { json.decodeFromString<SiamikProfilePayloadDto>(jsonText) }.isSuccess
            PayloadType.SIAMIK_SYNC -> PortalOriginGuard.isSiamikPath(
                pageUrl,
                PortalOriginGuard.SIAMIK_PROFILE_PATH,
            ) && runCatching {
                val sync = json.decodeFromString<SiamikSyncPayload>(jsonText)
                validSync(sync)
            }.getOrDefault(false)
            PayloadType.SIAMIK_AUTH_REQUIRED -> PortalOriginGuard.isSiamik(pageUrl) &&
                runCatching { json.decodeFromString<AuthRequiredPayload>(jsonText) }.isSuccess
            PayloadType.SYNC_ERROR -> (PortalOriginGuard.isIlmu2(pageUrl) || PortalOriginGuard.isSiamik(pageUrl)) &&
                runCatching { json.decodeFromString<SyncErrorPayload>(jsonText) }.isSuccess
        }
        if (!valid) return null
        return PortalPayload(type = payloadType, json = element.toString())
    }

    private fun validSync(sync: SiamikSyncPayload): Boolean {
        if (sync.profile == null && sync.krs == null && sync.presensi == null && sync.transkrip == null) {
            return false
        }
        sync.profile?.let { profile ->
            if (!validText(profile.nama, 120) || !validText(profile.npm, 40) || !validText(profile.prodi, 120)) {
                return false
            }
        }
        sync.krs?.let { rows ->
            if (rows.size > MAX_ROWS) return false
            rows.forEach { row ->
                if (!validText(row.nama, MAX_TEXT)) return false
                if (!optionalText(row.kode, 40) || !optionalText(row.kelas, 40) ||
                    !optionalText(row.ruang, 80) || !optionalText(row.tanggal, 40)
                ) {
                    return false
                }
                if (row.sks != null && row.sks !in 1..24) return false
            }
        }
        sync.presensi?.let { rows ->
            if (rows.size > MAX_ROWS) return false
            rows.forEach { row ->
                if (!validText(row.nama, MAX_TEXT)) return false
                if (!optionalText(row.kode, 40) || !optionalText(row.kelas, 40) ||
                    !optionalText(row.kehadiran, 40)
                ) {
                    return false
                }
                if (row.sks != null && row.sks !in 0.0..24.0) return false
                if (row.persentase != null && row.persentase !in 0.0..100.0) return false
            }
        }
        sync.transkrip?.let { rows ->
            if (rows.size > MAX_ROWS) return false
            rows.forEach { row ->
                if (!validText(row.semester, 40) || !validText(row.nama, MAX_TEXT)) return false
                if (!optionalText(row.kode, 40) || !optionalText(row.nilai, 20) ||
                    !optionalText(row.keterangan, MAX_NOTE)
                ) {
                    return false
                }
                if (row.sks != null && row.sks !in 0.0..24.0) return false
                if (row.kredit != null && row.kredit !in 0.0..100.0) return false
                if (row.nTimesK != null && row.nTimesK !in 0.0..500.0) return false
            }
        }
        return true
    }

    private fun validText(value: String?, maxLength: Int): Boolean =
        !value.isNullOrBlank() && value.length <= maxLength

    private fun optionalText(value: String?, maxLength: Int): Boolean =
        value == null || value.length <= maxLength
}
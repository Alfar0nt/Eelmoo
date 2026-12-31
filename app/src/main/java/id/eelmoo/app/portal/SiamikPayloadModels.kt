package id.eelmoo.app.portal

import kotlinx.serialization.Serializable

@Serializable
data class SiamikKrsRowDto(
    val kode: String? = null,
    val nama: String,
    val sks: Int? = null,
    val kelas: String? = null,
    val ruang: String? = null,
    val tanggal: String? = null,
)

@Serializable
data class SiamikKrsPayload(
    val rows: List<SiamikKrsRowDto>,
)

@Serializable
data class SiamikProfilePayloadDto(
    val nama: String,
    val npm: String,
    val prodi: String,
)

@Serializable
data class SiamikPresensiDto(
    val kode: String? = null,
    val nama: String,
    val sks: Double? = null,
    val kelas: String? = null,
    val kehadiran: String? = null,
    val persentase: Double? = null,
)

@Serializable
data class SiamikTranscriptDto(
    val semester: String,
    val kode: String? = null,
    val nama: String,
    val sks: Double? = null,
    val nilai: String? = null,
    val kredit: Double? = null,
    val nTimesK: Double? = null,
    val keterangan: String? = null,
)

@Serializable
data class SiamikSyncPayload(
    val profile: SiamikProfilePayloadDto? = null,
    val krs: List<SiamikKrsRowDto>? = null,
    val presensi: List<SiamikPresensiDto>? = null,
    val transkrip: List<SiamikTranscriptDto>? = null,
)

@Serializable
data class SyncErrorPayload(
    val message: String,
)

@Serializable
data class AuthRequiredPayload(
    val message: String? = null,
)
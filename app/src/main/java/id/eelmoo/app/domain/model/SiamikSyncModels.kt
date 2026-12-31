package id.eelmoo.app.domain.model

data class SiamikTranscriptRow(
    val semester: String,
    val code: String? = null,
    val courseName: String,
    val sks: Double? = null,
    val grade: String? = null,
    val credit: Double? = null,
    val weighted: Double? = null,
    val note: String? = null,
)

data class SiamikPresensiRow(
    val code: String? = null,
    val courseName: String,
    val sks: Double? = null,
    val className: String? = null,
    val attendanceText: String? = null,
    val attendancePercent: Double? = null,
)
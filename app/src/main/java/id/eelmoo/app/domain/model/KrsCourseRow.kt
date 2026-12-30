package id.eelmoo.app.domain.model

data class KrsCourseRow(
    val kode: String? = null,
    val nama: String,
    val sks: Int? = null,
    val kelas: String? = null,
    val ruang: String? = null,
    val dosen: String? = null,
    val dayOfWeek: Int? = null,
    val startMinutes: Int? = null,
    val endMinutes: Int? = null,
)

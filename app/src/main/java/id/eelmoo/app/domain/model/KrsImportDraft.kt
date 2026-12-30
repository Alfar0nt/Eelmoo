package id.eelmoo.app.domain.model

data class KrsHeader(
    val nama: String? = null,
    val npm: String? = null,
    val semester: Int? = null,
)

data class KrsImportDraft(
    val rows: List<KrsCourseRow>,
    val header: KrsHeader = KrsHeader(),
)

data class KrsImportResult(
    val added: Int,
    val updated: Int,
)

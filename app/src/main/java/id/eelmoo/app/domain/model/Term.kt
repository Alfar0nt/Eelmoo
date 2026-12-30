package id.eelmoo.app.domain.model

import id.eelmoo.app.data.entity.SemesterEntity

enum class Term(val label: String) {
    GANJIL("Ganjil"),
    GENAP("Genap"),
}

data class RolloverTarget(
    val academicYear: String,
    val term: Term,
    val number: Int,
)

data class RolloverResult(
    val semester: SemesterEntity,
    val created: Boolean,
    val reactivated: Boolean,
)

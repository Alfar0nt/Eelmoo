package id.eelmoo.app.ui.legal

import androidx.annotation.StringRes
import id.eelmoo.app.R

enum class LegalDocument(val route: String) {
    PRIVACY_POLICY("privasi"),
    TERMS_OF_SERVICE("syarat"),
}

@StringRes
fun legalTitleRes(doc: LegalDocument): Int = when (doc) {
    LegalDocument.PRIVACY_POLICY -> R.string.legal_privacy_title
    LegalDocument.TERMS_OF_SERVICE -> R.string.legal_terms_title
}

@StringRes
fun legalBodyRes(doc: LegalDocument): Int = when (doc) {
    LegalDocument.PRIVACY_POLICY -> R.string.legal_privacy_body
    LegalDocument.TERMS_OF_SERVICE -> R.string.legal_terms_body
}

fun legalDocumentFromRoute(raw: String?): LegalDocument? =
    LegalDocument.entries.firstOrNull { it.route == raw }

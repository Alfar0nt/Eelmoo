package id.eelmoo.app.data.repository

import id.eelmoo.app.domain.model.KrsImportDraft
import id.eelmoo.app.domain.model.SiamikProfilePayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface DraftStore {
    fun clear()
}

class KrsDraftStore : DraftStore {
    private val _draft = MutableStateFlow<KrsImportDraft?>(null)
    val draft: StateFlow<KrsImportDraft?> = _draft.asStateFlow()

    fun set(draft: KrsImportDraft?) {
        _draft.value = draft
    }

    override fun clear() {
        _draft.value = null
    }
}

class ProfileDraftStore : DraftStore {
    private val _draft = MutableStateFlow<SiamikProfilePayload?>(null)
    val draft: StateFlow<SiamikProfilePayload?> = _draft.asStateFlow()

    fun set(draft: SiamikProfilePayload?) {
        _draft.value = draft
    }

    override fun clear() {
        _draft.value = null
    }
}

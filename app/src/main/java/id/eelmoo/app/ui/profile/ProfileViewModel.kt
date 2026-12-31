package id.eelmoo.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.data.repository.ProfileDraftStore
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.SiamikProfilePayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val nama: String = "",
    val npm: String = "",
    val prodi: String = "",
    val semesterNumber: Int? = null,
    val semesterInput: String = "",
    val hasProfile: Boolean = false,
    val hasActiveSemester: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
    val draftPreview: SiamikProfilePayload? = null,
    val showDraftConfirmation: Boolean = false,
)

private data class ProfileForm(
    val nama: String,
    val npm: String,
    val prodi: String,
    val semester: String,
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val semesterRepository: SemesterRepository,
    private val profileDraftStore: ProfileDraftStore,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val form = MutableStateFlow<ProfileForm?>(null)
    private val saving = MutableStateFlow(false)
    private val status = MutableStateFlow<ProfileStatus?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        profileRepository.observeProfile(),
        semesterRepository.observeActive(),
        profileDraftStore.draft,
        form,
        saving,
        status,
    ) { values ->
        val profile = values[0] as ProfileEntity?
        val active = values[1] as id.eelmoo.app.data.entity.SemesterEntity?
        val draft = values[2] as SiamikProfilePayload?
        val editing = values[3] as ProfileForm?
        val isSaving = values[4] as Boolean
        val currentStatus = values[5] as ProfileStatus?
        val base = editing ?: ProfileForm(
            nama = profile?.nama.orEmpty(),
            npm = profile?.npm.orEmpty(),
            prodi = profile?.prodi.orEmpty(),
            semester = active?.number?.toString().orEmpty(),
        )
        ProfileUiState(
            nama = base.nama,
            npm = base.npm,
            prodi = base.prodi,
            semesterNumber = active?.number,
            semesterInput = base.semester,
            hasProfile = profile != null,
            hasActiveSemester = active != null,
            isSaving = isSaving,
            error = currentStatus?.error,
            saved = currentStatus?.saved == true,
            draftPreview = draft,
            showDraftConfirmation = draft != null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ProfileUiState(),
    )

    fun updateNama(value: String) = updateForm { it.copy(nama = value) }
    fun updateNpm(value: String) = updateForm { it.copy(npm = value) }
    fun updateProdi(value: String) = updateForm { it.copy(prodi = value) }
    fun updateSemester(value: String) = updateForm { it.copy(semester = value.filter { ch -> ch.isDigit() }) }

    fun acceptDraft() {
        val draft = profileDraftStore.draft.value ?: return
        val active = uiState.value.semesterNumber?.toString().orEmpty()
        form.value = ProfileForm(
            nama = draft.nama,
            npm = draft.npm,
            prodi = draft.prodi,
            semester = active,
        )
        status.value = null
        profileDraftStore.clear()
    }

    fun dismissDraft() {
        profileDraftStore.clear()
    }

    fun save() {
        if (saving.value) return
        val state = uiState.value
        val nama = state.nama.trim()
        val npm = state.npm.trim()
        val prodi = state.prodi.trim()
        val semester = (form.value?.semester ?: state.semesterInput).trim().toIntOrNull()
        val error = when {
            nama.isBlank() -> "Nama wajib diisi"
            npm.isBlank() -> "NPM wajib diisi"
            prodi.isBlank() -> "Program studi wajib diisi"
            semester == null || semester !in 1..14 -> "Semester harus antara 1 dan 14"
            !state.hasActiveSemester -> "Semester aktif belum tersedia"
            else -> null
        }
        if (error != null) {
            status.value = ProfileStatus(error = error)
            return
        }
        saving.value = true
        status.value = null
        viewModelScope.launch {
            try {
                profileRepository.saveProfile(
                    ProfileEntity(
                        nama = nama,
                        npm = npm,
                        prodi = prodi,
                        updatedAt = nowProvider(),
                    ),
                )
                if (state.semesterNumber != semester) {
                    semesterRepository.updateActiveNumber(semester!!)
                }
                form.value = null
                Feedback.bus.success("Profil disimpan")
                status.value = ProfileStatus(saved = true)
            } catch (e: Exception) {
                Feedback.bus.error("Gagal menyimpan profil")
                status.value = ProfileStatus(error = e.message ?: "Profil gagal disimpan")
            }
                status.value = ProfileStatus(error = e.message ?: "Profil gagal disimpan")
            } finally {
                saving.value = false
            }
        }
    }

    private fun updateForm(transform: (ProfileForm) -> ProfileForm) {
        val state = uiState.value
        val current = form.value ?: ProfileForm(
            nama = state.nama,
            npm = state.npm,
            prodi = state.prodi,
            semester = state.semesterNumber?.toString().orEmpty(),
        )
        form.value = transform(current)
        status.value = null
    }

    private data class ProfileStatus(
        val error: String? = null,
        val saved: Boolean = false,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(
                profileRepository = container.profileRepository,
                semesterRepository = container.semesterRepository,
                profileDraftStore = container.profileDraftStore,
            ) as T
        }
    }
}

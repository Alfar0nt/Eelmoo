package id.eelmoo.app.ui.portal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.krs.LecturerExtractor
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.KrsDraftStore
import id.eelmoo.app.data.repository.ProfileDraftStore
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsHeader
import id.eelmoo.app.domain.model.KrsImportDraft
import id.eelmoo.app.domain.model.SiamikPresensiRow
import id.eelmoo.app.domain.model.SiamikProfilePayload
import id.eelmoo.app.domain.model.SiamikTranscriptRow
import id.eelmoo.app.portal.AuthRequiredPayload
import id.eelmoo.app.portal.Ilmu2CoursesPayload
import id.eelmoo.app.portal.Ilmu2DeadlinesPayload
import id.eelmoo.app.portal.PayloadType
import id.eelmoo.app.portal.PortalOriginGuard
import id.eelmoo.app.portal.PortalPayload
import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.portal.SiamikAutofillScript
import id.eelmoo.app.portal.SiamikKrsPayload
import id.eelmoo.app.portal.SiamikProfilePayloadDto
import id.eelmoo.app.portal.SiamikSession
import id.eelmoo.app.portal.SiamikSyncPayload
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.portal.SyncErrorPayload
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class PortalViewModel(
    private val settingsRepository: SettingsRepository,
    private val credentialStore: SecureCredentialStore,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository,
    private val ilmu2SyncRepository: Ilmu2SyncRepository,
    private val krsDraftStore: KrsDraftStore,
    private val profileDraftStore: ProfileDraftStore,
    private val profileRepository: ProfileRepository,
    private val siamikAcademicRepository: SiamikAcademicRepository,
    initialRequest: PortalRequest = PortalRequest.NONE,
    private val siamikCookieHeader: () -> String? = { null },
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val json = Json { ignoreUnknownKeys = true }
    private val syncMutex = Mutex()
    private val _uiState = MutableStateFlow(PortalUiState())
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()
    private var pendingRemember = false
    private var syncBothPending = false
    private var hiddenSync = false

    init {
        viewModelScope.launch {
            settingsRepository.consentNeverShowAgain.collect { never ->
                _uiState.update {
                    it.copy(
                        consentNeverShowAgain = never,
                        consentAccepted = it.consentAccepted || never,
                        showConsent = if (never) false else it.showConsent,
                    )
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.siamikAutofillEnabled.collect { enabled ->
                _uiState.update { it.copy(autofillEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            credentialStore.hasCredentials.collect { has ->
                _uiState.update { it.copy(hasCredentials = has) }
            }
        }
        viewModelScope.launch {
            profileRepository.observeProfile().collect { profile ->
                _uiState.update { it.copy(profileName = profile?.nama.orEmpty()) }
            }
        }
        if (initialRequest != PortalRequest.NONE) startRequest(initialRequest)
    }

    /** Starts a request as a background sync; the login prompt takes over if the session is missing. */
    fun startRequest(request: PortalRequest) {
        if (request == PortalRequest.NONE) return
        hiddenSync = true
        syncBothPending = false
        selectRequest(request)
    }

    /** Returns to the Portal landing page without cancelling an in-flight background sync. */
    fun showLanding() {
        val state = _uiState.value
        if (!state.showWebView && !state.showLoginPrompt && state.error == null) return
        _uiState.update {
            it.copy(
                showWebView = false,
                showLoginPrompt = false,
                request = if (it.isSyncing) it.request else PortalRequest.NONE,
                pendingSyncTab = if (it.isSyncing) it.pendingSyncTab else null,
                error = if (it.isSyncing) it.error else null,
            )
        }
    }

    fun selectTab(tab: PortalTab) {
        DebugLog.record("PORTAL", "tab selected=${tab.name}")
        hiddenSync = false
        val url = if (tab == PortalTab.ILMU2) {
            PortalUrls.ILMU2_HOME
        } else {
            SiamikSession.startUrl(siamikCookieHeader(), PortalUrls.SIAMIK_HOME)
        }
        _uiState.update {
            it.copy(
                tab = tab,
                request = PortalRequest.NONE,
                startUrl = url,
                urlToken = it.urlToken + 1,
                showConsent = it.showConsent || (tab == PortalTab.SIAMIK && !it.consentAccepted),
                showWebView = true,
                showLoginPrompt = false,
                pendingSyncTab = null,
                isSyncing = false,
                error = null,
            )
        }
    }

    fun syncIlmu2() {
        hiddenSync = true
        syncBothPending = false
        startIlmu2Sync()
    }

    fun syncBoth() {
        hiddenSync = true
        syncBothPending = true
        startIlmu2Sync()
    }

    private fun startIlmu2Sync() {
        DebugLog.record("ILMU2", "sync start hidden=$hiddenSync")
            _uiState.update {
                it.copy(
                    tab = PortalTab.ILMU2,
                    request = PortalRequest.SYNC,
                    startUrl = PortalUrls.ILMU2_HOME,
                    urlToken = it.urlToken + 1,
                    showWebView = !hiddenSync,
                    showLoginPrompt = false,
                    pendingSyncTab = null,
                    error = null,
                    isSyncing = true,
                    ilmu2EmptyDismissed = false,
                )
            }
    }

    fun openIlmu2() {
        DebugLog.record("ILMU2", "open")
        hiddenSync = false
        _uiState.update {
            it.copy(
                tab = PortalTab.ILMU2,
                request = PortalRequest.NONE,
                startUrl = PortalUrls.ILMU2_HOME,
                urlToken = it.urlToken + 1,
                showWebView = true,
                showLoginPrompt = false,
                pendingSyncTab = null,
                error = null,
            )
        }
    }

    fun openSiamik() {
        DebugLog.record("SIAMIK", "open")
        hiddenSync = false
        _uiState.update {
            it.copy(
                tab = PortalTab.SIAMIK,
                request = PortalRequest.NONE,
                startUrl = SiamikSession.startUrl(siamikCookieHeader(), PortalUrls.SIAMIK_HOME),
                urlToken = it.urlToken + 1,
                showWebView = true,
                showLoginPrompt = false,
                pendingSyncTab = null,
                showConsent = it.showConsent || !it.consentAccepted,
                error = null,
            )
        }
    }

    fun backToPortal() {
        hiddenSync = false
        syncBothPending = false
        _uiState.update {
            it.copy(
                showWebView = false,
                showLoginPrompt = false,
                request = PortalRequest.NONE,
                pendingSyncTab = null,
                isSyncing = false,
                error = null,
            )
        }
    }

    fun dismissLoginPrompt() {
        _uiState.update { it.copy(showLoginPrompt = false, pendingSyncTab = null) }
    }

    /** Opens the login page in the WebView for the tab that blocked the last sync. */
    fun confirmLoginPrompt() {
        val tab = _uiState.value.loginPromptTab
        val loginUrl = if (tab == PortalTab.ILMU2) PortalUrls.ILMU2_LOGIN else PortalUrls.SIAMIK_LOGIN
        DebugLog.record("PORTAL", "login prompt -> webview tab=${tab.name}")
        _uiState.update {
            it.copy(
                tab = tab,
                showWebView = true,
                showLoginPrompt = false,
                startUrl = loginUrl,
                urlToken = it.urlToken + 1,
                isSyncing = false,
                pendingSyncTab = tab,
                error = null,
                showConsent = it.showConsent || (tab == PortalTab.SIAMIK && !it.consentAccepted),
            )
        }
    }

    fun syncSiamik() {
        hiddenSync = true
        syncBothPending = false
        selectRequest(PortalRequest.SYNC_SIAMIK)
    }

    fun requestKrs() = selectRequest(PortalRequest.KRS)

    fun requestProfile() = selectRequest(PortalRequest.PROFILE)

    private fun selectRequest(request: PortalRequest) {
        DebugLog.record("PORTAL", "request=${request.name}")
        val isSiamikSync = request == PortalRequest.KRS ||
            request == PortalRequest.PROFILE ||
            request == PortalRequest.SYNC_SIAMIK
        val url = when (request) {
            PortalRequest.SYNC -> PortalUrls.ILMU2_HOME
            PortalRequest.KRS, PortalRequest.PROFILE, PortalRequest.SYNC_SIAMIK ->
                SiamikSession.startUrl(siamikCookieHeader(), PortalUrls.SIAMIK_HOME)
            PortalRequest.NONE -> PortalUrls.SIAMIK_HOME
        }
        _uiState.update {
            it.copy(
                tab = if (request == PortalRequest.SYNC) PortalTab.ILMU2 else PortalTab.SIAMIK,
                request = request,
                startUrl = url,
                urlToken = it.urlToken + 1,
                showConsent = it.showConsent || (isSiamikSync && !it.consentAccepted),
                showWebView = !hiddenSync,
                showLoginPrompt = false,
                isSyncing = isSiamikSync || request == PortalRequest.SYNC,
                pendingSyncTab = null,
                syncResult = null,
                error = null,
            )
        }
    }

    fun refresh() {
        DebugLog.record("PORTAL", "page refresh")
        _uiState.update { it.copy(reloadSignal = it.reloadSignal + 1, error = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun dismissZeroIlmu2Hint() {
        _uiState.update { it.copy(zeroIlmu2Hint = false, ilmu2EmptyDismissed = true) }
    }

    fun confirmSyncKrs() {
        val hasDraft = !krsDraftStore.draft.value?.rows.isNullOrEmpty()
        val canOpen = hasDraft || (_uiState.value.syncResult?.krsCount ?: 0) > 0
        if (!canOpen) return
        _uiState.update {
            it.copy(krsReady = true, syncResult = null, request = PortalRequest.NONE)
        }
    }

    fun checkSyncProfile() {
        val canOpen = profileDraftStore.draft.value != null ||
            _uiState.value.syncResult?.hasProfile == true
        if (!canOpen) return
        _uiState.update {
            it.copy(profileReady = true, syncResult = null, request = PortalRequest.NONE)
        }
    }

    fun applySiamikSync() {
        val result = _uiState.value.syncResult ?: return
        viewModelScope.launch {
            runCatching {
                val now = nowProvider()
                val semester = semesterRepository.getActive()
                    ?: semesterRepository.ensureInitial(now)
                val draft = profileDraftStore.draft.value
                if (draft != null && draft.nama.isNotBlank() && draft.npm.isNotBlank() && draft.prodi.isNotBlank()) {
                    val normalized = draft.copy(
                        nama = draft.nama.trim().replace(Regex("\\s+"), " "),
                        npm = draft.npm.trim(),
                        prodi = draft.prodi.trim().replace(Regex("\\s+"), " "),
                    )
                    val saved = profileRepository.observeProfile().first()
                    val same = saved != null &&
                        canonicalText(saved.nama) == canonicalText(normalized.nama) &&
                        saved.npm.trim() == normalized.npm &&
                        canonicalText(saved.prodi) == canonicalText(normalized.prodi)
                    if (!same) {
                        profileRepository.saveProfile(
                            ProfileEntity(
                                nama = normalized.nama,
                                npm = normalized.npm,
                                prodi = normalized.prodi,
                                updatedAt = now,
                            ),
                        )
                    }
                    profileDraftStore.clear()
                }
                val krsDraft = krsDraftStore.draft.value
                val krsRows = krsDraft?.rows.orEmpty().filter { it.nama.isNotBlank() }
                if (krsRows.isNotEmpty()) {
                    courseRepository.importCourses(semester.id, krsRows)
                }
                if (krsDraft != null) krsDraftStore.clear()
                val detected = result.detectedSemester
                if (detected != null && detected != semester.number) {
                    semesterRepository.updateActiveNumber(detected)
                }
                DebugLog.record(
                    "SIAMIK",
                    "apply both profile=${draft != null} krs=${krsRows.size} semester=$detected",
                )
                Feedback.bus.success("Data SIAMIK diterapkan")
                _uiState.update {
                    it.copy(syncResult = null, error = null, request = PortalRequest.NONE)
                }
            }.onFailure {
                DebugLog.record("SIAMIK", "apply failed")
                Feedback.bus.error("Gagal menerapkan data SIAMIK")
                _uiState.update { it.copy(error = "Gagal menerapkan data SIAMIK.") }
            }
        }
    }

    fun dismissSyncResult() {
        _uiState.update { it.copy(syncResult = null) }
    }

    fun consumeKrsReady() {
        _uiState.update { it.copy(krsReady = false, request = PortalRequest.NONE) }
    }

    fun consumeProfileReady() {
        _uiState.update { it.copy(profileReady = false, request = PortalRequest.NONE) }
    }

    fun requestRemember() {
        if (_uiState.value.autofillEnabled) {
            viewModelScope.launch {
                credentialStore.clear()
                settingsRepository.setSiamikAutofillEnabled(false)
                Feedback.bus.success("Kredensial dihapus")
            }
            return
        }
        if (!_uiState.value.consentAccepted) {
            pendingRemember = true
            _uiState.update { it.copy(showConsent = true) }
        } else {
            _uiState.update { it.copy(showCredentialDialog = true) }
        }
    }

    fun acceptConsent(neverShowAgain: Boolean) {
        if (neverShowAgain) {
            viewModelScope.launch { settingsRepository.setConsentNeverShowAgain(true) }
        }
        val openCredentials = pendingRemember
        pendingRemember = false
        _uiState.update {
            it.copy(
                consentAccepted = true,
                showConsent = false,
                consentNeverShowAgain = it.consentNeverShowAgain || neverShowAgain,
                showCredentialDialog = openCredentials,
            )
        }
    }

    fun declineConsent() {
        pendingRemember = false
        _uiState.update { it.copy(showConsent = false, showCredentialDialog = false) }
    }

    fun dismissCredentialDialog() {
        _uiState.update { it.copy(showCredentialDialog = false) }
    }

    fun saveCredentials(npm: String, password: String) {
        if (!_uiState.value.consentAccepted || npm.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            try {
                credentialStore.save(npm.trim(), password)
                settingsRepository.setSiamikAutofillEnabled(true)
                Feedback.bus.success("Kredensial disimpan")
                _uiState.update { it.copy(showCredentialDialog = false, autofillEnabled = true) }
            } catch (e: Exception) {
                Feedback.bus.error("Gagal menyimpan kredensial")
            }
        }
    }

    fun onPageVisited(url: String?) {
        if (url == null) return
        resumePendingSync(url)
        val state = _uiState.value
        val isSiamikRequest = state.request == PortalRequest.SYNC_SIAMIK ||
            state.request == PortalRequest.KRS ||
            state.request == PortalRequest.PROFILE
        if (!isSiamikRequest) return
        if (PortalOriginGuard.isSiamikLogin(url)) {
            _uiState.update {
                it.copy(
                    error = SIAMIK_AUTH_MESSAGE,
                    isSyncing = false,
                    showLoginPrompt = !it.showWebView,
                    loginPromptTab = PortalTab.SIAMIK,
                )
            }
            return
        }
        if (PortalOriginGuard.isSiamik(url)) {
            _uiState.update { it.copy(error = null, showLoginPrompt = false) }
        }
    }

    private fun resumePendingSync(url: String) {
        val state = _uiState.value
        val pending = state.pendingSyncTab ?: return
        val authenticated = when (pending) {
            PortalTab.ILMU2 -> PortalOriginGuard.isIlmu2(url) && !url.contains("/login/", ignoreCase = true)
            PortalTab.SIAMIK -> PortalOriginGuard.isSiamik(url) && !PortalOriginGuard.isSiamikLogin(url)
        }
        if (!authenticated) return
        val request = state.request
        DebugLog.record("PORTAL", "resume sync after login tab=${pending.name} request=${request.name}")
        _uiState.update { it.copy(pendingSyncTab = null) }
        when (request) {
            PortalRequest.SYNC -> {
                hiddenSync = true
                startIlmu2Sync()
            }
            PortalRequest.SYNC_SIAMIK, PortalRequest.KRS, PortalRequest.PROFILE -> {
                hiddenSync = true
                selectRequest(request)
            }
            PortalRequest.NONE -> Unit
        }
    }

    fun onWebError(message: String) {
        DebugLog.record("PORTAL", "web error=${message.take(120)}")
        _uiState.update { it.copy(error = message, isSyncing = false) }
    }

    suspend fun autofillScriptFor(url: String?, nonce: String): String? {
        val state = _uiState.value
        if (!state.consentAccepted || !state.autofillEnabled) return null
        if (!PortalOriginGuard.isSiamikLogin(url)) return null
        val credentials = credentialStore.read() ?: return null
        return SiamikAutofillScript.build(credentials.first, credentials.second, nonce)
    }

    fun onPayload(payload: PortalPayload) {
        viewModelScope.launch {
            runCatching {
                when (payload.type) {
                    PayloadType.ILMU2_COURSES -> handleCourses(payload)
                    PayloadType.ILMU2_DEADLINES -> handleDeadlines(payload)
                    PayloadType.ILMU2_EMPTY -> handleIlmu2Empty()
                    PayloadType.ILMU2_AUTH_REQUIRED -> handleIlmu2AuthRequired()
                    PayloadType.SIAMIK_KRS -> handleKrs(payload)
                    PayloadType.SIAMIK_PROFILE -> handleProfile(payload)
                    PayloadType.SIAMIK_SYNC -> handleSiamikSync(payload)
                    PayloadType.SIAMIK_AUTH_REQUIRED -> handleSiamikAuthRequired()
                    PayloadType.SYNC_ERROR -> {
                        val error = json.decodeFromString<SyncErrorPayload>(payload.json)
                        DebugLog.record("PORTAL", "sync error")
                        _uiState.update { it.copy(error = error.message, isSyncing = false) }
                    }
                }
            }.onFailure {
                DebugLog.record("PORTAL", "payload error type=${payload.type.name}")
                _uiState.update { it.copy(error = "Portal gagal memproses data.", isSyncing = false) }
            }
        }
    }

    private suspend fun handleCourses(payload: PortalPayload) {
        syncMutex.withLock {
            val courses = json.decodeFromString<Ilmu2CoursesPayload>(payload.json).courses
            val semester = semesterRepository.getActive()
                ?: semesterRepository.ensureInitial(nowProvider())
            val mapped = courses.map {
                Ilmu2CoursePayload(
                    courseId = it.id,
                    title = it.title,
                    lecturer = LecturerExtractor.extractLecturer(it.title),
                )
            }
            ilmu2SyncRepository.applyCourses(semester.id, mapped)
            DebugLog.record("ILMU2", "courses synced count=${mapped.size}")
            _uiState.update {
                it.copy(
                    ilmu2State = if (mapped.isEmpty()) Ilmu2SyncState.EMPTY else Ilmu2SyncState.SYNCED,
                    zeroIlmu2Hint = false,
                    ilmu2EmptyDismissed = false,
                    lastSyncLabel = "Sinkron terakhir ${clock(nowProvider())}",
                    error = null,
                )
            }
        }
    }

    private suspend fun handleIlmu2Empty() {
        DebugLog.record("ILMU2", "state=empty")
        syncMutex.withLock {
            val semester = semesterRepository.getActive()
                ?: semesterRepository.ensureInitial(nowProvider())
            ilmu2SyncRepository.applyCourses(semester.id, emptyList())
            _uiState.update {
                it.copy(
                    ilmu2State = Ilmu2SyncState.EMPTY,
                    zeroIlmu2Hint = false,
                    ilmu2EmptyDismissed = false,
                    lastSyncLabel = "Sinkron terakhir ${clock(nowProvider())}",
                    error = null,
                )
            }
        }
        finishIlmu2Sync()
    }

    private fun handleIlmu2AuthRequired() {
        DebugLog.record("ILMU2", "state=auth_required")
        val state = _uiState.value
        val prompt = state.request == PortalRequest.SYNC && !state.showWebView
        _uiState.update {
            it.copy(
                ilmu2State = Ilmu2SyncState.AUTH_REQUIRED,
                zeroIlmu2Hint = false,
                isSyncing = if (prompt) false else it.isSyncing,
                showLoginPrompt = prompt,
                loginPromptTab = PortalTab.ILMU2,
            )
        }
    }

    private suspend fun handleDeadlines(payload: PortalPayload) {
        syncMutex.withLock {
            val deadlines = json.decodeFromString<Ilmu2DeadlinesPayload>(payload.json).deadlines
            val semester = semesterRepository.getActive()
                ?: semesterRepository.ensureInitial(nowProvider())
            DebugLog.record("ILMU2", "deadlines synced count=${deadlines.size}")
            if (isIlmu2SyncActive()) Feedback.bus.success("Sinkronisasi Ilmu2 berhasil")
            ilmu2SyncRepository.applyDeadlines(
                semester.id,
                deadlines.map {
                    val dueAt = if (it.timestart < 100_000_000_000L) it.timestart * 1000 else it.timestart
                    Ilmu2DeadlinePayload(
                        externalId = it.id,
                        title = it.title,
                        dueAt = dueAt,
                        component = it.component,
                        eventType = it.eventtype,
                        url = it.url,
                        courseId = it.courseId,
                        courseName = it.courseName,
                        isDone = it.submitted,
                    )
                },
            )
        }
        finishIlmu2Sync()
    }

    private fun isIlmu2SyncActive(): Boolean {
        val state = _uiState.value
        return hiddenSync || state.request == PortalRequest.SYNC || state.isSyncing
    }

    private fun finishIlmu2Sync() {
        if (!isIlmu2SyncActive()) return
        if (syncBothPending) {
            DebugLog.record("PORTAL", "continue sync both -> SIAMIK")
            selectRequest(PortalRequest.SYNC_SIAMIK)
        } else {
            hiddenSync = false
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    request = PortalRequest.NONE,
                    showWebView = false,
                    showLoginPrompt = false,
                    pendingSyncTab = null,
                )
            }
        }
    }

    private suspend fun handleKrs(payload: PortalPayload) {
        val rows = json.decodeFromString<SiamikKrsPayload>(payload.json).rows
        DebugLog.record("SIAMIK", "krs synced rows=${rows.size}")
        krsDraftStore.set(
            KrsImportDraft(
                rows = rows.map {
                    KrsCourseRow(
                        kode = it.kode,
                        nama = it.nama,
                        sks = it.sks,
                        kelas = it.kelas,
                        ruang = it.ruang,
                    )
                },
                header = KrsHeader(),
            ),
        )
            hiddenSync = false
            _uiState.update {
                it.copy(
                    krsReady = it.request == PortalRequest.KRS,
                    isSyncing = false,
                    error = null,
                    showWebView = false,
                    showLoginPrompt = false,
                )
            }
    }

    private suspend fun handleProfile(payload: PortalPayload) {
        val profile = json.decodeFromString<SiamikProfilePayloadDto>(payload.json)
        DebugLog.record("SIAMIK", "profile synced")
        offerProfileDraft(
            SiamikProfilePayload(
                nama = profile.nama,
                npm = profile.npm,
                prodi = profile.prodi,
            ),
        )
        hiddenSync = false
        _uiState.update {
            it.copy(
                profileReady = it.request == PortalRequest.PROFILE,
                isSyncing = false,
                error = null,
                showWebView = false,
                showLoginPrompt = false,
            )
        }
    }

    private suspend fun offerProfileDraft(profile: SiamikProfilePayload): Boolean {
        val normalized = profile.copy(
            nama = profile.nama.trim().replace(Regex("\\s+"), " "),
            npm = profile.npm.trim(),
            prodi = profile.prodi.trim().replace(Regex("\\s+"), " "),
        )
        if (normalized.nama.isBlank() || normalized.npm.isBlank() || normalized.prodi.isBlank()) {
            return false
        }
        val saved = profileRepository.observeProfile().first()
        val same = saved != null &&
            canonicalText(saved.nama) == canonicalText(normalized.nama) &&
            saved.npm.trim() == normalized.npm &&
            canonicalText(saved.prodi) == canonicalText(normalized.prodi)
        if (same) {
            profileDraftStore.clear()
        } else {
            profileDraftStore.set(normalized)
        }
        return true
    }

    private fun canonicalText(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFC)
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)

    private suspend fun handleSiamikSync(payload: PortalPayload) {
        DebugLog.record("SIAMIK", "sync start")
        val fromSyncBoth = syncBothPending
        Feedback.bus.success("Sinkronisasi SIAMIK berhasil")
        syncMutex.withLock {
            val sync = json.decodeFromString<SiamikSyncPayload>(payload.json)
            val now = nowProvider()
            val profile = sync.profile
            if (profile != null) {
                offerProfileDraft(
                    SiamikProfilePayload(
                        nama = profile.nama,
                        npm = profile.npm,
                        prodi = profile.prodi,
                    ),
                )
            }
            val krsRows = sync.krs.orEmpty()
            if (krsRows.isNotEmpty()) {
                krsDraftStore.set(
                    KrsImportDraft(
                        rows = krsRows.map {
                            KrsCourseRow(
                                kode = it.kode,
                                nama = it.nama,
                                sks = it.sks,
                                kelas = it.kelas,
                                ruang = it.ruang,
                            )
                        },
                        header = KrsHeader(),
                    ),
                )
            }
            sync.presensi?.let { rows ->
                siamikAcademicRepository.replacePresensi(
                    rows.map {
                        SiamikPresensiRow(
                            code = it.kode,
                            courseName = it.nama,
                            sks = it.sks,
                            className = it.kelas,
                            attendanceText = it.kehadiran,
                            attendancePercent = it.persentase,
                        )
                    },
                    syncedAt = now,
                )
            }
            sync.transkrip?.let { rows ->
                siamikAcademicRepository.replaceTranscript(
                    rows.map {
                        SiamikTranscriptRow(
                            semester = it.semester,
                            code = it.kode,
                            courseName = it.nama,
                            sks = it.sks,
                            grade = it.nilai,
                            credit = it.kredit,
                            weighted = it.nTimesK,
                            note = it.keterangan,
                        )
                    },
                    syncedAt = now,
                )
            }

            val hasProfile = sync.profile != null ||
                profileDraftStore.draft.value != null ||
                profileRepository.observeProfile().first() != null
            val canApplyProfile = profileDraftStore.draft.value != null
            val krsCount = if (sync.krs != null) sync.krs.size else krsDraftStore.draft.value?.rows?.size ?: 0
            val presensiCount = siamikAcademicRepository.observePresensi().first().size
            val transcriptCount = siamikAcademicRepository.observeTranscript().first().size
            val profileSemester = runCatching {
                json.parseToJsonElement(payload.json)
                    .jsonObject["profile"]
                    ?.jsonObject
                    ?.get("semester")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?.trim()
                    ?.toIntOrNull()
                    ?.takeIf { it in 1..14 }
            }.getOrNull()
            val transcriptMax = sync.transkrip.orEmpty().mapNotNull { row ->
                Regex("\\d+").find(row.semester)?.value?.toIntOrNull()
            }.maxOrNull()
            val detectedSemester = profileSemester
                ?: transcriptMax?.let { (it + 1).coerceIn(1, 8) }
            val activeSemester = semesterRepository.getActive() ?: semesterRepository.ensureInitial(now)
            val summary = SiamikSyncResultUi(
                hasProfile = hasProfile,
                canApplyProfile = canApplyProfile,
                krsCount = krsCount,
                presensiCount = presensiCount,
                transcriptCount = transcriptCount,
                detectedSemester = detectedSemester,
                currentSemester = activeSemester.number,
            )
            DebugLog.record(
                "SIAMIK",
                "sync result profile=$hasProfile applyProfile=$canApplyProfile krs=$krsCount presensi=$presensiCount transkrip=$transcriptCount semester=$detectedSemester/${activeSemester.number}",
            )
            val request = _uiState.value.request
            val shortcutFulfilled = when (request) {
                PortalRequest.KRS -> krsCount > 0
                PortalRequest.PROFILE -> hasProfile
                else -> false
            }
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    error = null,
                    lastSyncLabel = "Sinkron terakhir ${clock(now)}",
                    request = if (shortcutFulfilled) request else PortalRequest.NONE,
                    krsReady = shortcutFulfilled && request == PortalRequest.KRS,
                    profileReady = shortcutFulfilled && request == PortalRequest.PROFILE,
                    syncResult = if (shortcutFulfilled) null else summary,
                    showWebView = false,
                    showLoginPrompt = false,
                    pendingSyncTab = null,
                )
            }
            if (fromSyncBoth && hasProfile && profileDraftStore.draft.value == null) {
                Feedback.bus.success(
                    text = "Sinkronisasi selesai",
                    actionLabel = "Buka",
                    onAction = {
                        _uiState.update {
                            it.copy(krsReady = true, syncResult = null, request = PortalRequest.NONE)
                        }
                    },
                )
            }
        }
        syncBothPending = false
        hiddenSync = false
    }

    private fun handleSiamikAuthRequired() {
        DebugLog.record("SIAMIK", "auth_required")
        _uiState.update {
            it.copy(
                error = SIAMIK_AUTH_MESSAGE,
                isSyncing = false,
                showLoginPrompt = !it.showWebView,
                loginPromptTab = PortalTab.SIAMIK,
                startUrl = PortalUrls.SIAMIK_LOGIN,
                urlToken = it.urlToken + 1,
            )
        }
    }

    private fun clock(now: Long): String =
        Instant.ofEpochMilli(now)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH.mm", Locale.forLanguageTag("id-ID")))

    companion object {
        const val SIAMIK_AUTH_MESSAGE = "Silakan login ke SIAMIK terlebih dahulu."

        fun factory(
            container: AppContainer,
            initialRequest: PortalRequest = PortalRequest.NONE,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PortalViewModel(
                settingsRepository = container.settingsRepository,
                credentialStore = container.credentialStore,
                courseRepository = container.courseRepository,
                semesterRepository = container.semesterRepository,
                ilmu2SyncRepository = container.ilmu2SyncRepository,
                krsDraftStore = container.krsDraftStore,
                profileDraftStore = container.profileDraftStore,
                profileRepository = container.profileRepository,
                siamikAcademicRepository = container.siamikAcademicRepository,
                initialRequest = initialRequest,
                siamikCookieHeader = {
                    runCatching {
                        android.webkit.CookieManager.getInstance()
                            .getCookie("https://siamik.upnjatim.ac.id")
                    }.getOrNull()
                },
            ) as T
        }
    }
}
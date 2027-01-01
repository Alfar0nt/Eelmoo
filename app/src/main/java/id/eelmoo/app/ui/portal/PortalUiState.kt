package id.eelmoo.app.ui.portal

import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.portal.SiamikSession

enum class PortalRequest { NONE, PROFILE, KRS, SYNC, SYNC_SIAMIK }

enum class Ilmu2SyncState { IDLE, AUTH_REQUIRED, EMPTY, SYNCED }

data class SiamikSyncResultUi(
    val hasProfile: Boolean,
    val canApplyProfile: Boolean = false,
    val krsCount: Int,
    val presensiCount: Int,
    val transcriptCount: Int,
    val detectedSemester: Int? = null,
    val currentSemester: Int? = null,
)

object PortalUrls {
    const val ILMU2_HOME = "https://ilmu2.upnjatim.ac.id/my/courses.php"
    const val ILMU2_LOGIN = "https://ilmu2.upnjatim.ac.id/login/index.php"
    const val SIAMIK_HOME = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"
    const val SIAMIK_LOGIN = SiamikSession.SIAMIK_LOGIN_URL
    const val SIAMIK_KRS = "https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp"
    const val SIAMIK_PROFILE = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"
}

data class PortalUiState(
    val tab: PortalTab = PortalTab.ILMU2,
    val showWebView: Boolean = false,
    val showLoginPrompt: Boolean = false,
    val loginPromptTab: PortalTab = PortalTab.SIAMIK,
    val pendingSyncTab: PortalTab? = null,
    val request: PortalRequest = PortalRequest.NONE,
    val startUrl: String = PortalUrls.ILMU2_HOME,
    val urlToken: Int = 0,
    val reloadSignal: Int = 0,
    val consentAccepted: Boolean = false,
    val showConsent: Boolean = false,
    val consentNeverShowAgain: Boolean = false,
    val autofillEnabled: Boolean = false,
    val hasCredentials: Boolean = false,
    val showCredentialDialog: Boolean = false,
    val lastSyncLabel: String? = null,
    val zeroIlmu2Hint: Boolean = false,
    val ilmu2State: Ilmu2SyncState = Ilmu2SyncState.IDLE,
    val ilmu2EmptyDismissed: Boolean = false,
    val isSyncing: Boolean = false,
    val syncResult: SiamikSyncResultUi? = null,
    val error: String? = null,
    val krsReady: Boolean = false,
    val profileReady: Boolean = false,
    val profileName: String = "",
) {
    val syncingIlmu2: Boolean
        get() = isSyncing && request == PortalRequest.SYNC

    val syncingSiamik: Boolean
        get() = isSyncing &&
            (request == PortalRequest.SYNC_SIAMIK || request == PortalRequest.KRS || request == PortalRequest.PROFILE)
}
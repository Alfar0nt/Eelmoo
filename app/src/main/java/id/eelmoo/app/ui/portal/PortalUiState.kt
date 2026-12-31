package id.eelmoo.app.ui.portal

import id.eelmoo.app.portal.PortalTab
import id.eelmoo.app.portal.SiamikSession

enum class PortalRequest { NONE, PROFILE, KRS, SYNC }

object PortalUrls {
    const val ILMU2_HOME = "https://ilmu2.upnjatim.ac.id/my/courses.php"
    const val SIAMIK_HOME = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"
    const val SIAMIK_LOGIN = SiamikSession.SIAMIK_LOGIN_URL
    const val SIAMIK_KRS = "https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp"
    const val SIAMIK_PROFILE = "https://siamik.upnjatim.ac.id/html/siamik/main2.asp"
}

data class PortalUiState(
    val tab: PortalTab = PortalTab.ILMU2,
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
    val error: String? = null,
    val krsReady: Boolean = false,
    val profileReady: Boolean = false,
    val profileName: String = "",
)

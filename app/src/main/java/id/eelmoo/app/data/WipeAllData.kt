package id.eelmoo.app.data

import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.repository.DraftStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clears every user-data store: Room tables, encrypted credentials, in-memory
 * drafts, and injected WebView cookies/cache cleanup (runs on caller context).
 */
class WipeAllData(
    private val db: AppDatabase,
    private val credentialStore: SecureCredentialStore,
    private val draftStores: List<DraftStore>,
    private val dataStoreCleanup: suspend () -> Unit,
) {
    suspend fun wipeAllData() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
            credentialStore.clear()
            draftStores.forEach { it.clear() }
        }
        dataStoreCleanup()
    }
}

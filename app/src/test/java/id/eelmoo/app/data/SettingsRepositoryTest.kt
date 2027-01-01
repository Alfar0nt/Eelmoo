package id.eelmoo.app.data

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.AeadKeyTemplates
import id.eelmoo.app.core.security.TinkCredentialCipher
import id.eelmoo.app.data.prefs.SecureCredentialStoreImpl
import id.eelmoo.app.data.prefs.SettingsRepositoryImpl
import id.eelmoo.app.data.prefs.SettingsStore
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun defaultsAreAppliedWhenStoreIsEmpty() = runTest {
        val repository = SettingsRepositoryImpl(store())

        assertEquals(VisualStyle.NEO_BRUTALISM, repository.visualStyle.first())
        assertFalse(repository.developerMode.first())
        assertFalse(repository.onboardingSeen.first())
        assertFalse(repository.legalAccepted.first())
        assertEquals(ThemeMode.DARK, repository.themeMode.first())
        assertTrue(repository.dynamicColor.first())
        assertEquals(15, repository.classReminderOffsetMinutes.first())
        assertTrue(repository.notificationsEnabled.first())
        assertFalse(repository.consentNeverShowAgain.first())
        assertFalse(repository.siamikAutofillEnabled.first())
        assertNull(repository.lastAnnouncementCheckAt.first())
        assertNull(repository.lastUpdateCheckAt.first())
    }

    @Test
    fun eachSetterPersists() = runTest {
        val repository = SettingsRepositoryImpl(store())

        repository.setVisualStyle(VisualStyle.APPLE_LIKE)
        repository.setDeveloperMode(true)
        repository.setOnboardingSeen(true)
        repository.setLegalAccepted(true)
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setDynamicColor(false)
        repository.setClassReminderOffsetMinutes(30)
        repository.setNotificationsEnabled(false)
        repository.setConsentNeverShowAgain(true)
        repository.setSiamikAutofillEnabled(true)
        repository.setLastAnnouncementCheckAt(1_000L)
        repository.setLastUpdateCheckAt(2_000L)

        assertEquals(VisualStyle.APPLE_LIKE, repository.visualStyle.first())
        assertTrue(repository.developerMode.first())
        assertTrue(repository.onboardingSeen.first())
        assertTrue(repository.legalAccepted.first())
        assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
        assertFalse(repository.dynamicColor.first())
        assertEquals(30, repository.classReminderOffsetMinutes.first())
        assertFalse(repository.notificationsEnabled.first())
        assertTrue(repository.consentNeverShowAgain.first())
        assertTrue(repository.siamikAutofillEnabled.first())
        assertEquals(1_000L, repository.lastAnnouncementCheckAt.first())
        assertEquals(2_000L, repository.lastUpdateCheckAt.first())
    }

    @Test
    fun unknownVisualStyleFallsBackToNeo() = runTest {
        val store = store()
        store.update { it.toBuilder().setVisualStyle("NOT_A_STYLE").build() }
        val repository = SettingsRepositoryImpl(store)

        assertEquals(VisualStyle.NEO_BRUTALISM, repository.visualStyle.first())
    }

    @Test
    fun invalidOffsetIsCoercedToRange() = runTest {
        val repository = SettingsRepositoryImpl(store())

        repository.setClassReminderOffsetMinutes(1)
        assertEquals(5, repository.classReminderOffsetMinutes.first())

        repository.setClassReminderOffsetMinutes(100)
        assertEquals(60, repository.classReminderOffsetMinutes.first())
    }

    @Test
    fun secondRepositoryOverSameStoreSeesUpdates() = runTest {
        val store = store()
        val repository = SettingsRepositoryImpl(store)
        val other = SettingsRepositoryImpl(store)

        repository.setThemeMode(ThemeMode.SYSTEM)

        assertEquals(ThemeMode.SYSTEM, other.themeMode.first())
    }

    @Test
    fun secureStoreWritesOnlyCiphertext() = runTest {
        AeadConfig.register()
        val keyset = KeysetHandle.generateNew(AeadKeyTemplates.AES256_GCM)
        val cipher = TinkCredentialCipher.forTesting(keyset.getPrimitive(Aead::class.java))
        val file = newFile("secure_credentials.preferences_pb")
        val store = SecureCredentialStoreImpl(file, cipher)
        val npm = "21083010001"
        val password = "PasswordSangatRahasia123"

        store.save(npm, password)

        assertEquals(npm to password, store.read())
        val written = file.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(written.contains(npm))
        assertFalse(written.contains(password))
    }

    private fun store(): SettingsStore =
        SettingsStore.create(newFile("settings.preferences_pb"))

    private fun newFile(name: String): File =
        File(temp.newFolder(UUID.randomUUID().toString()), name)
}

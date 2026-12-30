package id.eelmoo.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.eelmoo.app.core.navigation.EelmooDestinations
import id.eelmoo.app.ui.app.EelmooApp as EelmooComposeApp
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val destination = MutableStateFlow(EelmooDestinations.BERANDA)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        destination.value = intent.destinationOrBeranda()
        val container = (application as EelmooApp).container
        setContent {
            val startDestination by destination.collectAsStateWithLifecycle()
            EelmooComposeApp(
                container = container,
                startDestination = startDestination,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        destination.value = intent.destinationOrBeranda()
    }

    private fun Intent?.destinationOrBeranda(): String =
        this?.getStringExtra(EelmooDestinations.EXTRA_DESTINATION)
            ?.takeIf { it in VALID_DESTINATIONS }
            ?: EelmooDestinations.BERANDA

    private companion object {
        val VALID_DESTINATIONS = setOf(
            EelmooDestinations.BERANDA,
            EelmooDestinations.JADWAL,
            EelmooDestinations.PORTAL,
            EelmooDestinations.AKADEMIK,
        )
    }
}

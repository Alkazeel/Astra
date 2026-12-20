package pt.weightwatcher.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.flow.MutableStateFlow
import pt.weightwatcher.app.notify.Reminders
import pt.weightwatcher.app.ui.AppRoot

class MainActivity : ComponentActivity() {
    /** Ecrã a abrir quando se toca numa notificação. */
    private val openRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openRoute.value = intent?.getStringExtra(Reminders.EXTRA_ROUTE)
        setContent { AppRoot(openRoute) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Reminders.EXTRA_ROUTE)?.let { openRoute.value = it }
    }
}

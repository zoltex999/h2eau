package dev.zoltex.h2eau

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.zoltex.h2eau.ui.AppLanguage
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.navigation.H2eauRoot
import dev.zoltex.h2eau.ui.theme.H2eauTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.factory(container) }
    private val dayRequests = MutableStateFlow(0L)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.BLACK), SystemBarStyle.dark(Color.BLACK))
        super.onCreate(savedInstanceState)
        readTabRequest(intent)
        setContent {
            H2eauTheme {
                H2eauRoot(viewModel, dayRequests)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTabRequest(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onStart()
    }

    private fun readTabRequest(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_TAB) == TAB_DAY) dayRequests.value = System.currentTimeMillis()
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_DAY = "day"
    }
}

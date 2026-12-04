package app.belajaryuk.android

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.ThemeChoice
import app.belajaryuk.android.ui.BelajarTheme
import app.belajaryuk.android.ui.DarkColors
import app.belajaryuk.android.ui.HomeScreen
import app.belajaryuk.android.ui.LightColors
import app.belajaryuk.android.ui.WelcomeScreen
import app.belajaryuk.android.ui.localized

sealed interface Screen {
    data object Welcome : Screen
    data object Setup : Screen
    data object Home : Screen
    data object StartNow : Screen
    data class Edit(val scheduleId: String?) : Screen
    data object Settings : Screen
    data class Done(val entry: HistoryEntry) : Screen
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) =
        super.attachBaseContext(newBase.localized(Store(newBase).settings.language))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val dark = when (store.settings.theme) {
            ThemeChoice.LIGHT -> false
            ThemeChoice.DARK -> true
            ThemeChoice.SYSTEM ->
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        // System bar icons follow the app's theme, which may differ from the phone's.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                LightColors.background.toArgb(),
                DarkColors.background.toArgb(),
            ) { dark },
        )
        setContent {
            BelajarTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Insets are applied once here, for every screen.
                    Box(Modifier.safeDrawingPadding()) {
                        var screen by remember {
                            mutableStateOf(if (store.settings.welcomed) Screen.Home else Screen.Welcome)
                        }
                        when (screen) {
                            Screen.Welcome -> WelcomeScreen(
                                onLanguage = {
                                    store.settings = store.settings.copy(language = it)
                                    recreate()
                                },
                                onStart = {
                                    store.settings = store.settings.copy(welcomed = true)
                                    screen = Screen.Home
                                },
                            )
                            // Screens that do not exist yet show Home, so no tap leads to a dead end.
                            else -> HomeScreen(
                                onStartNow = { screen = Screen.StartNow },
                                onSettings = { screen = Screen.Settings },
                            )
                        }
                    }
                }
            }
        }
    }
}

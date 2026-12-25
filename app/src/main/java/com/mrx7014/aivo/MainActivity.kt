package com.mrx7014.aivo

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.ui.navigation.AivoApp
import com.mrx7014.aivo.ui.theme.AivoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by preferences.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            val windowSizeClass = calculateWindowSizeClass(this)
            AivoTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                AivoApp(windowSizeClass = windowSizeClass)
            }
        }
    }
}

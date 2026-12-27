package com.mrx7014.aivo

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.ThemeMode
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
            val loadedSettings by preferences.settingsFlow.collectAsStateWithLifecycle(
                initialValue = null
            )
            val settings = loadedSettings ?: UserSettings()
            val windowSizeClass = calculateWindowSizeClass(this)

            val systemDark = isSystemInDarkTheme()
            val useDarkBars = settings.uncensoredMode || when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }
            LaunchedEffect(useDarkBars) {
                val style = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            var previousUncensored by remember { mutableStateOf<Boolean?>(null) }
            var previousUncensoredModelId by remember { mutableStateOf<String?>(null) }
            var initialBootDone by remember { mutableStateOf(false) }
            var showStartupBoot by remember { mutableStateOf(false) }
            var showDarkwebBoot by remember { mutableStateOf(false) }
            var darkwebBootTrigger by remember { mutableStateOf(0) }

            LaunchedEffect(loadedSettings?.uncensoredMode, loadedSettings?.activeUncensoredModelId) {
                val current = loadedSettings?.uncensoredMode ?: return@LaunchedEffect
                val currentModelId = loadedSettings?.activeUncensoredModelId
                if (!initialBootDone) {
                    initialBootDone = true
                    if (current) {
                        darkwebBootTrigger++
                        showDarkwebBoot = true
                    } else {
                        showStartupBoot = true
                    }
                } else if (previousUncensored == false && current) {
                    showStartupBoot = false
                    darkwebBootTrigger++
                    showDarkwebBoot = true
                } else if (current && previousUncensored == true && previousUncensoredModelId != null && previousUncensoredModelId != currentModelId) {
                    darkwebBootTrigger++
                    showDarkwebBoot = true
                } else if (!current) {
                    showDarkwebBoot = false
                }
                previousUncensored = current
                previousUncensoredModelId = currentModelId
            }

            AivoTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                colorPalette = settings.colorPalette,
                uncensoredMode = settings.uncensoredMode,
                fontScale = settings.fontScale,
                dpiScale = settings.dpiScale
            ) {
                AivoApp(
                    windowSizeClass = windowSizeClass,
                    appIcon = settings.appIcon,
                    floatingNavBar = settings.floatingNavBar,
                    activeUncensoredModelName = settings.activeUncensoredModel.name,
                    darkwebBootTrigger = darkwebBootTrigger,
                    showStartupBoot = showStartupBoot,
                    onDismissStartupBoot = { showStartupBoot = false },
                    showDarkwebBoot = showDarkwebBoot,
                    onDismissDarkwebBoot = { showDarkwebBoot = false }
                )
            }
        }
    }
}

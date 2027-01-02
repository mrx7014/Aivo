package com.mrx7014.aivo.ui.screens.models

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.ProviderPresetLogoCard
import com.mrx7014.aivo.ui.screens.chat.RemovableActiveOptionChip
import com.mrx7014.aivo.ui.theme.AivoTheme

@Preview(name = "Models Header 360dp EN Light", widthDp = 360, showBackground = true)
@Preview(name = "Models Header 360dp AR RTL 1.5x Dark", widthDp = 360, locale = "ar", fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Models Header Wide 840dp", widthDp = 840, showBackground = true)
@Composable
private fun ModelsHeaderTopBarPreview() {
    AivoTheme(themeMode = ThemeMode.SYSTEM, dynamicColor = false) {
        Surface {
            ModelsHeaderTopBar(
                isUncensored = false,
                visibleCount = 42
            )
        }
    }
}

@Preview(name = "Provider Cards 360dp Light", widthDp = 360, showBackground = true)
@Preview(name = "Provider Cards 360dp AR 1.5x AMOLED", widthDp = 360, locale = "ar", fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ProviderPresetCardsPreview() {
    AivoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
        Surface {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ProviderPreset.entries) { preset ->
                    ProviderPresetLogoCard(
                        preset = preset,
                        label = preset.displayName,
                        selected = preset == ProviderPreset.OPENROUTER,
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Preview(name = "Composer Removable Chips 360dp EN & Uncensored", widthDp = 360, showBackground = true)
@Preview(name = "Composer Removable Chips 360dp AR 1.5x", widthDp = 360, locale = "ar", fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ComposerRemovableChipsPreview() {
    AivoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RemovableActiveOptionChip(
                    icon = Icons.Rounded.Public,
                    label = "Search",
                    isUncensored = false,
                    enabled = true,
                    onRemove = {}
                )
                RemovableActiveOptionChip(
                    icon = Icons.Rounded.Psychology,
                    label = "Thinking",
                    isUncensored = true,
                    enabled = true,
                    onRemove = {}
                )
            }
        }
    }
}

package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.RecentModelEntry
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ModelBrandLogo

data class AskThreeModelChoice(
    val providerId: String,
    val providerName: String,
    val modelId: String
)

/**
 * Sheet to configure and launch "Ask 3 models" right inside the current chat.
 * Clearly communicates that it uses 3 requests from the user's provider quota.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AskThreeModelsSheet(
    providers: List<ProviderConfig>,
    favoriteModels: List<AiModel>,
    recentModels: List<RecentModelEntry>,
    liveModelsByProviderId: Map<String, List<AiModel>>,
    initialPrompt: String,
    selectedProviderId: String?,
    selectedModelId: String,
    onToggleFavorite: (ProviderConfig, String) -> Unit,
    onOpenModels: () -> Unit,
    onSubmit: (prompt: String, choices: List<AskThreeModelChoice>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultChoices = remember(providers, liveModelsByProviderId, selectedProviderId, selectedModelId) {
        buildDefaultThreeChoices(
            providers = providers,
            liveModelsByProviderId = liveModelsByProviderId,
            selectedProviderId = selectedProviderId,
            selectedModelId = selectedModelId
        )
    }

    var slot0 by remember(defaultChoices) { mutableStateOf(defaultChoices.getOrNull(0)) }
    var slot1 by remember(defaultChoices) { mutableStateOf(defaultChoices.getOrNull(1)) }
    var slot2 by remember(defaultChoices) { mutableStateOf(defaultChoices.getOrNull(2)) }
    var prompt by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    var pickingSlotIndex by remember { mutableIntStateOf(-1) }

    val allSlots = listOfNotNull(slot0, slot1, slot2)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.ask_three_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Prominent 3-request quota notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.ask_three_quota_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (providers.isEmpty()) {
                Text(
                    text = stringResource(R.string.ask_three_need_provider),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                listOf(slot0, slot1, slot2).forEachIndexed { idx, choice ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { pickingSlotIndex = idx }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val choicePreset = providers.firstOrNull { it.id == choice?.providerId }?.preset
                                ?: com.mrx7014.aivo.domain.model.ProviderPreset.CUSTOM
                            ModelBrandLogo(
                                modelId = choice?.modelId.orEmpty(),
                                providerPreset = choicePreset,
                                size = 28.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ask_three_slot_label, idx + 1),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = choice?.let { FriendlyModelName.format(it.modelId) } ?: "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (choice != null) {
                                    Text(
                                        text = choice.providerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text(stringResource(R.string.ask_three_prompt_label)) },
                    placeholder = { Text(stringResource(R.string.ask_three_prompt_hint)) },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (prompt.isNotBlank() && allSlots.size == 3) {
                            onSubmit(prompt.trim(), allSlots)
                        }
                    },
                    enabled = prompt.isNotBlank() && allSlots.size == 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ask_three_submit_btn))
                }
            }
        }
    }

    if (pickingSlotIndex in 0..2) {
        val currentSlot = when (pickingSlotIndex) {
            0 -> slot0
            1 -> slot1
            else -> slot2
        }
        ChatModelPickerSheet(
            providers = providers,
            openAiSpaces = emptyList(),
            favoriteModels = favoriteModels,
            recentModels = recentModels,
            liveModelsByProviderId = liveModelsByProviderId,
            selectedProviderId = currentSlot?.providerId,
            selectedModelId = currentSlot?.modelId.orEmpty(),
            titleOverride = stringResource(R.string.ask_three_pick_slot_title, pickingSlotIndex + 1),
            onSelectModel = { provId, modId ->
                val provName = providers.firstOrNull { it.id == provId }?.name.orEmpty()
                val chosen = AskThreeModelChoice(provId, provName, modId)
                when (pickingSlotIndex) {
                    0 -> slot0 = chosen
                    1 -> slot1 = chosen
                    2 -> slot2 = chosen
                }
                pickingSlotIndex = -1
            },
            onSelectOpenAiSpace = {},
            onToggleFavorite = onToggleFavorite,
            onBrowseAllModels = {
                pickingSlotIndex = -1
                onOpenModels()
            },
            onDismiss = { pickingSlotIndex = -1 }
        )
    }
}

internal fun buildDefaultThreeChoices(
    providers: List<ProviderConfig>,
    liveModelsByProviderId: Map<String, List<AiModel>>,
    selectedProviderId: String?,
    selectedModelId: String
): List<AskThreeModelChoice> {
    if (providers.isEmpty()) return emptyList()
    val pool = mutableListOf<AskThreeModelChoice>()
    val seen = mutableSetOf<String>()

    fun addCandidate(provider: ProviderConfig, modelId: String) {
        val clean = modelId.trim()
        if (clean.isEmpty()) return
        val key = "${provider.id}|${clean.lowercase()}"
        if (seen.add(key)) {
            pool.add(AskThreeModelChoice(provider.id, provider.name, clean))
        }
    }

    // 1. Current selected model first
    val selectedProvider = providers.firstOrNull { it.id == selectedProviderId } ?: providers.first()
    if (selectedModelId.isNotBlank()) {
        addCandidate(selectedProvider, selectedModelId)
    }

    // 2. Default models across configured providers
    providers.forEach { p ->
        val def = p.defaultModel.takeIf { it.isNotBlank() } ?: p.preset.suggestedDefaultModel
        addCandidate(p, def)
    }

    // 3. Verified free models & live models for configured providers to fill up to 3 distinct choices
    providers.forEach { p ->
        VerifiedFreeModels.ALL.filter { it.providerPreset == p.preset }.take(4).forEach { m -> addCandidate(p, m.id) }
        liveModelsByProviderId[p.id].orEmpty().take(4).forEach { m -> addCandidate(p, m.id) }
    }

    if (pool.isEmpty()) return emptyList()
    while (pool.size < 3) {
        pool.add(pool.last())
    }
    return pool.take(3)
}

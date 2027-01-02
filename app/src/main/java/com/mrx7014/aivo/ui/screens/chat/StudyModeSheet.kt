package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.study.StudyDeck

sealed interface StudyModeUiState {
    data object Idle : StudyModeUiState
    data object Loading : StudyModeUiState
    data class Ready(val deck: StudyDeck) : StudyModeUiState
    data object Error : StudyModeUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudyModeSheet(
    state: StudyModeUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is StudyModeUiState.Idle) return

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = (state as? StudyModeUiState.Ready)?.deck?.title?.ifBlank {
                            stringResource(R.string.study_mode_title)
                        } ?: stringResource(R.string.study_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }

            HorizontalDivider()

            when (state) {
                StudyModeUiState.Idle -> Unit
                StudyModeUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.study_mode_generating),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StudyModeUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.study_mode_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        FilledTonalButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.chat_retry))
                        }
                    }
                }
                is StudyModeUiState.Ready -> {
                    val deck = state.deck
                    var selectedTab by remember(deck) {
                        mutableIntStateOf(if (deck.flashcards.isNotEmpty()) 0 else 1)
                    }
                    var cardIndex by remember(deck) { mutableIntStateOf(0) }
                    var flipped by remember(deck, cardIndex) { mutableStateOf(false) }
                    val selectedAnswers = remember(deck) { mutableStateMapOf<Int, Int>() }

                    if (deck.flashcards.isNotEmpty() && deck.quiz.isNotEmpty()) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                label = {
                                    Text("${stringResource(R.string.study_mode_tab_flashcards)} (${deck.flashcards.size})")
                                }
                            )
                            SegmentedButton(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                label = {
                                    Text("${stringResource(R.string.study_mode_tab_quiz)} (${deck.quiz.size})")
                                }
                            )
                        }
                    }

                    if (selectedTab == 0 && deck.flashcards.isNotEmpty()) {
                        val safeIdx = cardIndex.coerceIn(0, deck.flashcards.lastIndex)
                        val card = deck.flashcards[safeIdx]
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (flipped) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 176.dp)
                                .clickable { flipped = !flipped }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (flipped) R.string.study_mode_back else R.string.study_mode_front
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${safeIdx + 1} / ${deck.flashcards.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 88.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = if (flipped) card.back else card.front,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        fontWeight = if (flipped) FontWeight.Normal else FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.study_mode_tap_flip),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { cardIndex = (safeIdx - 1).coerceAtLeast(0) },
                                enabled = safeIdx > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.study_mode_prev))
                            }
                            Button(
                                onClick = { cardIndex = (safeIdx + 1).coerceAtMost(deck.flashcards.lastIndex) },
                                enabled = safeIdx < deck.flashcards.lastIndex,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.study_mode_next))
                            }
                        }
                    } else if (deck.quiz.isNotEmpty()) {
                        val correctCount = deck.quiz.indices.count { qIdx ->
                            selectedAnswers[qIdx] == deck.quiz[qIdx].correctIndex
                        }
                        if (selectedAnswers.size == deck.quiz.size) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.study_mode_score, correctCount, deck.quiz.size),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    TextButton(onClick = { selectedAnswers.clear() }) {
                                        Text(stringResource(R.string.study_mode_restart))
                                    }
                                }
                            }
                        }

                        deck.quiz.forEachIndexed { qIdx, q ->
                            val picked = selectedAnswers[qIdx]
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${qIdx + 1}. ${q.question}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    q.options.forEachIndexed { optIdx, optionText ->
                                        val isChosen = picked == optIdx
                                        val isCorrectOpt = optIdx == q.correctIndex
                                        val borderColor = when {
                                            picked == null -> MaterialTheme.colorScheme.outlineVariant
                                            isCorrectOpt -> MaterialTheme.colorScheme.primary
                                            isChosen -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        }
                                        val bgColor = when {
                                            picked == null -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            isCorrectOpt -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            isChosen -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                        Surface(
                                            onClick = {
                                                if (picked == null) selectedAnswers[qIdx] = optIdx
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = bgColor,
                                            border = BorderStroke(1.dp, borderColor),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = optionText,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        textDirection = TextDirection.Content
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (picked != null && isCorrectOpt) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (picked != null) {
                                        val isRight = picked == q.correctIndex
                                        Text(
                                            text = buildString {
                                                append(
                                                    if (isRight) stringResource(R.string.study_mode_correct)
                                                    else stringResource(R.string.study_mode_incorrect)
                                                )
                                                if (q.explanation.isNotBlank()) {
                                                    append(" — ")
                                                    append(q.explanation)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            color = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.ui.SetupFormState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    form: SetupFormState,
    availableCardCount: Int,
    isMuted: Boolean,
    onTeam1Change: (String) -> Unit,
    onTeam2Change: (String) -> Unit,
    onTimerChange: (String) -> Unit,
    onRoundsChange: (String) -> Unit,
    onDifficultySelect: (Difficulty) -> Unit,
    onMixModeChange: (Boolean) -> Unit,
    onCategoryToggle: (Category) -> Unit,
    onToggleMute: () -> Unit,
    onOpenCredits: () -> Unit,
    onStartMatch: () -> Unit
) {
    val errors = form.validationErrors()
    val canStart = errors.isEmpty() && availableCardCount > 0
    val parsedRounds = form.roundsText.toIntOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Gesture Rush", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Offline Classroom Charades",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute sound effects" else "Mute sound effects"
                        )
                    }
                    IconButton(onClick = onOpenCredits) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Asset credits and licenses"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (errors.isNotEmpty()) {
                        Text(
                            text = errors.first().message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onStartMatch,
                        enabled = canStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(
                            text = "Start Match ($availableCardCount cards)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Teams
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Teams (2 Teams)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Half 1: Team 1 guesses while Team 2 acts. Half 2: Roles swap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = form.team1Name,
                            onValueChange = onTeam1Change,
                            label = { Text("Team 1") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = form.team2Name,
                            onValueChange = onTeam2Change,
                            label = { Text("Team 2") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Section 2: Timer & Rounds
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Timer & Rounds", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = form.timerText,
                            onValueChange = onTimerChange,
                            label = { Text("Seconds (10–300)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = form.roundsText,
                            onValueChange = onRoundsChange,
                            label = { Text("Rounds / Team (1–20)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Quick timer:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf("30", "60", "90").forEach { preset ->
                            AssistChip(
                                onClick = { onTimerChange(preset) },
                                label = { Text("${preset}s") }
                            )
                        }
                    }
                    if (parsedRounds != null && parsedRounds in 1..20) {
                        Text(
                            text = "Each team gets $parsedRounds guessing turns (${parsedRounds * 2} total turns). Up to 5 skips per turn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 3: Difficulty
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Difficulty (Ages 6–18)", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        Difficulty.entries.forEachIndexed { index, diff ->
                            SegmentedButton(
                                selected = form.difficulty == diff,
                                onClick = { onDifficultySelect(diff) },
                                shape = SegmentedButtonDefaults.itemShape(index, Difficulty.entries.size)
                            ) {
                                Text(diff.displayName)
                            }
                        }
                    }
                    Text(
                        text = "${form.difficulty.displayName}: ${form.difficulty.ageHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 4: Deck Mode & 18 Categories
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Categories (18)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$availableCardCount cards",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !form.isMixMode,
                            onClick = { onMixModeChange(false) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text("Single Category")
                        }
                        SegmentedButton(
                            selected = form.isMixMode,
                            onClick = { onMixModeChange(true) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text("Mix Mode (2)")
                        }
                    }
                    Text(
                        text = if (form.isMixMode) {
                            "Pick 2 different categories to shuffle into one deck (${form.selectedCategories.size}/2 selected)."
                        } else {
                            "Pick 1 category for this match."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Category.entries.forEach { category ->
                            val selected = category in form.selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = { onCategoryToggle(category) },
                                label = { Text(category.displayName) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                } else null
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

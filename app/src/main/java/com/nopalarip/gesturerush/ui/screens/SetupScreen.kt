package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.ui.SetupFormState
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.components.ClayStickerThumb
import com.nopalarip.gesturerush.ui.components.Tactile3DButton
import com.nopalarip.gesturerush.ui.components.Tactile3DCard
import com.nopalarip.gesturerush.ui.components.Tactile3DPanel
import com.nopalarip.gesturerush.ui.components.TactileIconButton
import com.nopalarip.gesturerush.ui.components.visualSpec
import com.nopalarip.gesturerush.ui.theme.CoralContainer
import com.nopalarip.gesturerush.ui.theme.CoralInk
import com.nopalarip.gesturerush.ui.theme.CoralPop
import com.nopalarip.gesturerush.ui.theme.CoralPopLip
import com.nopalarip.gesturerush.ui.theme.CreamBorder
import com.nopalarip.gesturerush.ui.theme.CreamCanvas
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.MintEmerald
import com.nopalarip.gesturerush.ui.theme.MintEmeraldLip
import com.nopalarip.gesturerush.ui.theme.SkyContainer
import com.nopalarip.gesturerush.ui.theme.SkyInk
import com.nopalarip.gesturerush.ui.theme.SkyPop
import com.nopalarip.gesturerush.ui.theme.SoftCreamTrack
import com.nopalarip.gesturerush.ui.theme.SunnyAmber
import com.nopalarip.gesturerush.ui.theme.SunnyAmberLip
import com.nopalarip.gesturerush.ui.theme.WarmSlateInk
import com.nopalarip.gesturerush.ui.theme.WarmWhiteSurface

@Composable
fun SetupScreen(
    form: SetupFormState,
    availableCardCount: Int,
    isMuted: Boolean,
    onBackToCategories: () -> Unit,
    onTeam1Change: (String) -> Unit,
    onTeam2Change: (String) -> Unit,
    onMaxPassesChange: (String) -> Unit,
    onDifficultySelect: (Difficulty) -> Unit,
    onToggleMute: () -> Unit,
    onOpenCredits: () -> Unit,
    onStartMatch: () -> Unit
) {
    val errors = form.validationErrors()
    val canStart = errors.isEmpty() && availableCardCount > 0
    val parsedPasses = form.maxPassesText.toIntOrNull()?.coerceIn(1, 10) ?: 3
    val primaryCat = form.selectedCategories.firstOrNull()
    val primarySpec = primaryCat?.visualSpec()
    val deckLabel = if (form.isMixMode && form.selectedCategories.size == 2) {
        "${form.selectedCategories[0].displayName} + ${form.selectedCategories[1].displayName}"
    } else {
        primaryCat?.displayName ?: "-"
    }

    Scaffold(
        containerColor = CreamCanvas,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreamCanvas)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TactileIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to categories",
                        sfx = UiSfx.BACK,
                        onClick = onBackToCategories
                    )
                    Column {
                        Text(
                            text = "Match Setup",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepNavyInk
                        )
                        Text(
                            text = if (form.isMixMode) "Mix Mode • 2 Decks" else "Regular Mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSlateInk
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactileIconButton(
                        icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute sound effects" else "Mute sound effects",
                        onClick = onToggleMute,
                        sfx = UiSfx.NONE,
                        faceColor = if (isMuted) CoralContainer else WarmWhiteSurface,
                        lipColor = if (isMuted) CoralPopLip else CreamBorder,
                        iconTint = if (isMuted) CoralPop else DeepNavyInk
                    )
                    TactileIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = "Asset credits and licenses",
                        onClick = onOpenCredits
                    )
                }
            }
        },
        bottomBar = {
            Surface(color = CreamCanvas) {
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
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    Tactile3DButton(
                        onClick = onStartMatch,
                        enabled = canStart,
                        sfx = UiSfx.START,
                        faceColor = MintEmerald,
                        lipColor = MintEmeraldLip,
                        lipHeight = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Start Match ($availableCardCount cards)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected Deck Showcase Banner
            Tactile3DCard(
                faceColor = primarySpec?.fill ?: SunnyAmber,
                lipColor = primarySpec?.lip ?: SunnyAmberLip,
                shape = RoundedCornerShape(24.dp),
                lipHeight = 6.dp,
                onClick = onBackToCategories,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (form.isMixMode && form.selectedCategories.size == 2) {
                        Box(modifier = Modifier.width(86.dp).height(64.dp)) {
                            ClayStickerThumb(
                                assetPath = form.selectedCategories[0].visualSpec().previewAssetPath,
                                contentDescription = form.selectedCategories[0].displayName,
                                size = 56.dp,
                                cornerRadius = 16.dp,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                            ClayStickerThumb(
                                assetPath = form.selectedCategories[1].visualSpec().previewAssetPath,
                                contentDescription = form.selectedCategories[1].displayName,
                                size = 56.dp,
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset(y = 3.dp)
                            )
                        }
                    } else if (primarySpec != null) {
                        ClayStickerThumb(
                            assetPath = primarySpec.previewAssetPath,
                            contentDescription = primaryCat.displayName,
                            size = 64.dp,
                            cornerRadius = 18.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deckLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = primarySpec?.ink ?: Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$availableCardCount cards ready to play",
                            style = MaterialTheme.typography.bodySmall,
                            color = (primarySpec?.ink ?: Color.White).copy(alpha = 0.88f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepNavyInk
                        )
                    }
                }
            }

            // Section 1: Teams Arena (Coral vs Sky Blue)
            Tactile3DPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Teams Arena", style = MaterialTheme.typography.titleMedium, color = DeepNavyInk)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = form.team1Name,
                            onValueChange = onTeam1Change,
                            label = { Text("Team 1", color = CoralInk) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CoralPop,
                                unfocusedBorderColor = CoralPop.copy(alpha = 0.45f),
                                focusedContainerColor = CoralContainer.copy(alpha = 0.35f),
                                unfocusedContainerColor = CoralContainer.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SunnyAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF451A03)
                            )
                        }

                        OutlinedTextField(
                            value = form.team2Name,
                            onValueChange = onTeam2Change,
                            label = { Text("Team 2", color = SkyInk) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SkyPop,
                                unfocusedBorderColor = SkyPop.copy(alpha = 0.45f),
                                focusedContainerColor = SkyContainer.copy(alpha = 0.35f),
                                unfocusedContainerColor = SkyContainer.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Half 1: Team 1 guesses while Team 2 acts. Half 2: Roles swap with a fresh deck.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSlateInk
                    )
                }
            }

            // Section 2: Lives / Max Passes 3D Stepper
            Tactile3DPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Lives / Max Passes", style = MaterialTheme.typography.titleMedium, color = DeepNavyInk)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SoftCreamTrack)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Tactile3DButton(
                            onClick = { onMaxPassesChange((parsedPasses - 1).coerceAtLeast(1).toString()) },
                            enabled = parsedPasses > 1,
                            faceColor = WarmWhiteSurface,
                            lipColor = CreamBorder,
                            contentColor = DeepNavyInk,
                            border = BorderStroke(1.dp, CreamBorder),
                            shape = RoundedCornerShape(14.dp),
                            lipHeight = 4.dp,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease passes")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = CoralPop,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "$parsedPasses Passes",
                                style = MaterialTheme.typography.headlineMedium,
                                color = DeepNavyInk
                            )
                        }

                        Tactile3DButton(
                            onClick = { onMaxPassesChange((parsedPasses + 1).coerceAtMost(10).toString()) },
                            enabled = parsedPasses < 10,
                            faceColor = WarmWhiteSurface,
                            lipColor = CreamBorder,
                            contentColor = DeepNavyInk,
                            border = BorderStroke(1.dp, CreamBorder),
                            shape = RoundedCornerShape(14.dp),
                            lipHeight = 4.dp,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase passes")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(3, 5, 7).forEach { preset ->
                            val selected = parsedPasses == preset
                            Tactile3DButton(
                                onClick = { onMaxPassesChange(preset.toString()) },
                                faceColor = if (selected) CoralPop else WarmWhiteSurface,
                                lipColor = if (selected) CoralPopLip else CreamBorder,
                                contentColor = if (selected) Color.White else DeepNavyInk,
                                border = if (selected) null else BorderStroke(1.dp, CreamBorder),
                                shape = RoundedCornerShape(14.dp),
                                lipHeight = 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Text("$preset passes", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Text(
                        text = "No timer! Tilt UP = Correct • Tilt DOWN = Pass. Turn ends at $parsedPasses passes or when cleared.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSlateInk
                    )
                }
            }

            // Section 3: Color-coded 3D Difficulty Tiles
            Tactile3DPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Difficulty (Ages 6-18)", style = MaterialTheme.typography.titleMedium, color = DeepNavyInk)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Difficulty.entries.forEach { diff ->
                            val isSelected = form.difficulty == diff
                            val (face, lip, ink) = when (diff) {
                                Difficulty.EASY -> Triple(MintEmerald, MintEmeraldLip, Color.White)
                                Difficulty.MEDIUM -> Triple(SunnyAmber, SunnyAmberLip, Color(0xFF451A03))
                                Difficulty.HARD -> Triple(CoralPop, CoralPopLip, Color.White)
                            }
                            Tactile3DCard(
                                faceColor = if (isSelected) face else WarmWhiteSurface,
                                lipColor = if (isSelected) lip else CreamBorder,
                                border = if (isSelected) null else BorderStroke(1.5.dp, CreamBorder),
                                shape = RoundedCornerShape(16.dp),
                                lipHeight = if (isSelected) 5.dp else 3.dp,
                                onClick = { onDifficultySelect(diff) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Text(
                                    text = diff.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) ink else WarmSlateInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${form.difficulty.displayName}: ${form.difficulty.ageHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSlateInk
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

package com.nopalarip.gesturerush.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.ui.SetupFormState
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.components.ClayStickerThumb
import com.nopalarip.gesturerush.ui.components.SurpriseRouletteOverlay
import com.nopalarip.gesturerush.ui.components.Tactile3DButton
import com.nopalarip.gesturerush.ui.components.Tactile3DCard
import com.nopalarip.gesturerush.ui.components.TactileIconButton
import com.nopalarip.gesturerush.ui.components.visualSpec
import com.nopalarip.gesturerush.ui.theme.CoralContainer
import com.nopalarip.gesturerush.ui.theme.CoralPop
import com.nopalarip.gesturerush.ui.theme.CoralPopLip
import com.nopalarip.gesturerush.ui.theme.CreamBorder
import com.nopalarip.gesturerush.ui.theme.CreamCanvas
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.ElectricViolet
import com.nopalarip.gesturerush.ui.theme.ElectricVioletLip
import com.nopalarip.gesturerush.ui.theme.MintEmerald
import com.nopalarip.gesturerush.ui.theme.MintEmeraldLip
import com.nopalarip.gesturerush.ui.theme.SoftCreamTrack
import com.nopalarip.gesturerush.ui.theme.SunnyAmber
import com.nopalarip.gesturerush.ui.theme.SunnyAmberLip
import com.nopalarip.gesturerush.ui.theme.WarmSlateInk
import com.nopalarip.gesturerush.ui.theme.WarmWhiteSurface

@Composable
fun CategoryPickerScreen(
    form: SetupFormState,
    categoryCardCounts: Map<Category, Int>,
    isMuted: Boolean,
    onMixModeChange: (Boolean) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onSurpriseMe: () -> Unit,
    onRollSurprise: (Boolean) -> List<Category> = { mix ->
        if (mix) Category.entries.shuffled().take(2) else listOf(Category.entries.random())
    },
    onConfirmSurprise: (List<Category>) -> Unit = {},
    onRouletteTick: () -> Unit = {},
    onRouletteReveal: () -> Unit = {},
    onContinueMix: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenCredits: () -> Unit
) {
    val mixReady = form.isMixMode && form.selectedCategories.size == 2
    var rouletteTargets by remember { mutableStateOf<List<Category>?>(null) }
    var spinToken by remember { mutableIntStateOf(0) }
    val showRoulette = rouletteTargets != null
    val backgroundBlur by animateDpAsState(
        targetValue = if (showRoulette) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "homeBlur"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = CreamCanvas,
            modifier = Modifier
                .fillMaxSize()
                .blur(backgroundBlur),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gesture Rush",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepNavyInk
                    )
                    Text(
                        text = "Pick a Deck & Act It Out!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricViolet
                    )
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
            if (form.isMixMode) {
                Surface(
                    color = CreamCanvas,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Tactile3DButton(
                            onClick = onContinueMix,
                            enabled = mixReady,
                            faceColor = MintEmerald,
                            lipColor = MintEmeraldLip,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                        ) {
                            Text(
                                text = if (mixReady) {
                                    "Continue: ${form.selectedCategories[0].displayName} + ${form.selectedCategories[1].displayName}"
                                } else {
                                    "Pick 2 Decks (${form.selectedCategories.size}/2)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (mixReady) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tactile 3D Mode Switcher (Regular vs Mix 2)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SoftCreamTrack)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Tactile3DButton(
                        onClick = { onMixModeChange(false) },
                        faceColor = if (!form.isMixMode) ElectricViolet else WarmWhiteSurface,
                        lipColor = if (!form.isMixMode) ElectricVioletLip else CreamBorder,
                        contentColor = if (!form.isMixMode) Color.White else WarmSlateInk,
                        shape = RoundedCornerShape(16.dp),
                        lipHeight = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Regular", style = MaterialTheme.typography.titleSmall)
                    }
                    Tactile3DButton(
                        onClick = { onMixModeChange(true) },
                        faceColor = if (form.isMixMode) SunnyAmber else WarmWhiteSurface,
                        lipColor = if (form.isMixMode) SunnyAmberLip else CreamBorder,
                        contentColor = if (form.isMixMode) Color(0xFF451A03) else WarmSlateInk,
                        shape = RoundedCornerShape(16.dp),
                        lipHeight = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mix Mode (2)", style = MaterialTheme.typography.titleSmall)
                    }
                }

                Text(
                    text = if (form.isMixMode) {
                        "Pick 2 decks to shuffle together (${form.selectedCategories.size}/2 selected)."
                    } else {
                        "19 decks • Tap any tile to start setting up your match."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSlateInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // 20-tile Tactile 3D Grid (19 Categories + 1 Surprise Me! randomizer tile)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(Category.entries, key = { it.name }) { category ->
                    val selectedIndex = form.selectedCategories.indexOf(category)
                    val isSelected = selectedIndex >= 0
                    val count = categoryCardCounts[category] ?: if (category == Category.ALPHABET) 26 else 45
                    CategoryGridTile(
                        category = category,
                        cardCount = count,
                        isSelected = isSelected && form.isMixMode,
                        selectionOrder = if (form.isMixMode && isSelected) selectedIndex + 1 else null,
                        onClick = { onCategoryClick(category) }
                    )
                }

                item(key = "SURPRISE_ME") {
                    SurpriseMeTile(
                        isMixMode = form.isMixMode,
                        onClick = {
                            rouletteTargets = onRollSurprise(form.isMixMode)
                            spinToken++
                        }
                    )
                }
            }
        }
        }

        AnimatedVisibility(
            visible = showRoulette,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            rouletteTargets?.let { targets ->
                SurpriseRouletteOverlay(
                    targets = targets,
                    isMixMode = form.isMixMode,
                    categoryCardCounts = categoryCardCounts,
                    spinToken = spinToken,
                    onTick = onRouletteTick,
                    onReveal = onRouletteReveal,
                    onConfirm = { picked ->
                        rouletteTargets = null
                        onConfirmSurprise(picked)
                    },
                    onSpinAgain = {
                        rouletteTargets = onRollSurprise(form.isMixMode)
                        spinToken++
                    },
                    onDismiss = { rouletteTargets = null }
                )
            }
        }
    }
}

@Composable
private fun CategoryGridTile(
    category: Category,
    cardCount: Int,
    isSelected: Boolean,
    selectionOrder: Int?,
    onClick: () -> Unit
) {
    val spec = category.visualSpec()
    val tileBorder = if (isSelected) BorderStroke(3.dp, DeepNavyInk) else null

    Tactile3DCard(
        faceColor = spec.fill,
        lipColor = if (isSelected) DeepNavyInk else spec.lip,
        shape = RoundedCornerShape(22.dp),
        lipHeight = 6.dp,
        border = tileBorder,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ClayStickerThumb(
                    assetPath = spec.previewAssetPath,
                    contentDescription = category.displayName,
                    size = 62.dp,
                    cornerRadius = 18.dp,
                    borderColor = Color.White
                )

                if (selectionOrder != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(DeepNavyInk)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected $selectionOrder",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(spec.badgeFill)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$cardCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.badgeInk
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = spec.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SurpriseMeTile(
    isMixMode: Boolean,
    onClick: () -> Unit
) {
    Tactile3DCard(
        faceColor = Color(0xFFFF6B9E),
        lipColor = Color(0xFFBE185D),
        shape = RoundedCornerShape(22.dp),
        lipHeight = 6.dp,
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.65f)),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFF6B9E), Color(0xFFF59E0B))
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = Color(0xFFDB2777),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isMixMode) "2x" else "1x",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Surprise Me!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isMixMode) "Random 2 Decks" else "Random Deck",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

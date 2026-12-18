package com.nopalarip.gesturerush.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.theme.CreamCanvas
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.MintEmerald
import com.nopalarip.gesturerush.ui.theme.MintEmeraldLip
import com.nopalarip.gesturerush.ui.theme.SunnyAmber
import com.nopalarip.gesturerush.ui.theme.SunnyAmberLip
import com.nopalarip.gesturerush.ui.theme.WarmWhiteSurface
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val RouletteEaseOut = CubicBezierEasing(0.12f, 0.86f, 0.18f, 1.0f)

@Composable
fun SurpriseRouletteOverlay(
    targets: List<Category>,
    isMixMode: Boolean,
    categoryCardCounts: Map<Category, Int>,
    spinToken: Int,
    onTick: () -> Unit,
    onReveal: () -> Unit,
    onConfirm: (List<Category>) -> Unit,
    onSpinAgain: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val haptic = LocalHapticFeedback.current
    val allCategories = Category.entries
    val totalCats = allCategories.size

    val target1 = targets.firstOrNull() ?: Category.ANIMAL
    val target2 = if (isMixMode) targets.getOrNull(1) ?: Category.FOODS else null

    val targetIdx1 = allCategories.indexOf(target1).coerceAtLeast(0)
    val targetIdx2 = target2?.let { allCategories.indexOf(it).coerceAtLeast(0) } ?: 0

    // Scroll 2 full loops + land accurately on the target index
    val endPosition1 = remember(spinToken, targetIdx1) { (totalCats * 2 + targetIdx1).toFloat() }
    val endPosition2 = remember(spinToken, targetIdx2) { (totalCats * 3 + targetIdx2).toFloat() }

    val scroll1 = remember(spinToken) { Animatable(0f) }
    val scroll2 = remember(spinToken) { Animatable(0f) }
    val popScale = remember(spinToken) { Animatable(1f) }

    var isRevealed by remember(spinToken) { mutableStateOf(false) }
    var reel1Locked by remember(spinToken) { mutableStateOf(false) }
    var lastTickStep by remember(spinToken) { mutableIntStateOf(-1) }

    LaunchedEffect(spinToken, targets) {
        isRevealed = false
        reel1Locked = false
        lastTickStep = -1
        scroll1.snapTo(0f)
        scroll2.snapTo(0f)
        popScale.snapTo(1f)

        if (!isMixMode) {
            scroll1.animateTo(
                targetValue = endPosition1,
                animationSpec = tween(durationMillis = 2800, easing = RouletteEaseOut)
            ) {
                val step = value.toInt()
                if (step != lastTickStep) {
                    lastTickStep = step
                    onTick()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            reel1Locked = true
        } else {
            coroutineScope {
                val job1 = launch {
                    scroll1.animateTo(
                        targetValue = endPosition1,
                        animationSpec = tween(durationMillis = 2400, easing = RouletteEaseOut)
                    ) {
                        val step = value.toInt()
                        if (step != lastTickStep) {
                            lastTickStep = step
                            onTick()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    reel1Locked = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                val job2 = launch {
                    scroll2.animateTo(
                        targetValue = endPosition2,
                        animationSpec = tween(durationMillis = 3600, easing = RouletteEaseOut)
                    ) {
                        if (reel1Locked) {
                            val step = value.toInt()
                            if (step != lastTickStep) {
                                lastTickStep = step
                                onTick()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
                job1.join()
                job2.join()
            }
        }

        isRevealed = true
        onReveal()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        popScale.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(stiffness = 650f, dampingRatio = 0.45f)
        )
        popScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(stiffness = 450f, dampingRatio = Spring.DampingRatioMediumBouncy)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // Consume background taps while overlay is active
            )
    ) {
        // Top-left close button to cancel and return to Home
        TactileIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Close roulette",
            onClick = onDismiss,
            sfx = UiSfx.BACK,
            faceColor = WarmWhiteSurface,
            lipColor = Color(0xFFCBD5E1),
            iconTint = DeepNavyInk,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFF6B9E), Color(0xFFF59E0B))
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            isRevealed && isMixMode -> "Your Mix Decks!"
                            isRevealed -> "Surprise Deck!"
                            isMixMode -> "Picking 2 Decks..."
                            else -> "Spinning..."
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            // Slot reel window(s)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    }
            ) {
                if (!isMixMode) {
                    RouletteReelWindow(
                        categories = allCategories,
                        position = scroll1.value,
                        categoryCardCounts = categoryCardCounts,
                        isLocked = isRevealed,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(268.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RouletteReelWindow(
                            categories = allCategories,
                            position = scroll1.value,
                            categoryCardCounts = categoryCardCounts,
                            isLocked = reel1Locked,
                            modifier = Modifier.weight(1f)
                        )
                        RouletteReelWindow(
                            categories = allCategories,
                            position = scroll2.value,
                            categoryCardCounts = categoryCardCounts,
                            isLocked = isRevealed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Revealed deck title popup + tactile 3D actions
            AnimatedVisibility(
                visible = isRevealed,
                enter = fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f)
                ),
                exit = fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val chosenTitle = if (isMixMode && target2 != null) {
                        "${target1.displayName}\n+ ${target2.displayName}"
                    } else {
                        target1.displayName
                    }
                    val chosenCount = if (isMixMode && target2 != null) {
                        (categoryCardCounts[target1] ?: 45) + (categoryCardCounts[target2] ?: 45)
                    } else {
                        categoryCardCounts[target1] ?: 45
                    }

                    Tactile3DPanel(
                        faceColor = CreamCanvas,
                        lipColor = Color(0xFFD6CEBE),
                        shape = RoundedCornerShape(22.dp),
                        lipHeight = 5.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = chosenTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepNavyInk,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "$chosenCount cards ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavyInk.copy(alpha = 0.65f)
                            )
                        }
                    }

                    Tactile3DButton(
                        onClick = {
                            onConfirm(if (isMixMode && target2 != null) listOf(target1, target2) else listOf(target1))
                        },
                        faceColor = MintEmerald,
                        lipColor = MintEmeraldLip,
                        lipHeight = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isMixMode) "Use These Decks" else "Use This Deck",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Tactile3DButton(
                        onClick = onSpinAgain,
                        faceColor = SunnyAmber,
                        lipColor = SunnyAmberLip,
                        contentColor = Color(0xFF451A03),
                        lipHeight = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Spin Again",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouletteReelWindow(
    categories: List<Category>,
    position: Float,
    categoryCardCounts: Map<Category, Int>,
    isLocked: Boolean,
    modifier: Modifier = Modifier
) {
    val itemHeightDp = 174.dp
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeightDp.toPx() }
    val size = categories.size
    val baseIndex = position.toInt()
    val fraction = position - baseIndex

    val borderStroke = if (isLocked) {
        BorderStroke(4.dp, SunnyAmber)
    } else {
        BorderStroke(3.dp, Color.White.copy(alpha = 0.9f))
    }

    Box(
        modifier = modifier
            .height(itemHeightDp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .border(borderStroke, RoundedCornerShape(26.dp))
    ) {
        // Render previous, current, and next slots for smooth continuous vertical scrolling
        for (slotOffset in -1..1) {
            val catIndex = ((baseIndex + slotOffset) % size + size) % size
            val cat = categories[catIndex]
            val spec = cat.visualSpec()
            val yOffsetPx = ((slotOffset - fraction) * itemHeightPx).roundToInt()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, yOffsetPx) }
                    .background(spec.fill)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayStickerThumb(
                        assetPath = spec.previewAssetPath,
                        contentDescription = cat.displayName,
                        size = 86.dp,
                        cornerRadius = 22.dp,
                        borderColor = Color.White
                    )
                    Text(
                        text = cat.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = spec.ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLocked && slotOffset == 0) {
                        val count = categoryCardCounts[cat] ?: if (cat == Category.ALPHABET) 26 else 45
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(spec.badgeFill)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$count cards",
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.badgeInk
                            )
                        }
                    }
                }
            }
        }
    }
}

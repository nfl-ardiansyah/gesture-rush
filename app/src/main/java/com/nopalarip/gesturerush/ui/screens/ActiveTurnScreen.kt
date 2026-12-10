package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.ui.sensor.TiltGestureDetector

@Composable
fun ActiveTurnScreen(
    state: MatchState.TurnActive,
    flashOutcome: TurnOutcome?,
    onMarkCorrect: () -> Unit,
    onMarkPass: () -> Unit,
    onRequestExit: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentOnCorrect = rememberUpdatedState(onMarkCorrect)
    val currentOnPass = rememberUpdatedState(onMarkPass)
    val isFlashing = rememberUpdatedState(flashOutcome != null)

    // Keep accelerometer detector alive across cards within a half;
    // requires returning through neutral between cards so it never double-fires.
    DisposableEffect(state.half) {
        val detector = TiltGestureDetector(
            context = context,
            onTiltUp = {
                if (!isFlashing.value) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnCorrect.value()
                }
            },
            onTiltDown = {
                if (!isFlashing.value) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnPass.value()
                }
            }
        )
        detector.start()
        onDispose { detector.stop() }
    }

    val teamScore = state.scores.scoreOf(state.guesserTeam)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Fullscreen large illustration centered across the landscape viewport
        AsyncImage(
            model = "file:///android_asset/${state.currentCard.assetPath}",
            contentDescription = state.currentCard.word,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxHeight(0.86f)
                .padding(bottom = 32.dp)
        )

        // Top-left HUD pill: remaining lives + current team score
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Lives left",
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${state.livesRemaining}/${state.config.maxPasses}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = "•",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                )
                Text(
                    text = "Score: $teamScore",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        // Top-right circular exit button
        FilledIconButton(
            onClick = onRequestExit,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .size(48.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "End match")
        }

        // Bottom-center translucent English word pill
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
            color = Color.White.copy(alpha = 0.90f),
            tonalElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = state.currentCard.word,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
            )
        }

        // Subtle fallback tap buttons in bottom corners (also act as visual gesture cues)
        FilledTonalButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMarkPass()
            },
            enabled = flashOutcome == null,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Tilt Down: Pass")
            }
        }

        FilledTonalButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onMarkCorrect()
            },
            enabled = flashOutcome == null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Tilt Up: Correct")
            }
        }

        // Brief fullscreen green/red flash when a tilt registers before next card appears
        if (flashOutcome != null) {
            val isCorrect = flashOutcome == TurnOutcome.CORRECT
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isCorrect) Color(0xFF16A34A) else Color(0xFFDC2626)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(84.dp)
                    )
                    Text(
                        text = if (isCorrect) "CORRECT!" else "PASS",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

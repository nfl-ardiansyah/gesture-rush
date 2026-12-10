package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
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
import com.nopalarip.gesturerush.ui.sensor.TiltGestureDetector

@Composable
fun ActiveTurnScreen(
    state: MatchState.TurnActive,
    onMarkCorrect: () -> Unit,
    onMarkPass: () -> Unit,
    onRequestExit: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentOnCorrect = rememberUpdatedState(onMarkCorrect)
    val currentOnPass = rememberUpdatedState(onMarkPass)

    // Register accelerometer tilt gesture detector:
    // Tilt UP = Correct, Tilt DOWN = Pass
    DisposableEffect(state.turnId) {
        val detector = TiltGestureDetector(
            context = context,
            onTiltUp = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnCorrect.value()
            },
            onTiltDown = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnPass.value()
            }
        )
        detector.start()
        onDispose { detector.stop() }
    }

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

        // Top-left circular turn counter badge
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
                .size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${state.turnInHalf}/${state.config.roundsPerTeam}",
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
    }
}

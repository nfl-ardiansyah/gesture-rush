package com.nopalarip.gesturerush.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.nopalarip.gesturerush.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.75f) }
    val logoAlpha = remember { Animatable(0f) }
    val charScale = remember { Animatable(0.8f) }
    val charOffsetY = remember { Animatable(48f) }
    val charAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(260))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f)
            )
        }
        delay(160L)
        launch {
            charAlpha.animateTo(1f, tween(300))
        }
        launch {
            charOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f)
            )
        }
        launch {
            charScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f)
            )
        }
        delay(1450L)
        onFinished()
    }

    val splashBg = colorResource(id = R.color.ic_launcher_background)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        // Compute responsive character illustration size for small, standard, tall phones & tablets
        val characterSize = min(
            min(maxWidth * 0.96f, maxHeight * 0.50f),
            420.dp
        )
        val verticalGap = (maxHeight * 0.03f).coerceIn(8.dp, 28.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(verticalGap, Alignment.CenterVertically)
        ) {
            Image(
                painter = painterResource(id = R.drawable.splash_logo_title),
                contentDescription = "Gesture Rush",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 380.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
            )

            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground_art),
                contentDescription = "Two kids playing charades",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(characterSize)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = charScale.value
                        scaleY = charScale.value
                        translationY = charOffsetY.value
                        alpha = charAlpha.value
                    }
            )
        }
    }
}

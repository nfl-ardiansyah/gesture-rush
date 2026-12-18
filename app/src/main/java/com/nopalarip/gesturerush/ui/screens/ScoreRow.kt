package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.ui.components.Tactile3DPanel
import com.nopalarip.gesturerush.ui.theme.CoralContainer
import com.nopalarip.gesturerush.ui.theme.CoralInk
import com.nopalarip.gesturerush.ui.theme.CoralPop
import com.nopalarip.gesturerush.ui.theme.SkyContainer
import com.nopalarip.gesturerush.ui.theme.SkyInk
import com.nopalarip.gesturerush.ui.theme.SkyPop
import com.nopalarip.gesturerush.ui.theme.SunnyAmber

@Composable
internal fun ScoreRow(
    team1Name: String,
    team1Score: Int,
    team2Name: String,
    team2Score: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tactile3DPanel(
            faceColor = CoralContainer,
            lipColor = CoralPop,
            shape = RoundedCornerShape(20.dp),
            lipHeight = 4.dp,
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = team1Name,
                    style = MaterialTheme.typography.labelMedium,
                    color = CoralInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = team1Score.toString(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = CoralInk
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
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

        Tactile3DPanel(
            faceColor = SkyContainer,
            lipColor = SkyPop,
            shape = RoundedCornerShape(20.dp),
            lipHeight = 4.dp,
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = team2Name,
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = team2Score.toString(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = SkyInk
                )
            }
        }
    }
}

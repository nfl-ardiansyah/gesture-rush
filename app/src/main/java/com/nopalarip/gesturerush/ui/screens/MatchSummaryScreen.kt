package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TeamId

@Composable
fun MatchSummaryScreen(
    state: MatchState.MatchSummary,
    onPlayAgain: () -> Unit,
    onNewSetup: () -> Unit
) {
    val winner = state.scores.winner
    val headline = when (winner) {
        null -> "It's a Tie!"
        else -> "${state.config.teamName(winner)} Wins!"
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Match Complete",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.height(84.dp)
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.displayMedium,
                    textAlign = TextAlign.Center
                )
                ScoreRow(
                    team1Name = state.config.teamName(TeamId.TEAM_1),
                    team1Score = state.scores.team1Score,
                    team2Name = state.config.teamName(TeamId.TEAM_2),
                    team2Score = state.scores.team2Score
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Text("Play Again (Same Settings)", style = MaterialTheme.typography.titleMedium)
                }
                FilledTonalButton(
                    onClick = onNewSetup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text("New Setup", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

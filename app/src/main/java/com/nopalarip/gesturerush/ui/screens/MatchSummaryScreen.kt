package com.nopalarip.gesturerush.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TeamId
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.components.ClayStickerThumb
import com.nopalarip.gesturerush.ui.components.Tactile3DButton
import com.nopalarip.gesturerush.ui.components.Tactile3DPanel
import com.nopalarip.gesturerush.ui.theme.CoralContainer
import com.nopalarip.gesturerush.ui.theme.CoralPop
import com.nopalarip.gesturerush.ui.theme.CreamBorder
import com.nopalarip.gesturerush.ui.theme.CreamCanvas
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.ElectricViolet
import com.nopalarip.gesturerush.ui.theme.ElectricVioletLip
import com.nopalarip.gesturerush.ui.theme.MintContainer
import com.nopalarip.gesturerush.ui.theme.MintEmerald
import com.nopalarip.gesturerush.ui.theme.MintEmeraldLip
import com.nopalarip.gesturerush.ui.theme.SunnyAmber
import com.nopalarip.gesturerush.ui.theme.SunnyAmberLip
import com.nopalarip.gesturerush.ui.theme.WarmSlateInk
import com.nopalarip.gesturerush.ui.theme.WarmWhiteSurface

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
    val totalPlayed = state.playedCards.size
    val totalCorrect = state.scores.totalCorrect

    Scaffold(
        containerColor = CreamCanvas,
        bottomBar = {
            Surface(color = CreamCanvas) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tactile3DButton(
                        onClick = onPlayAgain,
                        sfx = UiSfx.START,
                        faceColor = MintEmerald,
                        lipColor = MintEmeraldLip,
                        lipHeight = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Play Again", style = MaterialTheme.typography.titleMedium)
                    }
                    Tactile3DButton(
                        onClick = onNewSetup,
                        faceColor = ElectricViolet,
                        lipColor = ElectricVioletLip,
                        lipHeight = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("New Setup", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SunnyAmber),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepNavyInk,
                    textAlign = TextAlign.Center
                )
            }

            Tactile3DPanel(
                faceColor = SunnyAmber,
                lipColor = SunnyAmberLip,
                shape = RoundedCornerShape(18.dp),
                lipHeight = 4.dp,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$totalCorrect / $totalPlayed Correct",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF451A03)
                    )
                }
            }

            ScoreRow(
                team1Name = state.config.teamName(TeamId.TEAM_1),
                team1Score = state.scores.team1Score,
                team2Name = state.config.teamName(TeamId.TEAM_2),
                team2Score = state.scores.team2Score
            )

            // Word-by-word results list with clay thumbnail, word, team, and badge
            Tactile3DPanel(
                faceColor = WarmWhiteSurface,
                lipColor = CreamBorder,
                shape = RoundedCornerShape(22.dp),
                lipHeight = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.playedCards) { record ->
                        val isCorrect = record.outcome == TurnOutcome.CORRECT
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ClayStickerThumb(
                                assetPath = record.card.assetPath,
                                contentDescription = record.card.word,
                                size = 54.dp,
                                cornerRadius = 14.dp,
                                borderColor = CreamBorder
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.card.word,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = DeepNavyInk
                                )
                                Text(
                                    text = "${state.config.teamName(record.guesserTeam)} • ${record.card.category.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSlateInk
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isCorrect) MintContainer else CoralContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                                    contentDescription = if (isCorrect) "Correct" else "Passed",
                                    tint = if (isCorrect) MintEmerald else CoralPop,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = CreamBorder.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

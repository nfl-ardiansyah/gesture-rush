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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.HalfEndReason
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TeamId
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.components.Tactile3DButton
import com.nopalarip.gesturerush.ui.components.Tactile3DPanel
import com.nopalarip.gesturerush.ui.theme.CoralContainer
import com.nopalarip.gesturerush.ui.theme.CoralInk
import com.nopalarip.gesturerush.ui.theme.CoralPop
import com.nopalarip.gesturerush.ui.theme.CreamCanvas
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.MintEmerald
import com.nopalarip.gesturerush.ui.theme.MintEmeraldLip
import com.nopalarip.gesturerush.ui.theme.SkyContainer
import com.nopalarip.gesturerush.ui.theme.SkyInk
import com.nopalarip.gesturerush.ui.theme.SkyPop
import com.nopalarip.gesturerush.ui.theme.SunnyAmber
import com.nopalarip.gesturerush.ui.theme.SunnyAmberLip
import com.nopalarip.gesturerush.ui.theme.WarmSlateInk

@Composable
fun RoleSwapScreen(
    state: MatchState.RoleSwap,
    onStartHalf2: () -> Unit
) {
    val nextActor = state.config.teamName(state.nextActorTeam)
    val nextGuesser = state.config.teamName(state.nextGuesserTeam)
    val reasonText = when (state.half1EndReason) {
        HalfEndReason.DECK_CLEARED -> "Deck Cleared! Fresh shuffled deck ready for Half 2."
        HalfEndReason.OUT_OF_LIVES -> "Out of passes (${state.config.maxPasses}/${state.config.maxPasses})! Fresh shuffled deck ready for Half 2."
    }

    Scaffold(containerColor = CreamCanvas) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            ScoreRow(
                team1Name = state.config.teamName(TeamId.TEAM_1),
                team1Score = state.scores.team1Score,
                team2Name = state.config.teamName(TeamId.TEAM_2),
                team2Score = state.scores.team2Score
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(SunnyAmber),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier.size(48.dp)
                    )
                }
                Text(
                    text = "Half 1 Complete!\nSwap Roles",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DeepNavyInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = WarmSlateInk,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("NOW ACTING", style = MaterialTheme.typography.labelSmall, color = CoralInk)
                            Text(
                                text = nextActor,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CoralInk,
                                textAlign = TextAlign.Center
                            )
                        }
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
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("HOLD PHONE (+1)", style = MaterialTheme.typography.labelSmall, color = SkyInk)
                            Text(
                                text = nextGuesser,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SkyInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Tactile3DButton(
                onClick = onStartHalf2,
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
                    text = "Start Half 2",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

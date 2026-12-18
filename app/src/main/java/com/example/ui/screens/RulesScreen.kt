package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameId
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RulesScreen(
    gameId: GameId,
    isMuted: Boolean,
    onBack: () -> Unit,
    onToggleMute: () -> Unit
) {
    val game = GameCatalog.getById(gameId)

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = game.rulesTitle,
                subtitle = game.playersLabel,
                onBack = onBack,
                isMuted = isMuted,
                onToggleMute = onToggleMute
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                game.rulesSections.forEach { (heading, body) ->
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        accentColor = game.accentStart
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleMedium,
                                color = FluxCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentColor = game.accentEnd
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Catatan Transparansi Mode & Bot",
                            style = MaterialTheme.typography.titleMedium,
                            color = game.accentEnd
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = game.botHonestyNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                LiquidGlassButton(
                    text = "Mengerti",
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    accentStart = game.accentStart,
                    accentEnd = game.accentEnd
                )
            }
        }
    }
}

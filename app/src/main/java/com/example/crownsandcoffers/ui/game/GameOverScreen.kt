package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/** Victory screen: who won, why, final standings and a few stats. */
@Composable
fun GameOverScreen(
    state: GameState,
    over: Phase.GameOver,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
) {
    val winner = state.player(over.winnerId)
    val standings = state.players.sortedWith(
        compareBy<Player> { it.id != winner.id }
            .thenBy { it.bankrupt }
            .thenByDescending { GameEngine.worth(state, it.id) },
    )
    val roundsPlayed = minOf(state.round, state.roundLimit)
    val topTribute = state.players.maxByOrNull { it.tributeEarned }?.takeIf { it.tributeEarned > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            CcIconView(CcIcon.Crown, CcColors.Gold, size = 72.dp, strokeWidth = 2.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                "${winner.name} is crowned Sovereign",
                style = MaterialTheme.typography.headlineLarge,
                color = CcColors.Gold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(over.reason, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextMuted, textAlign = TextAlign.Center)

            Spacer(Modifier.height(28.dp))

            // Final standings
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(CcColors.Panel)
                    .border(1.dp, CcColors.Hairline, shape),
            ) {
                Text(
                    "FINAL STANDINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = CcColors.TextMuted,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
                )
                standings.forEachIndexed { i, p ->
                    if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (p.bankrupt) 0.55f else 1f)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = if (i == 0) CcColors.Gold else CcColors.TextMuted, modifier = Modifier.width(24.dp))
                        Box(Modifier.size(10.dp).clip(CircleShape).background(p.color))
                        Text(
                            if (p.bankrupt) "${p.name} · ruined" else p.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CcColors.TextHigh,
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                        )
                        Text("%,d".format(GameEngine.worth(state, p.id)), style = MaterialTheme.typography.titleMedium, color = if (i == 0) CcColors.Gold else CcColors.TextHigh)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Stats
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("ROUNDS", "$roundsPlayed", Modifier.weight(1f))
                StatTile("WINNER'S LANDS", "${state.lands.count { it.value.ownerId == winner.id }}", Modifier.weight(1f))
                StatTile(
                    "MOST TRIBUTE",
                    topTribute?.let { "%,d".format(it.tributeEarned) } ?: "–",
                    Modifier.weight(1f),
                    caption = topTribute?.name,
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CcPrimaryButton("Play Again", onClick = onPlayAgain)
            CcSecondaryButton("Main Menu", onClick = onMainMenu)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier, caption: String? = null) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(CcColors.Panel)
            .border(1.dp, CcColors.Hairline, shape)
            .padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
        Text(value, style = NumericDisplay.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize), color = CcColors.TextHigh)
        if (caption != null) Text(caption, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted, maxLines = 1)
    }
}
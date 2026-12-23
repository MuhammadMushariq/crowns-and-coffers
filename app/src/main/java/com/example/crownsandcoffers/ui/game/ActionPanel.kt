package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.engine.KnightRules
import com.example.crownsandcoffers.game.engine.SeasonRules
import com.example.crownsandcoffers.game.engine.SiegeRules
import com.example.crownsandcoffers.game.engine.TradeRules
import com.example.crownsandcoffers.game.engine.VassalRules
import com.example.crownsandcoffers.game.model.Siege
import com.example.crownsandcoffers.game.model.CardTiming
import com.example.crownsandcoffers.game.model.WhisperCard
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.ui.components.CcDangerButton
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

private val InkMuted = Color(0xFF5C4D38)

/** Everything the current player can do, depending on the turn phase. */
@Composable
fun ActionPanel(
    state: GameState,
    onRoll: () -> Unit,
    onBuy: () -> Unit,
    onPass: () -> Unit,
    onPayTribute: () -> Unit,
    onBuild: () -> Unit,
    onContinue: () -> Unit,
    onEndTurn: () -> Unit,
    onExit: () -> Unit,
    onDuel: () -> Unit,
    onPayDungeonFee: () -> Unit,
    onTryDoubles: () -> Unit,
    onUseDungeonCard: (WhisperCard) -> Unit,
    onSiege: () -> Unit,
    onRebel: () -> Unit,
    onOpenTrade: () -> Unit,
    onBreakSiege: (Siege) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = state.current
    val phase = state.phase

    Box(modifier) {
        if (phase is Phase.GameOver) {
            val winner = state.player(phase.winnerId)
            ParchmentCard(strip = CcColors.Gold) {
                Text("${winner.name} is crowned Sovereign", style = MaterialTheme.typography.headlineSmall, color = CcColors.Ink)
                Text(phase.reason, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                CcPrimaryButton("Main Menu", onClick = onExit)
            }
            return@Box
        }

        val auction = (phase as? Phase.Pending)?.action as? PendingAction.Auction
        if (auction != null) {
            DarkCard {
                Text("Auction for ${Board.spaces[auction.space].name}", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                Text(state.log.lastOrNull() ?: "", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
            }
            return@Box
        }

        if (p.isAi) {
            DarkCard {
                Text("${p.name} is thinking…", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                Text(state.log.lastOrNull() ?: "", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
            }
            return@Box
        }

        when (phase) {
            Phase.AwaitRoll -> DarkCard {
                Text("${p.name}'s turn", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                if (state.secretPassage) {
                    Text("Secret Passage: towers can't touch you this move.", style = MaterialTheme.typography.bodyMedium, color = CcColors.Gold)
                }
                CcPrimaryButton("Roll Dice", onClick = onRoll)
                TurnExtras(state, onOpenTrade, onBreakSiege)
            }

            is Phase.AwaitEnd -> DarkCard {
                Text(state.log.lastOrNull() ?: "", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
                if (phase.rollAgain) {
                    Text("Doubles! Roll again.", style = MaterialTheme.typography.titleMedium, color = CcColors.Gold)
                    CcPrimaryButton("Roll Again", onClick = onEndTurn)
                } else {
                    CcPrimaryButton("End Turn", onClick = onEndTurn)
                }
                TurnExtras(state, onOpenTrade, onBreakSiege)
            }

            is Phase.Pending -> when (val a = phase.action) {
                is PendingAction.BuyOffer -> {
                    val space = Board.spaces[a.space]
                    ParchmentCard(strip = space.realm!!.color()) {
                        DeedHeader(space.name, "${space.realm.label} · ${space.price} gold")
                        DeedRow("Base tribute", "${space.baseTribute}")
                        DeedRow("Your gold", "${p.gold}")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CcSecondaryButton("Auction", onClick = onPass, modifier = Modifier.weight(1f))
                            CcPrimaryButton(
                                "Buy ${space.price}",
                                onClick = onBuy,
                                enabled = p.gold >= space.price,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                is PendingAction.Tribute -> {
                    val space = Board.spaces[a.space]
                    val owner = state.player(a.ownerId)
                    val building = state.land(a.space).building
                    ParchmentCard(strip = space.realm!!.color()) {
                        DeedHeader(space.name, "${owner.name}'s ${if (building == Building.NONE) "land" else building.label}")
                        DeedRow("Tribute owed", "${a.amount}")
                        DeedRow("Your gold", "${p.gold}")
                        val rebel = VassalRules.canRebel(state, a)
                        val duelsAllowed = SeasonRules.duelsAllowed(state)
                        val forced = SeasonRules.duelForced(state) && !rebel
                        DeedRow(
                            if (rebel) "Rebellion odds" else "Duel odds",
                            "+${KnightRules.attackerBonuses(p, rebel).sumOf { it.second }} vs +${KnightRules.defenderBonuses(state, a.space, owner).sumOf { it.second }}",
                        )
                        Text(
                            when {
                                rebel -> "${owner.name} is your lord. Rebel: win and you're free, and take their best land. Lose and you go to the Dungeon."
                                forced -> "War: you must duel. Win: pay nothing and take ${KnightRules.DUEL_STEAL}. Lose: pay ${a.amount * 2}."
                                !duelsAllowed -> "Peace: no duels or sieges this season."
                                else -> "Win a duel: pay nothing and take ${KnightRules.DUEL_STEAL}. Lose: pay ${a.amount * 2}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!forced) {
                                CcSecondaryButton("Pay ${a.amount}", onClick = onPayTribute, modifier = Modifier.weight(1f))
                            }
                            when {
                                rebel -> CcDangerButton("Rebel", onClick = onRebel, modifier = Modifier.weight(1f))
                                duelsAllowed -> CcDangerButton("Duel", onClick = onDuel, modifier = Modifier.weight(1f))
                            }
                        }
                        if (SiegeRules.canStart(state, a)) {
                            CcSecondaryButton(
                                "Lay siege",
                                subtitle = "Camp here with your Trebuchet instead of paying",
                                onClick = onSiege,
                            )
                        }
                    }
                }

                is PendingAction.OwnLand -> {
                    val space = Board.spaces[a.space]
                    val land = state.land(a.space)
                    ParchmentCard(strip = space.realm!!.color()) {
                        DeedHeader(space.name, "You own this · ${land.building.label}")
                        DeedRow("Tribute", "${GameEngine.tributeFor(state, a.space)}")
                        if (a.buildCost != null) {
                            val next = Building.entries[land.building.ordinal + 1]
                            CcPrimaryButton("Build ${next.label} · ${a.buildCost}", onClick = onBuild)
                        } else if (a.blockedReason != null) {
                            Text(a.blockedReason, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                        CcSecondaryButton("Continue", onClick = onContinue)
                    }
                }

                is PendingAction.Auction -> Unit // shown in AuctionSheet

                PendingAction.DungeonEscape -> DarkCard {
                    Text("In the Dungeon", style = MaterialTheme.typography.headlineSmall, color = CcColors.Gold)
                    Text(
                        "Try ${p.dungeonTries + 1} of ${GameEngine.DUNGEON_MAX_TRIES}. Roll doubles to walk out, or pay to leave now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CcColors.TextMuted,
                    )
                    CcPrimaryButton("Roll for doubles", onClick = onTryDoubles)
                    CcSecondaryButton("Pay ${GameEngine.DUNGEON_FEE} and roll", onClick = onPayDungeonFee, enabled = p.gold >= GameEngine.DUNGEON_FEE)
                    p.hand.filter { it.timing == CardTiming.DUNGEON }.distinct().forEach { card ->
                        CcSecondaryButton("Play ${card.title}", subtitle = "Leave for free", onClick = { onUseDungeonCard(card) })
                    }
                }

                is PendingAction.Shop -> DarkCard {
                    Text(Board.spaces[p.position].name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                    Text("Browsing the wares…", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
                }

                is PendingAction.DuelReaction, is PendingAction.DuelOutcome -> DarkCard {
                    Text("A duel is under way", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }

                // Phase 3 events have their own full screens; this card sits behind them
                PendingAction.SiegeTurn, is PendingAction.SiegeOutcome -> DarkCard {
                    Text("Siege in progress", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }
                is PendingAction.DragonEncounter, is PendingAction.DragonOutcome -> DarkCard {
                    Text("The dragon is here", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }
                PendingAction.JoustChoice, is PendingAction.JoustOutcome -> DarkCard {
                    Text("At the Tournament Grounds", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }
                is PendingAction.TradeProposal -> DarkCard {
                    Text("Waiting on a trade", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }

                is PendingAction.Notice -> DarkCard {
                    Text(a.title, style = MaterialTheme.typography.headlineSmall, color = CcColors.Gold)
                    Text(a.text, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
                    CcSecondaryButton("Continue", onClick = onContinue)
                }
            }

            is Phase.GameOver -> Unit // handled above
        }
    }
}

@Composable
private fun DarkCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CcColors.Panel)
            .border(1.dp, CcColors.Hairline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Parchment deed with the 6dp realm strip across the top (DESIGN.md › Deed card). */
@Composable
private fun ParchmentCard(strip: Color, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CcColors.Parchment)
            .border(1.dp, CcColors.Hairline, shape),
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(strip))
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
private fun DeedHeader(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = CcColors.Ink)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
    }
}

@Composable
private fun DeedRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = CcColors.Ink)
    }
}

/** Trade, plus a "break the siege" button for each siege on your lands. Shown before and after rolling. */
@Composable
private fun TurnExtras(state: GameState, onOpenTrade: () -> Unit, onBreakSiege: (Siege) -> Unit) {
    SiegeRules.breakable(state).forEach { siege ->
        val attacker = state.player(siege.attackerId)
        CcSecondaryButton(
            "Break the siege of ${Board.spaces[siege.space].name}",
            subtitle = "Pay ${SiegeRules.BREAK_COST}, roll ${SiegeRules.BREAK_ROLL}+ to drive off ${attacker.name}",
            onClick = { onBreakSiege(siege) },
        )
    }
    if (TradeRules.canTradeNow(state) && TradeRules.partners(state).isNotEmpty()) {
        CcSecondaryButton("Trade", onClick = onOpenTrade)
    }
}

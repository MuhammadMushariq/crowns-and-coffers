package com.example.crownsandcoffers.game.model

import androidx.compose.ui.graphics.Color

data class Player(
    val id: Int,
    val name: String,
    val color: Color,
    val isAi: Boolean,
    val gold: Int,
    val position: Int = Board.TREASURY,
    val inDungeon: Boolean = false,
    val bankrupt: Boolean = false,
    /** Total tribute received from other players (for the Game Over stats). */
    val tributeEarned: Int = 0,
    // ----- Knight (Phase 2) -----
    val armour: Armour = Armour.LEATHER,
    val armourDurability: Int = Armour.LEATHER.maxDurability,
    val weapon: Weapon = Weapon.SWORD,
    val bow: Bow? = null,
    /** Secret Whisper cards (max [MAX_HAND]). */
    val hand: List<WhisperCard> = emptyList(),
    /** Failed doubles attempts while in the Dungeon (3rd failure forces the fee). */
    val dungeonTries: Int = 0,
    val duelsWon: Int = 0,
    // ----- Phase 3 -----
    /** Full laps of the board. The leader finishing a lap turns the season. */
    val laps: Int = 0,
    /** Set while this player is a vassal: pays the lord 25% of income and can't win. */
    val lordId: Int? = null,
    /** Slew the dragon: +1 in duels and jousts. */
    val dragonslayer: Boolean = false,
    /** Bought at a Blacksmith; used up when a siege starts. */
    val hasTrebuchet: Boolean = false,
) {
    /** Armour with no durability left gives no defence until repaired. */
    val defence: Int get() = if (armourDurability > 0) armour.defence else 0
    val isVassal: Boolean get() = lordId != null
    /** Attack bonus for duels and jousts. */
    val fightBonus: Int get() = weapon.attack + if (dragonslayer) 1 else 0
}

data class LandState(
    val ownerId: Int? = null,
    val building: Building = Building.NONE,
    /** Pledged to the bank for half its price: charges no tribute until repaid. */
    val pledged: Boolean = false,
    /** A hired mercenary: +2 defence in duels on this land. */
    val mercenary: Boolean = false,
)

/** PLAIN notices show in the action panel; DECREE and WHISPER ones get the card reveal. */
enum class NoticeKind { PLAIN, DECREE, WHISPER }

/** One building's arrow at a passing knight. */
data class TowerShot(
    val space: Int,
    val ownerId: Int,
    val building: Building,
    val die: Int,
    val blocked: Boolean,
    val toll: Int,
)

/** Tower fire during one move. [seq] goes up every report so the UI shows each once. */
data class TowerFireReport(val seq: Int, val victimId: Int, val shots: List<TowerShot>) {
    val totalPaid: Int get() = shots.filter { !it.blocked }.sumOf { it.toll }
}

/** A bow shot from the Knight tab. */
data class ShotResult(
    val seq: Int,
    val shooterId: Int,
    val targetId: Int,
    val die: Int,
    val bonus: Int,
    val needed: Int,
    val hit: Boolean,
    val effect: ShotEffect,
)

/** Full breakdown of a duel, for the Duel screen. */
data class DuelResult(
    val space: Int,
    val attackerId: Int,
    val defenderId: Int,
    val attackerDice: Pair<Int, Int>,
    val defenderDice: Pair<Int, Int>,
    val attackerBonuses: List<Pair<String, Int>>,
    val defenderBonuses: List<Pair<String, Int>>,
    val attackerWins: Boolean,
    /** Gold stolen on a win, or tribute paid on a loss / cancel. */
    val goldMoved: Int,
    val cancelledByAssassin: Boolean = false,
    /** A vassal rising against their lord (+2 to the rebel). */
    val rebellion: Boolean = false,
    /** Land the rebel took from their lord on a win. */
    val seizedSpace: Int? = null,
) {
    val attackerTotal: Int get() = attackerDice.first + attackerDice.second + attackerBonuses.sumOf { it.second }
    val defenderTotal: Int get() = defenderDice.first + defenderDice.second + defenderBonuses.sumOf { it.second }
}

/** Something the current player (or, for reactions, another player) must respond to. */
sealed interface PendingAction {
    data class BuyOffer(val space: Int) : PendingAction
    data class Tribute(val space: Int, val ownerId: Int, val amount: Int) : PendingAction
    /** Landed on own land. [buildCost] is null when building isn't possible right now. */
    data class OwnLand(val space: Int, val buildCost: Int?, val blockedReason: String?) : PendingAction
    data class Notice(val title: String, val text: String, val kind: NoticeKind = NoticeKind.PLAIN) : PendingAction

    /**
     * Land declined by the player whose turn it is goes up for auction.
     * Players bid in turn around the table; passing drops you out.
     * The last bidder left standing wins. [bids] holds each player's latest bid.
     */
    data class Auction(
        val space: Int,
        val order: List<Int>,
        val passed: Set<Int> = emptySet(),
        val highBid: Int = 0,
        val highBidderId: Int? = null,
        val turnId: Int,
        val bids: Map<Int, Int> = emptyMap(),
    ) : PendingAction

    /** Start of turn in the Dungeon: pay, try for doubles, or use a card. */
    data object DungeonEscape : PendingAction

    /** Blacksmith, Fletcher or Mercenary Camp. */
    data class Shop(val type: SpaceType) : PendingAction

    /** The defender holds an Assassin and may cancel the duel. */
    data class DuelReaction(val tribute: Tribute, val attackerId: Int, val rebellion: Boolean = false) : PendingAction

    /** A duel has been fought (or cancelled) — show the Duel screen. */
    data class DuelOutcome(val result: DuelResult) : PendingAction

    // ----- Phase 3 -----

    /** Start of turn while camped on a siege: roll, or abandon it. */
    data object SiegeTurn : PendingAction
    data class SiegeOutcome(val roll: SiegeRoll) : PendingAction

    /** Met the dragon. At its Lair you may flee to the Dungeon; elsewhere you may sneak past. */
    data class DragonEncounter(val space: Int, val atLair: Boolean) : PendingAction
    /** [thenResolveSpace]: after a roaming-dragon fight, the space itself still happens. */
    data class DragonOutcome(val result: DragonFightResult, val thenResolveSpace: Boolean) : PendingAction

    /** On the Tournament Grounds with gold in the pot: pick an opponent or decline. */
    data object JoustChoice : PendingAction
    data class JoustOutcome(val result: JoustResult) : PendingAction

    /** A trade waiting for the other player's answer. [resume] is the phase to return to. */
    data class TradeProposal(val offer: TradeOffer, val resume: Phase) : PendingAction
}

/** The latest dice roll, for the roll animation. [seq] goes up by one every roll. */
data class RollInfo(
    val seq: Int,
    val d1: Int,
    val d2: Int,
    val rollerId: Int,
    /** Where the dice sent the player (before any card moved them). */
    val to: Int,
    /** Third doubles in a row — straight to the Dungeon. */
    val tripleDoubles: Boolean = false,
    /** A Dungeon roll for doubles: no movement unless it's doubles (or the 3rd try). */
    val dungeonAttempt: Boolean = false,
    val escaped: Boolean = false,
) {
    val total: Int get() = d1 + d2
    val doubles: Boolean get() = d1 == d2
}

sealed interface Phase {
    data object AwaitRoll : Phase
    data class Pending(val action: PendingAction) : Phase
    /** Turn's work is done. [rollAgain] is true after doubles. */
    data class AwaitEnd(val rollAgain: Boolean) : Phase
    data class GameOver(val winnerId: Int, val reason: String) : Phase
}

data class GameState(
    val players: List<Player>,
    val lands: Map<Int, LandState>,
    val currentIndex: Int = 0,
    val round: Int = 1,
    val roundLimit: Int,
    val phase: Phase = Phase.AwaitRoll,
    val lastRoll: Pair<Int, Int>? = null,
    val rollInfo: RollInfo? = null,
    val doublesCount: Int = 0,
    val tourneyPot: Int = 0,
    val log: List<String> = emptyList(),
    // ----- Per-turn flags (reset when the turn passes) -----
    /** Lands built on this turn — each land can go up one level per turn. */
    val builtThisTurn: Set<Int> = emptySet(),
    val shotThisTurn: Boolean = false,
    val secretPassage: Boolean = false,
    /** Left the Dungeon by rolling doubles: you move, but don't roll again. */
    val escapedWithDoubles: Boolean = false,
    // ----- Phase 2 -----
    /** Land index → last round its tribute is halved (Poisoned Well). */
    val poisoned: Map<Int, Int> = emptyMap(),
    val towerFire: TowerFireReport? = null,
    val lastShot: ShotResult? = null,
    // ----- Phase 3 -----
    val seasonsEnabled: Boolean = true,
    val dragonEnabled: Boolean = true,
    val season: Season = Season.HARVEST,
    val seasonChange: SeasonChange? = null,
    val dragonPos: Int = Board.DRAGON_LAIR,
    /** The dragon sleeps (no moving, no fights) through this round after being slain. */
    val dragonSleepsUntilRound: Int = 0,
    val dragonMove: DragonMove? = null,
    val sieges: List<Siege> = emptyList(),
    /** The defender tried to break a siege this turn. */
    val siegeBreakTried: Boolean = false,
    val vassalEvent: VassalEvent? = null,
) {
    val current: Player get() = players[currentIndex]
    fun player(id: Int): Player = players.first { it.id == id }
    fun land(index: Int): LandState = lands[index] ?: LandState()
    val activePlayers: List<Player> get() = players.filter { !it.bankrupt }
    /** Players still in the game and nobody's vassal — only they can win. */
    val freePlayers: List<Player> get() = players.filter { !it.bankrupt && it.lordId == null }
    fun siegeOn(space: Int): Siege? = sieges.firstOrNull { it.space == space }
    fun siegeBy(playerId: Int): Siege? = sieges.firstOrNull { it.attackerId == playerId }
}

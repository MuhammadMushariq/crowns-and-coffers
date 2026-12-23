package com.example.crownsandcoffers.game.model

/** Seasons turn over each time the leading player completes a lap. */
enum class Season(val label: String, val effect: String) {
    HARVEST("Harvest", "Farms and Villages charge double tribute."),
    WINTER("Winter", "Everyone moves 1 fewer space. Harbours charge no tribute."),
    WAR("War", "Duels are mandatory on rival land. Tower tolls are doubled."),
    PEACE("Peace", "No duels or new sieges. Every trade earns both sides 50 gold."),
}

/** A knight camped on a rival's land with a Trebuchet. Three successes capture it. */
data class Siege(val attackerId: Int, val space: Int, val successes: Int = 0)

data class SiegeRoll(
    val attackerId: Int,
    val space: Int,
    val die: Int,
    val needed: Int,
    val success: Boolean,
    val successes: Int,
    val captured: Boolean,
)

data class DragonFightResult(
    val space: Int,
    val initiatorId: Int,
    val fighterIds: List<Int>,
    val dice: Pair<Int, Int>,
    val bonuses: List<Pair<String, Int>>,
    val needed: Int,
    val won: Boolean,
    val rewardEach: Int,
) {
    val total: Int get() = dice.first + dice.second + bonuses.sumOf { it.second }
}

data class JoustResult(
    val challengerId: Int,
    val opponentId: Int,
    val challengerDice: Pair<Int, Int>,
    val opponentDice: Pair<Int, Int>,
    val challengerBonus: Int,
    val opponentBonus: Int,
    /** Null on a tie: the pot stays for next time. */
    val winnerId: Int?,
    val pot: Int,
) {
    val challengerTotal: Int get() = challengerDice.first + challengerDice.second + challengerBonus
    val opponentTotal: Int get() = opponentDice.first + opponentDice.second + opponentBonus
}

/** A trade between two players. "give" is what [fromId] hands over; "get" is what they receive. */
data class TradeOffer(
    val fromId: Int,
    val toId: Int,
    val giveGold: Int = 0,
    val giveLands: Set<Int> = emptySet(),
    val giveCards: List<WhisperCard> = emptyList(),
    val getGold: Int = 0,
    val getLands: Set<Int> = emptySet(),
) {
    val isEmpty: Boolean get() = giveGold == 0 && giveLands.isEmpty() && giveCards.isEmpty() && getGold == 0 && getLands.isEmpty()
}

/** Shown once each as a banner. [seq] goes up every time. */
data class SeasonChange(val seq: Int, val season: Season)
data class VassalEvent(val seq: Int, val vassalId: Int, val lordId: Int)
data class DragonMove(val seq: Int, val from: Int, val to: Int, val burnedSpace: Int?, val scorchedIds: List<Int>)

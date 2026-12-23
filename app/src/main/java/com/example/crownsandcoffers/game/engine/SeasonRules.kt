package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Realm
import com.example.crownsandcoffers.game.model.Season
import com.example.crownsandcoffers.game.model.SeasonChange

/**
 * Harvest → Winter → War → Peace, turning each time the leading player completes a lap.
 * When seasons are switched off, none of these effects apply.
 */
object SeasonRules {

    const val PEACE_TRADE_BONUS = 50

    private fun active(state: GameState, season: Season) = state.seasonsEnabled && state.season == season

    /** Called after [playerId] finishes a lap: if they now lead on laps, the season turns. */
    internal fun onLap(state: GameState, playerId: Int): GameState {
        if (!state.seasonsEnabled) return state
        val me = state.player(playerId)
        val othersBest = state.activePlayers.filter { it.id != playerId }.maxOfOrNull { it.laps } ?: 0
        if (me.laps <= othersBest) return state
        val next = Season.entries[(state.season.ordinal + 1) % Season.entries.size]
        return state.copy(
            season = next,
            seasonChange = SeasonChange((state.seasonChange?.seq ?: 0) + 1, next),
        ).addLog("${me.name} leads the realm into ${next.label}. ${next.effect}")
    }

    /** Winter: 1 fewer space, but always at least 1. */
    fun steps(state: GameState, rolled: Int): Int =
        if (active(state, Season.WINTER)) maxOf(1, rolled - 1) else rolled

    fun adjustTribute(state: GameState, spaceIndex: Int, tribute: Int): Int {
        val realm = Board.spaces[spaceIndex].realm ?: return tribute
        return when {
            active(state, Season.HARVEST) && (realm == Realm.FARMS || realm == Realm.VILLAGES) -> tribute * 2
            active(state, Season.WINTER) && realm == Realm.HARBOURS -> 0
            else -> tribute
        }
    }

    fun duelsAllowed(state: GameState): Boolean = !active(state, Season.PEACE)
    fun duelForced(state: GameState): Boolean = active(state, Season.WAR)
    fun siegesAllowed(state: GameState): Boolean = !active(state, Season.PEACE)
    fun tollMultiplier(state: GameState): Int = if (active(state, Season.WAR)) 2 else 1
    fun tradeBonus(state: GameState): Int = if (active(state, Season.PEACE)) PEACE_TRADE_BONUS else 0
}

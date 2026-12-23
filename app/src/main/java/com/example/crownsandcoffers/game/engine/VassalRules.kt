package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.VassalEvent

/**
 * Vassalage instead of elimination. A free lord who can't pay kneels to their creditor
 * (or to the richest free lord, if they owed the bank): their lands go to the lord,
 * they keep their knight, get 300 gold to start over, and pay the lord 25% of their income.
 * A vassal who is ruined again is out for good.
 */
object VassalRules {

    const val RESTART_GOLD = 300
    const val INCOME_SHARE_PERCENT = 25
    const val REBELLION_BONUS = 2

    internal fun onRuin(state: GameState, playerId: Int, creditorId: Int?): GameState {
        val ruined = state.player(playerId)
        if (ruined.isVassal) {
            return GameEngine.eliminate(state, playerId, "${ruined.name} is ruined a second time and leaves the realm. Their lands return to the Crown.")
        }
        val lord = creditorId?.let { state.player(it) }?.takeIf { !it.bankrupt && it.id != playerId }
            ?.let { c -> if (c.isVassal) state.player(c.lordId!!) else c } // a vassal's creditor answers to their own lord
            ?: state.freePlayers.filter { it.id != playerId }.maxByOrNull { GameEngine.worth(state, it.id) }
            ?: return GameEngine.eliminate(state, playerId, "${ruined.name} is ruined and leaves the realm.")

        return state.copy(
            players = state.players.map {
                when {
                    it.id == playerId -> it.copy(lordId = lord.id, gold = RESTART_GOLD)
                    it.lordId == playerId -> it.copy(lordId = lord.id) // their vassals now serve the new lord
                    else -> it
                }
            },
            lands = state.lands.mapValues { (_, l) -> if (l.ownerId == playerId) l.copy(ownerId = lord.id) else l },
            vassalEvent = VassalEvent((state.vassalEvent?.seq ?: 0) + 1, playerId, lord.id),
        ).addLog("${ruined.name} cannot pay and kneels to ${lord.name}! Their lands pass to ${lord.name}, and they start over with $RESTART_GOLD gold as a vassal.")
            .let { s ->
                // The vassal's own siege ends, and so does any siege the lord had on lands they now own
                s.copy(sieges = s.sieges.filter { it.attackerId != playerId && s.land(it.space).ownerId != it.attackerId })
            }
    }

    /** A vassal landing on their lord's land may rebel instead of paying. Allowed in every season. */
    fun canRebel(state: GameState, tribute: PendingAction.Tribute): Boolean =
        state.current.lordId == tribute.ownerId

    /** Rebel wins: free again, and takes the lord's most valuable land. Returns the new state and the land taken. */
    internal fun winRebellion(state: GameState, rebelId: Int, lordId: Int): Pair<GameState, Int?> {
        val prize = state.lands.filter { it.value.ownerId == lordId && state.siegeOn(it.key) == null }
            .keys.maxByOrNull { Board.spaces[it].price }
        var s = state.updatePlayer(rebelId) { it.copy(lordId = null) }
        if (prize != null) {
            s = s.copy(lands = s.lands + (prize to s.land(prize).copy(ownerId = rebelId)))
        }
        val rebel = state.player(rebelId)
        val lord = state.player(lordId)
        s = s.addLog(
            "${rebel.name} defeats ${lord.name} and throws off the yoke!" +
                (prize?.let { " ${Board.spaces[it].name} is theirs." } ?: ""),
        )
        return s to prize
    }
}

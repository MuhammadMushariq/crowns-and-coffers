package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.JoustResult
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.Player
import kotlin.random.Random

/** Tournament Grounds: challenge any rival to a joust; the winner takes the Tourney pot. */
object JoustRules {

    fun opponents(state: GameState): List<Player> =
        state.activePlayers.filter { it.id != state.current.id && !it.inDungeon }

    /** Both roll 2 dice + weapon (+1 Dragonslayer). A tie leaves the pot where it is. */
    fun joust(state: GameState, opponentId: Int, rng: Random = Random.Default): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.JoustChoice) return state
        val me = state.current
        val rival = opponents(state).firstOrNull { it.id == opponentId } ?: return state
        val myDice = rng.nextInt(1, 7) to rng.nextInt(1, 7)
        val theirDice = rng.nextInt(1, 7) to rng.nextInt(1, 7)
        val mine = myDice.first + myDice.second + me.fightBonus
        val theirs = theirDice.first + theirDice.second + rival.fightBonus
        val pot = state.tourneyPot
        val winnerId = when {
            mine > theirs -> me.id
            theirs > mine -> rival.id
            else -> null
        }
        var s = state
        s = if (winnerId != null) {
            GameEngine.gain(s.copy(tourneyPot = 0), winnerId, pot)
                .addLog("${s.player(winnerId).name} wins the joust $mine to $theirs and takes the pot of $pot!")
        } else {
            s.addLog("The joust ends in a tie at $mine. The pot stays.")
        }
        val result = JoustResult(me.id, rival.id, myDice, theirDice, me.fightBonus, rival.fightBonus, winnerId, pot)
        return s.copy(phase = Phase.Pending(PendingAction.JoustOutcome(result)))
    }

    fun decline(state: GameState): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.JoustChoice) return state
        return GameEngine.finishAction(state.addLog("${state.current.name} declines to joust."))
    }

    /** AI jousts the weakest rival when the pot is worth it and it isn't outgunned. */
    internal fun aiOpponent(state: GameState): Int? {
        if (state.tourneyPot < 50) return null
        val weakest = opponents(state).minByOrNull { it.fightBonus } ?: return null
        return if (state.current.fightBonus >= weakest.fightBonus) weakest.id else null
    }
}

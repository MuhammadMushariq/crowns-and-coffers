package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.Siege
import com.example.crownsandcoffers.game.model.SiegeRoll
import kotlin.random.Random

/**
 * Sieges: land on a rival's land with a Trebuchet and camp there instead of paying.
 * Each of your turns, roll 1 die: 4+ is a success (5+ against a Castle, +1 more per mercenary).
 * Three successes take the land with its buildings. The besieged land pays no tribute.
 * The owner can pay 100 on their turn to try to break it (5 or 6).
 */
object SiegeRules {

    const val TREBUCHET_COST = 200
    const val SUCCESSES_NEEDED = 3
    const val BREAK_COST = 100
    const val BREAK_ROLL = 5

    fun canStart(state: GameState, tribute: PendingAction.Tribute): Boolean {
        val me = state.current
        return me.hasTrebuchet &&
            SeasonRules.siegesAllowed(state) &&
            state.siegeBy(me.id) == null &&
            state.siegeOn(tribute.space) == null &&
            me.lordId != tribute.ownerId
    }

    /** From the tribute card: camp here instead of paying. The Trebuchet is committed. */
    fun start(state: GameState): GameState {
        val tribute = (state.phase as? Phase.Pending)?.action as? PendingAction.Tribute ?: return state
        if (!canStart(state, tribute)) return state
        val owner = state.player(tribute.ownerId)
        val s = state.updatePlayer(state.current.id) { it.copy(hasTrebuchet = false) }
            .copy(sieges = state.sieges + Siege(state.current.id, tribute.space))
            .addLog("${state.current.name} lays siege to ${owner.name}'s ${Board.spaces[tribute.space].name}!")
        return s.copy(phase = Phase.AwaitEnd(rollAgain = false))
    }

    fun neededRoll(state: GameState, space: Int): Int {
        val land = state.land(space)
        return (if (land.building == Building.CASTLE) 5 else 4) + (if (land.mercenary) 1 else 0)
    }

    /** Start of a camping knight's turn: roll for a success. */
    fun roll(state: GameState, rng: Random = Random.Default): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.SiegeTurn) return state
        val siege = state.siegeBy(state.current.id) ?: return state.copy(phase = Phase.AwaitRoll)
        val needed = neededRoll(state, siege.space)
        val die = rng.nextInt(1, 7)
        val success = die >= needed
        val successes = siege.successes + if (success) 1 else 0
        val captured = successes >= SUCCESSES_NEEDED
        val where = Board.spaces[siege.space].name
        var s = state

        s = if (captured) {
            val oldOwner = state.land(siege.space).ownerId
            s.copy(
                lands = s.lands + (siege.space to s.land(siege.space).copy(ownerId = siege.attackerId, mercenary = false)),
                sieges = s.sieges - siege,
            ).addLog("$where falls! ${state.current.name} takes it from ${oldOwner?.let { state.player(it).name } ?: "the Crown"}.")
        } else {
            s.copy(sieges = s.sieges.map { if (it == siege) it.copy(successes = successes) else it })
                .addLog("${state.current.name} rolls $die at the walls of $where: ${if (success) "a breach" else "no breach"} ($successes of $SUCCESSES_NEEDED).")
        }
        val result = SiegeRoll(siege.attackerId, siege.space, die, needed, success, successes, captured)
        return s.copy(phase = Phase.Pending(PendingAction.SiegeOutcome(result)))
    }

    /** Give up: the Trebuchet is lost and the knight takes a normal turn. */
    fun abandon(state: GameState): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.SiegeTurn) return state
        val siege = state.siegeBy(state.current.id) ?: return state.copy(phase = Phase.AwaitRoll)
        return state.copy(sieges = state.sieges - siege, phase = Phase.AwaitRoll)
            .addLog("${state.current.name} abandons the siege of ${Board.spaces[siege.space].name}.")
    }

    /** Sieges on the current player's lands that they could try to break this turn. */
    fun breakable(state: GameState): List<Siege> {
        val me = state.current
        val phaseOk = state.phase is Phase.AwaitRoll || state.phase is Phase.AwaitEnd
        if (!phaseOk || state.siegeBreakTried || me.gold < BREAK_COST) return emptyList()
        return state.sieges.filter { state.land(it.space).ownerId == me.id }
    }

    /** Pay 100 and roll: 5 or 6 drives the besiegers off (they lose the Trebuchet). Once per turn. */
    fun tryBreak(state: GameState, siege: Siege, rng: Random = Random.Default): GameState {
        if (siege !in breakable(state)) return state
        var s = GameEngine.pay(state, state.current.id, BREAK_COST, toPlayerId = null).copy(siegeBreakTried = true)
        val die = rng.nextInt(1, 7)
        val where = Board.spaces[siege.space].name
        s = if (die >= BREAK_ROLL) {
            s.copy(sieges = s.sieges - siege)
                .addLog("${state.current.name} pays $BREAK_COST, rolls $die and breaks the siege of $where!")
        } else {
            s.addLog("${state.current.name} pays $BREAK_COST but rolls $die. The siege of $where holds.")
        }
        return s
    }

    /** AI tries to break a siege on its best land when it can afford it comfortably. */
    internal fun aiBreakIfUseful(state: GameState, rng: Random): GameState? {
        if (!state.current.isAi || state.current.gold < 300) return null
        val siege = breakable(state).maxByOrNull { Board.spaces[it.space].price } ?: return null
        return tryBreak(state, siege, rng)
    }
}

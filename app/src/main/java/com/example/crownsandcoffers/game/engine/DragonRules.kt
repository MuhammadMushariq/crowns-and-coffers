package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.DragonFightResult
import com.example.crownsandcoffers.game.model.DragonMove
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import kotlin.random.Random

/**
 * The roaming dragon. Doubles make it fly 1 die clockwise, burning one building level where it lands
 * and scorching any knights there. Knights can band together to slay it.
 */
object DragonRules {

    const val SCORCH_COST = 50
    const val HELP_RANGE = 3
    const val TARGET = 15
    const val REWARD = 300
    const val SLEEP_ROUNDS = 3
    const val FAIL_COST = 50

    fun isAwake(state: GameState): Boolean = state.dragonEnabled && state.dragonSleepsUntilRound < state.round

    /** Doubles were rolled: the dragon flies. */
    internal fun onDoubles(state: GameState, rng: Random): GameState {
        if (!isAwake(state)) return state
        val from = state.dragonPos
        val to = (from + rng.nextInt(1, 7)) % Board.SIZE
        var s = state.copy(dragonPos = to).addLog("The dragon flies to ${Board.spaces[to].name}!")

        // Burn one building level
        val land = s.land(to)
        var burned: Int? = null
        if (land.building != Building.NONE) {
            val lower = Building.entries[land.building.ordinal - 1]
            s = s.copy(lands = s.lands + (to to land.copy(building = lower)))
                .addLog("Dragonfire burns the ${land.building.label} at ${Board.spaces[to].name}.")
            burned = to
        }

        // Scorch knights standing there: 50 gold, or armour if they can't spare it
        val scorched = s.activePlayers.filter { it.position == to }.map { it.id }
        for (id in scorched) {
            val p = s.player(id)
            s = if (p.gold >= SCORCH_COST) {
                GameEngine.pay(s, id, SCORCH_COST, toPlayerId = null).addLog("${p.name} is scorched and drops $SCORCH_COST gold.")
            } else {
                KnightRules.damageArmour(s, id).addLog("${p.name}'s ${p.armour.label} is scorched.")
            }
        }
        return s.copy(dragonMove = DragonMove((state.dragonMove?.seq ?: 0) + 1, from, to, burned, scorched))
    }

    /** The current player plus every other knight within 3 spaces of the dragon. */
    fun fighters(state: GameState, space: Int): List<Int> =
        listOf(state.current.id) + state.activePlayers
            .filter { it.id != state.current.id && !it.inDungeon && KnightRules.distance(it.position, space) <= HELP_RANGE }
            .map { it.id }

    fun bonuses(state: GameState, ids: List<Int>): List<Pair<String, Int>> =
        ids.map { state.player(it) }.map { "${it.name}'s ${it.weapon.label}" + (if (it.dragonslayer) " +1" else "") to it.fightBonus }

    /** One roll of 2 dice + every fighter's bonus. 15 or more slays it. */
    fun fight(state: GameState, rng: Random = Random.Default): GameState {
        val encounter = (state.phase as? Phase.Pending)?.action as? PendingAction.DragonEncounter ?: return state
        val ids = fighters(state, encounter.space)
        val dice = rng.nextInt(1, 7) to rng.nextInt(1, 7)
        val bonus = bonuses(state, ids)
        val total = dice.first + dice.second + bonus.sumOf { it.second }
        val won = total >= TARGET
        var s = state
        val share = REWARD / ids.size

        if (won) {
            for (id in ids) s = GameEngine.gain(s, id, share)
            s = s.updatePlayer(state.current.id) { it.copy(dragonslayer = true) }
                .copy(dragonPos = Board.DRAGON_LAIR, dragonSleepsUntilRound = state.round + SLEEP_ROUNDS)
                .addLog("The dragon falls! ${state.current.name} is hailed Dragonslayer. Each fighter takes $share gold.")
        } else {
            for (id in ids) {
                s = KnightRules.damageArmour(s, id)
                s = GameEngine.pay(s, id, FAIL_COST, toPlayerId = null)
            }
            s = s.addLog("The dragon shrugs off the attack ($total of $TARGET). Every fighter is burned and pays $FAIL_COST.")
        }
        val result = DragonFightResult(encounter.space, state.current.id, ids, dice, bonus, TARGET, won, if (won) share else 0)
        return s.copy(phase = Phase.Pending(PendingAction.DragonOutcome(result, thenResolveSpace = !encounter.atLair)))
    }

    /** At the Lair: flee to the Dungeon. Elsewhere: sneak past, and the space happens as normal. */
    fun avoid(state: GameState): GameState {
        val encounter = (state.phase as? Phase.Pending)?.action as? PendingAction.DragonEncounter ?: return state
        return if (encounter.atLair) {
            GameEngine.sendToDungeon(state, "${state.current.name} flees the dragon straight into the Dungeon.")
                .copy(phase = Phase.AwaitEnd(rollAgain = false))
        } else {
            GameEngine.resolveLanding(state.addLog("${state.current.name} sneaks past the dragon."), skipDragon = true)
        }
    }

    /** AI fights if the bonuses make 15 likely (needs 7 or less on 2 dice). */
    internal fun aiWantsFight(state: GameState, space: Int): Boolean =
        TARGET - bonuses(state, fighters(state, space)).sumOf { it.second } <= 7
}

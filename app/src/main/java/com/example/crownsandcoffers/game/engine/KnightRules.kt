package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Armour
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Bow
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.DuelResult
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.game.model.ShotEffect
import com.example.crownsandcoffers.game.model.ShotResult
import com.example.crownsandcoffers.game.model.SpaceType
import com.example.crownsandcoffers.game.model.TowerFireReport
import com.example.crownsandcoffers.game.model.TowerShot
import com.example.crownsandcoffers.game.model.Weapon
import com.example.crownsandcoffers.game.model.WhisperCard
import kotlin.math.abs
import kotlin.random.Random

/** Phase 2: knights' gear, shops, tower fire, duels and bows. */
object KnightRules {

    const val REPAIR_COST = 20
    const val MERCENARY_COST = 100
    const val MERCENARY_DEFENCE = 2
    const val DUEL_STEAL = 50
    const val SHOT_STEAL = 30
    const val BASE_TOWER_RANGE = 2
    const val TOLL_PER_LEVEL = 20

    /** Steps between two board spaces, either way round. */
    fun distance(a: Int, b: Int): Int {
        val d = abs(a - b)
        return minOf(d, Board.SIZE - d)
    }

    /** A building's reach: 2 spaces, 3 if its owner has a Longbow or Crossbow. */
    fun towerRange(owner: Player): Int =
        BASE_TOWER_RANGE + if (owner.bow == Bow.LONGBOW || owner.bow == Bow.CROSSBOW) 1 else 0

    // ---------- Tower fire ----------

    /**
     * Every enemy building within range of any space the mover passes through or lands on
     * shoots once. Roll 1 die: at or under your armour's defence, it bounces off.
     * Otherwise pay 20 / 40 / 60 (Tower / Keep / Castle) to its owner.
     */
    internal fun towerFire(state: GameState, from: Int, steps: Int, rng: Random): GameState {
        val mover = state.current
        if (state.secretPassage) {
            return state.addLog("${mover.name} slips past every tower by a secret passage.")
        }
        val path = (1..steps).map { (from + it) % Board.SIZE }
        val shots = state.lands.entries
            .filter { (_, land) -> land.building != Building.NONE && land.ownerId != null && land.ownerId != mover.id }
            .mapNotNull { (index, land) ->
                val owner = state.player(land.ownerId!!)
                if (owner.bankrupt) return@mapNotNull null
                val range = towerRange(owner)
                if (path.none { distance(it, index) <= range }) return@mapNotNull null
                val die = rng.nextInt(1, 7)
                TowerShot(
                    space = index,
                    ownerId = owner.id,
                    building = land.building,
                    die = die,
                    blocked = die <= mover.defence,
                    toll = TOLL_PER_LEVEL * land.building.ordinal * SeasonRules.tollMultiplier(state),
                )
            }
            .sortedBy { (it.space - from + Board.SIZE) % Board.SIZE }
        if (shots.isEmpty()) return state

        var s = state.copy(towerFire = TowerFireReport((state.towerFire?.seq ?: 0) + 1, mover.id, shots))
        for (shot in shots) {
            val owner = s.player(shot.ownerId)
            val where = Board.spaces[shot.space].name
            s = if (shot.blocked) {
                s.addLog("An arrow from ${owner.name}'s ${shot.building.label} at $where bounces off ${mover.name}'s ${mover.armour.label}.")
            } else {
                GameEngine.pay(s, mover.id, shot.toll, toPlayerId = owner.id)
                    .addLog("${mover.name} is hit by ${owner.name}'s ${shot.building.label} at $where and pays ${shot.toll}.")
            }
            if (s.current.bankrupt) break
        }
        return s
    }

    // ---------- Duels ----------

    /** Weapon, +1 for a Dragonslayer, +2 when a vassal rebels. */
    fun attackerBonuses(attacker: Player, rebellion: Boolean = false): List<Pair<String, Int>> = buildList {
        add(attacker.weapon.label to attacker.weapon.attack)
        if (attacker.dragonslayer) add("Dragonslayer" to 1)
        if (rebellion) add("Rebellion" to VassalRules.REBELLION_BONUS)
    }

    fun defenderBonuses(state: GameState, spaceIndex: Int, defender: Player): List<Pair<String, Int>> {
        val land = state.land(spaceIndex)
        return buildList {
            if (defender.defence > 0) add(defender.armour.label to defender.defence)
            if (land.building != Building.NONE) add(land.building.label to land.building.ordinal)
            if (land.mercenary) add("Mercenary" to MERCENARY_DEFENCE)
        }
    }

    /**
     * Challenge the owner instead of paying. [rebellion]: a vassal rising against their lord.
     * If the defender holds an Assassin, they may cancel first.
     */
    fun declareDuel(state: GameState, rng: Random = Random.Default, rebellion: Boolean = false): GameState {
        val tribute = (state.phase as? Phase.Pending)?.action as? PendingAction.Tribute ?: return state
        if (!rebellion && !SeasonRules.duelsAllowed(state)) return state
        if (rebellion && !VassalRules.canRebel(state, tribute)) return state
        val defender = state.player(tribute.ownerId)
        val s = state.addLog(
            if (rebellion) "${state.current.name} rises in rebellion against ${defender.name}!"
            else "${state.current.name} challenges ${defender.name} to a duel at ${Board.spaces[tribute.space].name}!",
        )
        if (WhisperCard.ASSASSIN in defender.hand) {
            return s.copy(phase = Phase.Pending(PendingAction.DuelReaction(tribute, state.current.id, rebellion)))
        }
        return resolveDuel(s, tribute, rng, rebellion)
    }

    /** The defender's answer when holding an Assassin. */
    fun reactToDuel(state: GameState, playAssassin: Boolean, rng: Random = Random.Default): GameState {
        val reaction = (state.phase as? Phase.Pending)?.action as? PendingAction.DuelReaction ?: return state
        val tribute = reaction.tribute
        if (!playAssassin) return resolveDuel(state, tribute, rng, reaction.rebellion)

        val defender = state.player(tribute.ownerId)
        val attacker = state.current
        var s = state.updatePlayer(defender.id) { it.copy(hand = it.hand - WhisperCard.ASSASSIN) }
            .addLog("${defender.name} plays an Assassin! The duel is off.")
        s = GameEngine.pay(s, attacker.id, tribute.amount, toPlayerId = defender.id)
            .addLog("${attacker.name} pays ${tribute.amount} tribute to ${defender.name}.")
        val result = DuelResult(
            space = tribute.space, attackerId = attacker.id, defenderId = defender.id,
            attackerDice = 0 to 0, defenderDice = 0 to 0,
            attackerBonuses = emptyList(), defenderBonuses = emptyList(),
            attackerWins = false, goldMoved = tribute.amount, cancelledByAssassin = true,
            rebellion = reaction.rebellion,
        )
        return s.copy(phase = Phase.Pending(PendingAction.DuelOutcome(result)))
    }

    /**
     * Attacker: 2 dice + bonuses. Defender: 2 dice + armour + building + mercenary. Ties go to the defender.
     * Normal duel: win pays nothing and steals 50; lose pays double tribute.
     * Rebellion: win frees the vassal and seizes a land; lose sends them to the Dungeon.
     * The loser's armour loses 1 durability either way.
     */
    private fun resolveDuel(state: GameState, tribute: PendingAction.Tribute, rng: Random, rebellion: Boolean): GameState {
        val attacker = state.current
        val defender = state.player(tribute.ownerId)
        val aDice = rng.nextInt(1, 7) to rng.nextInt(1, 7)
        val dDice = rng.nextInt(1, 7) to rng.nextInt(1, 7)
        val aBonus = attackerBonuses(attacker, rebellion)
        val dBonus = defenderBonuses(state, tribute.space, defender)
        val aTotal = aDice.first + aDice.second + aBonus.sumOf { it.second }
        val dTotal = dDice.first + dDice.second + dBonus.sumOf { it.second }
        val attackerWins = aTotal > dTotal

        var s = state
        var moved = 0
        var seized: Int? = null
        when {
            rebellion && attackerWins -> {
                val freed = VassalRules.winRebellion(s, attacker.id, defender.id)
                s = damageArmour(freed.first, defender.id)
                    .updatePlayer(attacker.id) { it.copy(duelsWon = it.duelsWon + 1) }
                seized = freed.second
            }
            rebellion -> {
                s = damageArmour(s, attacker.id).updatePlayer(defender.id) { it.copy(duelsWon = it.duelsWon + 1) }
                s = GameEngine.sendToDungeon(s, "The rebellion fails. ${attacker.name} is thrown in the Dungeon.")
            }
            attackerWins -> {
                moved = minOf(DUEL_STEAL, defender.gold)
                s = s.updatePlayer(defender.id) { it.copy(gold = it.gold - moved) }
                    .updatePlayer(attacker.id) { it.copy(gold = it.gold + moved, duelsWon = it.duelsWon + 1) }
                s = damageArmour(s, defender.id)
                    .addLog("${attacker.name} wins the duel $aTotal to $dTotal, pays no tribute and takes $moved gold!")
            }
            else -> {
                moved = tribute.amount * 2
                s = GameEngine.pay(s, attacker.id, moved, toPlayerId = defender.id)
                s = s.updatePlayer(defender.id) { it.copy(duelsWon = it.duelsWon + 1) }
                s = damageArmour(s, attacker.id)
                    .addLog("${defender.name} wins the duel $dTotal to $aTotal. ${attacker.name} pays double tribute: $moved.")
            }
        }
        val result = DuelResult(
            space = tribute.space, attackerId = attacker.id, defenderId = defender.id,
            attackerDice = aDice, defenderDice = dDice,
            attackerBonuses = aBonus, defenderBonuses = dBonus,
            attackerWins = attackerWins, goldMoved = moved,
            rebellion = rebellion, seizedSpace = seized,
        )
        return s.copy(phase = Phase.Pending(PendingAction.DuelOutcome(result)))
    }

    internal fun damageArmour(state: GameState, playerId: Int): GameState =
        state.updatePlayer(playerId) { it.copy(armourDurability = maxOf(0, it.armourDurability - 1)) }

    /** AI on a rival's land: rebel, siege, duel or pay, depending on season and odds. */
    internal fun aiTributeChoice(state: GameState, tribute: PendingAction.Tribute, rng: Random): GameState {
        val me = state.current
        val defender = state.player(tribute.ownerId)
        val defence = defenderBonuses(state, tribute.space, defender).sumOf { it.second }
        return when {
            VassalRules.canRebel(state, tribute) && me.fightBonus + VassalRules.REBELLION_BONUS >= defence ->
                declareDuel(state, rng, rebellion = true)
            SeasonRules.duelForced(state) -> declareDuel(state, rng)
            SiegeRules.canStart(state, tribute) && state.land(tribute.space).building.ordinal >= Building.KEEP.ordinal ->
                SiegeRules.start(state)
            SeasonRules.duelsAllowed(state) && tribute.amount >= 20 && me.fightBonus >= defence &&
                me.gold >= tribute.amount * 2 + 100 -> declareDuel(state, rng)
            else -> GameEngine.payTribute(state)
        }
    }

    // ---------- Bows ----------

    fun canShootNow(state: GameState): Boolean {
        val p = state.current
        val phaseOk = state.phase is Phase.AwaitRoll || state.phase is Phase.AwaitEnd
        return phaseOk && p.bow != null && !state.shotThisTurn && !p.bankrupt && !p.inDungeon
    }

    /** Rivals within the current player's bow range. */
    fun targetsInRange(state: GameState): List<Player> {
        val me = state.current
        val bow = me.bow ?: return emptyList()
        return state.players.filter {
            it.id != me.id && !it.bankrupt && distance(it.position, me.position) <= bow.range
        }
    }

    /** Roll 1 die + bow bonus. Hit on 3 + target's armour defence or more. */
    fun hitChanceNeeded(target: Player): Int = 3 + target.defence

    fun shoot(state: GameState, targetId: Int, effect: ShotEffect, rng: Random = Random.Default): GameState {
        if (!canShootNow(state)) return state
        val me = state.current
        val bow = me.bow ?: return state
        val target = targetsInRange(state).firstOrNull { it.id == targetId } ?: return state
        val die = rng.nextInt(1, 7)
        val needed = hitChanceNeeded(target)
        val hit = die + bow.bonus >= needed

        var s = state.copy(shotThisTurn = true)
        s = when {
            !hit -> s.addLog("${me.name} shoots at ${target.name} and misses.")
            effect == ShotEffect.STEAL_GOLD -> {
                val stolen = minOf(SHOT_STEAL, target.gold)
                s.updatePlayer(target.id) { it.copy(gold = it.gold - stolen) }
                    .updatePlayer(me.id) { it.copy(gold = it.gold + stolen) }
                    .addLog("${me.name}'s arrow hits ${target.name}: $stolen gold stolen.")
            }
            else -> damageArmour(s, target.id).addLog("${me.name}'s arrow hits ${target.name}'s ${target.armour.label}.")
        }
        return s.copy(lastShot = ShotResult((state.lastShot?.seq ?: 0) + 1, me.id, target.id, die, bow.bonus, needed, hit, effect))
    }

    /** AI shoots the richest rival in range, once per turn, before rolling. Null if it won't shoot. */
    internal fun aiShootIfUseful(state: GameState, rng: Random): GameState? {
        if (!state.current.isAi || !canShootNow(state)) return null
        val target = targetsInRange(state).maxByOrNull { it.gold } ?: return null
        return shoot(state, target.id, ShotEffect.STEAL_GOLD, rng)
    }

    // ---------- Shops ----------

    private fun shopType(state: GameState): SpaceType? =
        ((state.phase as? Phase.Pending)?.action as? PendingAction.Shop)?.type

    fun buyArmour(state: GameState, armour: Armour): GameState {
        val me = state.current
        if (shopType(state) != SpaceType.SMITH || armour.ordinal <= me.armour.ordinal || me.gold < armour.cost) return state
        return state.updatePlayer(me.id) {
            it.copy(gold = it.gold - armour.cost, armour = armour, armourDurability = armour.maxDurability)
        }.addLog("${me.name} buys ${armour.label} for ${armour.cost}.")
    }

    fun buyWeapon(state: GameState, weapon: Weapon): GameState {
        val me = state.current
        if (shopType(state) != SpaceType.SMITH || weapon.ordinal <= me.weapon.ordinal || me.gold < weapon.cost) return state
        return state.updatePlayer(me.id) { it.copy(gold = it.gold - weapon.cost, weapon = weapon) }
            .addLog("${me.name} buys a ${weapon.label} for ${weapon.cost}.")
    }

    /** Siege engine: one at a time, used up when a siege starts. */
    fun buyTrebuchet(state: GameState): GameState {
        val me = state.current
        if (shopType(state) != SpaceType.SMITH || me.hasTrebuchet || me.gold < SiegeRules.TREBUCHET_COST) return state
        return state.updatePlayer(me.id) { it.copy(gold = it.gold - SiegeRules.TREBUCHET_COST, hasTrebuchet = true) }
            .addLog("${me.name} buys a Trebuchet for ${SiegeRules.TREBUCHET_COST}.")
    }

    fun missingDurability(p: Player): Int = p.armour.maxDurability - p.armourDurability

    fun repairArmour(state: GameState, points: Int): GameState {
        val me = state.current
        val cost = points * REPAIR_COST
        if (shopType(state) != SpaceType.SMITH || points <= 0 || points > missingDurability(me) || me.gold < cost) return state
        return state.updatePlayer(me.id) { it.copy(gold = it.gold - cost, armourDurability = it.armourDurability + points) }
            .addLog("${me.name} repairs their ${me.armour.label} for $cost.")
    }

    fun buyBow(state: GameState, bow: Bow): GameState {
        val me = state.current
        val current = me.bow?.ordinal ?: -1
        if (shopType(state) != SpaceType.FLETCHER || bow.ordinal <= current || me.gold < bow.cost) return state
        return state.updatePlayer(me.id) { it.copy(gold = it.gold - bow.cost, bow = bow) }
            .addLog("${me.name} buys a ${bow.label} for ${bow.cost}.")
    }

    /** Lands where the current player could station a mercenary. */
    fun mercenarySpots(state: GameState): List<Int> =
        state.lands.filter { it.value.ownerId == state.current.id && !it.value.mercenary }.keys.sorted()

    fun hireMercenary(state: GameState, spaceIndex: Int): GameState {
        val me = state.current
        if (shopType(state) != SpaceType.MERCENARY || spaceIndex !in mercenarySpots(state) || me.gold < MERCENARY_COST) return state
        val land = state.land(spaceIndex)
        return state.updatePlayer(me.id) { it.copy(gold = it.gold - MERCENARY_COST) }
            .copy(lands = state.lands + (spaceIndex to land.copy(mercenary = true)))
            .addLog("${me.name} stations a mercenary at ${Board.spaces[spaceIndex].name}.")
    }

    fun leaveShop(state: GameState): GameState {
        if (shopType(state) == null) return state
        return GameEngine.finishAction(state)
    }

    /** AI: repair, then upgrade while keeping a 400 gold reserve; hire a guard for its best building. */
    internal fun aiShopStep(state: GameState): GameState {
        val me = state.current
        val reserve = 400
        val next = when (shopType(state)) {
            SpaceType.SMITH -> {
                val nextArmour = Armour.entries.getOrNull(me.armour.ordinal + 1)
                val nextWeapon = Weapon.entries.getOrNull(me.weapon.ordinal + 1)
                when {
                    missingDurability(me) > 0 && me.gold >= 200 -> repairArmour(state, missingDurability(me))
                    nextArmour != null && me.gold - nextArmour.cost >= reserve -> buyArmour(state, nextArmour)
                    nextWeapon != null && me.gold - nextWeapon.cost >= reserve -> buyWeapon(state, nextWeapon)
                    !me.hasTrebuchet && me.gold - SiegeRules.TREBUCHET_COST >= reserve + 200 -> buyTrebuchet(state)
                    else -> null
                }
            }
            SpaceType.FLETCHER -> {
                val nextBow = Bow.entries.getOrNull((me.bow?.ordinal ?: -1) + 1)
                if (nextBow != null && me.gold - nextBow.cost >= reserve) buyBow(state, nextBow) else null
            }
            SpaceType.MERCENARY -> {
                val best = mercenarySpots(state).maxByOrNull { state.land(it).building.ordinal }
                if (best != null && state.land(best).building != Building.NONE && me.gold - MERCENARY_COST >= reserve) {
                    hireMercenary(state, best)
                } else null
            }
            else -> null
        }
        // A purchase that changed nothing would loop forever, so leave in that case too
        return if (next == null || next == state) leaveShop(state) else next
    }
}

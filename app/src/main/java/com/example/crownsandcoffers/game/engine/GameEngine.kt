package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameConfig
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.LandState
import com.example.crownsandcoffers.game.model.NoticeKind
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.game.model.RollInfo
import com.example.crownsandcoffers.game.model.SpaceType
import kotlin.random.Random

/**
 * Core rules: move, pass the Treasury, buy/auction land, pay tribute, build, pledge,
 * taxes, Royal Decree cards, the Dungeon, the Dragon's hoard, bankruptcy and winning.
 * Phase 2 rules live in [KnightRules] (gear, shops, tower fire, duels, bows) and [WhisperRules].
 *
 * Every function takes a GameState and returns a new one. Nothing is mutated,
 * so the UI just swaps in the result.
 */
object GameEngine {

    const val PASS_TREASURY = 200
    const val LAND_TREASURY = 300
    const val DUNGEON_FEE = 50
    const val DUNGEON_MAX_TRIES = 3
    const val DRAGON_HOARD = 100
    const val CASTLES_TO_WIN = 3
    const val MIN_BID_STEP = 10

    // ---------- Setup ----------

    fun newGame(config: GameConfig): GameState = GameState(
        players = config.players.map {
            Player(id = it.id, name = it.name, color = it.color, isAi = it.isAi, gold = config.startingGold)
        },
        lands = Board.spaces.filter { it.type == SpaceType.LAND }.associate { it.index to LandState() },
        roundLimit = config.roundLimit,
        seasonsEnabled = config.seasonsEnabled,
        dragonEnabled = config.dragonEnabled,
        log = listOf("The realm awaits. ${config.players.first().name} rolls first."),
    )

    /** The player who must act now: a bidder in an auction, a defender reacting to a duel, else whoever's turn it is. */
    fun actingPlayer(state: GameState): Player = when (val a = (state.phase as? Phase.Pending)?.action) {
        is PendingAction.Auction -> state.player(a.turnId)
        is PendingAction.DuelReaction -> state.player(a.tribute.ownerId)
        is PendingAction.TradeProposal -> state.player(a.offer.toId)
        else -> state.current
    }

    // ---------- Rolling and moving ----------

    fun roll(state: GameState, rng: Random = Random.Default): GameState {
        if (state.phase !is Phase.AwaitRoll) return state
        var s = state
        val d1 = rng.nextInt(1, 7)
        val d2 = rng.nextInt(1, 7)
        val doublesCount = if (d1 == d2) s.doublesCount + 1 else 0
        val seq = nextRollSeq(s)
        s = s.copy(lastRoll = d1 to d2, doublesCount = doublesCount)

        if (doublesCount == 3) {
            s = s.copy(rollInfo = RollInfo(seq, d1, d2, s.current.id, Board.DUNGEON, tripleDoubles = true))
            s = sendToDungeon(s, "${s.current.name} rolls doubles three times and is thrown in the Dungeon!")
            return s.copy(phase = Phase.AwaitEnd(rollAgain = false), doublesCount = 0)
        }
        // Doubles wake the dragon: it flies before the player moves
        if (d1 == d2) s = DragonRules.onDoubles(s, rng)
        val steps = SeasonRules.steps(s, d1 + d2)
        val to = (s.current.position + steps) % Board.SIZE
        s = s.copy(rollInfo = RollInfo(seq, d1, d2, s.current.id, to))
        return moveBy(s, steps, rng)
    }

    internal fun nextRollSeq(state: GameState): Int = (state.rollInfo?.seq ?: 0) + 1

    /** Moves the current player: tower fire on the way, Treasury pay, then the space they land on. */
    internal fun moveBy(state: GameState, steps: Int, rng: Random): GameState {
        val from = state.current.position
        val to = (from + steps) % Board.SIZE
        var s = KnightRules.towerFire(state, from, steps, rng)
        if (s.current.bankrupt) return afterBankruptcy(s)

        s = s.updatePlayer(s.current.id) { it.copy(position = to) }
            .addLog("${s.current.name} moves to ${Board.spaces[to].name}.")
        if (from + steps >= Board.SIZE) {
            // A full lap: may turn the season if this player now leads
            s = SeasonRules.onLap(s.updatePlayer(s.current.id) { it.copy(laps = it.laps + 1) }, s.current.id)
            if (to != Board.TREASURY) {
                s = gain(s, s.current.id, PASS_TREASURY)
                    .addLog("${s.current.name} passes the Treasury and collects $PASS_TREASURY.")
            }
        }
        return resolveLanding(s)
    }

    /**
     * Income for [playerId]. A vassal hands 25% of it to their lord.
     * Used for the Treasury, tribute, the dragon's hoard and rewards, and the Tourney pot.
     */
    internal fun gain(state: GameState, playerId: Int, amount: Int): GameState {
        val p = state.player(playerId)
        val lord = p.lordId?.let { state.player(it) }?.takeIf { !it.bankrupt }
        if (lord == null || amount <= 0) return state.updatePlayer(playerId) { it.copy(gold = it.gold + amount) }
        val tax = amount / 4
        return state.updatePlayer(playerId) { it.copy(gold = it.gold + amount - tax) }
            .updatePlayer(lord.id) { it.copy(gold = it.gold + tax) }
    }

    // ---------- Buying and auctions ----------

    fun buy(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action as? PendingAction.BuyOffer ?: return state
        val space = Board.spaces[action.space]
        val p = state.current
        if (p.gold < space.price) return state
        val s = state.updatePlayer(p.id) { it.copy(gold = it.gold - space.price) }
            .copy(lands = state.lands + (space.index to LandState(ownerId = p.id)))
            .addLog("${p.name} buys ${space.name} for ${space.price}.")
        return finishAction(s)
    }

    /** Decline to buy: the land goes to auction among every player still in the game. */
    fun pass(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action as? PendingAction.BuyOffer ?: return state
        val space = Board.spaces[action.space]
        val alive = state.players.filter { !it.bankrupt }.map { it.id }
        val start = alive.indexOf(state.current.id)
        val order = alive.indices.map { alive[(start + 1 + it) % alive.size] }
        val s = state.addLog("${state.current.name} passes on ${space.name}. It goes to auction!")
        return s.copy(phase = Phase.Pending(PendingAction.Auction(space = space.index, order = order, turnId = order.first())))
    }

    fun bid(state: GameState, amount: Int): GameState {
        val a = (state.phase as? Phase.Pending)?.action as? PendingAction.Auction ?: return state
        val bidder = state.player(a.turnId)
        if (amount < a.highBid + MIN_BID_STEP || amount > bidder.gold) return state
        val updated = a.copy(highBid = amount, highBidderId = bidder.id, bids = a.bids + (bidder.id to amount))
        val s = state.addLog("${bidder.name} bids $amount.")
        val next = nextBidder(updated, after = bidder.id) ?: return settleAuction(s, updated)
        return s.copy(phase = Phase.Pending(updated.copy(turnId = next)))
    }

    fun auctionPass(state: GameState): GameState {
        val a = (state.phase as? Phase.Pending)?.action as? PendingAction.Auction ?: return state
        val bidder = state.player(a.turnId)
        val updated = a.copy(passed = a.passed + bidder.id)
        val s = state.addLog("${bidder.name} drops out of the bidding.")
        val next = nextBidder(updated, after = bidder.id) ?: return settleAuction(s, updated)
        return s.copy(phase = Phase.Pending(updated.copy(turnId = next)))
    }

    private fun nextBidder(a: PendingAction.Auction, after: Int): Int? {
        val start = a.order.indexOf(after)
        return (1..a.order.size)
            .map { a.order[(start + it) % a.order.size] }
            .firstOrNull { it !in a.passed && it != a.highBidderId }
    }

    private fun settleAuction(state: GameState, a: PendingAction.Auction): GameState {
        val space = Board.spaces[a.space]
        val winnerId = a.highBidderId
        val s = if (winnerId == null) {
            state.addLog("Nobody bids. ${space.name} stays with the Crown.")
        } else {
            val winner = state.player(winnerId)
            state.updatePlayer(winnerId) { it.copy(gold = it.gold - a.highBid) }
                .copy(lands = state.lands + (a.space to LandState(ownerId = winnerId)))
                .addLog("${winner.name} wins ${space.name} at auction for ${a.highBid}.")
        }
        return finishAction(s)
    }

    // ---------- Tribute and building ----------

    fun payTribute(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action as? PendingAction.Tribute ?: return state
        val owner = state.player(action.ownerId)
        val s = pay(state, state.current.id, action.amount, toPlayerId = owner.id)
            .addLog("${state.current.name} pays ${action.amount} tribute to ${owner.name}.")
        if (s.current.bankrupt) return afterBankruptcy(s)
        return finishAction(s)
    }

    /** Build from the "You own this" card after landing. */
    fun build(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action as? PendingAction.OwnLand ?: return state
        if (action.buildCost == null) return state
        val s = buildAt(state, action.space)
        return if (s.phase is Phase.GameOver) s else finishAction(s)
    }

    /** True when the current player owns this land and may manage it right now. */
    fun canManage(state: GameState, spaceIndex: Int): Boolean =
        state.phase !is Phase.GameOver && state.land(spaceIndex).ownerId == state.current.id

    /** Why the current player can't build here, or null if they can. */
    fun buildBlockReason(state: GameState, spaceIndex: Int): String? {
        val land = state.land(spaceIndex)
        val cost = nextBuildCost(spaceIndex, land.building)
        val realm = Board.spaces[spaceIndex].realm!!
        return when {
            cost == null -> "A Castle already stands here."
            !ownsWholeRealm(state, state.current.id, spaceIndex) -> "Own all of ${realm.label} to build."
            Board.landsIn(realm).any { state.land(it).pledged } -> "Repay every pledged land in ${realm.label} first."
            spaceIndex in state.builtThisTurn -> "You can build here again next turn."
            state.current.gold < cost -> "You need $cost gold to build."
            else -> null
        }
    }

    fun buildAt(state: GameState, spaceIndex: Int): GameState {
        if (!canManage(state, spaceIndex) || buildBlockReason(state, spaceIndex) != null) return state
        val land = state.land(spaceIndex)
        val cost = nextBuildCost(spaceIndex, land.building)!!
        val next = Building.entries[land.building.ordinal + 1]
        val s = state.updatePlayer(state.current.id) { it.copy(gold = it.gold - cost) }
            .copy(
                lands = state.lands + (spaceIndex to land.copy(building = next)),
                builtThisTurn = state.builtThisTurn + spaceIndex,
            )
            .addLog("${state.current.name} builds a ${next.label} on ${Board.spaces[spaceIndex].name}.")
        if (!s.current.isVassal && castlesInDifferentRealms(s, s.current.id) >= CASTLES_TO_WIN) {
            return s.copy(phase = Phase.GameOver(s.current.id, "Built $CASTLES_TO_WIN castles in $CASTLES_TO_WIN realms"))
        }
        return refreshPending(s)
    }

    fun sellValue(spaceIndex: Int, building: Building): Int = levelCost(spaceIndex, building) / 2

    fun sellBuilding(state: GameState, spaceIndex: Int): GameState {
        val land = state.land(spaceIndex)
        if (!canManage(state, spaceIndex) || land.building == Building.NONE) return state
        val refund = sellValue(spaceIndex, land.building)
        val lower = Building.entries[land.building.ordinal - 1]
        val s = state.updatePlayer(state.current.id) { it.copy(gold = it.gold + refund) }
            .copy(lands = state.lands + (spaceIndex to land.copy(building = lower)))
            .addLog("${state.current.name} sells a ${land.building.label} on ${Board.spaces[spaceIndex].name} for $refund.")
        return refreshPending(s)
    }

    fun pledgeValue(spaceIndex: Int): Int = Board.spaces[spaceIndex].price / 2
    fun repayCost(spaceIndex: Int): Int = pledgeValue(spaceIndex) * 11 / 10

    /** Only bare land can be pledged. Sell its buildings first. */
    fun pledge(state: GameState, spaceIndex: Int): GameState {
        val land = state.land(spaceIndex)
        if (!canManage(state, spaceIndex) || land.pledged || land.building != Building.NONE) return state
        val value = pledgeValue(spaceIndex)
        val s = state.updatePlayer(state.current.id) { it.copy(gold = it.gold + value) }
            .copy(lands = state.lands + (spaceIndex to land.copy(pledged = true)))
            .addLog("${state.current.name} pledges ${Board.spaces[spaceIndex].name} for $value.")
        return refreshPending(s)
    }

    fun repay(state: GameState, spaceIndex: Int): GameState {
        val land = state.land(spaceIndex)
        val cost = repayCost(spaceIndex)
        if (!canManage(state, spaceIndex) || !land.pledged || state.current.gold < cost) return state
        val s = state.updatePlayer(state.current.id) { it.copy(gold = it.gold - cost) }
            .copy(lands = state.lands + (spaceIndex to land.copy(pledged = false)))
            .addLog("${state.current.name} repays the pledge on ${Board.spaces[spaceIndex].name} for $cost.")
        return refreshPending(s)
    }

    // ---------- Dungeon ----------

    fun payDungeonFee(state: GameState): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.DungeonEscape) return state
        val s = pay(state, state.current.id, DUNGEON_FEE, toPlayerId = null)
            .addLog("${state.current.name} pays $DUNGEON_FEE to leave the Dungeon.")
        if (s.current.bankrupt) return afterBankruptcy(s)
        return freeFromDungeon(s).copy(phase = Phase.AwaitRoll)
    }

    /** Roll for doubles: doubles walk out and move; the 3rd failure pays the fee and moves anyway. */
    fun tryDoubles(state: GameState, rng: Random = Random.Default): GameState {
        if ((state.phase as? Phase.Pending)?.action != PendingAction.DungeonEscape) return state
        val d1 = rng.nextInt(1, 7)
        val d2 = rng.nextInt(1, 7)
        val seq = nextRollSeq(state)
        val p = state.current
        var s = state.copy(lastRoll = d1 to d2, doublesCount = 0)

        if (d1 == d2) {
            val to = (p.position + d1 + d2) % Board.SIZE
            s = freeFromDungeon(s)
                .copy(rollInfo = RollInfo(seq, d1, d2, p.id, to, dungeonAttempt = true, escaped = true), escapedWithDoubles = true)
                .addLog("${p.name} rolls doubles and slips out of the Dungeon!")
            return moveBy(s, d1 + d2, rng)
        }

        val tries = p.dungeonTries + 1
        if (tries >= DUNGEON_MAX_TRIES) {
            val to = (p.position + d1 + d2) % Board.SIZE
            s = pay(s, p.id, DUNGEON_FEE, toPlayerId = null)
                .copy(rollInfo = RollInfo(seq, d1, d2, p.id, to, dungeonAttempt = true, escaped = true))
                .addLog("${p.name} fails a third time, pays $DUNGEON_FEE and is released.")
            if (s.current.bankrupt) return afterBankruptcy(s)
            return moveBy(freeFromDungeon(s), d1 + d2, rng)
        }

        return s.updatePlayer(p.id) { it.copy(dungeonTries = tries) }
            .copy(
                rollInfo = RollInfo(seq, d1, d2, p.id, p.position, dungeonAttempt = true),
                phase = Phase.AwaitEnd(rollAgain = false),
            )
            .addLog("${p.name} rolls $d1 and $d2. No doubles. Still in the Dungeon (try $tries of $DUNGEON_MAX_TRIES).")
    }

    private fun freeFromDungeon(state: GameState): GameState =
        state.updatePlayer(state.current.id) { it.copy(inDungeon = false, dungeonTries = 0) }

    internal fun sendToDungeon(state: GameState, message: String): GameState =
        state.updatePlayer(state.current.id) { it.copy(position = Board.DUNGEON, inDungeon = true, dungeonTries = 0) }
            // A knight in the Dungeon can't keep a siege going
            .copy(doublesCount = 0, sieges = state.sieges.filter { it.attackerId != state.current.id })
            .addLog(message)

    // ---------- Ending things ----------

    /** "Continue" on a notice, own land, or the Duel screen. */
    fun acknowledge(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action ?: return state
        return when (action) {
            is PendingAction.Notice, is PendingAction.OwnLand -> finishAction(state)
            is PendingAction.DuelOutcome -> if (state.current.bankrupt) afterBankruptcy(state) else finishAction(state)
            is PendingAction.SiegeOutcome, is PendingAction.JoustOutcome -> finishAction(state)
            is PendingAction.DragonOutcome -> when {
                state.current.bankrupt -> afterBankruptcy(state)
                action.thenResolveSpace -> resolveLanding(state, skipDragon = true)
                else -> finishAction(state)
            }
            else -> state
        }
    }

    fun endTurn(state: GameState): GameState {
        val phase = state.phase as? Phase.AwaitEnd ?: return state
        if (phase.rollAgain && !state.current.bankrupt && !state.current.inDungeon) {
            return state.copy(phase = Phase.AwaitRoll)
        }
        return advanceToNextPlayer(state)
    }

    /** The current player gives up: out of the game, lands back to the Crown, play moves on. */
    fun forfeit(state: GameState): GameState {
        if (state.phase is Phase.GameOver) return state
        val quitter = state.current
        val s = eliminate(state, quitter.id, "${quitter.name} forfeits. Their lands return to the Crown.")
        val alive = s.activePlayers
        if (alive.size == 1) return s.copy(phase = Phase.GameOver(alive.first().id, "Last lord standing"))
        return advanceToNextPlayer(s)
    }

    // ---------- AI ----------

    /** One step for whoever must act (see [actingPlayer]). Call repeatedly with a small delay. */
    fun aiStep(state: GameState, rng: Random = Random.Default): GameState = when (val phase = state.phase) {
        Phase.AwaitRoll ->
            KnightRules.aiShootIfUseful(state, rng) ?: SiegeRules.aiBreakIfUseful(state, rng) ?: roll(state, rng)
        is Phase.AwaitEnd -> endTurn(state)
        is Phase.GameOver -> state
        is Phase.Pending -> when (val a = phase.action) {
            is PendingAction.BuyOffer ->
                if (state.current.gold - Board.spaces[a.space].price >= 150) buy(state) else pass(state)
            is PendingAction.Tribute -> KnightRules.aiTributeChoice(state, a, rng)
            is PendingAction.OwnLand ->
                if (a.buildCost != null && state.current.gold - a.buildCost >= 200) build(state) else acknowledge(state)
            is PendingAction.Notice -> acknowledge(state)
            is PendingAction.Auction -> aiAuctionStep(state, a)
            PendingAction.DungeonEscape -> aiDungeonStep(state, rng)
            is PendingAction.Shop -> KnightRules.aiShopStep(state)
            is PendingAction.DuelReaction -> KnightRules.reactToDuel(state, playAssassin = true, rng = rng)
            is PendingAction.DuelOutcome -> acknowledge(state)
            PendingAction.SiegeTurn -> SiegeRules.roll(state, rng)
            is PendingAction.SiegeOutcome -> acknowledge(state)
            is PendingAction.DragonEncounter ->
                if (DragonRules.aiWantsFight(state, a.space)) DragonRules.fight(state, rng) else DragonRules.avoid(state)
            is PendingAction.DragonOutcome -> acknowledge(state)
            PendingAction.JoustChoice -> {
                val rival = JoustRules.aiOpponent(state)
                if (rival != null) JoustRules.joust(state, rival, rng) else JoustRules.decline(state)
            }
            is PendingAction.JoustOutcome -> acknowledge(state)
            is PendingAction.TradeProposal -> TradeRules.respond(state, accept = TradeRules.aiAccepts(state, a.offer))
        }
    }

    private fun aiAuctionStep(state: GameState, a: PendingAction.Auction): GameState {
        val me = state.player(a.turnId)
        val space = Board.spaces[a.space]
        val othersInRealm = Board.landsIn(space.realm!!).filter { it != a.space }
        val completesRealm = othersInRealm.all { state.land(it).ownerId == me.id }
        val value = if (completesRealm) space.price * 13 / 10 else space.price
        val limit = minOf(value, me.gold - 100)
        val next = a.highBid + if (a.highBid + 50 <= limit * 7 / 10) 50 else MIN_BID_STEP
        return if (next <= limit) bid(state, next) else auctionPass(state)
    }

    private fun aiDungeonStep(state: GameState, rng: Random): GameState {
        val card = state.current.hand.firstOrNull { it.timing == com.example.crownsandcoffers.game.model.CardTiming.DUNGEON }
        return when {
            card != null -> WhisperRules.play(state, card, rng = rng)
            state.current.gold >= 300 -> payDungeonFee(state)
            else -> tryDoubles(state, rng)
        }
    }

    // ---------- Rules helpers (public so the UI can show them) ----------

    fun ownsWholeRealm(state: GameState, playerId: Int, spaceIndex: Int): Boolean {
        val realm = Board.spaces[spaceIndex].realm ?: return false
        return Board.landsIn(realm).all { state.land(it).ownerId == playerId }
    }

    fun isPoisoned(state: GameState, spaceIndex: Int): Boolean =
        (state.poisoned[spaceIndex] ?: 0) >= state.round

    fun tributeFor(state: GameState, spaceIndex: Int): Int {
        val space = Board.spaces[spaceIndex]
        val land = state.land(spaceIndex)
        val owner = land.ownerId ?: return 0
        // Pledged and besieged land pays nothing
        if (land.pledged || state.siegeOn(spaceIndex) != null) return 0
        val full = when {
            land.building != Building.NONE -> space.baseTribute * land.building.tributeMultiplier
            ownsWholeRealm(state, owner, spaceIndex) -> space.baseTribute * 2
            else -> space.baseTribute
        }
        val seasonal = SeasonRules.adjustTribute(state, spaceIndex, full)
        return if (isPoisoned(state, spaceIndex)) seasonal / 2 else seasonal
    }

    fun levelCost(spaceIndex: Int, building: Building): Int {
        val price = Board.spaces[spaceIndex].price
        return when (building) {
            Building.NONE -> 0
            Building.TOWER, Building.KEEP -> price / 2
            Building.CASTLE -> price
        }
    }

    fun nextBuildCost(spaceIndex: Int, current: Building): Int? {
        val price = Board.spaces[spaceIndex].price
        return when (current) {
            Building.NONE, Building.TOWER -> price / 2
            Building.KEEP -> price
            Building.CASTLE -> null
        }
    }

    fun landValue(state: GameState, playerId: Int): Int =
        state.lands.filter { it.value.ownerId == playerId }.entries.sumOf { (i, land) ->
            val price = Board.spaces[i].price
            (if (land.pledged) price / 2 else price) + when (land.building) {
                Building.NONE -> 0
                Building.TOWER -> price / 2
                Building.KEEP -> price
                Building.CASTLE -> price * 2
            }
        }

    fun worth(state: GameState, playerId: Int): Int = state.player(playerId).gold + landValue(state, playerId)

    // ---------- Internals (shared with KnightRules / WhisperRules) ----------

    /** What happens on the current player's space. [skipDragon] after a roaming-dragon encounter is dealt with. */
    internal fun resolveLanding(state: GameState, skipDragon: Boolean = false): GameState {
        val p = state.current
        val space = Board.spaces[p.position]
        fun notice(title: String, text: String) = state.copy(phase = Phase.Pending(PendingAction.Notice(title, text)))

        // The dragon, awake and roaming, is on this very space
        if (!skipDragon && DragonRules.isAwake(state) && state.dragonPos == p.position && p.position != Board.DRAGON_LAIR) {
            return state.copy(phase = Phase.Pending(PendingAction.DragonEncounter(p.position, atLair = false)))
        }

        return when (space.type) {
            SpaceType.LAND -> {
                val land = state.land(space.index)
                when (land.ownerId) {
                    null -> state.copy(phase = Phase.Pending(PendingAction.BuyOffer(space.index)))
                    p.id -> state.copy(phase = Phase.Pending(ownLandAction(state, space.index)))
                    else -> {
                        val owner = state.player(land.ownerId!!)
                        if (owner.bankrupt) notice(space.name, "This land lies empty.")
                        else if (land.pledged) notice(space.name, "${owner.name} has pledged this land to the Crown. No tribute is owed.")
                        else if (state.siegeOn(space.index) != null) notice(space.name, "This land is under siege. No tribute is owed.")
                        else state.copy(
                            phase = Phase.Pending(PendingAction.Tribute(space.index, owner.id, tributeFor(state, space.index))),
                        )
                    }
                }
            }

            SpaceType.TREASURY -> {
                val s = gain(state, p.id, LAND_TREASURY)
                    .addLog("${p.name} lands on the Treasury and collects $LAND_TREASURY.")
                s.copy(phase = Phase.Pending(PendingAction.Notice("Royal Treasury", "You collect $LAND_TREASURY gold.")))
            }

            SpaceType.TAX -> {
                val s = pay(state, p.id, space.taxAmount, toPlayerId = null)
                    .addLog("${p.name} pays ${space.taxAmount} ${space.name}.")
                if (s.current.bankrupt) return afterBankruptcy(s)
                s.copy(phase = Phase.Pending(PendingAction.Notice(space.name, "You pay ${space.taxAmount} gold into the Tourney pot.")))
            }

            SpaceType.DECREE -> {
                val card = DecreeDeck.draw()
                val s = card.apply(state).addLog("${p.name} draws ${card.title}.")
                if (s.current.bankrupt) return afterBankruptcy(s)
                s.copy(phase = Phase.Pending(PendingAction.Notice(card.title, card.text, NoticeKind.DECREE)))
            }

            SpaceType.WHISPERS -> WhisperRules.drawForCurrent(state)

            SpaceType.DRAGON -> {
                // Awake at home: face it. Away or asleep: raid the hoard.
                if (DragonRules.isAwake(state) && state.dragonPos == Board.DRAGON_LAIR) {
                    return state.copy(phase = Phase.Pending(PendingAction.DragonEncounter(space.index, atLair = true)))
                }
                val s = gain(state, p.id, DRAGON_HOARD)
                    .addLog("${p.name} raids the dragon's hoard for $DRAGON_HOARD.")
                s.copy(phase = Phase.Pending(PendingAction.Notice("Dragon's Lair", "The dragon is away. You take $DRAGON_HOARD gold from its hoard.")))
            }

            SpaceType.SMITH, SpaceType.FLETCHER, SpaceType.MERCENARY ->
                state.copy(phase = Phase.Pending(PendingAction.Shop(space.type)))

            SpaceType.DUNGEON -> notice("Dungeon", "Just visiting.")
            SpaceType.TOURNEY ->
                if (state.tourneyPot > 0 && JoustRules.opponents(state).isNotEmpty()) {
                    state.copy(phase = Phase.Pending(PendingAction.JoustChoice))
                } else {
                    notice("Tournament Grounds", "The Tourney pot is empty. No joust today.")
                }
        }
    }

    private fun ownLandAction(state: GameState, spaceIndex: Int): PendingAction.OwnLand {
        val reason = buildBlockReason(state, spaceIndex)
        val cost = nextBuildCost(spaceIndex, state.land(spaceIndex).building)
        return PendingAction.OwnLand(spaceIndex, buildCost = if (reason == null) cost else null, blockedReason = reason)
    }

    /** After a land change mid-turn, recompute the "You own this" card so its build button stays right. */
    internal fun refreshPending(state: GameState): GameState {
        val action = (state.phase as? Phase.Pending)?.action as? PendingAction.OwnLand ?: return state
        return state.copy(phase = Phase.Pending(ownLandAction(state, action.space)))
    }

    internal fun finishAction(state: GameState): GameState {
        kneelVictory(state)?.let { return it }
        val rollAgain = (state.lastRoll?.let { it.first == it.second } ?: false) &&
            !state.current.inDungeon && !state.current.bankrupt && !state.escapedWithDoubles &&
            state.siegeBy(state.current.id) == null
        return state.copy(phase = Phase.AwaitEnd(rollAgain))
    }

    /** Every other surviving player is a vassal: the one free lord wins. */
    private fun kneelVictory(state: GameState): GameState? {
        val free = state.freePlayers
        return if (free.size == 1 && state.activePlayers.size > 1) {
            state.copy(phase = Phase.GameOver(free.first().id, "Every other lord kneels"))
        } else null
    }

    /** Pays [amount]; to the pot if [toPlayerId] is null. Can't pay in full → pays what they have and is ruined. */
    internal fun pay(state: GameState, fromId: Int, amount: Int, toPlayerId: Int?): GameState {
        val payer = state.player(fromId)
        val paid = minOf(amount, payer.gold)
        var s = state.updatePlayer(fromId) { it.copy(gold = it.gold - paid) }
        s = if (toPlayerId != null) {
            gain(s, toPlayerId, paid).updatePlayer(toPlayerId) { it.copy(tributeEarned = it.tributeEarned + paid) }
        } else {
            s.copy(tourneyPot = s.tourneyPot + paid)
        }
        // Can't pay in full: become a vassal (or, if already one, be ruined)
        if (paid < amount) s = VassalRules.onRuin(s, fromId, creditorId = toPlayerId)
        return s
    }

    /** Takes a player out for good: lands to the Crown, their vassals freed, their sieges dropped. */
    internal fun eliminate(state: GameState, playerId: Int, message: String): GameState =
        state.copy(
            players = state.players.map {
                when {
                    it.id == playerId -> it.copy(bankrupt = true, gold = 0, hand = emptyList(), lordId = null)
                    it.lordId == playerId -> it.copy(lordId = null)
                    else -> it
                }
            },
            lands = state.lands.mapValues { (_, l) -> if (l.ownerId == playerId) LandState() else l },
            sieges = state.sieges.filter { it.attackerId != playerId && state.land(it.space).ownerId != playerId },
        ).addLog(message)

    internal fun afterBankruptcy(state: GameState): GameState {
        val alive = state.activePlayers
        if (alive.size == 1) return state.copy(phase = Phase.GameOver(alive.first().id, "Last lord standing"))
        return state.copy(phase = Phase.AwaitEnd(rollAgain = false))
    }

    private fun advanceToNextPlayer(state: GameState): GameState {
        val n = state.players.size
        var next = state.currentIndex
        var round = state.round
        do {
            next = (next + 1) % n
            if (next == 0) round++
        } while (state.players[next].bankrupt)

        kneelVictory(state)?.let { return it }
        if (round > state.roundLimit) {
            // Vassals can't win; fall back to everyone if somehow nobody is free
            val contenders = state.freePlayers.ifEmpty { state.activePlayers }
            val winner = contenders.maxBy { worth(state, it.id) }
            return state.copy(phase = Phase.GameOver(winner.id, "Richest after ${state.roundLimit} rounds"))
        }
        val nextPlayer = state.players[next]
        return state.copy(
            currentIndex = next,
            round = round,
            phase = when {
                nextPlayer.inDungeon -> Phase.Pending(PendingAction.DungeonEscape)
                state.siegeBy(nextPlayer.id) != null -> Phase.Pending(PendingAction.SiegeTurn)
                else -> Phase.AwaitRoll
            },
            siegeBreakTried = false,
            // A new turn starts with no roll, so an old double can't grant a free roll-again
            lastRoll = null,
            doublesCount = 0,
            builtThisTurn = emptySet(),
            shotThisTurn = false,
            secretPassage = false,
            escapedWithDoubles = false,
            poisoned = state.poisoned.filterValues { it >= round },
        ).addLog("${nextPlayer.name}'s turn.")
    }

    private fun castlesInDifferentRealms(state: GameState, playerId: Int): Int =
        state.lands.filter { it.value.ownerId == playerId && it.value.building == Building.CASTLE }
            .keys.mapNotNull { Board.spaces[it].realm }.distinct().size
}

// ---------- Small state helpers ----------

internal fun GameState.updatePlayer(id: Int, f: (Player) -> Player): GameState =
    copy(players = players.map { if (it.id == id) f(it) else it })

internal fun GameState.addLog(message: String): GameState =
    copy(log = (log + message).takeLast(60))

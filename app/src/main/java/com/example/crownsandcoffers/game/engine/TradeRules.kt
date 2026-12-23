package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.TradeOffer

/**
 * Trading on your turn: lands (with their buildings), gold and your own Whisper cards.
 * Gear can't be traded, and neither can besieged land. In Peace, both sides get 50 gold per trade.
 */
object TradeRules {

    const val CARD_VALUE = 40

    fun canTradeNow(state: GameState): Boolean =
        (state.phase is Phase.AwaitRoll || state.phase is Phase.AwaitEnd) && !state.current.bankrupt

    fun partners(state: GameState): List<Int> =
        state.activePlayers.filter { it.id != state.current.id }.map { it.id }

    /** Lands a player can put into a trade. */
    fun tradableLands(state: GameState, playerId: Int): List<Int> =
        state.lands.filter { it.value.ownerId == playerId && state.siegeOn(it.key) == null }.keys.sorted()

    fun isValid(state: GameState, o: TradeOffer): Boolean {
        if (o.isEmpty || o.fromId == o.toId) return false
        val from = state.player(o.fromId)
        val to = state.player(o.toId)
        if (from.bankrupt || to.bankrupt) return false
        if (o.giveGold < 0 || o.getGold < 0 || o.giveGold > from.gold || o.getGold > to.gold) return false
        if (!tradableLands(state, from.id).containsAll(o.giveLands)) return false
        if (!tradableLands(state, to.id).containsAll(o.getLands)) return false
        // Cards: must hold them, and the receiver needs room
        val held = from.hand.toMutableList()
        if (!o.giveCards.all { held.remove(it) }) return false
        return to.hand.size + o.giveCards.size <= com.example.crownsandcoffers.game.model.MAX_HAND
    }

    /** Puts the offer to the other player. */
    fun propose(state: GameState, offer: TradeOffer): GameState {
        if (!canTradeNow(state) || offer.fromId != state.current.id || !isValid(state, offer)) return state
        return state.copy(phase = Phase.Pending(PendingAction.TradeProposal(offer, resume = state.phase)))
            .addLog("${state.current.name} offers ${state.player(offer.toId).name} a trade.")
    }

    fun respond(state: GameState, accept: Boolean): GameState {
        val proposal = (state.phase as? Phase.Pending)?.action as? PendingAction.TradeProposal ?: return state
        val o = proposal.offer
        val from = state.player(o.fromId)
        val to = state.player(o.toId)
        if (!accept || !isValid(state, o)) {
            return state.copy(phase = proposal.resume).addLog("${to.name} turns down ${from.name}'s trade.")
        }
        val bonus = SeasonRules.tradeBonus(state)
        var s = state
            .updatePlayer(from.id) { p ->
                val hand = p.hand.toMutableList().also { h -> o.giveCards.forEach { h.remove(it) } }
                p.copy(gold = p.gold - o.giveGold + o.getGold + bonus, hand = hand)
            }
            .updatePlayer(to.id) { p -> p.copy(gold = p.gold + o.giveGold - o.getGold + bonus, hand = p.hand + o.giveCards) }
        s = s.copy(
            lands = s.lands.mapValues { (i, l) ->
                when (i) {
                    in o.giveLands -> l.copy(ownerId = to.id)
                    in o.getLands -> l.copy(ownerId = from.id)
                    else -> l
                }
            },
            phase = proposal.resume,
        ).addLog("${from.name} and ${to.name} strike a deal." + if (bonus > 0) " Peace brings each of them $bonus gold." else "")
        return GameEngine.refreshPending(s)
    }

    /** What a side is worth to its receiver: land cost (more if it completes a realm), gold, cards. */
    fun valueFor(state: GameState, receiverId: Int, gold: Int, lands: Set<Int>, cards: Int): Int {
        val landValue = lands.sumOf { i ->
            val space = Board.spaces[i]
            val building = GameEngine.levelCost(i, state.land(i).building)
            val realmLands = Board.landsIn(space.realm!!)
            val completes = realmLands.all { it in lands || state.land(it).ownerId == receiverId }
            space.price + building + if (completes) space.price / 2 else 0
        }
        return gold + landValue + cards * CARD_VALUE
    }

    /** AI accepts when what it gets is worth at least 10% more than what it gives. */
    internal fun aiAccepts(state: GameState, o: TradeOffer): Boolean {
        val gets = valueFor(state, o.toId, o.giveGold, o.giveLands, o.giveCards.size)
        val gives = valueFor(state, o.fromId, o.getGold, o.getLands, 0)
        return gets >= gives * 11 / 10 && isValid(state, o)
    }
}

package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.CardTarget
import com.example.crownsandcoffers.game.model.CardTiming
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.MAX_HAND
import com.example.crownsandcoffers.game.model.NoticeKind
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.WhisperCard
import kotlin.random.Random

/** Phase 2: secret Whisper cards — drawing, when they can be played, and what they do. */
object WhisperRules {

    private val deck = WhisperCard.entries.filter { it.inWhisperDeck }

    /** Landing on Whispers: draw a secret card (lost if your hand is already full). */
    internal fun drawForCurrent(state: GameState, rng: Random = Random.Default): GameState {
        val p = state.current
        if (p.hand.size >= MAX_HAND) {
            return state.addLog("${p.name} hears a whisper but can't hold another card.")
                .copy(phase = Phase.Pending(PendingAction.Notice("Whispers", "Your hand is full ($MAX_HAND cards). The whisper is lost.")))
        }
        val card = deck[rng.nextInt(deck.size)]
        val s = state.updatePlayer(p.id) { it.copy(hand = it.hand + card) }
            .addLog("${p.name} draws a secret Whisper card.")
        // AI cards stay secret; humans see theirs in the card reveal
        val notice = if (p.isAi) {
            PendingAction.Notice("Whispers", "${p.name} draws a secret card.")
        } else {
            PendingAction.Notice(card.title, card.text, NoticeKind.WHISPER)
        }
        return s.copy(phase = Phase.Pending(notice))
    }

    /** Can the current player play [card] right now? */
    fun canPlay(state: GameState, card: WhisperCard): Boolean {
        val p = state.current
        if (card !in p.hand || p.bankrupt) return false
        val phase = state.phase
        val timingOk = when (card.timing) {
            CardTiming.REACTION -> false // played from the duel prompt instead
            CardTiming.BEFORE_ROLL -> phase is Phase.AwaitRoll && !state.secretPassage
            CardTiming.OWN_TURN -> phase is Phase.AwaitRoll || phase is Phase.AwaitEnd
            CardTiming.DUNGEON -> phase is Phase.Pending && phase.action == PendingAction.DungeonEscape
        }
        return timingOk && (card.target == CardTarget.NONE || targetsFor(state, card).isNotEmpty())
    }

    /** Valid targets: land indices for land/building cards, player ids for Spy. */
    fun targetsFor(state: GameState, card: WhisperCard): List<Int> {
        val me = state.current.id
        fun rival(owner: Int?) = owner != null && owner != me && !state.player(owner).bankrupt
        return when (card.target) {
            CardTarget.NONE -> emptyList()
            CardTarget.RIVAL_LAND -> state.lands.filter { (i, l) ->
                rival(l.ownerId) && !l.pledged && !GameEngine.isPoisoned(state, i)
            }.keys.sorted()
            CardTarget.RIVAL_BUILDING -> state.lands.filter { (_, l) ->
                rival(l.ownerId) && l.building != Building.NONE
            }.keys.sorted()
            CardTarget.RIVAL_PLAYER -> state.players.filter { it.id != me && !it.bankrupt && it.hand.isNotEmpty() }.map { it.id }
        }
    }

    /** Plays [card]. [target] is a land index or player id, as [targetsFor] lists. */
    fun play(state: GameState, card: WhisperCard, target: Int? = null, rng: Random = Random.Default): GameState {
        if (!canPlay(state, card)) return state
        if (card.target != CardTarget.NONE && (target == null || target !in targetsFor(state, card))) return state
        val me = state.current
        val s = state.updatePlayer(me.id) { it.copy(hand = it.hand - card) }

        return when (card) {
            WhisperCard.SECRET_PASSAGE ->
                s.copy(secretPassage = true).addLog("${me.name} plays Secret Passage. No tower can touch them this turn.")

            WhisperCard.POISONED_WELL -> {
                val land = target!!
                s.copy(poisoned = s.poisoned + (land to s.round + 1))
                    .addLog("${me.name} poisons the well at ${Board.spaces[land].name}. Its tribute is halved until the end of next round.")
            }

            WhisperCard.SABOTAGE -> {
                val land = target!!
                val l = s.land(land)
                val lower = Building.entries[l.building.ordinal - 1]
                s.copy(lands = s.lands + (land to l.copy(building = lower)))
                    .addLog("${me.name} sabotages the ${l.building.label} at ${Board.spaces[land].name}.")
            }

            WhisperCard.SPY -> {
                val victim = s.player(target!!)
                val stolen = victim.hand[rng.nextInt(victim.hand.size)]
                val room = s.player(me.id).hand.size < MAX_HAND
                var t = s.updatePlayer(victim.id) { it.copy(hand = it.hand - stolen) }
                t = if (room) t.updatePlayer(me.id) { it.copy(hand = it.hand + stolen) } else t
                t.addLog(
                    if (room) "${me.name}'s spy steals a card from ${victim.name}."
                    else "${me.name}'s spy burns one of ${victim.name}'s cards.",
                )
            }

            WhisperCard.BRIBE_THE_GUARD, WhisperCard.ROYAL_PARDON ->
                s.updatePlayer(me.id) { it.copy(inDungeon = false, dungeonTries = 0) }
                    .copy(phase = Phase.AwaitRoll)
                    .addLog("${me.name} plays ${card.title} and walks free.")

            WhisperCard.ASSASSIN -> state // reaction only
        }
    }
}

package com.example.crownsandcoffers.game.engine

import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.MAX_HAND
import com.example.crownsandcoffers.game.model.WhisperCard
import kotlin.random.Random

/** A public Royal Decree card. [apply] changes the state for the current player. */
data class DecreeCard(
    val title: String,
    val text: String,
    val apply: (GameState) -> GameState,
)

/** Royal Decree deck. Drawn at random with replacement. */
object DecreeDeck {

    private val cards = listOf(
        DecreeCard("King's Feast", "The King is generous. Collect 100 gold.") { s ->
            s.updatePlayer(s.current.id) { it.copy(gold = it.gold + 100) }
        },
        DecreeCard("Harvest Bounty", "Your fields overflow. Collect 50 gold.") { s ->
            s.updatePlayer(s.current.id) { it.copy(gold = it.gold + 50) }
        },
        DecreeCard("Tax Rebate", "The Crown returns 75 gold.") { s ->
            s.updatePlayer(s.current.id) { it.copy(gold = it.gold + 75) }
        },
        DecreeCard("Bandits!", "Bandits raid your caravan. Pay 100 gold into the Tourney pot.") { s ->
            GameEngine.pay(s, s.current.id, 100, toPlayerId = null)
        },
        DecreeCard("Crown Levy", "Pay 25 gold for every building you own.") { s ->
            val buildings = s.lands.values.count { it.ownerId == s.current.id && it.building != Building.NONE }
            if (buildings == 0) s else GameEngine.pay(s, s.current.id, 25 * buildings, toPlayerId = null)
        },
        DecreeCard("Summons to Court", "Ride to the Royal Treasury and collect 200 gold.") { s ->
            s.updatePlayer(s.current.id) { it.copy(position = Board.TREASURY, gold = it.gold + 200) }
        },
        DecreeCard("Royal Pardon", "Keep this card. Play it to leave the Dungeon for free.") { s ->
            if (s.current.hand.size < MAX_HAND) s.updatePlayer(s.current.id) { it.copy(hand = it.hand + WhisperCard.ROYAL_PARDON) }
            else s.addLog("${s.current.name}'s hand is full, so the pardon is lost.")
        },
        DecreeCard("Treason!", "You are accused of treason. Go straight to the Dungeon.") { s ->
            // Turn ends after the card is read: the player is in the Dungeon, so no roll again
            GameEngine.sendToDungeon(s, "${s.current.name} is dragged to the Dungeon.")
        },
    )

    fun draw(rng: Random = Random.Default): DecreeCard = cards[rng.nextInt(cards.size)]
}

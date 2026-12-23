package com.example.crownsandcoffers.game.model

import androidx.compose.ui.graphics.Color

/** One seat at the table, as chosen on the New Game screen. */
data class PlayerSetup(
    val id: Int,
    val name: String,
    val color: Color,
    val isAi: Boolean = false,
)

/** Everything the New Game screen hands to the game engine. */
data class GameConfig(
    val players: List<PlayerSetup>,
    val roundLimit: Int = 20,
    val startingGold: Int = 1500,
    val dragonEnabled: Boolean = true,
    val seasonsEnabled: Boolean = true,
) {
    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 6
        val ROUND_RANGE = 10..40        // steps of 5
        val GOLD_RANGE = 1000..3000     // steps of 250
    }
}

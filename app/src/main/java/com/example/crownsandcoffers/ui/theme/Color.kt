package com.example.crownsandcoffers.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Crowns & Coffers palette (from DESIGN.md).
 * All colours are flat fills — no gradients anywhere.
 */
object CcColors {
    // Foundation & surfaces
    val Canvas = Color(0xFF16181F)        // Surface 0 — the gaming table
    val Panel = Color(0xFF22252E)         // Surface 1 — tiles, containers
    val Hairline = Color(0xFF2F3340)      // 1px borders
    val Parchment = Color(0xFFF3E9D2)     // Surface 2 — deeds, decrees
    val Ink = Color(0xFF2A2118)           // Text on parchment

    // Text
    val TextHigh = Color(0xFFEDE6D6)
    val TextMuted = Color(0xFFA8A294)

    // Accents
    val Gold = Color(0xFFD9A441)
    val Crimson = Color(0xFF9E2B25)

    // Players
    val PlayerGold = Color(0xFFD9A441)
    val PlayerAzure = Color(0xFF4F8FD6)
    val PlayerAmber = Color(0xFFE07B54)
    // Extra seats for 4–6 player games
    val PlayerJade = Color(0xFF5DCAA5)
    val PlayerViolet = Color(0xFFAFA9EC)
    val PlayerRose = Color(0xFFED93B1)

    /** Seat colours in order — player 1 gets the first, and so on. */
    val PlayerColors = listOf(PlayerGold, PlayerAzure, PlayerAmber, PlayerJade, PlayerViolet, PlayerRose)

    // Realms
    val Farms = Color(0xFFC0DD97)
    val Villages = Color(0xFF9FE1CB)
    val Forests = Color(0xFF97C459)
    val Mines = Color(0xFFD3D1C7)
    val Harbours = Color(0xFFB5D4F4)
    val Towns = Color(0xFFF5C4B3)
    val Hills = Color(0xFFCECBF6)
    val Royal = Color(0xFFF4C0D1)
}

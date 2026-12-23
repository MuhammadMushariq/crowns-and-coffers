package com.example.crownsandcoffers.game.model

/** Armour: adds defence in duels and blocks arrows. Loses 1 durability per lost duel or shot. */
enum class Armour(val label: String, val defence: Int, val maxDurability: Int, val cost: Int) {
    LEATHER("Leather", 1, 3, 0),
    CHAINMAIL("Chainmail", 2, 4, 150),
    PLATE("Plate", 3, 5, 300),
}

/** Weapon: adds attack in duels. */
enum class Weapon(val label: String, val attack: Int, val cost: Int) {
    SWORD("Sword", 1, 0),
    LANCE("Lance", 2, 150),
    WARHAMMER("Warhammer", 3, 300),
}

/** Bow: shoot rivals in range once per turn. Longbow and Crossbow also give your buildings +1 range. */
enum class Bow(val label: String, val range: Int, val bonus: Int, val cost: Int) {
    SHORTBOW("Shortbow", 2, 0, 80),
    LONGBOW("Longbow", 3, 1, 160),
    CROSSBOW("Crossbow", 4, 2, 260),
}

/** What a bow hit does — the shooter chooses. */
enum class ShotEffect { STEAL_GOLD, DAMAGE_ARMOUR }

/** When a Whisper card can be played. */
enum class CardTiming {
    /** Only in reply to a duel against you. */
    REACTION,
    /** Your turn, before you roll. */
    BEFORE_ROLL,
    /** Your turn, any time you're not mid-decision. */
    OWN_TURN,
    /** From the Dungeon escape options. */
    DUNGEON,
}

/** What a card needs you to pick. */
enum class CardTarget { NONE, RIVAL_LAND, RIVAL_BUILDING, RIVAL_PLAYER }

/** Secret cards held in hand (max 3). Royal Pardon comes from the Royal Decree deck. */
enum class WhisperCard(
    val title: String,
    val text: String,
    val timing: CardTiming,
    val target: CardTarget = CardTarget.NONE,
    val inWhisperDeck: Boolean = true,
) {
    ASSASSIN("Assassin", "Cancel a duel against you. The attacker pays normal tribute instead.", CardTiming.REACTION),
    SECRET_PASSAGE("Secret Passage", "Ignore all tower fire on this turn's move.", CardTiming.BEFORE_ROLL),
    POISONED_WELL("Poisoned Well", "Halve a rival land's tribute until the end of next round.", CardTiming.OWN_TURN, CardTarget.RIVAL_LAND),
    SABOTAGE("Sabotage", "Knock a rival's building down one level.", CardTiming.OWN_TURN, CardTarget.RIVAL_BUILDING),
    SPY("Spy", "Steal a random Whisper card from a rival.", CardTiming.OWN_TURN, CardTarget.RIVAL_PLAYER),
    BRIBE_THE_GUARD("Bribe the Guard", "Leave the Dungeon for free.", CardTiming.DUNGEON),
    ROYAL_PARDON("Royal Pardon", "Leave the Dungeon for free.", CardTiming.DUNGEON, inWhisperDeck = false),
}

const val MAX_HAND = 3

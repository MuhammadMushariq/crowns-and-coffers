package com.example.crownsandcoffers.game.model

/** The 8 realms, cheapest first. Land price = basePrice + 10 per land already listed in that realm. */
enum class Realm(val label: String, val basePrice: Int) {
    FARMS("Farms", 60),
    VILLAGES("Villages", 100),
    FORESTS("Forests", 140),
    MINES("Mines", 180),
    HARBOURS("Harbours", 220),
    TOWNS("Towns", 260),
    HILLS("Hills", 300),
    ROYAL("Royal", 350),
}

enum class SpaceType {
    TREASURY, LAND, WHISPERS, DECREE, TAX, SMITH, FLETCHER, MERCENARY, DUNGEON, TOURNEY, DRAGON
}

data class Space(
    val index: Int,
    val name: String,
    val type: SpaceType,
    val realm: Realm? = null,
    val price: Int = 0,
    val taxAmount: Int = 0,
) {
    val baseTribute: Int get() = price / 10
}

/** Building levels on a land. */
enum class Building(val label: String, val tributeMultiplier: Int) {
    NONE("Bare land", 1),
    TOWER("Watchtower", 3),
    KEEP("Keep", 6),
    CASTLE("Castle", 10),
}

object Board {
    const val SIZE = 40
    const val TREASURY = 0
    const val DUNGEON = 10
    const val TOURNEY = 20
    const val DRAGON_LAIR = 30

    val spaces: List<Space> = buildSpaces()

    /** Indices of every land in a realm. */
    fun landsIn(realm: Realm): List<Int> = spaces.filter { it.realm == realm }.map { it.index }

    private fun buildSpaces(): List<Space> {
        val seen = mutableMapOf<Realm, Int>()
        fun land(i: Int, name: String, realm: Realm): Space {
            val n = seen.getOrDefault(realm, 0)
            seen[realm] = n + 1
            return Space(i, name, SpaceType.LAND, realm, price = realm.basePrice + 10 * n)
        }
        fun s(i: Int, name: String, type: SpaceType, tax: Int = 0) = Space(i, name, type, taxAmount = tax)

        return listOf(
            s(0, "Royal Treasury", SpaceType.TREASURY),
            land(1, "Millbrook Farm", Realm.FARMS),
            s(2, "Whispers", SpaceType.WHISPERS),
            land(3, "Oakfield Farm", Realm.FARMS),
            s(4, "War Tax", SpaceType.TAX, tax = 100),
            s(5, "Blacksmith", SpaceType.SMITH),
            land(6, "Ashford", Realm.VILLAGES),
            s(7, "Royal Decree", SpaceType.DECREE),
            land(8, "Thornby", Realm.VILLAGES),
            land(9, "Willowmere", Realm.VILLAGES),
            s(10, "Dungeon", SpaceType.DUNGEON),
            land(11, "Greywood", Realm.FORESTS),
            s(12, "Mercenary Camp", SpaceType.MERCENARY),
            land(13, "Fernhollow", Realm.FORESTS),
            land(14, "Elderwood", Realm.FORESTS),
            s(15, "Fletcher", SpaceType.FLETCHER),
            land(16, "Copperdeep Mine", Realm.MINES),
            s(17, "Whispers", SpaceType.WHISPERS),
            land(18, "Ironvein Mine", Realm.MINES),
            land(19, "Silverholt Mine", Realm.MINES),
            s(20, "Tournament Grounds", SpaceType.TOURNEY),
            land(21, "Saltmere Dock", Realm.HARBOURS),
            s(22, "Royal Decree", SpaceType.DECREE),
            land(23, "Gullhaven", Realm.HARBOURS),
            land(24, "Stormport", Realm.HARBOURS),
            s(25, "Blacksmith", SpaceType.SMITH),
            land(26, "Marrowgate", Realm.TOWNS),
            land(27, "Kingsbridge", Realm.TOWNS),
            s(28, "Mercenary Camp", SpaceType.MERCENARY),
            land(29, "Highmarket", Realm.TOWNS),
            s(30, "Dragon's Lair", SpaceType.DRAGON),
            land(31, "Windcrest", Realm.HILLS),
            land(32, "Ravenhill", Realm.HILLS),
            s(33, "Whispers", SpaceType.WHISPERS),
            land(34, "Stonebarrow", Realm.HILLS),
            s(35, "Fletcher", SpaceType.FLETCHER),
            s(36, "Royal Decree", SpaceType.DECREE),
            land(37, "Crown Gardens", Realm.ROYAL),
            s(38, "Royal Tithe", SpaceType.TAX, tax = 150),
            land(39, "Sovereign's Hall", Realm.ROYAL),
        )
    }
}

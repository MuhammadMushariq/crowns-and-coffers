package com.example.crownsandcoffers.settings

import android.content.Context
import androidx.compose.runtime.compositionLocalOf

/** How fast AI players take each step. */
enum class AiSpeed(val label: String, val multiplier: Float) {
    SLOW("Slow", 1.6f),
    NORMAL("Normal", 1f),
    FAST("Fast", 0.45f),
}

/** Everything on the Settings screen. Saved on the phone with SharedPreferences. */
data class AppSettings(
    val aiSpeed: AiSpeed = AiSpeed.NORMAL,
    /** Off: dice results appear straight away, with no tumbling animation. */
    val diceAnimation: Boolean = true,
    /** Off: Season, dragon-flight and vassal banners are skipped (the game log still records them). */
    val eventBanners: Boolean = true,
    // Defaults for the New Game screen
    val defaultRounds: Int = 20,
    val defaultGold: Int = 1500,
    val defaultDragon: Boolean = true,
    val defaultSeasons: Boolean = true,
)

/** Reads and writes [AppSettings]. No extra library needed. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("crowns_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            aiSpeed = runCatching { AiSpeed.valueOf(prefs.getString("aiSpeed", d.aiSpeed.name)!!) }.getOrDefault(d.aiSpeed),
            diceAnimation = prefs.getBoolean("diceAnimation", d.diceAnimation),
            eventBanners = prefs.getBoolean("eventBanners", d.eventBanners),
            defaultRounds = prefs.getInt("defaultRounds", d.defaultRounds),
            defaultGold = prefs.getInt("defaultGold", d.defaultGold),
            defaultDragon = prefs.getBoolean("defaultDragon", d.defaultDragon),
            defaultSeasons = prefs.getBoolean("defaultSeasons", d.defaultSeasons),
        )
    }

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("aiSpeed", s.aiSpeed.name)
            .putBoolean("diceAnimation", s.diceAnimation)
            .putBoolean("eventBanners", s.eventBanners)
            .putInt("defaultRounds", s.defaultRounds)
            .putInt("defaultGold", s.defaultGold)
            .putBoolean("defaultDragon", s.defaultDragon)
            .putBoolean("defaultSeasons", s.defaultSeasons)
            .apply()
    }
}

/** The current settings, available anywhere in the UI. Provided in AppRoot. */
val LocalAppSettings = compositionLocalOf { AppSettings() }

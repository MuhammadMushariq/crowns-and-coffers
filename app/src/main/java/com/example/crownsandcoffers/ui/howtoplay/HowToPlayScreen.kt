package com.example.crownsandcoffers.ui.howtoplay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

private data class Lesson(val icon: CcIcon, val accent: Color, val title: String, val points: List<String>)

private val lessons = listOf(
    Lesson(
        CcIcon.Crown, CcColors.Gold, "Become Sovereign",
        listOf(
            "Build 3 Castles in 3 different realms to win at once.",
            "Or be the richest free lord when the last round ends.",
            "Gold, lands and buildings all count towards your worth.",
        ),
    ),
    Lesson(
        CcIcon.Grid, CcColors.Gold, "Your turn",
        listOf(
            "Roll two dice and move clockwise around the 40 spaces.",
            "Pass the Royal Treasury for 200 gold, or land on it for 300.",
            "Doubles let you roll again. Three doubles in a row send you to the Dungeon.",
        ),
    ),
    Lesson(
        CcIcon.Flag, CcColors.Mines, "Land and tribute",
        listOf(
            "Land on unowned land to buy it, or send it to auction for everyone to bid on.",
            "Land on a rival's land and you owe them tribute.",
            "Own a whole realm to double its tribute.",
        ),
    ),
    Lesson(
        CcIcon.Castle, CcColors.Gold, "Building",
        listOf(
            "Own a whole realm to build: Watchtower, then Keep, then Castle.",
            "Each level raises tribute: 3x, 6x, then 10x.",
            "Buildings also fire arrows at rival knights passing within 2 spaces.",
            "Pledge bare land to the bank for quick gold when you need it.",
        ),
    ),
    Lesson(
        CcIcon.Shield, CcColors.Harbours, "Your knight",
        listOf(
            "Buy armour, weapons and repairs at a Blacksmith, and bows at a Fletcher.",
            "Armour blocks arrows and adds defence. It wears down as you lose duels.",
            "Once per turn, shoot a rival in your bow's range to steal 30 gold or damage their armour.",
            "Hire mercenaries to guard your best lands.",
        ),
    ),
    Lesson(
        CcIcon.Sword, CcColors.Crimson, "Duels",
        listOf(
            "On a rival's land you may duel instead of paying.",
            "You roll 2 dice + weapon. They roll 2 dice + armour + building + mercenary.",
            "Win: pay nothing and take 50 gold. Lose: pay double. Ties go to the defender.",
        ),
    ),
    Lesson(
        CcIcon.Eye, Color(0xFFD7B6E8), "Whispers",
        listOf(
            "Land on Whispers to draw a secret card. Hold up to 3.",
            "Play them from the Cards tab: Secret Passage, Poisoned Well, Sabotage, Spy and more.",
            "An Assassin cancels a duel against you. A Bribe or Pardon frees you from the Dungeon.",
        ),
    ),
    Lesson(
        CcIcon.Coin, CcColors.Farms, "Seasons",
        listOf(
            "The season turns each time the leading player completes a lap.",
            "Harvest doubles Farm and Village tribute. Winter shortens every move.",
            "War makes duels mandatory. Peace bans fighting and rewards every trade.",
        ),
    ),
    Lesson(
        CcIcon.Flame, CcColors.Crimson, "The dragon",
        listOf(
            "Every roll of doubles sends the dragon flying 1 to 6 spaces, burning what it lands on.",
            "Land on it to challenge it. Every knight within 3 spaces joins in.",
            "Reach 15 together and share 300 gold. The leader becomes Dragonslayer (+1 in fights).",
        ),
    ),
    Lesson(
        CcIcon.Trophy, CcColors.Gold, "Sieges and jousts",
        listOf(
            "Buy a Trebuchet, then lay siege to a rival's land. Three breaches take it, buildings and all.",
            "Taxes fill the Tourney pot. On the Tournament Grounds, joust a rival for all of it.",
        ),
    ),
    Lesson(
        CcIcon.Crown, CcColors.Hills, "Vassals and trading",
        listOf(
            "Can't pay? You kneel as a vassal. Your lands go to your lord and you pay them 25% of your income.",
            "Land on your lord's land to rebel (+2). Win and you're free again.",
            "Trade lands, gold and Whisper cards on your turn to complete your realms.",
        ),
    ),
)

/** A short illustrated guide, one rule area per page. */
@Composable
fun HowToPlayScreen(onBack: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val last = lessons.lastIndex

    Column(Modifier.fillMaxSize().background(CcColors.Canvas).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).semantics { contentDescription = "Back to menu" }) {
                CcIconView(CcIcon.Back, CcColors.TextHigh, size = 22.dp)
            }
            Text("How to Play", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh, modifier = Modifier.weight(1f))
            Text("${page + 1} OF ${lessons.size}", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted, modifier = Modifier.padding(end = 16.dp))
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "lesson",
        ) { index ->
            LessonPage(lessons[index])
        }

        // Progress dots
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            lessons.indices.forEach { i ->
                Box(
                    Modifier.size(if (i == page) 10.dp else 6.dp).clip(CircleShape)
                        .background(if (i == page) CcColors.Gold else CcColors.Hairline),
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (page > 0) {
                CcSecondaryButton("Back", onClick = { page-- }, modifier = Modifier.weight(1f))
            }
            CcPrimaryButton(
                if (page == last) "Got it" else "Next",
                onClick = { if (page == last) onBack() else page++ },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LessonPage(lesson: Lesson) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.height(24.dp))
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)).background(CcColors.Panel)
                .border(1.dp, lesson.accent, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) { CcIconView(lesson.icon, lesson.accent, size = 52.dp, strokeWidth = 1.5.dp) }
        Text(lesson.title, style = MaterialTheme.typography.headlineLarge, color = CcColors.Gold)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            lesson.points.forEach { point ->
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(lesson.accent))
                    Box(Modifier.width(12.dp))
                    Text(point, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
                }
            }
        }
    }
}

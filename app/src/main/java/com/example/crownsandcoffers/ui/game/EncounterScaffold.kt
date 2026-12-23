package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.theme.CcColors

/** Full-screen layout shared by the Siege, Dragon, Joust and Trade screens. Blocks taps to the board. */
@Composable
fun EncounterScaffold(
    icon: CcIcon,
    iconColor: Color,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(CcColors.Panel)
                        .border(1.dp, iconColor, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { CcIconView(icon, iconColor, size = 30.dp, strokeWidth = 1.5.dp) }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
                }
            }
            content()
        }
    }
}

/** Rounded dark panel used for lists and breakdowns. */
@Composable
fun PanelBox(border: Color = CcColors.Hairline, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CcColors.Panel).border(1.dp, border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** A die face with a number. */
@Composable
fun NumberDie(value: Int, size: Int = 48) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(CcColors.Parchment),
        contentAlignment = Alignment.Center,
    ) { Text("$value", style = MaterialTheme.typography.headlineSmall, color = CcColors.Ink) }
}

/** Player colour dot + name. */
@Composable
fun PlayerTag(name: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(name, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh, modifier = Modifier.padding(start = 8.dp))
    }
}

/** "Waiting for an AI" line in place of buttons. */
@Composable
fun AiWaiting(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
}

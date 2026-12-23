package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.theme.CcColors

enum class GameTab(val label: String, val icon: CcIcon) {
    Board("BOARD", CcIcon.Grid),
    Knight("KNIGHT", CcIcon.Shield),
    Lands("LANDS", CcIcon.Flag),
    Cards("CARDS", CcIcon.Cards),
}

@Composable
fun GameBottomNav(selected: GameTab, onSelect: (GameTab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(CcColors.Canvas)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(CcColors.Hairline))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            GameTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val tint = if (isSelected) CcColors.Gold else CcColors.TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics { this.selected = isSelected },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CcIconView(tab.icon, tint, size = 22.dp)
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

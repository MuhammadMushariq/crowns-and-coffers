package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.KnightRules
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.game.model.ShotEffect
import com.example.crownsandcoffers.ui.components.CcDangerButton
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/**
 * Knight tab: stats and gear for any player (current player first),
 * plus bow shooting on your own turn.
 */
@Composable
fun KnightScreen(
    state: GameState,
    onShoot: (targetId: Int, effect: ShotEffect) -> Unit,
) {
    var viewedId by remember(state.current.id) { mutableIntStateOf(state.current.id) }
    val knight = state.player(viewedId)
    val isMine = viewedId == state.current.id && !knight.isAi

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).border(2.dp, knight.color, CircleShape).background(CcColors.Panel),
                contentAlignment = Alignment.Center,
            ) { CcIconView(CcIcon.Shield, knight.color, size = 28.dp, strokeWidth = 1.5.dp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Sir ${knight.name}", style = MaterialTheme.typography.headlineMedium, color = CcColors.Gold)
                Text(
                    "${"%,d".format(knight.gold)} gold · ${knight.duelsWon} duels won",
                    style = MaterialTheme.typography.bodySmall,
                    color = CcColors.TextMuted,
                )
            }
        }

        PlayerSwitcher(state, viewedId) { viewedId = it }

        // Stats
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("ATTACK", "+${knight.weapon.attack}", Modifier.weight(1f))
            StatBox("DEFENCE", "${knight.defence}", Modifier.weight(1f))
            StatBox("BOW RANGE", knight.bow?.range?.toString() ?: "–", Modifier.weight(1f))
        }

        // Gear
        SectionLabel("GEAR")
        GearCard(
            icon = CcIcon.Shield,
            title = knight.armour.label,
            subtitle = "Armour · defence ${knight.armour.defence}" + if (knight.defence == 0) " (broken)" else "",
        ) {
            DurabilityBar(knight.armourDurability, knight.armour.maxDurability)
        }
        GearCard(
            CcIcon.Sword,
            knight.weapon.label,
            "Weapon · attack +${knight.weapon.attack}" + if (knight.dragonslayer) " · Dragonslayer +1" else "",
        )
        if (knight.hasTrebuchet) {
            GearCard(CcIcon.Castle, "Trebuchet", "Siege engine · lay siege from a rival's tribute card")
        }
        state.siegeBy(knight.id)?.let { siege ->
            GearCard(
                CcIcon.Castle,
                "Besieging ${com.example.crownsandcoffers.game.model.Board.spaces[siege.space].name}",
                "${siege.successes} of ${com.example.crownsandcoffers.game.engine.SiegeRules.SUCCESSES_NEEDED} breaches",
            )
        }
        val bow = knight.bow
        if (bow != null) {
            GearCard(
                CcIcon.Target,
                bow.label,
                "Bow · range ${bow.range} · +${bow.bonus}" + if (KnightRules.towerRange(knight) > KnightRules.BASE_TOWER_RANGE) " · towers reach +1" else "",
            )
        } else {
            GearCard(CcIcon.Target, "No bow", "Buy one at a Fletcher to shoot rivals")
        }
        Text(
            "Upgrade armour and weapons at a Blacksmith, bows at a Fletcher.",
            style = MaterialTheme.typography.bodySmall,
            color = CcColors.TextMuted,
        )

        // Shooting
        if (isMine && bow != null) {
            SectionLabel("SHOOT")
            ShootSection(state, onShoot)
        }

        // Last shot
        val shot = state.lastShot
        if (shot != null && shot.shooterId == state.current.id) {
            val target = state.player(shot.targetId)
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape).border(1.dp, if (shot.hit) CcColors.Gold else CcColors.Hairline, shape).padding(12.dp),
            ) {
                Text(
                    if (shot.hit) "HIT ${target.name.uppercase()}" else "MISSED ${target.name.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (shot.hit) CcColors.Gold else CcColors.TextMuted,
                )
                Text(
                    "Rolled ${shot.die} + ${shot.bonus} = ${shot.die + shot.bonus}, needed ${shot.needed}." +
                        if (shot.hit) {
                            if (shot.effect == ShotEffect.STEAL_GOLD) " Gold stolen." else " Their armour is damaged."
                        } else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextHigh,
                )
            }
        }
    }
}

@Composable
private fun ShootSection(state: GameState, onShoot: (Int, ShotEffect) -> Unit) {
    var aimingAt by remember(state.current.id, state.shotThisTurn) { mutableStateOf<Int?>(null) }
    val targets = KnightRules.targetsInRange(state)
    when {
        state.shotThisTurn -> Hint("You've already shot this turn.")
        !KnightRules.canShootNow(state) -> Hint("You can shoot before rolling or at the end of your turn.")
        targets.isEmpty() -> Hint("No rivals within ${state.current.bow?.range} spaces.")
        else -> {
            val shape = RoundedCornerShape(12.dp)
            Column(Modifier.fillMaxWidth().clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Hairline, shape)) {
                targets.forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                    TargetRow(
                        target = t,
                        distance = KnightRules.distance(t.position, state.current.position),
                        needed = KnightRules.hitChanceNeeded(t),
                        bonus = state.current.bow?.bonus ?: 0,
                        aiming = aimingAt == t.id,
                        onAim = { aimingAt = if (aimingAt == t.id) null else t.id },
                        onShoot = { effect -> onShoot(t.id, effect) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetRow(
    target: Player,
    distance: Int,
    needed: Int,
    bonus: Int,
    aiming: Boolean,
    onAim: () -> Unit,
    onShoot: (ShotEffect) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAim).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(target.color))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(target.name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                val roll = (needed - bonus).coerceIn(1, 7)
                Text(
                    "$distance spaces away · hits on ${if (roll > 6) "nothing" else "a $roll or more"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CcColors.TextMuted,
                )
            }
            Text(if (aiming) "CANCEL" else "AIM", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
        }
        if (aiming) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CcDangerButton("Steal ${KnightRules.SHOT_STEAL}", onClick = { onShoot(ShotEffect.STEAL_GOLD) }, modifier = Modifier.weight(1f))
                CcSecondaryButton("Hit armour", onClick = { onShoot(ShotEffect.DAMAGE_ARMOUR) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PlayerSwitcher(state: GameState, selectedId: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        state.players.filter { !it.bankrupt }.forEach { p ->
            val shape = RoundedCornerShape(8.dp)
            val selected = p.id == selectedId
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(shape)
                    .background(if (selected) CcColors.Panel else CcColors.Canvas)
                    .border(1.dp, if (selected) CcColors.Gold else CcColors.Hairline, shape)
                    .clickable(role = Role.Tab) { onSelect(p.id) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(p.color))
                Text(p.name, style = MaterialTheme.typography.bodyMedium, color = if (selected) CcColors.TextHigh else CcColors.TextMuted)
            }
        }
    }
}

@Composable
private fun GearCard(
    icon: CcIcon,
    title: String,
    subtitle: String,
    extra: @Composable () -> Unit = {},
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Hairline, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(CcColors.Canvas),
                contentAlignment = Alignment.Center,
            ) { CcIconView(icon, CcColors.TextHigh, size = 22.dp) }
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            }
        }
        extra()
    }
}

@Composable
fun DurabilityBar(current: Int, max: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Durability $current of $max" },
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(max) { i ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (i < current) CcColors.Gold else CcColors.Hairline),
                )
            }
        }
        Text("$current of $max", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Hairline, shape).padding(12.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
        Text(value, style = NumericDisplay, color = CcColors.TextHigh)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun Hint(text: String, color: Color = CcColors.TextMuted) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

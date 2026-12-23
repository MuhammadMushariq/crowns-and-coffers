package com.example.crownsandcoffers.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.GameConfig
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Phase
import com.example.crownsandcoffers.game.model.NoticeKind
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.PlayerSetup
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.CrownsAndCoffersTheme
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.game.engine.KnightRules
import com.example.crownsandcoffers.game.engine.WhisperRules
import com.example.crownsandcoffers.settings.AppSettings
import com.example.crownsandcoffers.settings.LocalAppSettings
import com.example.crownsandcoffers.ui.settings.SettingsScreen
import com.example.crownsandcoffers.game.engine.DragonRules
import com.example.crownsandcoffers.game.engine.JoustRules
import com.example.crownsandcoffers.game.engine.SiegeRules
import com.example.crownsandcoffers.game.engine.TradeRules
import com.example.crownsandcoffers.game.model.WhisperCard
import kotlinx.coroutines.delay

/** The main game screen. Holds the GameState and feeds every tap through GameEngine. */
@Composable
fun GameScreen(
    config: GameConfig,
    onExit: () -> Unit,
    initialState: GameState? = null,
    onSaveAndQuit: (GameState) -> Unit = {},
    onSettingsChange: (AppSettings) -> Unit = {},
) {
    val settings = LocalAppSettings.current
    var showSettings by remember { mutableStateOf(false) }
    var state by remember(config, initialState) { mutableStateOf(initialState ?: GameEngine.newGame(config)) }
    var inspected by remember { mutableStateOf<Int?>(null) }
    var paused by remember { mutableStateOf(false) }

    // Overlays that show each new event once: dice, then tower fire
    var shownRollSeq by remember { mutableIntStateOf(0) }
    var shownFireSeq by remember { mutableIntStateOf(state.towerFire?.seq ?: 0) }
    val rollToShow = state.rollInfo?.takeIf { it.seq != shownRollSeq && settings.diceAnimation }
    // Phase 3 banners, in order: dragon flight (happens before the move), then season, then vassalage
    var shownDragonSeq by remember { mutableIntStateOf(state.dragonMove?.seq ?: 0) }
    var shownSeasonSeq by remember { mutableIntStateOf(state.seasonChange?.seq ?: 0) }
    var shownVassalSeq by remember { mutableIntStateOf(state.vassalEvent?.seq ?: 0) }
    val dragonToShow = state.dragonMove?.takeIf { it.seq != shownDragonSeq && rollToShow == null && settings.eventBanners }
    val fireToShow = state.towerFire?.takeIf { it.seq != shownFireSeq && rollToShow == null && dragonToShow == null }
    val seasonToShow = state.seasonChange?.takeIf {
        settings.eventBanners && it.seq != shownSeasonSeq && rollToShow == null && dragonToShow == null && fireToShow == null
    }
    val vassalToShow = state.vassalEvent?.takeIf {
        settings.eventBanners && it.seq != shownVassalSeq && rollToShow == null && dragonToShow == null && fireToShow == null && seasonToShow == null
    }
    /** Something is still being shown: AI waits, and event screens wait. */
    val overlayBusy = rollToShow != null || dragonToShow != null || fireToShow != null || seasonToShow != null || vassalToShow != null
    var showTrade by remember { mutableStateOf(false) }

    val pendingAction = (state.phase as? Phase.Pending)?.action

    // AI players take one step at a time so humans can follow along
    LaunchedEffect(state, overlayBusy, paused) {
        if (!paused && !overlayBusy &&
            GameEngine.actingPlayer(state).isAi && state.phase !is Phase.GameOver
        ) {
            delay(
                (settings.aiSpeed.multiplier * when {
                    pendingAction is PendingAction.DuelOutcome -> 2600 // time to read the duel
                    pendingAction is PendingAction.DragonOutcome ||
                        pendingAction is PendingAction.JoustOutcome ||
                        pendingAction is PendingAction.SiegeOutcome -> 2400
                    pendingAction is PendingAction.DragonEncounter ||
                        pendingAction is PendingAction.JoustChoice ||
                        pendingAction is PendingAction.TradeProposal -> 1600
                    decreeNotice(state) != null -> 1800
                    else -> 700
                }).toLong(),
            )
            state = GameEngine.aiStep(state)
        }
    }

    var tab by remember { mutableStateOf(GameTab.Board) }
    var showPlayers by remember { mutableStateOf(false) }
    var detailOf by remember { mutableStateOf<Int?>(null) }

    // Game over takes the whole screen
    val phase = state.phase
    if (phase is Phase.GameOver) {
        GameOverScreen(
            state = state,
            over = phase,
            onPlayAgain = {
                state = GameEngine.newGame(config)
                shownRollSeq = 0
                shownFireSeq = 0
                shownDragonSeq = 0
                shownSeasonSeq = 0
                shownVassalSeq = 0
                showTrade = false
                tab = GameTab.Board
                inspected = null
                showPlayers = false
            },
            onMainMenu = onExit,
        )
        return
    }

    // Back: closes Players, otherwise toggles the pause menu (never leaves the game by accident)
    BackHandler(enabled = !showPlayers) { paused = !paused }
    BackHandler(enabled = showPlayers) { showPlayers = false }
    BackHandler(enabled = showSettings) { showSettings = false }
    if (showPlayers) {
        PlayersScreen(state = state, onBack = { showPlayers = false })
        return
    }

    val duelReaction = pendingAction as? PendingAction.DuelReaction
    val duelOutcome = (pendingAction as? PendingAction.DuelOutcome)?.result

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(CcColors.Canvas)) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    GameTab.Board -> GameLayout(
                        state = state,
                        inspected = inspected,
                        onTileTap = { inspected = if (inspected == it) null else it },
                        onCloseInspect = { inspected = null },
                        onOpenPlayers = { showPlayers = true },
                        onLandDetails = { detailOf = it },
                        onPause = { paused = true },
                    ) {
                        ActionPanel(
                            state = state,
                            onRoll = { inspected = null; state = GameEngine.roll(state) },
                            onBuy = { state = GameEngine.buy(state) },
                            onPass = { state = GameEngine.pass(state) },
                            onPayTribute = { state = GameEngine.payTribute(state) },
                            onBuild = { state = GameEngine.build(state) },
                            onContinue = { state = GameEngine.acknowledge(state) },
                            onEndTurn = { state = GameEngine.endTurn(state) },
                            onExit = onExit,
                            onDuel = { state = KnightRules.declareDuel(state) },
                            onPayDungeonFee = { state = GameEngine.payDungeonFee(state) },
                            onTryDoubles = { state = GameEngine.tryDoubles(state) },
                            onUseDungeonCard = { card -> state = WhisperRules.play(state, card) },
                            onSiege = { state = SiegeRules.start(state) },
                            onRebel = { state = KnightRules.declareDuel(state, rebellion = true) },
                            onOpenTrade = { showTrade = true },
                            onBreakSiege = { siege -> state = SiegeRules.tryBreak(state, siege) },
                        )
                    }
                    GameTab.Lands -> LandsScreen(
                        state = state,
                        onLandTap = { index -> detailOf = index },
                    )
                    GameTab.Knight -> KnightScreen(
                        state = state,
                        onShoot = { target, effect -> state = KnightRules.shoot(state, target, effect) },
                    )
                    GameTab.Cards -> CardsScreen(
                        state = state,
                        onPlay = { card, target -> state = WhisperRules.play(state, card, target) },
                    )
                }
            }
            GameBottomNav(selected = tab, onSelect = { tab = it })
        }

        // Royal Decree / Whisper card flips in once the dice have finished
        if (!overlayBusy) {
            decreeNotice(state)?.let { card ->
                CardRevealOverlay(
                    style = CardStyle.Decree,
                    title = card.title,
                    text = card.text,
                    icon = decreeIcon(card.title),
                    drawerName = state.current.name,
                    drawerIsAi = state.current.isAi,
                    onAccept = { state = GameEngine.acknowledge(state) },
                )
            }
            whisperNotice(state)?.let { card ->
                val whisper = WhisperCard.entries.firstOrNull { it.title == card.title }
                CardRevealOverlay(
                    style = CardStyle.Whisper,
                    title = card.title,
                    text = card.text,
                    icon = whisper?.let { whisperIcon(it) } ?: CcIcon.Eye,
                    drawerName = state.current.name,
                    drawerIsAi = state.current.isAi,
                    acceptLabel = "Keep in hand",
                    onAccept = { state = GameEngine.acknowledge(state) },
                )
            }
        }

        // Duel takes the whole screen (after any dice / tower fire)
        if ((duelReaction != null || duelOutcome != null) && !overlayBusy) {
            DuelScreen(
                state = state,
                reaction = duelReaction,
                outcome = duelOutcome,
                onReact = { play -> state = KnightRules.reactToDuel(state, play) },
                onContinue = { state = GameEngine.acknowledge(state) },
            )
        }

        // Phase 3 event screens (each waits until the dice and banners are done)
        if (!overlayBusy) {
            when (pendingAction) {
                PendingAction.SiegeTurn, is PendingAction.SiegeOutcome -> SiegeScreen(
                    state = state,
                    outcome = (pendingAction as? PendingAction.SiegeOutcome)?.roll,
                    onRoll = { state = SiegeRules.roll(state) },
                    onAbandon = { state = SiegeRules.abandon(state) },
                    onContinue = { state = GameEngine.acknowledge(state) },
                )
                is PendingAction.DragonEncounter, is PendingAction.DragonOutcome -> DragonScreen(
                    state = state,
                    encounter = pendingAction as? PendingAction.DragonEncounter,
                    outcome = (pendingAction as? PendingAction.DragonOutcome)?.result,
                    onChallenge = { state = DragonRules.fight(state) },
                    onAvoid = { state = DragonRules.avoid(state) },
                    onContinue = { state = GameEngine.acknowledge(state) },
                )
                PendingAction.JoustChoice, is PendingAction.JoustOutcome -> JoustScreen(
                    state = state,
                    outcome = (pendingAction as? PendingAction.JoustOutcome)?.result,
                    onJoust = { rival -> state = JoustRules.joust(state, rival) },
                    onDecline = { state = JoustRules.decline(state) },
                    onContinue = { state = GameEngine.acknowledge(state) },
                )
                is PendingAction.TradeProposal -> TradeProposalScreen(
                    state = state,
                    proposal = pendingAction,
                    onAnswer = { accept -> state = TradeRules.respond(state, accept) },
                )
                else -> Unit
            }
        }

        // Building an offer (your own turn)
        if (showTrade && TradeRules.canTradeNow(state) && !state.current.isAi) {
            TradeScreen(
                state = state,
                onPropose = { offer ->
                    state = TradeRules.propose(state, offer)
                    showTrade = false
                },
                onClose = { showTrade = false },
            )
        }

        // Banners, one at a time
        dragonToShow?.let { move -> DragonFlightBanner(state, move) { shownDragonSeq = move.seq } }
        seasonToShow?.let { change -> SeasonBanner(change) { shownSeasonSeq = change.seq } }
        vassalToShow?.let { event -> VassalBanner(state, event) { shownVassalSeq = event.seq } }

        if (paused) {
            PauseOverlay(
                state = state,
                onResume = { paused = false },
                onSaveAndQuit = { onSaveAndQuit(state) },
                onSettings = { showSettings = true },
                onForfeit = {
                    state = GameEngine.forfeit(state)
                    paused = false
                },
            )
        }

        // Settings opened from the pause menu, on top of it
        if (showSettings) {
            SettingsScreen(settings = settings, onChange = onSettingsChange, onBack = { showSettings = false })
        }

        fireToShow?.let { report ->
            TowerFireOverlay(state = state, report = report, onDone = { shownFireSeq = report.seq })
        }

        rollToShow?.let { roll ->
            val roller = state.player(roll.rollerId)
            DiceRollOverlay(
                info = roll,
                playerName = roller.name,
                playerColor = roller.color,
                onDone = { shownRollSeq = roll.seq },
            )
        }
    }

    // Auction sheet: shown over everything until bidding ends
    (pendingAction as? PendingAction.Auction)?.let { auction ->
        AuctionSheet(
            state = state,
            auction = auction,
            onBid = { state = GameEngine.bid(state, it) },
            onPass = { state = GameEngine.auctionPass(state) },
        )
    }

    // Shop sheet for human players (AI shop by themselves)
    (pendingAction as? PendingAction.Shop)?.takeIf { !state.current.isAi && !overlayBusy }?.let { shop ->
        ShopSheet(
            state = state,
            type = shop.type,
            actions = ShopActions(
                buyArmour = { state = KnightRules.buyArmour(state, it) },
                buyWeapon = { state = KnightRules.buyWeapon(state, it) },
                repair = { state = KnightRules.repairArmour(state, it) },
                buyTrebuchet = { state = KnightRules.buyTrebuchet(state) },
                buyBow = { state = KnightRules.buyBow(state, it) },
                hireMercenary = { state = KnightRules.hireMercenary(state, it) },
                leave = { state = KnightRules.leaveShop(state) },
            ),
        )
    }

    detailOf?.let { index ->
        LandDetailSheet(
            state = state,
            spaceIndex = index,
            onDismiss = { detailOf = null },
            onBuild = { state = GameEngine.buildAt(state, index) },
            onSell = { state = GameEngine.sellBuilding(state, index) },
            onPledge = { state = GameEngine.pledge(state, index) },
            onRepay = { state = GameEngine.repay(state, index) },
            onShowOnBoard = {
                detailOf = null
                inspected = index
                tab = GameTab.Board
            },
        )
    }
}

@Composable
private fun GameLayout(
    state: GameState,
    inspected: Int?,
    onTileTap: (Int) -> Unit,
    onCloseInspect: () -> Unit,
    onOpenPlayers: () -> Unit,
    onLandDetails: (Int) -> Unit,
    onPause: () -> Unit,
    actionPanel: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding(),
    ) {
        StatusHeader(state, onPause = onPause)
        PlayerChips(state, onClick = onOpenPlayers)
        BoardGrid(
            state = state,
            inspected = inspected,
            onTileTap = onTileTap,
            onCloseInspect = onCloseInspect,
            onDetails = onLandDetails,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        // Action drawer fills the rest; scrolls on short phones
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            actionPanel()
        }
    }
}

@Composable
private fun StatusHeader(state: GameState, onPause: () -> Unit) {
    val p = state.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(2.dp, p.color, CircleShape)
                .background(CcColors.Panel),
            contentAlignment = Alignment.Center,
        ) {
            Text(p.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = p.color)
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
            Text(
                "Round ${state.round} of ${state.roundLimit}" + if (p.isVassal) " · vassal of ${state.player(p.lordId!!).name}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.TextMuted,
            )
        }
        if (state.seasonsEnabled) {
            // Season badge, in the season's colour
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, state.season.color(), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(state.season.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = state.season.color())
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(CcColors.Panel)
                .border(1.dp, CcColors.Hairline, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text("%,d".format(p.gold), style = MaterialTheme.typography.titleMedium, color = CcColors.Gold)
        }
        IconButton(
            onClick = onPause,
            modifier = Modifier.padding(start = 4.dp).size(44.dp).semantics { contentDescription = "Pause" },
        ) {
            CcIconView(CcIcon.Pause, CcColors.TextHigh, size = 22.dp)
        }
    }
}

@Composable
private fun PlayerChips(state: GameState, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clickable(role = Role.Button, onClickLabel = "Open scoreboard", onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.players.forEachIndexed { i, pl ->
            val shape = RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(CcColors.Panel)
                    .border(1.dp, if (i == state.currentIndex) CcColors.Gold else CcColors.Hairline, shape)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(pl.color))
                Text(
                    text = if (pl.bankrupt) "${pl.name} · out" else "${pl.name} ${"%,d".format(pl.gold)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDecoration = if (pl.bankrupt) TextDecoration.LineThrough else null,
                    ),
                    color = if (pl.bankrupt) CcColors.TextMuted else CcColors.TextHigh,
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF16181F)
@Composable
private fun GamePreview() {
    CrownsAndCoffersTheme {
        GameScreen(
            config = GameConfig(
                players = listOf(
                    PlayerSetup(1, "Bronze", CcColors.PlayerColors[0]),
                    PlayerSetup(2, "Sara", CcColors.PlayerColors[1]),
                    PlayerSetup(3, "Ali", CcColors.PlayerColors[2], isAi = true),
                ),
            ),
            onExit = {},
        )
    }
}

/** The Royal Decree card waiting to be accepted, if any. */
private fun decreeNotice(state: GameState): PendingAction.Notice? =
    ((state.phase as? Phase.Pending)?.action as? PendingAction.Notice)?.takeIf { it.kind == NoticeKind.DECREE }

/** The Whisper card the current (human) player just drew, if any. */
private fun whisperNotice(state: GameState): PendingAction.Notice? =
    ((state.phase as? Phase.Pending)?.action as? PendingAction.Notice)?.takeIf { it.kind == NoticeKind.WHISPER }

package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/**
 * Auction sheet. Players bid in turn on one phone, so the sheet always says whose
 * bid it is. It can't be swiped away — the auction has to finish.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionSheet(
    state: GameState,
    auction: PendingAction.Auction,
    onBid: (Int) -> Unit,
    onPass: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden },
    )
    val space = Board.spaces[auction.space]
    val bidder = state.player(auction.turnId)
    val high = auction.highBidderId?.let { state.player(it) }

    ModalBottomSheet(
        onDismissRequest = { },
        sheetState = sheetState,
        containerColor = CcColors.Panel,
        contentColor = CcColors.TextHigh,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(6.dp).background(space.realm!!.color()))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Title
                Column {
                    Text("AUCTION", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
                    Text(space.name, style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
                    Text(
                        "${space.realm!!.label} · list price ${space.price} · base tribute ${space.baseTribute}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CcColors.TextMuted,
                    )
                }

                // Highest bid
                Column {
                    Text("HIGHEST BID", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
                    if (high != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("%,d".format(auction.highBid), style = NumericDisplay.copy(fontSize = NumericDisplay.fontSize * 1.3f), color = high.color)
                            Text(" · ${high.name}", style = MaterialTheme.typography.titleMedium, color = high.color, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    } else {
                        Text("No bids yet", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextMuted)
                    }
                }

                // Bidders
                val shape = RoundedCornerShape(12.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, shape),
                ) {
                    auction.order.forEachIndexed { i, id ->
                        if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                        BidderRow(
                            name = state.player(id).name,
                            color = state.player(id).color,
                            lastBid = auction.bids[id],
                            status = when {
                                id in auction.passed -> BidStatus.Passed
                                id == auction.highBidderId -> BidStatus.Highest
                                id == auction.turnId -> BidStatus.Bidding
                                else -> BidStatus.Waiting
                            },
                        )
                    }
                }

                // Whose bid
                if (bidder.isAi) {
                    Text("${bidder.name} is deciding…", style = MaterialTheme.typography.titleMedium, color = CcColors.TextMuted)
                } else {
                    BidControls(
                        bidderName = bidder.name,
                        bidderColor = bidder.color,
                        gold = bidder.gold,
                        highBid = auction.highBid,
                        onBid = onBid,
                        onPass = onPass,
                    )
                }
            }
        }
    }
}

private enum class BidStatus { Waiting, Bidding, Highest, Passed }

@Composable
private fun BidderRow(name: String, color: Color, lastBid: Int?, status: BidStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (status == BidStatus.Passed) 0.5f else 1f)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
            name,
            style = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (status == BidStatus.Passed) TextDecoration.LineThrough else null,
            ),
            color = CcColors.TextHigh,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
        Text(
            when (status) {
                BidStatus.Passed -> "PASSED"
                BidStatus.Highest -> "HIGHEST · ${lastBid ?: 0}"
                BidStatus.Bidding -> "BIDDING NOW"
                BidStatus.Waiting -> lastBid?.let { "LAST $it" } ?: "WAITING"
            },
            style = MaterialTheme.typography.labelSmall,
            color = when (status) {
                BidStatus.Highest, BidStatus.Bidding -> CcColors.Gold
                else -> CcColors.TextMuted
            },
        )
    }
}

@Composable
private fun BidControls(
    bidderName: String,
    bidderColor: Color,
    gold: Int,
    highBid: Int,
    onBid: (Int) -> Unit,
    onPass: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(bidderColor))
            Text(
                "$bidderName's bid",
                style = MaterialTheme.typography.titleMedium,
                color = CcColors.TextHigh,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Text("GOLD ${"%,d".format(gold)}", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(GameEngine.MIN_BID_STEP, 50, 100).forEach { step ->
                val amount = highBid + step
                CcSecondaryButton(
                    text = "$amount",
                    subtitle = "+$step",
                    onClick = { onBid(amount) },
                    modifier = Modifier.weight(1f),
                    enabled = amount <= gold,
                )
            }
        }
        CcSecondaryButton("Pass · drop out", onClick = onPass)
    }
}

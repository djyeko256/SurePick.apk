package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BetTip
import com.example.model.MarketPick
import com.example.model.TipOutcome
import com.example.model.formatOdds
import com.example.ui.SurePickUiState
import com.example.ui.components.TeamCrest
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfOutline

@Composable
fun ResultsScreen(
    state: SurePickUiState,
    onTipClick: (BetTip) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalGraded = state.wonCount + state.lostCount
    val safePicks = state.finishedTips.filter { it.bestPick.confidencePct >= 75 }
    val safeWon = safePicks.count { it.bestPick.outcome == TipOutcome.WON }
    val safeRate = if (safePicks.isNotEmpty()) ((safeWon * 100.0) / safePicks.size).toInt() else 0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "track_record_hero") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = TurfCard,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "VERIFIED RECENT TRACK RECORD",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${state.winRatePct}%",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = EmeraldBright
                                )
                                Text(
                                    text = "Primary Pick Hit Rate ($totalGraded graded)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatPill(
                                    label = "WON",
                                    value = state.wonCount.toString(),
                                    bg = EmeraldContainer,
                                    fg = EmeraldBright
                                )
                                StatPill(
                                    label = "LOST",
                                    value = state.lostCount.toString(),
                                    bg = CoralContainer,
                                    fg = CoralLoss
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { (state.winRatePct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = EmeraldBright,
                            trackColor = TurfCardElevated
                        )

                        if (safePicks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "High-Confidence (75%+) Tier Accuracy: $safeWon/${safePicks.size} ($safeRate%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceText
                            )
                        }
                    }
                }
            }

            if (state.odd5Stats.totalTickets > 0 || state.odd510Stats.totalTickets > 0 || state.odd10Stats.totalTickets > 0) {
                item(key = "odd5_odd10_summary") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = TurfCard,
                        border = BorderStroke(1.dp, TurfOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AI 5-10 ODDS PERFORMANCE",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPill(
                                    label = "ODD 5 (${state.odd5Stats.wonTickets}W/${state.odd5Stats.lostTickets}L)",
                                    value = "${state.odd5Stats.legWinRatePct}% Legs",
                                    bg = EmeraldContainer,
                                    fg = EmeraldBright
                                )
                                StatPill(
                                    label = "5-10 (${state.odd510Stats.wonTickets}W/${state.odd510Stats.lostTickets}L)",
                                    value = "${state.odd510Stats.legWinRatePct}% Legs",
                                    bg = EmeraldContainer,
                                    fg = EmeraldBright
                                )
                                StatPill(
                                    label = "ODD 10 (${state.odd10Stats.wonTickets}W/${state.odd10Stats.lostTickets}L)",
                                    value = "${state.odd10Stats.legWinRatePct}% Legs",
                                    bg = CoralContainer.copy(alpha = 0.35f),
                                    fg = GoldBright
                                )
                            }
                        }
                    }
                }
            }

            item(key = "results_header") {
                Text(
                    text = "RECENT SETTLED MATCHES (${state.finishedTips.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
            }

            if (state.finishedTips.isEmpty()) {
                item(key = "no_results") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = TurfCard,
                        border = BorderStroke(1.dp, TurfOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Settled Matches Cached Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Completed fixtures from yesterday and today appear here automatically with verified 1X2, Overs, GG/NG, and C/S outcomes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(state.finishedTips, key = { it.id }) { tip ->
                    SettledTipRow(
                        tip = tip,
                        oddsText = tip.bestPick.decimalOdds.formatOdds(state.oddsFormat),
                        onClick = { onTipClick(tip) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = fg)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
private fun SettledTipRow(
    tip: BetTip,
    oddsText: String,
    onClick: () -> Unit
) {
    val bestPick = tip.bestPick
    val won = bestPick.outcome == TipOutcome.WON
    val statusColor = if (won) EmeraldBright else CoralLoss

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_card_${tip.id}")
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tip.leagueName} · ${tip.kickoffDisplay}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                Text(
                    text = "Primary: ${bestPick.label} ($oddsText)",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TeamCrest(logoUrl = tip.homeLogo, abbreviation = tip.homeAbbr, size = 26.dp)
                Text(
                    text = "${tip.homeTeam} ${tip.homeScore ?: "-"} : ${tip.awayScore ?: "-"} ${tip.awayTeam}",
                    style = MaterialTheme.typography.titleSmall,
                    color = IceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TeamCrest(logoUrl = tip.awayLogo, abbreviation = tip.awayAbbr, size = 26.dp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tip.allMarkets.forEach { pick ->
                    MarketOutcomeChip(pick = pick, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MarketOutcomeChip(
    pick: MarketPick,
    modifier: Modifier = Modifier
) {
    val isWon = pick.outcome == TipOutcome.WON
    val fg = if (isWon) EmeraldBright else CoralLoss
    val bg = if (isWon) EmeraldContainer else CoralContainer

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isWon) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = pick.marketType.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

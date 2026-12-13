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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiComboLeg
import com.example.model.AiComboRecord
import com.example.model.AiPerformanceReview
import com.example.model.OddTargetTier
import com.example.model.OddsFormat
import com.example.model.TierPerformanceStats
import com.example.model.TipOutcome
import com.example.model.formatOdds
import com.example.ui.SurePickUiState
import com.example.ui.components.TeamCrest
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline
import java.util.Locale

private enum class AiTierFilter(val label: String) {
    ALL("All (5-10)"),
    ODD_5("Odd 5"),
    ODD_5_10("5-10 Odds"),
    ODD_10("Odd 10")
}

@Composable
fun AiOddPicksScreen(
    state: SurePickUiState,
    onRegenerateCombo: (OddTargetTier) -> Unit,
    onLoadComboIntoSlip: (AiComboRecord) -> Unit,
    onGenerateReview: () -> Unit,
    onLegClick: (String) -> Unit,
    onRefreshSlate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(AiTierFilter.ALL) }
    var loadedFeedbackId by remember { mutableStateOf<String?>(null) }

    val showOdd5 = selectedFilter == AiTierFilter.ALL || selectedFilter == AiTierFilter.ODD_5
    val showOdd510 = selectedFilter == AiTierFilter.ALL || selectedFilter == AiTierFilter.ODD_5_10
    val showOdd10 = selectedFilter == AiTierFilter.ALL || selectedFilter == AiTierFilter.ODD_10

    val filteredHistory = remember(state.aiComboRecords, selectedFilter) {
        when (selectedFilter) {
            AiTierFilter.ALL -> state.aiComboRecords
            AiTierFilter.ODD_5 -> state.aiComboRecords.filter { it.tier == OddTargetTier.ODD_5 }
            AiTierFilter.ODD_5_10 -> state.aiComboRecords.filter { it.tier == OddTargetTier.ODD_5_10 }
            AiTierFilter.ODD_10 -> state.aiComboRecords.filter { it.tier == OddTargetTier.ODD_10 }
        }
    }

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
            item(key = "ai_notice_banner") {
                FirebaseRequirementBanner()
            }

            item(key = "ai_tier_filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AiTierFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            modifier = Modifier.testTag("ai_filter_${filter.name.lowercase()}"),
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldBright,
                                containerColor = TurfCard,
                                labelColor = MutedSlate
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = TurfOutline,
                                selectedBorderColor = EmeraldBright
                            )
                        )
                    }
                }
            }

            if (showOdd5) {
                item(key = "today_odd5") {
                    DailyTargetComboSection(
                        tier = OddTargetTier.ODD_5,
                        record = state.todayOdd5Combo,
                        oddsFormat = state.oddsFormat,
                        isGenerating = state.isGeneratingAiCombo,
                        justLoaded = loadedFeedbackId == state.todayOdd5Combo?.id,
                        hasUpcoming = state.upcomingTips.isNotEmpty(),
                        onRegenerate = { onRegenerateCombo(OddTargetTier.ODD_5) },
                        onLoadSlip = { record ->
                            onLoadComboIntoSlip(record)
                            loadedFeedbackId = record.id
                        },
                        onLegClick = onLegClick,
                        onRefreshSlate = onRefreshSlate
                    )
                }
            }

            if (showOdd510) {
                item(key = "today_odd510") {
                    DailyTargetComboSection(
                        tier = OddTargetTier.ODD_5_10,
                        record = state.todayOdd510Combo,
                        oddsFormat = state.oddsFormat,
                        isGenerating = state.isGeneratingAiCombo,
                        justLoaded = loadedFeedbackId == state.todayOdd510Combo?.id,
                        hasUpcoming = state.upcomingTips.isNotEmpty(),
                        onRegenerate = { onRegenerateCombo(OddTargetTier.ODD_5_10) },
                        onLoadSlip = { record ->
                            onLoadComboIntoSlip(record)
                            loadedFeedbackId = record.id
                        },
                        onLegClick = onLegClick,
                        onRefreshSlate = onRefreshSlate
                    )
                }
            }

            if (showOdd10) {
                item(key = "today_odd10") {
                    DailyTargetComboSection(
                        tier = OddTargetTier.ODD_10,
                        record = state.todayOdd10Combo,
                        oddsFormat = state.oddsFormat,
                        isGenerating = state.isGeneratingAiCombo,
                        justLoaded = loadedFeedbackId == state.todayOdd10Combo?.id,
                        hasUpcoming = state.upcomingTips.isNotEmpty(),
                        onRegenerate = { onRegenerateCombo(OddTargetTier.ODD_10) },
                        onLoadSlip = { record ->
                            onLoadComboIntoSlip(record)
                            loadedFeedbackId = record.id
                        },
                        onLegClick = onLegClick,
                        onRefreshSlate = onRefreshSlate
                    )
                }
            }

            item(key = "performance_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "5-10 ODDS PERFORMANCE REVIEW",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                    OutlinedButton(
                        onClick = onGenerateReview,
                        enabled = !state.isReviewingPerformance,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("run_ai_performance_review_button"),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Analytics,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isReviewingPerformance) "Reviewing..." else "AI Review",
                            color = GoldBright,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            item(key = "performance_scorecards") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TierPerformanceCard(
                        stats = state.odd510Stats,
                        accent = EmeraldBright,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TierPerformanceCard(
                            stats = state.odd5Stats,
                            accent = EmeraldBright,
                            modifier = Modifier.weight(1f)
                        )
                        TierPerformanceCard(
                            stats = state.odd10Stats,
                            accent = GoldBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            state.aiPerformanceReview?.let { review ->
                item(key = "ai_review_card") {
                    AiPerformanceReviewCard(review = review)
                }
            }

            item(key = "history_header") {
                Text(
                    text = "TRACKED DAILY TICKETS (${filteredHistory.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
            }

            if (filteredHistory.isEmpty()) {
                item(key = "empty_history") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = TurfCard,
                        border = BorderStroke(1.dp, TurfOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "No Daily Odd 5 / Odd 10 Tickets Recorded Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Sync the daily slate or tap Generate to build your Odd 5 and Odd 10 combinations and track live hit-rate performance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(filteredHistory, key = { "hist_${it.id}" }) { record ->
                    TrackedTicketHistoryCard(
                        record = record,
                        oddsFormat = state.oddsFormat,
                        onLegClick = onLegClick
                    )
                }
            }
        }
    }
}

@Composable
private fun FirebaseRequirementBanner() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GoldContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_firebase_notice_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.ai_sample_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.ai_firebase_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = IceText
                )
            }
        }
    }
}

@Composable
private fun DailyTargetComboSection(
    tier: OddTargetTier,
    record: AiComboRecord?,
    oddsFormat: OddsFormat,
    isGenerating: Boolean,
    justLoaded: Boolean,
    hasUpcoming: Boolean,
    onRegenerate: () -> Unit,
    onLoadSlip: (AiComboRecord) -> Unit,
    onLegClick: (String) -> Unit,
    onRefreshSlate: () -> Unit
) {
    val accent = if (tier == OddTargetTier.ODD_5) EmeraldBright else GoldBright
    val badgeBg = if (tier == OddTargetTier.ODD_5) EmeraldContainer else GoldContainer

    Surface(
        shape = MaterialTheme.shapes.large,
        color = TurfCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_combo_card_${tier.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${tier.label.uppercase()} DAILY TARGET",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (record != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutcomeBadge(outcome = record.ticketOutcome)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = TurfCardElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${record.combinedOdds.formatOdds(oddsFormat)}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (record == null || record.legs.isEmpty()) {
                Text(
                    text = "No ${tier.label} Selection Generated Yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hasUpcoming) {
                        "Tap Generate to select high-confidence games targeting ~${tier.targetOdds.toInt()}.00x odds."
                    } else {
                        "Sync the daily match slate first to build today's ${tier.label} games."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = if (hasUpcoming) onRegenerate else onRefreshSlate,
                    enabled = !isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("generate_${tier.name.lowercase()}_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = TurfMidnight
                    )
                ) {
                    Text(if (hasUpcoming) "Generate ${tier.label} Picks" else "Sync Match Slate")
                }
            } else {
                Text(
                    text = "${record.dateLabel} · ${record.legs.size} Legs · Avg ${record.avgConfidencePct}% Confidence",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    record.legs.forEach { leg ->
                        ComboLegRow(
                            leg = leg,
                            oddsFormat = oddsFormat,
                            onClick = { onLegClick(leg.tipId) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TurfCardElevated.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, TurfOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = record.aiRationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onLoadSlip(record) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("load_slip_${tier.name.lowercase()}_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = TurfMidnight
                        )
                    ) {
                        Icon(
                            imageVector = if (justLoaded) Icons.Filled.Check else Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (justLoaded) "Loaded to Slip" else "Load into Slip")
                    }

                    OutlinedButton(
                        onClick = onRegenerate,
                        enabled = !isGenerating && hasUpcoming,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("regenerate_${tier.name.lowercase()}_button"),
                        border = BorderStroke(1.dp, TurfOutline)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Regenerate ${tier.label}",
                            tint = IceText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Pick", color = IceText)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComboLegRow(
    leg: AiComboLeg,
    oddsFormat: OddsFormat,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                TeamCrest(logoUrl = leg.homeLogo, abbreviation = leg.homeAbbr, size = 30.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${leg.homeTeam} vs ${leg.awayTeam}",
                        style = MaterialTheme.typography.titleSmall,
                        color = IceText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${leg.leagueName} · ${leg.marketType.shortLabel}: ${leg.pickLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = leg.decimalOdds.formatOdds(oddsFormat),
                    style = MaterialTheme.typography.labelLarge,
                    color = IceText,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${leg.confidencePct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    OutcomeDot(outcome = leg.outcome)
                }
            }
        }
    }
}

@Composable
private fun TierPerformanceCard(
    stats: TierPerformanceStats,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val netSign = if (stats.netUnits >= 0) "+" else ""
    val netColor = if (stats.netUnits >= 0) EmeraldBright else CoralLoss

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier.testTag("perf_card_${stats.tier.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stats.tier.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stats.ticketWinRatePct}% Hit",
                    style = MaterialTheme.typography.labelMedium,
                    color = IceText
                )
            }

            LinearProgressIndicator(
                progress = { (stats.legWinRatePct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = accent,
                trackColor = TurfCardElevated
            )

            Text(
                text = "Tickets: ${stats.wonTickets}W · ${stats.lostTickets}L · ${stats.pendingTickets}P",
                style = MaterialTheme.typography.bodySmall,
                color = IceText
            )
            Text(
                text = "Legs: ${stats.wonLegs}/${stats.gradedLegs} (${stats.legWinRatePct}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            HorizontalDivider(color = TurfOutline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Avg ${String.format(Locale.US, "%.2f", stats.avgTicketOdds)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                Text(
                    text = "$netSign${String.format(Locale.US, "%.2f", stats.netUnits)}u",
                    style = MaterialTheme.typography.labelSmall,
                    color = netColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AiPerformanceReviewCard(review: AiPerformanceReview) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_performance_review_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = review.headline,
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = review.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = IceText
            )
            Text(
                text = review.recommendation,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            if (review.isPlaceholderAi) {
                Text(
                    text = stringResource(R.string.ai_firebase_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright
                )
            }
        }
    }
}

@Composable
private fun TrackedTicketHistoryCard(
    record: AiComboRecord,
    oddsFormat: OddsFormat,
    onLegClick: (String) -> Unit
) {
    val accent = if (record.tier == OddTargetTier.ODD_5) EmeraldBright else GoldBright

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = record.tier.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${record.dateLabel} · ${record.combinedOdds.formatOdds(oddsFormat)}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
                OutcomeBadge(outcome = record.ticketOutcome)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                record.legs.forEach { leg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onLegClick(leg.tipId) }
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${leg.homeAbbr} vs ${leg.awayTeam} · ${leg.marketType.shortLabel} (${leg.pickCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = leg.decimalOdds.formatOdds(oddsFormat),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                            OutcomeDot(outcome = leg.outcome)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutcomeBadge(outcome: TipOutcome) {
    val (bg, fg, label) = when (outcome) {
        TipOutcome.WON -> Triple(EmeraldContainer, EmeraldBright, "WON")
        TipOutcome.LOST -> Triple(CoralContainer, CoralLoss, "LOST")
        TipOutcome.PENDING -> Triple(TurfCardElevated, MutedSlate, "PENDING")
    }
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun OutcomeDot(outcome: TipOutcome) {
    when (outcome) {
        TipOutcome.WON -> Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Won",
            tint = EmeraldBright,
            modifier = Modifier.size(14.dp)
        )
        TipOutcome.LOST -> Icon(
            imageVector = Icons.Filled.Cancel,
            contentDescription = "Lost",
            tint = CoralLoss,
            modifier = Modifier.size(14.dp)
        )
        TipOutcome.PENDING -> Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = "Pending",
            tint = MutedSlate,
            modifier = Modifier.size(14.dp)
        )
    }
}

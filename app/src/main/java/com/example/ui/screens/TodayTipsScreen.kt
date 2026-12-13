package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BetTip
import com.example.model.MarketType
import com.example.model.OddsFormat
import com.example.model.formatOdds
import com.example.ui.MarketFilter
import com.example.ui.SportFilter
import com.example.ui.SurePickUiState
import com.example.ui.TierFilter
import com.example.ui.components.BetTipCard
import com.example.ui.components.CustomerCareCard
import com.example.ui.components.TeamCrest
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

@Composable
fun TodayTipsScreen(
    state: SurePickUiState,
    onMarketFilterSelected: (MarketFilter) -> Unit,
    onSportFilterSelected: (SportFilter) -> Unit,
    onTierFilterSelected: (TierFilter) -> Unit,
    onOpenCustomMatch: () -> Unit,
    onRefresh: () -> Unit,
    onTipClick: (BetTip) -> Unit,
    onSelectCardMarket: (String, MarketType) -> Unit,
    onToggleSlipPick: (BetTip, MarketType) -> Unit,
    onOpenCustomerCare: () -> Unit,
    onOpenAiPicks: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when {
            state.isInitialLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = EmeraldBright)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Analyzing Today's Global Slate...",
                        style = MaterialTheme.typography.titleMedium,
                        color = IceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Computing 1X2, Overs, GG/NG, and Correct Score edges",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                }
            }

            state.errorMessage != null && state.upcomingTips.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.error_load_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = IceText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenCustomMatch,
                            modifier = Modifier.testTag("empty_custom_match_button"),
                            border = BorderStroke(1.dp, EmeraldBright)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = EmeraldBright)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Custom Match", color = EmeraldBright)
                        }
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("retry_sync_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBright,
                                contentColor = TurfMidnight
                            )
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.isRefreshing) {
                        item {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(99.dp)),
                                color = EmeraldBright,
                                trackColor = TurfCardElevated
                            )
                        }
                    }

                    state.bankerOfTheDay?.let { banker ->
                        item(key = "banker_hero") {
                            val heroMarket = state.marketFilter.marketType ?: banker.primaryMarketType
                            BankerHeroCard(
                                tip = banker,
                                marketType = heroMarket,
                                oddsFormat = state.oddsFormat,
                                inSlip = state.isInSlip(banker.id, heroMarket),
                                onClick = { onTipClick(banker) },
                                onToggleSlip = { onToggleSlipPick(banker, heroMarket) }
                            )
                        }
                    }

                    item(key = "daily_5_10_shortcut") {
                        DailyFiveToTenShortcutCard(
                            state = state,
                            onOpenAiPicks = onOpenAiPicks
                        )
                    }

                    item(key = "market_filters") {
                        MarketFilterRow(
                            selectedMarket = state.marketFilter,
                            onMarketSelected = onMarketFilterSelected
                        )
                    }

                    item(key = "sport_tier_filters") {
                        SportAndTierFilterBar(
                            selectedSport = state.sportFilter,
                            selectedTier = state.tierFilter,
                            onSportSelected = onSportFilterSelected,
                            onTierSelected = onTierFilterSelected
                        )
                    }

                    item(key = "section_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DAILY SLATE (${state.filteredTips.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSlate
                            )
                            Surface(
                                onClick = onOpenCustomMatch,
                                modifier = Modifier.testTag("custom_match_chip_button"),
                                shape = RoundedCornerShape(99.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Custom Analysis",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (state.filteredTips.isEmpty()) {
                        item(key = "empty_filtered") {
                            EmptySlateCard(
                                onResetFilters = {
                                    onMarketFilterSelected(MarketFilter.ALL)
                                    onSportFilterSelected(SportFilter.ALL)
                                    onTierFilterSelected(TierFilter.ALL)
                                },
                                onRefresh = onRefresh
                            )
                        }
                    } else {
                        items(state.filteredTips, key = { it.id }) { tip ->
                            val selectedMarket = state.activeMarketFor(tip)
                            BetTipCard(
                                tip = tip,
                                selectedMarket = selectedMarket,
                                oddsFormat = state.oddsFormat,
                                isInSlip = { market -> state.isInSlip(tip.id, market) },
                                onCardClick = { onTipClick(tip) },
                                onMarketTileClick = { market -> onSelectCardMarket(tip.id, market) },
                                onToggleSlip = { market -> onToggleSlipPick(tip, market) }
                            )
                        }
                    }

                    item(key = "customer_care") {
                        CustomerCareCard(onOpenSheet = onOpenCustomerCare)
                    }

                    item(key = "disclaimer") {
                        DisclaimerCard()
                    }
                }
            }
        }
    }
}

@Composable
private fun BankerHeroCard(
    tip: BetTip,
    marketType: MarketType,
    oddsFormat: OddsFormat,
    inSlip: Boolean,
    onClick: () -> Unit,
    onToggleSlip: () -> Unit
) {
    val pick = tip.pickFor(marketType)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("banker_hero_card")
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = TurfCard,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_pitch_hero_1797077915681),
                contentDescription = "Stadium pitch analytics banner",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.38f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                TurfMidnight.copy(alpha = 0.72f),
                                TurfCard.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = GoldContainer,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "TOP ${marketType.shortLabel} PICK",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "${tip.leagueName} · ${tip.kickoffDisplay}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceText.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TeamCrest(logoUrl = tip.homeLogo, abbreviation = tip.homeAbbr, size = 40.dp)
                        Text(
                            text = "${tip.homeTeam} vs ${tip.awayTeam}",
                            style = MaterialTheme.typography.titleLarge,
                            color = IceText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${pick.confidencePct}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = EmeraldBright
                        )
                        Text(
                            text = "CONFIDENCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${marketType.shortLabel}: ${pick.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                        Text(
                            text = "Odds ${pick.decimalOdds.formatOdds(oddsFormat)} · ${tip.homeRecord} vs ${tip.awayRecord}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = onToggleSlip,
                        modifier = Modifier.testTag("banker_slip_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (inSlip) TurfCardElevated else EmeraldBright,
                            contentColor = if (inSlip) EmeraldBright else TurfMidnight
                        )
                    ) {
                        Icon(
                            imageVector = if (inSlip) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (inSlip) stringResource(R.string.in_slip) else stringResource(R.string.add_to_slip),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketFilterRow(
    selectedMarket: MarketFilter,
    onMarketSelected: (MarketFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MarketFilter.entries.forEach { filter ->
            val selected = filter == selectedMarket
            FilterChip(
                selected = selected,
                onClick = { onMarketSelected(filter) },
                modifier = Modifier.testTag("filter_market_${filter.name.lowercase()}"),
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

@Composable
private fun SportAndTierFilterBar(
    selectedSport: SportFilter,
    selectedTier: TierFilter,
    onSportSelected: (SportFilter) -> Unit,
    onTierSelected: (TierFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SportFilter.entries.forEach { filter ->
            val selected = filter == selectedSport
            FilterChip(
                selected = selected,
                onClick = { onSportSelected(filter) },
                modifier = Modifier.testTag("filter_sport_${filter.name.lowercase()}"),
                label = { Text(filter.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldBright.copy(alpha = 0.2f),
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
        TierFilter.entries.filter { it != TierFilter.ALL }.forEach { tier ->
            val selected = tier == selectedTier
            FilterChip(
                selected = selected,
                onClick = {
                    onTierSelected(if (selected) TierFilter.ALL else tier)
                },
                modifier = Modifier.testTag("filter_tier_${tier.name.lowercase()}"),
                label = { Text(tier.label) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldContainer,
                    selectedLabelColor = GoldBright,
                    selectedLeadingIconColor = GoldBright,
                    containerColor = TurfCard,
                    labelColor = MutedSlate
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = TurfOutline,
                    selectedBorderColor = GoldBright
                )
            )
        }
    }
}

@Composable
private fun EmptySlateCard(
    onResetFilters: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, TurfOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_matchday_empty_1797077916221),
                contentDescription = "No matching fixtures illustration",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.empty_picks_title),
                style = MaterialTheme.typography.titleLarge,
                color = IceText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_picks_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onResetFilters,
                    modifier = Modifier.testTag("reset_filters_button"),
                    border = BorderStroke(1.dp, TurfOutline)
                ) {
                    Text("Show All")
                }
                Button(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_empty_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBright,
                        contentColor = TurfMidnight
                    )
                ) {
                    Text(stringResource(R.string.refresh_picks))
                }
            }
        }
    }
}

@Composable
private fun DisclaimerCard() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TurfCardElevated.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, TurfOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MutedSlate,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.disclaimer_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
    }
}

@Composable
private fun DailyFiveToTenShortcutCard(
    state: SurePickUiState,
    onOpenAiPicks: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_5_10_shortcut_card")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenAiPicks),
        shape = RoundedCornerShape(14.dp),
        color = TurfCard,
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DAILY 5-10 ODDS SELECTIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Open >",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TargetPill(
                    label = "Odd 5",
                    value = state.todayOdd5Combo?.let {
                        "${it.combinedOdds.formatOdds(state.oddsFormat)}x"
                    } ?: "~5.0x",
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                TargetPill(
                    label = "5-10 Odds",
                    value = state.todayOdd510Combo?.let {
                        "${it.combinedOdds.formatOdds(state.oddsFormat)}x"
                    } ?: "5-10x",
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                TargetPill(
                    label = "Odd 10",
                    value = state.todayOdd10Combo?.let {
                        "${it.combinedOdds.formatOdds(state.oddsFormat)}x"
                    } ?: "~10.0x",
                    accent = GoldBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TargetPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

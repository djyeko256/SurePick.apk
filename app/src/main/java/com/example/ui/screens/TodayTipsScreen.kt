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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.example.data.remote.TrackedLeagues
import com.example.domain.WeekDayEntry
import com.example.domain.WeekDayFilter
import com.example.model.BetTip
import com.example.model.MarketType
import com.example.model.OddsFormat
import com.example.model.VipPackageType
import com.example.model.formatOdds
import com.example.ui.MarketFilter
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
    onTierFilterSelected: (TierFilter) -> Unit,
    onWeekDaySelected: (WeekDayFilter?) -> Unit,
    onLeagueSelected: (String?) -> Unit,
    onRefresh: () -> Unit,
    onTipClick: (BetTip) -> Unit,
    onSelectCardMarket: (String, MarketType) -> Unit,
    onOpenCustomerCare: () -> Unit,
    onOpenVipPackage: (VipPackageType?) -> Unit,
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
                        text = "Analyzing Monday–Sunday Slate...",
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
                                onClick = { onTipClick(banker) }
                            )
                        }
                    }

                    item(key = "vip_packages_strip") {
                        VipPackagesStripCard(
                            state = state,
                            onOpenVipPackage = onOpenVipPackage
                        )
                    }

                    item(key = "league_filters") {
                        LeagueFilterRow(
                            selectedLeagueCode = state.selectedLeagueCode,
                            leagueCounts = state.leagueCounts,
                            onLeagueSelected = onLeagueSelected
                        )
                    }

                    item(key = "weekday_filters") {
                        WeekDayFilterRow(
                            weekDays = state.weekDays,
                            weekDayCounts = state.weekDayCounts,
                            selectedWeekDay = state.selectedWeekDay,
                            onWeekDaySelected = onWeekDaySelected
                        )
                    }

                    item(key = "market_filters") {
                        MarketFilterRow(
                            selectedMarket = state.marketFilter,
                            onMarketSelected = onMarketFilterSelected
                        )
                    }

                    item(key = "tier_filters") {
                        TierFilterBar(
                            selectedTier = state.tierFilter,
                            onTierSelected = onTierFilterSelected
                        )
                    }

                    item(key = "section_header") {
                        val selectedDayEntry = state.selectedWeekDay?.let { target ->
                            state.weekDays.firstOrNull { it.day == target }
                        }
                        val leagueName = state.selectedLeagueCode?.let { code ->
                            TrackedLeagues.all.firstOrNull { it.leagueCode == code }?.displayName?.uppercase()
                        }
                        val dayPart = if (selectedDayEntry != null) {
                            "${selectedDayEntry.day.fullLabel.uppercase()} (${selectedDayEntry.shortDateLabel.uppercase()})"
                        } else {
                            "MONDAY – SUNDAY TIPS"
                        }
                        val headerText = if (leagueName != null) {
                            "$leagueName · $dayPart (${state.filteredTips.size})"
                        } else {
                            "$dayPart (${state.filteredTips.size})"
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }

                    if (state.filteredTips.isEmpty()) {
                        item(key = "empty_filtered") {
                            EmptySlateCard(
                                onResetFilters = {
                                    onLeagueSelected(null)
                                    onWeekDaySelected(null)
                                    onMarketFilterSelected(MarketFilter.ALL)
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
                                onCardClick = { onTipClick(tip) },
                                onMarketTileClick = { market -> onSelectCardMarket(tip.id, market) }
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
    onClick: () -> Unit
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

                Column {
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
private fun WeekDayFilterRow(
    weekDays: List<WeekDayEntry>,
    weekDayCounts: Map<WeekDayFilter, Int>,
    selectedWeekDay: WeekDayFilter?,
    onWeekDaySelected: (WeekDayFilter?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allSelected = selectedWeekDay == null
        FilterChip(
            selected = allSelected,
            onClick = { onWeekDaySelected(null) },
            modifier = Modifier.testTag("filter_weekday_all"),
            label = { Text("Mon–Sun") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldContainer,
                selectedLabelColor = GoldBright,
                containerColor = TurfCard,
                labelColor = MutedSlate
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = allSelected,
                borderColor = TurfOutline,
                selectedBorderColor = GoldBright
            )
        )

        weekDays.forEach { entry ->
            val selected = entry.day == selectedWeekDay
            val count = weekDayCounts[entry.day] ?: 0
            val labelText = when {
                entry.isToday && count > 0 -> "${entry.day.shortLabel} · Today ($count)"
                entry.isToday -> "${entry.day.shortLabel} · Today"
                count > 0 -> "${entry.day.shortLabel} ($count)"
                else -> entry.day.shortLabel
            }
            FilterChip(
                selected = selected,
                onClick = { onWeekDaySelected(entry.day) },
                modifier = Modifier.testTag("filter_weekday_${entry.day.name.lowercase()}"),
                label = { Text(labelText) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldBright,
                    containerColor = TurfCard,
                    labelColor = if (entry.isToday) IceText else MutedSlate
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = if (entry.isToday) EmeraldBright.copy(alpha = 0.4f) else TurfOutline,
                    selectedBorderColor = EmeraldBright
                )
            )
        }
    }
}

@Composable
private fun LeagueFilterRow(
    selectedLeagueCode: String?,
    leagueCounts: Map<String, Int>,
    onLeagueSelected: (String?) -> Unit
) {
    val orderedLeagues = TrackedLeagues.all.sortedWith(
        compareByDescending<com.example.data.remote.TrackedLeague> { (leagueCounts[it.leagueCode] ?: 0) > 0 }
            .thenByDescending { leagueCounts[it.leagueCode] ?: 0 }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allSelected = selectedLeagueCode == null
        val totalCount = leagueCounts.values.sum()
        FilterChip(
            selected = allSelected,
            onClick = { onLeagueSelected(null) },
            modifier = Modifier.testTag("filter_league_all"),
            label = { Text(if (totalCount > 0) "All Leagues ($totalCount)" else "All Leagues") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldContainer,
                selectedLabelColor = GoldBright,
                containerColor = TurfCard,
                labelColor = MutedSlate
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = allSelected,
                borderColor = TurfOutline,
                selectedBorderColor = GoldBright
            )
        )

        orderedLeagues.forEach { league ->
            val selected = selectedLeagueCode == league.leagueCode
            val count = leagueCounts[league.leagueCode] ?: 0
            val labelText = if (count > 0) "${league.displayName} ($count)" else league.displayName
            FilterChip(
                selected = selected,
                onClick = { onLeagueSelected(league.leagueCode) },
                modifier = Modifier.testTag("filter_league_${league.leagueCode.replace('.', '_')}"),
                label = { Text(labelText) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldBright,
                    containerColor = TurfCard,
                    labelColor = if (count > 0) IceText else MutedSlate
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
private fun TierFilterBar(
    selectedTier: TierFilter,
    onTierSelected: (TierFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
private fun VipPackagesStripCard(
    state: SurePickUiState,
    onOpenVipPackage: (VipPackageType?) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_vip_packages_card")
            .clip(RoundedCornerShape(14.dp))
            .clickable { onOpenVipPackage(null) },
        shape = RoundedCornerShape(14.dp),
        color = TurfCard,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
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
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "VIP PACKAGES",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Open VIP >",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VipPackageType.entries.forEach { pkgType ->
                    val activeTicket = if (pkgType == VipPackageType.PENDING) {
                        state.pendingVipPackage
                    } else {
                        state.activeVipPackages.firstOrNull { it.packageType == pkgType }
                    }
                    val subtitle = when {
                        pkgType == VipPackageType.PENDING -> {
                            val count = activeTicket?.pendingLegsCount ?: 0
                            "$count Tips"
                        }
                        activeTicket != null && activeTicket.legs.isNotEmpty() -> {
                            "${activeTicket.legs.size}L · ${activeTicket.combinedOdds.formatOdds(state.oddsFormat)}x"
                        }
                        else -> pkgType.shortCode
                    }
                    val pillColor = if (
                        pkgType == VipPackageType.PENDING ||
                        pkgType == VipPackageType.ODD_10_PLUS ||
                        pkgType == VipPackageType.OMEGA_30_PLUS
                    ) {
                        GoldBright
                    } else {
                        EmeraldBright
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenVipPackage(pkgType) }
                            .testTag("today_vip_pill_${pkgType.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = TurfCardElevated,
                        border = BorderStroke(1.dp, TurfOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = pkgType.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate,
                                maxLines = 1
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = pillColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

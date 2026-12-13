package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BetTip
import com.example.model.MarketType
import com.example.model.OddsFormat
import com.example.model.SportType
import com.example.model.formatOdds
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomMatchSheet(
    latestCustomTip: BetTip?,
    oddsFormat: OddsFormat,
    isInSlip: (String, MarketType) -> Boolean,
    onDismiss: () -> Unit,
    onAnalyze: (
        homeTeam: String,
        awayTeam: String,
        sport: SportType,
        homeWins: Int,
        homeDraws: Int,
        homeLosses: Int,
        awayWins: Int,
        awayDraws: Int,
        awayLosses: Int
    ) -> Unit,
    onToggleSlip: (BetTip, MarketType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var homeName by remember { mutableStateOf("") }
    var awayName by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf(SportType.SOCCER) }
    var homeWins by remember { mutableIntStateOf(10) }
    var homeDraws by remember { mutableIntStateOf(3) }
    var homeLosses by remember { mutableIntStateOf(2) }
    var awayWins by remember { mutableIntStateOf(5) }
    var awayDraws by remember { mutableIntStateOf(4) }
    var awayLosses by remember { mutableIntStateOf(6) }
    var selectedCustomMarket by remember(latestCustomTip?.id) {
        mutableStateOf(latestCustomTip?.primaryMarketType ?: MarketType.ONE_X_TWO)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TurfCard,
        contentColor = IceText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Custom Match Analysis",
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceText
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Generate 1X2, Overs, GG/NG, and Correct Score (C/S) predictions with odds for any matchup.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportType.entries.forEach { option ->
                    val selected = sport == option
                    FilterChip(
                        selected = selected,
                        onClick = { sport = option },
                        modifier = Modifier.testTag("custom_sport_${option.name.lowercase()}"),
                        label = { Text(option.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright,
                            containerColor = TurfCardElevated,
                            labelColor = MutedSlate
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = homeName,
                    onValueChange = { homeName = it },
                    label = { Text("Home Team") },
                    placeholder = { Text("e.g. Arsenal") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_home_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldBright,
                        unfocusedBorderColor = TurfOutline,
                        focusedTextColor = IceText,
                        unfocusedTextColor = IceText
                    )
                )
                OutlinedTextField(
                    value = awayName,
                    onValueChange = { awayName = it },
                    label = { Text("Away Team") },
                    placeholder = { Text("e.g. Chelsea") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_away_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldBright,
                        unfocusedBorderColor = TurfOutline,
                        focusedTextColor = IceText,
                        unfocusedTextColor = IceText
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RecordStepperCard(
                    title = "Home Form (W-D-L)",
                    wins = homeWins,
                    draws = homeDraws,
                    losses = homeLosses,
                    showDraws = sport == SportType.SOCCER,
                    onWinsChange = { homeWins = it },
                    onDrawsChange = { homeDraws = it },
                    onLossesChange = { homeLosses = it },
                    modifier = Modifier.weight(1f)
                )
                RecordStepperCard(
                    title = "Away Form (W-D-L)",
                    wins = awayWins,
                    draws = awayDraws,
                    losses = awayLosses,
                    showDraws = sport == SportType.SOCCER,
                    onWinsChange = { awayWins = it },
                    onDrawsChange = { awayDraws = it },
                    onLossesChange = { awayLosses = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    onAnalyze(
                        homeName.ifBlank { "Home FC" },
                        awayName.ifBlank { "Away FC" },
                        sport,
                        homeWins,
                        if (sport == SportType.SOCCER) homeDraws else 0,
                        homeLosses,
                        awayWins,
                        if (sport == SportType.SOCCER) awayDraws else 0,
                        awayLosses
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_custom_analysis_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBright,
                    contentColor = TurfMidnight
                )
            ) {
                Text("Generate 4-Market Predictions")
            }

            latestCustomTip?.let { tip ->
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TurfCardElevated,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${tip.homeTeam} vs ${tip.awayTeam}",
                            style = MaterialTheme.typography.titleMedium,
                            color = IceText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ProbabilitySplitBar(
                            homeProb = tip.homeWinProb,
                            drawProb = tip.drawProb,
                            awayProb = tip.awayWinProb,
                            homeAbbr = tip.homeAbbr,
                            awayAbbr = tip.awayAbbr
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        MarketTilesGrid(
                            tip = tip,
                            selectedMarket = selectedCustomMarket,
                            oddsFormat = oddsFormat,
                            isInSlip = { market -> isInSlip(tip.id, market) },
                            onMarketTileClick = { market -> selectedCustomMarket = market },
                            testTagPrefix = "custom_tile"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val activePick = tip.pickFor(selectedCustomMarket)
                        val activeInSlip = isInSlip(tip.id, selectedCustomMarket)
                        if (activeInSlip) {
                            OutlinedButton(
                                onClick = { onToggleSlip(tip, selectedCustomMarket) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_add_slip_button"),
                                border = BorderStroke(1.dp, EmeraldBright),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldBright)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("In Slip · ${activePick.label} (${activePick.decimalOdds.formatOdds(oddsFormat)})")
                            }
                        } else {
                            Button(
                                onClick = { onToggleSlip(tip, selectedCustomMarket) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_add_slip_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = TurfMidnight
                                )
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add ${selectedCustomMarket.shortLabel}: ${activePick.label} (${activePick.decimalOdds.formatOdds(oddsFormat)})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordStepperCard(
    title: String,
    wins: Int,
    draws: Int,
    losses: Int,
    showDraws: Boolean,
    onWinsChange: (Int) -> Unit,
    onDrawsChange: (Int) -> Unit,
    onLossesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(6.dp))
            StepperRow("W", wins) { onWinsChange(it) }
            if (showDraws) {
                StepperRow("D", draws) { onDrawsChange(it) }
            }
            StepperRow("L", losses) { onLossesChange(it) }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedSlate)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onValueChange((value - 1).coerceAtLeast(0)) },
                modifier = Modifier.size(32.dp)
            ) {
                Text("-", color = IceText, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldBright
            )
            IconButton(
                onClick = { onValueChange((value + 1).coerceAtMost(50)) },
                modifier = Modifier.size(32.dp)
            ) {
                Text("+", color = IceText, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

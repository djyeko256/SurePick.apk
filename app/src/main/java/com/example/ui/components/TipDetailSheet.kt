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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BetTip
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.formatOdds
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipDetailSheet(
    tip: BetTip,
    initialMarket: MarketType,
    oddsFormat: OddsFormat,
    isInSlip: (MarketType) -> Boolean,
    onDismiss: () -> Unit,
    onToggleSlip: (MarketType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMarket by remember(tip.id, initialMarket) { mutableStateOf(initialMarket) }
    val activePick = tip.pickFor(selectedMarket)
    val activeInSlip = isInSlip(selectedMarket)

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tip.leagueName} · ${tip.kickoffDisplay}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
                ConfidenceBadge(tier = tip.tier, confidencePct = activePick.confidencePct)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    TeamCrest(logoUrl = tip.homeLogo, abbreviation = tip.homeAbbr, size = 48.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tip.homeTeam,
                        style = MaterialTheme.typography.titleMedium,
                        color = IceText
                    )
                    Text(
                        text = "Home · ${tip.homeRecord}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }

                Text(
                    text = if (tip.homeScore != null && tip.awayScore != null) {
                        "${tip.homeScore} : ${tip.awayScore}"
                    } else {
                        "VS"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = EmeraldBright,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    TeamCrest(logoUrl = tip.awayLogo, abbreviation = tip.awayAbbr, size = 48.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tip.awayTeam,
                        style = MaterialTheme.typography.titleMedium,
                        color = IceText
                    )
                    Text(
                        text = "Away · ${tip.awayRecord}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "TAP ANY MARKET TILE TO SELECT OR ADD TO SLIP",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(8.dp))

            MarketTilesGrid(
                tip = tip,
                selectedMarket = selectedMarket,
                oddsFormat = oddsFormat,
                isInSlip = isInSlip,
                onMarketTileClick = { market -> selectedMarket = market },
                testTagPrefix = "detail_tile"
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TurfCardElevated,
                border = BorderStroke(1.dp, TurfOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "WIN PROBABILITY SPLIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ProbabilitySplitBar(
                        homeProb = tip.homeWinProb,
                        drawProb = tip.drawProb,
                        awayProb = tip.awayWinProb,
                        homeAbbr = tip.homeAbbr,
                        awayAbbr = tip.awayAbbr
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Analytics,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "STATISTICAL EDGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tip.rationale,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tip.venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (tip.status != MatchStatus.FINISHED) {
                val ctaLabel = "${selectedMarket.shortLabel}: ${activePick.label} (${activePick.decimalOdds.formatOdds(oddsFormat)})"
                if (activeInSlip) {
                    OutlinedButton(
                        onClick = { onToggleSlip(selectedMarket) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("detail_toggle_slip_button"),
                        border = BorderStroke(1.dp, EmeraldBright),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldBright)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Remove $ctaLabel")
                    }
                } else {
                    Button(
                        onClick = { onToggleSlip(selectedMarket) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("detail_toggle_slip_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBright,
                            contentColor = TurfMidnight
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Add $ctaLabel")
                    }
                }
            }
        }
    }
}

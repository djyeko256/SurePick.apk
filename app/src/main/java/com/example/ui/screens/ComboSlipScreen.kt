package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiComboRecord
import com.example.model.formatOdds
import com.example.ui.SurePickUiState
import com.example.ui.components.TeamCrest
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
import kotlin.math.roundToInt

@Composable
fun ComboSlipScreen(
    state: SurePickUiState,
    onLoadSafeDouble: () -> Unit,
    onLoadAiCombo: (AiComboRecord) -> Unit,
    onRemoveSlipItem: (String) -> Unit,
    onClearSlip: () -> Unit,
    onStakeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val combinedOdds = if (state.slipItems.isEmpty()) {
        1.0
    } else {
        state.slipItems.fold(1.0) { acc, item -> acc * item.decimalOdds }
    }
    val combinedConfidence = if (state.slipItems.isEmpty()) {
        0
    } else {
        val prob = state.slipItems.fold(1.0) { acc, item -> acc * (item.confidencePct / 100.0) }
        (prob * 100.0).roundToInt().coerceIn(1, 95)
    }
    val stake = state.stakeInput.toDoubleOrNull() ?: 0.0
    val potentialReturn = stake * combinedOdds
    val netProfit = (potentialReturn - stake).coerceAtLeast(0.0)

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
            if (state.safeDoublePicks.size >= 2) {
                item(key = "safe_double_banner") {
                    val activeMarket = state.marketFilter.marketType
                    val picks = state.safeDoublePicks.map { tip ->
                        val market = activeMarket ?: tip.primaryMarketType
                        tip to tip.pickFor(market)
                    }
                    val doubleOdds = picks.fold(1.0) { acc, (_, p) -> acc * p.decimalOdds }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = GoldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                                        text = "DAILY SAFE 2-FOLD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Top 2 Picks · Combined ${doubleOdds.formatOdds(state.oddsFormat)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceText
                                )
                                Text(
                                    text = picks.joinToString(" + ") { (t, p) -> "${t.homeAbbr}: ${p.label}" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = onLoadSafeDouble,
                                modifier = Modifier.testTag("load_safe_double_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = TurfMidnight
                                )
                            ) {
                                Text("Load")
                            }
                        }
                    }
                }
            }

            val quickAiCombos = listOfNotNull(
                state.todayOdd5Combo,
                state.todayOdd510Combo,
                state.todayOdd10Combo
            ).filter { it.legs.isNotEmpty() }

            if (quickAiCombos.isNotEmpty()) {
                item(key = "quick_5_10_presets") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAiCombos.forEach { combo ->
                            OutlinedButton(
                                onClick = { onLoadAiCombo(combo) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slip_load_${combo.tier.name.lowercase()}"),
                                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${combo.tier.label} (${combo.combinedOdds.formatOdds(state.oddsFormat)}x)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (state.slipItems.isEmpty()) {
                item(key = "empty_slip") {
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
                            Image(
                                painter = painterResource(id = R.drawable.img_matchday_empty_1797077916221),
                                contentDescription = "Empty combo slip illustration",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Your Combo Slip Is Empty",
                                style = MaterialTheme.typography.titleLarge,
                                color = IceText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap any 1X2, Overs, GG/NG, or C/S market tile on Today's Slate and add it to your slip.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item(key = "slip_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACTIVE SLIP (${state.slipItems.size} ${if (state.slipItems.size == 1) "PICK" else "PICKS"})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                        OutlinedButton(
                            onClick = onClearSlip,
                            modifier = Modifier.testTag("clear_slip_button"),
                            border = BorderStroke(1.dp, CoralLoss.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralLoss)
                        ) {
                            Text(stringResource(R.string.clear_slip))
                        }
                    }
                }

                items(state.slipItems, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = TurfCard,
                        border = BorderStroke(1.dp, TurfOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamCrest(logoUrl = item.homeLogo, abbreviation = item.homeAbbr, size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = EmeraldContainer
                                    ) {
                                        Text(
                                            text = item.marketType.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldBright,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${item.homeTeam} vs ${item.awayTeam}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IceText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${item.marketLabel} · ${item.confidencePct}% conf",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldBright
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.decimalOdds.formatOdds(state.oddsFormat),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceText
                            )
                            IconButton(
                                onClick = { onRemoveSlipItem(item.id) },
                                modifier = Modifier.testTag("remove_slip_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove ${item.homeTeam} pick",
                                    tint = MutedSlate
                                )
                            }
                        }
                    }
                }

                item(key = "calculator") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = TurfCardElevated,
                        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "STAKE & RETURN CALCULATOR",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldBright
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = state.stakeInput,
                                onValueChange = onStakeChange,
                                label = { Text("Stake Amount ($)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stake_input_field"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldBright,
                                    unfocusedBorderColor = TurfOutline,
                                    focusedTextColor = IceText,
                                    unfocusedTextColor = IceText,
                                    focusedLabelColor = EmeraldBright,
                                    unfocusedLabelColor = MutedSlate
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("10", "25", "50", "100").forEach { preset ->
                                    val selected = state.stakeInput == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onStakeChange(preset) },
                                        label = { Text("$$preset") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldBright,
                                            containerColor = TurfCard,
                                            labelColor = MutedSlate
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = TurfOutline)
                            Spacer(modifier = Modifier.height(14.dp))

                            SummaryRow(
                                label = "Combined Odds",
                                value = combinedOdds.formatOdds(state.oddsFormat),
                                valueColor = IceText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryRow(
                                label = "Joint Hit Probability",
                                value = "$combinedConfidence%",
                                valueColor = GoldBright
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryRow(
                                label = "Est. Net Profit",
                                value = String.format(Locale.US, "+$%.2f", netProfit),
                                valueColor = EmeraldBright
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Projected Payout",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceText
                                )
                                Text(
                                    text = String.format(Locale.US, "$%.2f", potentialReturn),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}

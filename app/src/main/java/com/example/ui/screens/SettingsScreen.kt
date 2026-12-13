package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.OddsFormat
import com.example.ui.MarketFilter
import com.example.ui.SportFilter
import com.example.ui.SurePickUiState
import com.example.ui.components.CUSTOMER_CARE_DISPLAY_NUMBER
import com.example.ui.components.copyCustomerCareNumber
import com.example.ui.components.dialCustomerCareNumber
import com.example.ui.components.openCustomerCareWhatsApp
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

private val STAKE_PRESETS = listOf("10", "20", "50", "100")

@Composable
fun SettingsScreen(
    state: SurePickUiState,
    onOddsFormatSelected: (OddsFormat) -> Unit,
    onStakeChange: (String) -> Unit,
    onDefaultMarketSelected: (MarketFilter) -> Unit,
    onDefaultSportSelected: (SportFilter) -> Unit,
    onRefreshSlate: () -> Unit,
    onClearCacheAndResync: () -> Unit,
    onClearSlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var supportFeedback by remember { mutableStateOf<String?>(null) }
    val copiedText = stringResource(R.string.customer_care_copied)
    val noWhatsAppText = stringResource(R.string.customer_care_no_whatsapp)
    val noDialerText = stringResource(R.string.customer_care_no_dialer)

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
            item(key = "settings_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = TurfCard,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = IceText
                            )
                            Text(
                                text = "Customize odds, default market focus, cache, and support.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }
            }

            item(key = "prefs_section") {
                SectionLabel(text = stringResource(R.string.settings_prefs_header))
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = TurfCard,
                    border = BorderStroke(1.dp, TurfOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Odds Format",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OddsFormat.entries.forEach { format ->
                                    val selected = state.oddsFormat == format
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onOddsFormatSelected(format) },
                                        modifier = Modifier.testTag("settings_odds_${format.name.lowercase()}"),
                                        label = {
                                            Text(
                                                if (format == OddsFormat.DECIMAL) {
                                                    stringResource(R.string.odds_format_decimal)
                                                } else {
                                                    stringResource(R.string.odds_format_american)
                                                }
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldBright,
                                            containerColor = TurfCardElevated,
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

                        HorizontalDivider(color = TurfOutline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default Stake Unit",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceText
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                STAKE_PRESETS.forEach { preset ->
                                    val selected = state.stakeInput == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onStakeChange(preset) },
                                        modifier = Modifier.testTag("settings_stake_preset_$preset"),
                                        label = { Text("$$preset") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldBright,
                                            containerColor = TurfCardElevated,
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
                            OutlinedTextField(
                                value = state.stakeInput,
                                onValueChange = onStakeChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_stake_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                prefix = { Text("$", color = EmeraldBright) },
                                label = { Text("Custom Stake Unit") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldBright,
                                    unfocusedBorderColor = TurfOutline,
                                    focusedTextColor = IceText,
                                    unfocusedTextColor = IceText,
                                    focusedLabelColor = EmeraldBright,
                                    unfocusedLabelColor = MutedSlate
                                )
                            )
                        }

                        HorizontalDivider(color = TurfOutline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default Market Focus",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceText
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MarketFilter.entries.forEach { market ->
                                    val selected = state.defaultMarket == market
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onDefaultMarketSelected(market) },
                                        modifier = Modifier.testTag("settings_market_${market.name.lowercase()}"),
                                        label = { Text(market.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldBright,
                                            containerColor = TurfCardElevated,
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

                        HorizontalDivider(color = TurfOutline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default Sport Filter",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceText
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SportFilter.entries.forEach { sport ->
                                    val selected = state.defaultSport == sport
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onDefaultSportSelected(sport) },
                                        modifier = Modifier.testTag("settings_sport_${sport.name.lowercase()}"),
                                        label = { Text(sport.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldBright,
                                            containerColor = TurfCardElevated,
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
                    }
                }
            }

            item(key = "storage_section") {
                SectionLabel(text = stringResource(R.string.settings_storage_header))
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = TurfCard,
                    border = BorderStroke(1.dp, TurfOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CacheCountItem(label = "Upcoming", value = state.upcomingTips.size.toString())
                            CacheCountItem(label = "Settled", value = state.finishedTips.size.toString())
                            CacheCountItem(label = "In Slip", value = state.slipItems.size.toString())
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRefreshSlate,
                                enabled = !state.isRefreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_refresh_slate_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = TurfMidnight
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isRefreshing) "Syncing..." else "Sync Slate")
                            }

                            OutlinedButton(
                                onClick = onClearCacheAndResync,
                                enabled = !state.isRefreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_reset_cache_button"),
                                border = BorderStroke(1.dp, TurfOutline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    tint = IceText,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset Cache", color = IceText)
                            }
                        }

                        if (state.slipItems.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearSlip,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_slip_button"),
                                border = BorderStroke(1.dp, CoralLoss.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "Clear Active Combo Slip (${state.slipItems.size})",
                                    color = CoralLoss
                                )
                            }
                        }
                    }
                }
            }

            item(key = "support_section") {
                SectionLabel(text = stringResource(R.string.settings_support_header))
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = TurfCard,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SupportAgent,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.customer_care_whatsapp_label),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IceText
                                    )
                                    Text(
                                        text = CUSTOMER_CARE_DISPLAY_NUMBER,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldBright,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("settings_whatsapp_number")
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    copyCustomerCareNumber(context)
                                    supportFeedback = copiedText
                                },
                                modifier = Modifier.testTag("settings_copy_whatsapp_button")
                            ) {
                                Icon(
                                    imageVector = if (supportFeedback == copiedText) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.customer_care_copy),
                                    tint = EmeraldBright
                                )
                            }
                        }

                        supportFeedback?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldBright
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val opened = openCustomerCareWhatsApp(context)
                                    if (!opened) supportFeedback = noWhatsAppText
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_whatsapp_chat_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = TurfMidnight
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp")
                            }

                            OutlinedButton(
                                onClick = {
                                    val opened = dialCustomerCareNumber(context)
                                    if (!opened) supportFeedback = noDialerText
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_call_support_button"),
                                border = BorderStroke(1.dp, TurfOutline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = null,
                                    tint = IceText,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call", color = IceText)
                            }
                        }
                    }
                }
            }

            item(key = "about_section") {
                SectionLabel(text = stringResource(R.string.settings_about_header))
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = TurfCardElevated.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, TurfOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("App Version", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodySmall, color = IceText)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tracked Slate", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            Text("8 Core Leagues", style = MaterialTheme.typography.bodySmall, color = IceText)
                        }
                        HorizontalDivider(color = TurfOutline)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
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
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MutedSlate
    )
}

@Composable
private fun CacheCountItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = EmeraldBright,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate
        )
    }
}

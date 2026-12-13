package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.BetTip
import com.example.model.ConfidenceTier
import com.example.model.MarketPick
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.SportType
import com.example.model.formatOdds
import com.example.ui.theme.BankerGold
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.LimeContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PitchLime
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

@Composable
fun TeamCrest(
    logoUrl: String?,
    abbreviation: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = abbreviation.take(3),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                fontWeight = FontWeight.Bold
            )
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = "$abbreviation team logo",
                    modifier = Modifier
                        .size(size - 6.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun ConfidenceBadge(
    tier: ConfidenceTier,
    confidencePct: Int,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tier) {
        ConfidenceTier.BANKER -> GoldContainer to GoldBright
        ConfidenceTier.HIGH -> EmeraldContainer to EmeraldBright
        ConfidenceTier.VALUE -> LimeContainer to PitchLime
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (tier == ConfidenceTier.BANKER) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = "${tier.label} · $confidencePct%",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProbabilitySplitBar(
    homeProb: Int,
    drawProb: Int,
    awayProb: Int,
    homeAbbr: String,
    awayAbbr: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$homeAbbr $homeProb%",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldBright
            )
            if (drawProb > 0) {
                Text(
                    text = "DRAW $drawProb%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }
            Text(
                text = "$awayAbbr $awayProb%",
                style = MaterialTheme.typography.labelSmall,
                color = BankerGold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(TurfCardElevated),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(homeProb.coerceAtLeast(1).toFloat())
                    .fillMaxHeight()
                    .background(ElectricEmerald)
            )
            if (drawProb > 0) {
                Box(
                    modifier = Modifier
                        .weight(drawProb.coerceAtLeast(1).toFloat())
                        .fillMaxHeight()
                        .background(MutedSlate.copy(alpha = 0.6f))
                )
            }
            Box(
                modifier = Modifier
                    .weight(awayProb.coerceAtLeast(1).toFloat())
                    .fillMaxHeight()
                    .background(BankerGold)
            )
        }
    }
}

@Composable
fun MarketTile(
    pick: MarketPick,
    oddsFormat: OddsFormat,
    isSelected: Boolean,
    isInSlip: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "tile"
) {
    val accent = when (pick.marketType) {
        MarketType.ONE_X_TWO -> EmeraldBright
        MarketType.OVERS -> PitchLime
        MarketType.GG_NG -> GoldBright
        MarketType.CORRECT_SCORE -> Color(0xFF38BDF8)
    }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) accent.copy(alpha = 0.14f) else TurfCardElevated.copy(alpha = 0.72f),
        label = "tileBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else TurfOutline,
        label = "tileBorder"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("${testTagPrefix}_${pick.marketType.name.lowercase()}")
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pick.marketType.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isInSlip) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "In slip",
                            tint = EmeraldBright,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = "${pick.confidencePct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = pick.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = IceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = pick.decimalOdds.formatOdds(oddsFormat),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MarketTilesGrid(
    tip: BetTip,
    selectedMarket: MarketType,
    oddsFormat: OddsFormat,
    isInSlip: (MarketType) -> Boolean,
    onMarketTileClick: (MarketType) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "tile_${tip.id}"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MarketTile(
                pick = tip.oneXTwo,
                oddsFormat = oddsFormat,
                isSelected = selectedMarket == MarketType.ONE_X_TWO,
                isInSlip = isInSlip(MarketType.ONE_X_TWO),
                onClick = { onMarketTileClick(MarketType.ONE_X_TWO) },
                modifier = Modifier.weight(1f),
                testTagPrefix = testTagPrefix
            )
            MarketTile(
                pick = tip.overs,
                oddsFormat = oddsFormat,
                isSelected = selectedMarket == MarketType.OVERS,
                isInSlip = isInSlip(MarketType.OVERS),
                onClick = { onMarketTileClick(MarketType.OVERS) },
                modifier = Modifier.weight(1f),
                testTagPrefix = testTagPrefix
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MarketTile(
                pick = tip.ggNg,
                oddsFormat = oddsFormat,
                isSelected = selectedMarket == MarketType.GG_NG,
                isInSlip = isInSlip(MarketType.GG_NG),
                onClick = { onMarketTileClick(MarketType.GG_NG) },
                modifier = Modifier.weight(1f),
                testTagPrefix = testTagPrefix
            )
            MarketTile(
                pick = tip.correctScore,
                oddsFormat = oddsFormat,
                isSelected = selectedMarket == MarketType.CORRECT_SCORE,
                isInSlip = isInSlip(MarketType.CORRECT_SCORE),
                onClick = { onMarketTileClick(MarketType.CORRECT_SCORE) },
                modifier = Modifier.weight(1f),
                testTagPrefix = testTagPrefix
            )
        }
    }
}

@Composable
fun BetTipCard(
    tip: BetTip,
    selectedMarket: MarketType,
    oddsFormat: OddsFormat,
    isInSlip: (MarketType) -> Boolean,
    onCardClick: () -> Unit,
    onMarketTileClick: (MarketType) -> Unit,
    onToggleSlip: (MarketType) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePick = tip.pickFor(selectedMarket)
    val activeInSlip = isInSlip(selectedMarket)

    val slipBg by animateColorAsState(
        targetValue = if (activeInSlip) EmeraldBright else TurfCardElevated,
        label = "slipBg"
    )
    val slipFg by animateColorAsState(
        targetValue = if (activeInSlip) TurfMidnight else IceText,
        label = "slipFg"
    )

    val cardTier = when {
        activePick.confidencePct >= 84 -> ConfidenceTier.BANKER
        activePick.confidencePct >= 75 -> ConfidenceTier.HIGH
        else -> ConfidenceTier.VALUE
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tip_card_${tip.id}")
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onCardClick),
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (tip.isCustom) {
                EmeraldBright.copy(alpha = 0.45f)
            } else if (cardTier == ConfidenceTier.BANKER) {
                GoldBright.copy(alpha = 0.35f)
            } else {
                TurfOutline
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            tip.isCustom -> Icons.Filled.Tune
                            tip.sport == SportType.SOCCER -> Icons.Filled.SportsSoccer
                            else -> Icons.Filled.SportsBasketball
                        },
                        contentDescription = tip.sport.displayName,
                        tint = EmeraldBright,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tip.leagueName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                    if (tip.status == MatchStatus.LIVE) {
                        Text(
                            text = "LIVE ${tip.clockDisplay.orEmpty()}".trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralLoss,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = tip.kickoffDisplay,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                ConfidenceBadge(tier = cardTier, confidencePct = activePick.confidencePct)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TeamColumn(
                    name = tip.homeTeam,
                    abbr = tip.homeAbbr,
                    logo = tip.homeLogo,
                    record = "H · ${tip.homeRecord}",
                    modifier = Modifier.weight(1f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    if (tip.status == MatchStatus.LIVE && tip.homeScore != null && tip.awayScore != null) {
                        Text(
                            text = "${tip.homeScore} : ${tip.awayScore}",
                            style = MaterialTheme.typography.titleLarge,
                            color = CoralLoss,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }

                TeamColumn(
                    name = tip.awayTeam,
                    abbr = tip.awayAbbr,
                    logo = tip.awayLogo,
                    record = "A · ${tip.awayRecord}",
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            MarketTilesGrid(
                tip = tip,
                selectedMarket = selectedMarket,
                oddsFormat = oddsFormat,
                isInSlip = isInSlip,
                onMarketTileClick = onMarketTileClick
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedMarket.shortLabel} SELECTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Text(
                        text = "${activePick.label} · ${activePick.decimalOdds.formatOdds(oddsFormat)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_slip_${tip.id}")
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleSlip(selectedMarket) },
                    shape = RoundedCornerShape(10.dp),
                    color = slipBg,
                    border = BorderStroke(1.dp, if (activeInSlip) EmeraldBright else TurfOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (activeInSlip) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = if (activeInSlip) "Remove from slip" else "Add to slip",
                            tint = slipFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (activeInSlip) "In Slip" else "Add ${selectedMarket.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = slipFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamColumn(
    name: String,
    abbr: String,
    logo: String?,
    record: String,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (horizontalAlignment == Alignment.End) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        if (horizontalAlignment == Alignment.Start) {
            TeamCrest(logoUrl = logo, abbreviation = abbr)
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(horizontalAlignment = horizontalAlignment) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = IceText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = record,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1
            )
        }
        if (horizontalAlignment == Alignment.End) {
            Spacer(modifier = Modifier.width(10.dp))
            TeamCrest(logoUrl = logo, abbreviation = abbr)
        }
    }
}

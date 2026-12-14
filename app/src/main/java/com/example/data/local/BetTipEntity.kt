package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.BetTip
import com.example.model.ConfidenceTier
import com.example.model.MarketPick
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.SportType
import com.example.model.TipOutcome
import com.example.model.VipPackageLeg
import com.example.model.VipPackageTicket
import com.example.model.VipPackageType

@Entity(tableName = "bet_tips")
data class BetTipEntity(
    @PrimaryKey val id: String,
    val leagueCode: String,
    val leagueName: String,
    val sport: String,
    val homeTeam: String,
    val homeAbbr: String,
    val homeLogo: String?,
    val homeRecord: String,
    val awayTeam: String,
    val awayAbbr: String,
    val awayLogo: String?,
    val awayRecord: String,
    val kickoffIso: String,
    val kickoffDisplay: String,
    val matchDateKey: String,
    val venue: String,
    val oneXTwoLabel: String,
    val oneXTwoCode: String,
    val oneXTwoConf: Int,
    val oneXTwoOdds: Double,
    val oneXTwoOutcome: String,
    val oversLabel: String,
    val oversCode: String,
    val oversConf: Int,
    val oversOdds: Double,
    val oversOutcome: String,
    val ggNgLabel: String,
    val ggNgCode: String,
    val ggNgConf: Int,
    val ggNgOdds: Double,
    val ggNgOutcome: String,
    val csLabel: String,
    val csCode: String,
    val csConf: Int,
    val csOdds: Double,
    val csOutcome: String,
    val primaryMarketType: String,
    val tier: String,
    val rationale: String,
    val homeWinProb: Int,
    val drawProb: Int,
    val awayWinProb: Int,
    val status: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val clockDisplay: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

fun BetTipEntity.toDomain(): BetTip = BetTip(
    id = id,
    leagueCode = leagueCode,
    leagueName = leagueName,
    sport = SportType.entries.firstOrNull { it.name == sport } ?: SportType.SOCCER,
    homeTeam = homeTeam,
    homeAbbr = homeAbbr,
    homeLogo = homeLogo,
    homeRecord = homeRecord,
    awayTeam = awayTeam,
    awayAbbr = awayAbbr,
    awayLogo = awayLogo,
    awayRecord = awayRecord,
    kickoffIso = kickoffIso,
    kickoffDisplay = kickoffDisplay,
    matchDateKey = matchDateKey,
    venue = venue,
    oneXTwo = MarketPick(
        marketType = MarketType.ONE_X_TWO,
        label = oneXTwoLabel,
        code = oneXTwoCode,
        confidencePct = oneXTwoConf,
        decimalOdds = oneXTwoOdds,
        outcome = TipOutcome.entries.firstOrNull { it.name == oneXTwoOutcome } ?: TipOutcome.PENDING
    ),
    overs = MarketPick(
        marketType = MarketType.OVERS,
        label = oversLabel,
        code = oversCode,
        confidencePct = oversConf,
        decimalOdds = oversOdds,
        outcome = TipOutcome.entries.firstOrNull { it.name == oversOutcome } ?: TipOutcome.PENDING
    ),
    ggNg = MarketPick(
        marketType = MarketType.GG_NG,
        label = ggNgLabel,
        code = ggNgCode,
        confidencePct = ggNgConf,
        decimalOdds = ggNgOdds,
        outcome = TipOutcome.entries.firstOrNull { it.name == ggNgOutcome } ?: TipOutcome.PENDING
    ),
    correctScore = MarketPick(
        marketType = MarketType.CORRECT_SCORE,
        label = csLabel,
        code = csCode,
        confidencePct = csConf,
        decimalOdds = csOdds,
        outcome = TipOutcome.entries.firstOrNull { it.name == csOutcome } ?: TipOutcome.PENDING
    ),
    primaryMarketType = MarketType.entries.firstOrNull { it.name == primaryMarketType }
        ?: MarketType.ONE_X_TWO,
    tier = ConfidenceTier.entries.firstOrNull { it.name == tier } ?: ConfidenceTier.HIGH,
    rationale = rationale,
    homeWinProb = homeWinProb,
    drawProb = drawProb,
    awayWinProb = awayWinProb.coerceIn(0, 100),
    status = MatchStatus.entries.firstOrNull { it.name == status } ?: MatchStatus.UPCOMING,
    homeScore = homeScore,
    awayScore = awayScore,
    clockDisplay = clockDisplay
)

fun BetTip.toEntity(): BetTipEntity = BetTipEntity(
    id = id,
    leagueCode = leagueCode,
    leagueName = leagueName,
    sport = sport.name,
    homeTeam = homeTeam,
    homeAbbr = homeAbbr,
    homeLogo = homeLogo,
    homeRecord = homeRecord,
    awayTeam = awayTeam,
    awayAbbr = awayAbbr,
    awayLogo = awayLogo,
    awayRecord = awayRecord,
    kickoffIso = kickoffIso,
    kickoffDisplay = kickoffDisplay,
    matchDateKey = matchDateKey,
    venue = venue,
    oneXTwoLabel = oneXTwo.label,
    oneXTwoCode = oneXTwo.code,
    oneXTwoConf = oneXTwo.confidencePct,
    oneXTwoOdds = oneXTwo.decimalOdds,
    oneXTwoOutcome = oneXTwo.outcome.name,
    oversLabel = overs.label,
    oversCode = overs.code,
    oversConf = overs.confidencePct,
    oversOdds = overs.decimalOdds,
    oversOutcome = overs.outcome.name,
    ggNgLabel = ggNg.label,
    ggNgCode = ggNg.code,
    ggNgConf = ggNg.confidencePct,
    ggNgOdds = ggNg.decimalOdds,
    ggNgOutcome = ggNg.outcome.name,
    csLabel = correctScore.label,
    csCode = correctScore.code,
    csConf = correctScore.confidencePct,
    csOdds = correctScore.decimalOdds,
    csOutcome = correctScore.outcome.name,
    primaryMarketType = primaryMarketType.name,
    tier = tier.name,
    rationale = rationale,
    homeWinProb = homeWinProb,
    drawProb = drawProb,
    awayWinProb = awayWinProb,
    status = status.name,
    homeScore = homeScore,
    awayScore = awayScore,
    clockDisplay = clockDisplay,
    updatedAt = System.currentTimeMillis()
)

@Entity(tableName = "vip_packages")
data class VipPackageEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val dateLabel: String,
    val packageType: String,
    val combinedOdds: Double,
    val avgConfidencePct: Int,
    val legsJson: String,
    val analysisSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

fun VipPackageTicket.toEntity(): VipPackageEntity {
    val array = org.json.JSONArray()
    legs.forEach { leg ->
        val obj = org.json.JSONObject().apply {
            put("tipId", leg.tipId)
            put("leagueName", leg.leagueName)
            put("homeTeam", leg.homeTeam)
            put("homeAbbr", leg.homeAbbr)
            put("homeLogo", leg.homeLogo ?: "")
            put("awayTeam", leg.awayTeam)
            put("kickoffDisplay", leg.kickoffDisplay)
            put("matchStatus", leg.matchStatus.name)
            put("clockDisplay", leg.clockDisplay ?: "")
            put("marketType", leg.marketType.name)
            put("pickLabel", leg.pickLabel)
            put("pickCode", leg.pickCode)
            put("confidencePct", leg.confidencePct)
            put("decimalOdds", leg.decimalOdds)
            put("outcome", leg.outcome.name)
        }
        array.put(obj)
    }
    return VipPackageEntity(
        id = id,
        dateKey = dateKey,
        dateLabel = dateLabel,
        packageType = packageType.name,
        combinedOdds = combinedOdds,
        avgConfidencePct = avgConfidencePct,
        legsJson = array.toString(),
        analysisSummary = analysisSummary,
        createdAt = createdAt
    )
}

fun VipPackageEntity.toDomain(): VipPackageTicket {
    val array = runCatching { org.json.JSONArray(legsJson) }.getOrNull()
    val parsedLegs = if (array == null) {
        emptyList()
    } else {
        (0 until array.length()).mapNotNull { idx ->
            val obj = array.optJSONObject(idx) ?: return@mapNotNull null
            val logoRaw = obj.optString("homeLogo", "")
            val clockRaw = obj.optString("clockDisplay", "")
            VipPackageLeg(
                tipId = obj.optString("tipId"),
                leagueName = obj.optString("leagueName"),
                homeTeam = obj.optString("homeTeam"),
                homeAbbr = obj.optString("homeAbbr"),
                homeLogo = logoRaw.takeIf { it.isNotBlank() },
                awayTeam = obj.optString("awayTeam"),
                kickoffDisplay = obj.optString("kickoffDisplay"),
                matchStatus = MatchStatus.entries.firstOrNull {
                    it.name == obj.optString("matchStatus")
                } ?: MatchStatus.UPCOMING,
                clockDisplay = clockRaw.takeIf { it.isNotBlank() },
                marketType = MarketType.entries.firstOrNull {
                    it.name == obj.optString("marketType")
                } ?: MarketType.ONE_X_TWO,
                pickLabel = obj.optString("pickLabel"),
                pickCode = obj.optString("pickCode"),
                confidencePct = obj.optInt("confidencePct", 75),
                decimalOdds = obj.optDouble("decimalOdds", 1.5),
                outcome = TipOutcome.entries.firstOrNull {
                    it.name == obj.optString("outcome")
                } ?: TipOutcome.PENDING
            )
        }
    }
    return VipPackageTicket(
        id = id,
        dateKey = dateKey,
        dateLabel = dateLabel,
        packageType = VipPackageType.entries.firstOrNull { it.name == packageType }
            ?: VipPackageType.ODD_2_PLUS,
        combinedOdds = combinedOdds,
        avgConfidencePct = avgConfidencePct,
        legs = parsedLegs,
        analysisSummary = analysisSummary,
        createdAt = createdAt
    )
}

package com.example.model

enum class SportType(val displayName: String) {
    SOCCER("Football"),
    BASKETBALL("Basketball")
}

enum class MarketType(val shortLabel: String, val fullLabel: String) {
    ONE_X_TWO("1X2", "1X2 / Result"),
    OVERS("Overs", "Over / Under Goals"),
    GG_NG("GG / NG", "Goal / No Goal"),
    CORRECT_SCORE("C/S", "Correct Score")
}

enum class ConfidenceTier(val label: String) {
    BANKER("BANKER"),
    HIGH("HIGH CONFIDENCE"),
    VALUE("VALUE EDGE")
}

enum class MatchStatus {
    UPCOMING,
    LIVE,
    FINISHED
}

enum class TipOutcome {
    PENDING,
    WON,
    LOST
}

enum class OddsFormat(val label: String) {
    DECIMAL("Decimal"),
    AMERICAN("American")
}

data class MarketPick(
    val marketType: MarketType,
    val label: String,
    val code: String,
    val confidencePct: Int,
    val decimalOdds: Double,
    val outcome: TipOutcome = TipOutcome.PENDING
)

data class BetTip(
    val id: String,
    val leagueCode: String,
    val leagueName: String,
    val sport: SportType,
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
    val oneXTwo: MarketPick,
    val overs: MarketPick,
    val ggNg: MarketPick,
    val correctScore: MarketPick,
    val primaryMarketType: MarketType,
    val tier: ConfidenceTier,
    val rationale: String,
    val homeWinProb: Int,
    val drawProb: Int,
    val awayWinProb: Int,
    val status: MatchStatus,
    val homeScore: Int?,
    val awayScore: Int?,
    val clockDisplay: String?,
    val isCustom: Boolean = false
) {
    val allMarkets: List<MarketPick>
        get() = listOf(oneXTwo, overs, ggNg, correctScore)

    fun pickFor(marketType: MarketType): MarketPick = when (marketType) {
        MarketType.ONE_X_TWO -> oneXTwo
        MarketType.OVERS -> overs
        MarketType.GG_NG -> ggNg
        MarketType.CORRECT_SCORE -> correctScore
    }

    val bestPick: MarketPick
        get() = pickFor(primaryMarketType)
}

data class SlipItem(
    val id: String,
    val tipId: String,
    val leagueName: String,
    val homeTeam: String,
    val homeAbbr: String,
    val homeLogo: String?,
    val awayTeam: String,
    val marketType: MarketType,
    val marketLabel: String,
    val marketCode: String,
    val confidencePct: Int,
    val decimalOdds: Double
)

fun Double.formatOdds(format: OddsFormat): String {
    return when (format) {
        OddsFormat.DECIMAL -> String.format(java.util.Locale.US, "%.2f", this)
        OddsFormat.AMERICAN -> {
            if (this >= 2.0) {
                val american = ((this - 1.0) * 100).toInt()
                "+$american"
            } else {
                val american = (-100.0 / (this - 1.0).coerceAtLeast(0.05)).toInt()
                "$american"
            }
        }
    }
}

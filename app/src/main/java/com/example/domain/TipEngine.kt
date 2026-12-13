package com.example.domain

import com.example.data.remote.EspnCompetitor
import com.example.data.remote.EspnEvent
import com.example.data.remote.TrackedLeague
import com.example.model.BetTip
import com.example.model.ConfidenceTier
import com.example.model.MarketPick
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.SportType
import com.example.model.TipOutcome
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class TeamStrength(
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val winRate: Double,
    val formScore: Double,
    val summaryText: String
)

object TipEngine {

    fun analyzeEvent(
        event: EspnEvent,
        league: TrackedLeague,
        dateKey: String
    ): BetTip? {
        val eventId = event.id ?: return null
        val competition = event.competitions?.firstOrNull() ?: return null
        val competitors = competition.competitors ?: return null
        val home = competitors.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
            ?: competitors.getOrNull(0) ?: return null
        val away = competitors.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }
            ?: competitors.getOrNull(1) ?: return null

        val sportType = if (league.sportPath == "basketball") SportType.BASKETBALL else SportType.SOCCER

        val homeName = home.team?.shortDisplayName ?: home.team?.displayName ?: "Home"
        val awayName = away.team?.shortDisplayName ?: away.team?.displayName ?: "Away"
        val homeAbbr = home.team?.abbreviation ?: homeName.take(3).uppercase(Locale.US)
        val awayAbbr = away.team?.abbreviation ?: awayName.take(3).uppercase(Locale.US)

        val homeStrength = parseTeamStrength(home)
        val awayStrength = parseTeamStrength(away)

        val statusType = event.status?.type
        val status = when {
            statusType?.completed == true || statusType?.state == "post" -> MatchStatus.FINISHED
            statusType?.state == "in" -> MatchStatus.LIVE
            else -> MatchStatus.UPCOMING
        }

        val homeScore = home.score?.toIntOrNull()
        val awayScore = away.score?.toIntOrNull()
        val kickoffIso = event.date.orEmpty()
        val kickoffDisplay = formatKickoffTime(kickoffIso, status, statusType?.shortDetail)

        return buildMatchTip(
            id = "${league.leagueCode}_$eventId",
            leagueCode = league.leagueCode,
            leagueName = league.displayName,
            sport = sportType,
            homeName = homeName,
            homeAbbr = homeAbbr,
            homeLogo = home.team?.logo,
            homeStrength = homeStrength,
            awayName = awayName,
            awayAbbr = awayAbbr,
            awayLogo = away.team?.logo,
            awayStrength = awayStrength,
            kickoffIso = kickoffIso,
            kickoffDisplay = kickoffDisplay,
            matchDateKey = dateKey,
            venue = competition.venue?.fullName ?: league.displayName,
            overUnderLine = competition.odds?.firstOrNull()?.overUnder,
            status = status,
            homeScore = homeScore,
            awayScore = awayScore,
            clockDisplay = statusType?.shortDetail ?: event.status?.displayClock,
            isCustom = false
        )
    }

    fun analyzeCustomMatch(
        homeTeamName: String,
        awayTeamName: String,
        sport: SportType,
        homeWins: Int,
        homeDraws: Int,
        homeLosses: Int,
        awayWins: Int,
        awayDraws: Int,
        awayLosses: Int,
        homeFormStreak: String = "WWDWL",
        awayFormStreak: String = "LDWLW"
    ): BetTip {
        val cleanHome = homeTeamName.trim().ifEmpty { "Home FC" }
        val cleanAway = awayTeamName.trim().ifEmpty { "Away FC" }
        val homeAbbr = cleanHome.filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifEmpty { "HOM" }
        val awayAbbr = cleanAway.filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifEmpty { "AWY" }

        val homeStrength = buildStrengthFromCounts(homeWins, homeLosses, homeDraws, homeFormStreak)
        val awayStrength = buildStrengthFromCounts(awayWins, awayLosses, awayDraws, awayFormStreak)

        return buildMatchTip(
            id = "custom_${homeAbbr}_${awayAbbr}_${System.currentTimeMillis()}",
            leagueCode = "custom",
            leagueName = if (sport == SportType.SOCCER) "Custom Football" else "Custom Basketball",
            sport = sport,
            homeName = cleanHome,
            homeAbbr = homeAbbr,
            homeLogo = null,
            homeStrength = homeStrength,
            awayName = cleanAway,
            awayAbbr = awayAbbr,
            awayLogo = null,
            awayStrength = awayStrength,
            kickoffIso = "",
            kickoffDisplay = "Custom Analysis",
            matchDateKey = "custom",
            venue = "Statistical Simulation",
            overUnderLine = null,
            status = MatchStatus.UPCOMING,
            homeScore = null,
            awayScore = null,
            clockDisplay = null,
            isCustom = true
        )
    }

    private fun buildMatchTip(
        id: String,
        leagueCode: String,
        leagueName: String,
        sport: SportType,
        homeName: String,
        homeAbbr: String,
        homeLogo: String?,
        homeStrength: TeamStrength,
        awayName: String,
        awayAbbr: String,
        awayLogo: String?,
        awayStrength: TeamStrength,
        kickoffIso: String,
        kickoffDisplay: String,
        matchDateKey: String,
        venue: String,
        overUnderLine: Double?,
        status: MatchStatus,
        homeScore: Int?,
        awayScore: Int?,
        clockDisplay: String?,
        isCustom: Boolean
    ): BetTip {
        val (homeProb, drawProb, awayProb) = calculateProbabilities(
            homeStrength = homeStrength,
            awayStrength = awayStrength,
            sport = sport
        )

        val oneXTwoRaw = buildOneXTwoPick(
            homeName = homeName,
            awayName = awayName,
            homeProb = homeProb,
            drawProb = drawProb,
            awayProb = awayProb,
            sport = sport
        )
        val oversRaw = buildOversPick(
            homeStrength = homeStrength,
            awayStrength = awayStrength,
            homeProb = homeProb,
            awayProb = awayProb,
            sport = sport,
            overUnderLine = overUnderLine
        )
        val ggNgRaw = buildGgNgPick(
            homeStrength = homeStrength,
            awayStrength = awayStrength,
            homeProb = homeProb,
            drawProb = drawProb,
            awayProb = awayProb,
            sport = sport
        )
        val csRaw = buildCorrectScorePick(
            homeProb = homeProb,
            drawProb = drawProb,
            awayProb = awayProb,
            oversPick = oversRaw,
            ggNgPick = ggNgRaw,
            sport = sport
        )

        val oneXTwo = oneXTwoRaw.copy(
            outcome = evaluateOutcome(status, oneXTwoRaw.code, homeScore, awayScore)
        )
        val overs = oversRaw.copy(
            outcome = evaluateOutcome(status, oversRaw.code, homeScore, awayScore)
        )
        val ggNg = ggNgRaw.copy(
            outcome = evaluateOutcome(status, ggNgRaw.code, homeScore, awayScore)
        )
        val correctScore = csRaw.copy(
            outcome = evaluateOutcome(status, csRaw.code, homeScore, awayScore)
        )

        val topSafePick = listOf(oneXTwo, overs, ggNg).maxBy { it.confidencePct }
        val rationale = buildRationale(
            homeName = homeName,
            awayName = awayName,
            homeStrength = homeStrength,
            awayStrength = awayStrength,
            oneXTwo = oneXTwo,
            overs = overs,
            ggNg = ggNg,
            correctScore = correctScore
        )

        return BetTip(
            id = id,
            leagueCode = leagueCode,
            leagueName = leagueName,
            sport = sport,
            homeTeam = homeName,
            homeAbbr = homeAbbr,
            homeLogo = homeLogo,
            homeRecord = homeStrength.summaryText,
            awayTeam = awayName,
            awayAbbr = awayAbbr,
            awayLogo = awayLogo,
            awayRecord = awayStrength.summaryText,
            kickoffIso = kickoffIso,
            kickoffDisplay = kickoffDisplay,
            matchDateKey = matchDateKey,
            venue = venue,
            oneXTwo = oneXTwo,
            overs = overs,
            ggNg = ggNg,
            correctScore = correctScore,
            primaryMarketType = topSafePick.marketType,
            tier = when {
                topSafePick.confidencePct >= 84 -> ConfidenceTier.BANKER
                topSafePick.confidencePct >= 75 -> ConfidenceTier.HIGH
                else -> ConfidenceTier.VALUE
            },
            rationale = rationale,
            homeWinProb = homeProb,
            drawProb = drawProb,
            awayWinProb = awayProb,
            status = status,
            homeScore = homeScore,
            awayScore = awayScore,
            clockDisplay = clockDisplay,
            isCustom = isCustom
        )
    }

    internal fun parseTeamStrength(competitor: EspnCompetitor): TeamStrength {
        val rawSummary = competitor.records
            ?.firstOrNull { it.type == "total" || it.name.equals("overall", ignoreCase = true) }
            ?.summary
            ?: competitor.records?.firstOrNull()?.summary

        val parts = rawSummary?.split("-")?.mapNotNull { it.trim().toIntOrNull() }.orEmpty()
        val wins = parts.getOrElse(0) { 0 }
        val losses = parts.getOrElse(1) { 0 }
        val draws = parts.getOrElse(2) { 0 }

        return buildStrengthFromCounts(
            wins = wins,
            losses = losses,
            draws = draws,
            formRaw = competitor.form.orEmpty(),
            explicitSummary = rawSummary
        )
    }

    private fun buildStrengthFromCounts(
        wins: Int,
        losses: Int,
        draws: Int,
        formRaw: String,
        explicitSummary: String? = null
    ): TeamStrength {
        val total = wins + losses + draws
        val smoothedWinRate = (wins + 0.5 * draws + 2.0) / (total + 4.0)
        val formString = formRaw.uppercase(Locale.US)
        val formScore = if (formString.isNotEmpty()) {
            val points = formString.sumOf { ch ->
                when (ch) {
                    'W' -> 1.0
                    'D' -> 0.45
                    else -> 0.0
                }
            }
            points / formString.length
        } else {
            smoothedWinRate
        }
        val summaryLabel = when {
            explicitSummary != null -> explicitSummary
            total > 0 -> "$wins-$losses-$draws"
            formString.isNotEmpty() -> "Form $formString"
            else -> "0-0-0"
        }
        return TeamStrength(
            wins = wins,
            losses = losses,
            draws = draws,
            winRate = smoothedWinRate,
            formScore = formScore,
            summaryText = summaryLabel
        )
    }

    internal fun calculateProbabilities(
        homeStrength: TeamStrength,
        awayStrength: TeamStrength,
        sport: SportType
    ): Triple<Int, Int, Int> {
        val homeComposite = (0.68 * homeStrength.winRate) + (0.32 * homeStrength.formScore) +
            if (sport == SportType.SOCCER) 0.075 else 0.055
        val awayComposite = (0.68 * awayStrength.winRate) + (0.32 * awayStrength.formScore)

        val diff = homeComposite - awayComposite

        return if (sport == SportType.BASKETBALL) {
            val rawHome = (50.0 + diff * 95.0).coerceIn(18.0, 88.0).roundToInt()
            val rawAway = 100 - rawHome
            Triple(rawHome, 0, rawAway)
        } else {
            val closeness = (1.0 - abs(diff) * 2.2).coerceIn(0.0, 1.0)
            val drawProb = (16.0 + closeness * 13.0).roundToInt()
            val remaining = 100 - drawProb
            val homeShare = (0.50 + diff * 1.15).coerceIn(0.16, 0.86)
            val homeProb = (remaining * homeShare).roundToInt()
            val awayProb = (remaining - homeProb).coerceAtLeast(5)
            Triple(homeProb, drawProb, awayProb)
        }
    }

    private fun buildOneXTwoPick(
        homeName: String,
        awayName: String,
        homeProb: Int,
        drawProb: Int,
        awayProb: Int,
        sport: SportType
    ): MarketPick {
        if (sport == SportType.BASKETBALL) {
            val pickHome = homeProb >= awayProb
            val conf = (if (pickHome) homeProb else awayProb).coerceIn(58, 91)
            return MarketPick(
                marketType = MarketType.ONE_X_TWO,
                label = if (pickHome) "$homeName (1)" else "$awayName (2)",
                code = if (pickHome) "ML_H" else "ML_A",
                confidencePct = conf,
                decimalOdds = impliedDecimalOdds(conf, minOdds = 1.15, maxOdds = 2.20)
            )
        }

        val homeDouble = (homeProb + drawProb).coerceIn(60, 93)
        val awayDouble = (awayProb + drawProb).coerceIn(60, 93)

        return when {
            homeProb >= 61 -> {
                val conf = homeProb.coerceIn(61, 90)
                MarketPick(
                    marketType = MarketType.ONE_X_TWO,
                    label = "$homeName Win (1)",
                    code = "1",
                    confidencePct = conf,
                    decimalOdds = impliedDecimalOdds(conf)
                )
            }
            awayProb >= 58 -> {
                val conf = awayProb.coerceIn(58, 88)
                MarketPick(
                    marketType = MarketType.ONE_X_TWO,
                    label = "$awayName Win (2)",
                    code = "2",
                    confidencePct = conf,
                    decimalOdds = impliedDecimalOdds(conf)
                )
            }
            homeDouble >= awayDouble -> {
                MarketPick(
                    marketType = MarketType.ONE_X_TWO,
                    label = "$homeName / Draw (1X)",
                    code = "1X",
                    confidencePct = homeDouble,
                    decimalOdds = impliedDecimalOdds(homeDouble)
                )
            }
            else -> {
                MarketPick(
                    marketType = MarketType.ONE_X_TWO,
                    label = "$awayName / Draw (X2)",
                    code = "X2",
                    confidencePct = awayDouble,
                    decimalOdds = impliedDecimalOdds(awayDouble)
                )
            }
        }
    }

    private fun buildOversPick(
        homeStrength: TeamStrength,
        awayStrength: TeamStrength,
        homeProb: Int,
        awayProb: Int,
        sport: SportType,
        overUnderLine: Double?
    ): MarketPick {
        val attackingIndex = (homeStrength.formScore + awayStrength.formScore) / 2.0
        val dominance = abs(homeProb - awayProb) / 100.0

        if (sport == SportType.BASKETBALL) {
            val line = overUnderLine ?: 220.5
            val pickOver = attackingIndex >= 0.48
            val conf = (62 + (abs(attackingIndex - 0.48) * 55.0)).roundToInt().coerceIn(60, 84)
            return MarketPick(
                marketType = MarketType.OVERS,
                label = if (pickOver) "Over $line Pts" else "Under $line Pts",
                code = if (pickOver) "O_NBA:$line" else "U_NBA:$line",
                confidencePct = conf,
                decimalOdds = impliedDecimalOdds(conf, minOdds = 1.50, maxOdds = 2.05)
            )
        }

        val expectedGoals = 2.05 + (attackingIndex * 0.95) + (dominance * 0.65)
        return when {
            expectedGoals >= 2.85 -> {
                val conf = (58 + ((expectedGoals - 2.5) * 20)).roundToInt().coerceIn(58, 76)
                MarketPick(
                    marketType = MarketType.OVERS,
                    label = "Over 2.5 Goals",
                    code = "O2.5",
                    confidencePct = conf,
                    decimalOdds = impliedDecimalOdds(conf, minOdds = 1.55, maxOdds = 2.10)
                )
            }
            expectedGoals >= 2.18 -> {
                val conf = (74 + ((expectedGoals - 2.18) * 20)).roundToInt().coerceIn(74, 88)
                MarketPick(
                    marketType = MarketType.OVERS,
                    label = "Over 1.5 Goals",
                    code = "O1.5",
                    confidencePct = conf,
                    decimalOdds = impliedDecimalOdds(conf, minOdds = 1.18, maxOdds = 1.48)
                )
            }
            else -> {
                val conf = 78
                MarketPick(
                    marketType = MarketType.OVERS,
                    label = "Under 3.5 Goals",
                    code = "U3.5",
                    confidencePct = conf,
                    decimalOdds = impliedDecimalOdds(conf, minOdds = 1.22, maxOdds = 1.44)
                )
            }
        }
    }

    private fun buildGgNgPick(
        homeStrength: TeamStrength,
        awayStrength: TeamStrength,
        homeProb: Int,
        drawProb: Int,
        awayProb: Int,
        sport: SportType
    ): MarketPick {
        val balancedMatch = 1.0 - (abs(homeProb - awayProb) / 100.0)
        val combinedForm = (homeStrength.formScore + awayStrength.formScore) / 2.0

        if (sport == SportType.BASKETBALL) {
            val bothHigh = combinedForm >= 0.48 && balancedMatch >= 0.55
            val conf = if (bothHigh) {
                (62 + combinedForm * 22).roundToInt().coerceIn(60, 80)
            } else {
                (64 + (1.0 - combinedForm) * 20).roundToInt().coerceIn(60, 82)
            }
            return MarketPick(
                marketType = MarketType.GG_NG,
                label = if (bothHigh) "GG · Both 105+" else "NG · Under 105 Side",
                code = if (bothHigh) "GG_NBA" else "NG_NBA",
                confidencePct = conf,
                decimalOdds = impliedDecimalOdds(conf, minOdds = 1.45, maxOdds = 2.10)
            )
        }

        val minStrength = minOf(homeStrength.winRate, awayStrength.winRate)
        val minForm = minOf(homeStrength.formScore, awayStrength.formScore)
        val ggRaw = (32.0 + (minStrength * 26.0) + (minForm * 16.0) + (balancedMatch * 12.0) + (drawProb * 0.20))
            .roundToInt()
            .coerceIn(30, 76)

        return if (ggRaw >= 55) {
            MarketPick(
                marketType = MarketType.GG_NG,
                label = "GG (Both Score)",
                code = "GG",
                confidencePct = ggRaw,
                decimalOdds = impliedDecimalOdds(ggRaw, minOdds = 1.52, maxOdds = 2.05)
            )
        } else {
            val ngConf = (100 - ggRaw).coerceIn(55, 78)
            MarketPick(
                marketType = MarketType.GG_NG,
                label = "NG (No Goal)",
                code = "NG",
                confidencePct = ngConf,
                decimalOdds = impliedDecimalOdds(ngConf, minOdds = 1.48, maxOdds = 2.05)
            )
        }
    }

    private fun buildCorrectScorePick(
        homeProb: Int,
        drawProb: Int,
        awayProb: Int,
        oversPick: MarketPick,
        ggNgPick: MarketPick,
        sport: SportType
    ): MarketPick {
        if (sport == SportType.BASKETBALL) {
            val spread = ((homeProb - awayProb) * 0.22).roundToInt()
            val base = if (oversPick.code.startsWith("O_NBA")) 115 else 104
            val predHome = (base + spread / 2).coerceIn(92, 130)
            val predAway = (base - spread / 2).coerceIn(90, 128).let {
                if (it == predHome) it - 2 else it
            }
            val conf = 12
            return MarketPick(
                marketType = MarketType.CORRECT_SCORE,
                label = "$predHome - $predAway",
                code = "CS:$predHome-$predAway",
                confidencePct = conf,
                decimalOdds = 8.50
            )
        }

        val isGg = ggNgPick.code == "GG"
        val isHighOver = oversPick.code == "O2.5"
        val diff = homeProb - awayProb

        val (hGoals, aGoals) = when {
            diff >= 26 -> if (isGg) 3 to 1 else 2 to 0
            diff >= 10 -> if (isGg) 2 to 1 else 1 to 0
            diff <= -26 -> if (isGg) 1 to 3 else 0 to 2
            diff <= -10 -> if (isGg) 1 to 2 else 0 to 1
            isHighOver && isGg -> 2 to 2
            isGg -> 1 to 1
            else -> 1 to 0
        }

        val strengthFactor = (maxOf(homeProb, awayProb, drawProb) / 100.0)
        val conf = (13 + (strengthFactor * 11)).roundToInt().coerceIn(14, 25)
        val odds = (100.0 / conf * 0.88).coerceIn(4.80, 9.80)
        val roundedOdds = (odds * 100.0).roundToInt() / 100.0

        return MarketPick(
            marketType = MarketType.CORRECT_SCORE,
            label = "$hGoals - $aGoals",
            code = "CS:$hGoals-$aGoals",
            confidencePct = conf,
            decimalOdds = roundedOdds
        )
    }

    private fun buildRationale(
        homeName: String,
        awayName: String,
        homeStrength: TeamStrength,
        awayStrength: TeamStrength,
        oneXTwo: MarketPick,
        overs: MarketPick,
        ggNg: MarketPick,
        correctScore: MarketPick
    ): String {
        return "$homeName (${homeStrength.summaryText}) vs $awayName (${awayStrength.summaryText}): " +
            "Model favors ${oneXTwo.label} (${oneXTwo.confidencePct}%), paired with ${overs.label} (${overs.confidencePct}%), " +
            "${ggNg.label} (${ggNg.confidencePct}%), and projected scoreline ${correctScore.label}."
    }

    internal fun evaluateOutcome(
        status: MatchStatus,
        tipCode: String,
        homeScore: Int?,
        awayScore: Int?
    ): TipOutcome {
        if (status != MatchStatus.FINISHED || homeScore == null || awayScore == null) {
            return TipOutcome.PENDING
        }
        val total = homeScore + awayScore
        val won = when {
            tipCode == "1" || tipCode == "ML_H" -> homeScore > awayScore
            tipCode == "2" || tipCode == "ML_A" -> awayScore > homeScore
            tipCode == "1X" -> homeScore >= awayScore
            tipCode == "X2" -> awayScore >= homeScore
            tipCode == "O1.5" -> total >= 2
            tipCode == "O2.5" -> total >= 3
            tipCode == "U3.5" -> total <= 3
            tipCode == "GG" -> homeScore > 0 && awayScore > 0
            tipCode == "NG" -> homeScore == 0 || awayScore == 0
            tipCode == "GG_NBA" -> homeScore >= 105 && awayScore >= 105
            tipCode == "NG_NBA" -> homeScore < 105 || awayScore < 105
            tipCode.startsWith("O_NBA:") -> {
                val line = tipCode.removePrefix("O_NBA:").toDoubleOrNull() ?: 220.5
                total > line
            }
            tipCode.startsWith("U_NBA:") -> {
                val line = tipCode.removePrefix("U_NBA:").toDoubleOrNull() ?: 220.5
                total < line
            }
            tipCode.startsWith("CS:") -> {
                val parts = tipCode.removePrefix("CS:").split("-")
                val predH = parts.getOrNull(0)?.toIntOrNull()
                val predA = parts.getOrNull(1)?.toIntOrNull()
                predH == homeScore && predA == awayScore
            }
            else -> false
        }
        return if (won) TipOutcome.WON else TipOutcome.LOST
    }

    private fun impliedDecimalOdds(
        confidencePct: Int,
        minOdds: Double = 1.16,
        maxOdds: Double = 2.35
    ): Double {
        val raw = (100.0 / confidencePct.coerceIn(10, 93)) * 0.96
        val clamped = raw.coerceIn(minOdds, maxOdds)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    private fun formatKickoffTime(
        isoDate: String,
        status: MatchStatus,
        shortDetail: String?
    ): String {
        if (status == MatchStatus.FINISHED) {
            return shortDetail ?: "Full Time"
        }
        if (status == MatchStatus.LIVE) {
            return shortDetail ?: "LIVE"
        }
        if (isoDate.isBlank()) return shortDetail ?: "Scheduled"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val altParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = runCatching { parser.parse(isoDate) }.getOrNull()
                ?: runCatching { altParser.parse(isoDate) }.getOrNull()
            if (date != null) {
                val formatter = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
                formatter.format(date)
            } else {
                shortDetail ?: isoDate.take(16)
            }
        } catch (_: Exception) {
            shortDetail ?: "Scheduled"
        }
    }
}

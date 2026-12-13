package com.example

import com.example.data.remote.EspnCompetition
import com.example.data.remote.EspnCompetitor
import com.example.data.remote.EspnEvent
import com.example.data.remote.EspnRecord
import com.example.data.remote.EspnStatus
import com.example.data.remote.EspnStatusType
import com.example.data.remote.EspnTeam
import com.example.data.remote.TrackedLeague
import com.example.domain.OddComboSelector
import com.example.domain.TipEngine
import com.example.model.AiComboLeg
import com.example.model.AiComboRecord
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddTargetTier
import com.example.model.OddsFormat
import com.example.model.SportType
import com.example.model.TipOutcome
import com.example.model.formatOdds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TipEngineTest {

    private val premierLeague = TrackedLeague("soccer", "eng.1", "Premier League")
    private val nbaLeague = TrackedLeague("basketball", "nba", "NBA")

    @Test
    fun strongHomeTeam_generatesAllFourMarketsAndGradesCorrectly() {
        val event = EspnEvent(
            id = "9001",
            date = "2026-12-12T15:00Z",
            competitions = listOf(
                EspnCompetition(
                    competitors = listOf(
                        EspnCompetitor(
                            homeAway = "home",
                            score = "2",
                            team = EspnTeam(displayName = "Arsenal", abbreviation = "ARS"),
                            records = listOf(EspnRecord(type = "total", summary = "12-1-2")),
                            form = "WWWWW"
                        ),
                        EspnCompetitor(
                            homeAway = "away",
                            score = "0",
                            team = EspnTeam(displayName = "Southampton", abbreviation = "SOU"),
                            records = listOf(EspnRecord(type = "total", summary = "2-11-2")),
                            form = "LLLLD"
                        )
                    )
                )
            ),
            status = EspnStatus(
                type = EspnStatusType(state = "post", completed = true, shortDetail = "FT")
            )
        )

        val tip = TipEngine.analyzeEvent(event, premierLeague, "20261212")
        assertNotNull(tip)
        tip!!
        assertEquals(MatchStatus.FINISHED, tip.status)
        assertEquals(4, tip.allMarkets.size)
        assertEquals(MarketType.ONE_X_TWO, tip.oneXTwo.marketType)
        assertEquals(MarketType.OVERS, tip.overs.marketType)
        assertEquals(MarketType.GG_NG, tip.ggNg.marketType)
        assertEquals(MarketType.CORRECT_SCORE, tip.correctScore.marketType)

        assertTrue(tip.oneXTwo.confidencePct >= 61)
        assertTrue(tip.oneXTwo.decimalOdds >= 1.15)
        assertTrue(tip.overs.decimalOdds >= 1.15)
        assertTrue(tip.ggNg.decimalOdds >= 1.15)
        assertTrue(tip.correctScore.decimalOdds >= 4.0)

        assertEquals(TipOutcome.WON, tip.oneXTwo.outcome)
        val expectedOversOutcome = if (tip.overs.code == "O2.5") TipOutcome.LOST else TipOutcome.WON
        assertEquals(expectedOversOutcome, tip.overs.outcome)
        assertEquals(TipOutcome.WON, tip.ggNg.outcome) // NG wins on 2-0
        assertEquals(100, tip.homeWinProb + tip.drawProb + tip.awayWinProb)
    }

    @Test
    fun nbaAwayFavorite_generatesFourMarketsAndGradesLossOnUpset() {
        val event = EspnEvent(
            id = "9002",
            date = "2026-12-12T23:00Z",
            competitions = listOf(
                EspnCompetition(
                    competitors = listOf(
                        EspnCompetitor(
                            homeAway = "home",
                            score = "112",
                            team = EspnTeam(displayName = "Wizards", abbreviation = "WSH"),
                            records = listOf(EspnRecord(type = "total", summary = "3-20")),
                            form = "LLLLL"
                        ),
                        EspnCompetitor(
                            homeAway = "away",
                            score = "108",
                            team = EspnTeam(displayName = "Celtics", abbreviation = "BOS"),
                            records = listOf(EspnRecord(type = "total", summary = "20-4")),
                            form = "WWWWW"
                        )
                    )
                )
            ),
            status = EspnStatus(
                type = EspnStatusType(state = "post", completed = true, shortDetail = "Final")
            )
        )

        val tip = TipEngine.analyzeEvent(event, nbaLeague, "20261212")
        assertNotNull(tip)
        tip!!
        assertEquals("ML_A", tip.oneXTwo.code)
        assertEquals(0, tip.drawProb)
        assertEquals(TipOutcome.LOST, tip.oneXTwo.outcome)
        assertTrue(tip.correctScore.code.startsWith("CS:"))
    }

    @Test
    fun customMatchAnalysis_producesDedicatedFourMarkets() {
        val customTip = TipEngine.analyzeCustomMatch(
            homeTeamName = "Liverpool",
            awayTeamName = "Everton",
            sport = SportType.SOCCER,
            homeWins = 11,
            homeDraws = 3,
            homeLosses = 1,
            awayWins = 3,
            awayDraws = 5,
            awayLosses = 7
        )

        assertTrue(customTip.isCustom)
        assertEquals("Liverpool", customTip.homeTeam)
        assertEquals("Everton", customTip.awayTeam)
        assertTrue(customTip.oneXTwo.label.isNotBlank())
        assertTrue(customTip.overs.label.contains("Goals"))
        assertTrue(customTip.ggNg.code == "GG" || customTip.ggNg.code == "NG")
        assertTrue(customTip.correctScore.code.startsWith("CS:"))
    }

    @Test
    fun oddsFormatting_decimalAndAmerican() {
        assertEquals("2.50", 2.5.formatOdds(OddsFormat.DECIMAL))
        assertEquals("+150", 2.5.formatOdds(OddsFormat.AMERICAN))
        assertEquals("-200", 1.5.formatOdds(OddsFormat.AMERICAN))
    }

    @Test
    fun oddComboSelector_buildsDistinctMatchOdd5AndOdd10Tickets() {
        val candidates = (1..6).map { idx ->
            TipEngine.analyzeCustomMatch(
                homeTeamName = "Home$idx",
                awayTeamName = "Away$idx",
                sport = SportType.SOCCER,
                homeWins = 9 + (idx % 3),
                homeDraws = 3,
                homeLosses = 3,
                awayWins = 4 + (idx % 4),
                awayDraws = 4,
                awayLosses = 7
            ).copy(id = "match_$idx", isCustom = false)
        }

        val odd5Legs = OddComboSelector.selectLegs(candidates, OddTargetTier.ODD_5)
        val odd510Legs = OddComboSelector.selectLegs(candidates, OddTargetTier.ODD_5_10)
        val odd10Legs = OddComboSelector.selectLegs(candidates, OddTargetTier.ODD_10)

        assertTrue(odd5Legs.size in 2..4)
        assertTrue(odd510Legs.size in 3..5)
        assertTrue(odd10Legs.size in 3..5)
        assertEquals(odd5Legs.size, odd5Legs.map { it.tipId }.distinct().size)
        assertEquals(odd510Legs.size, odd510Legs.map { it.tipId }.distinct().size)
        assertEquals(odd10Legs.size, odd10Legs.map { it.tipId }.distinct().size)
        val odd5Total = OddComboSelector.computeCombinedOdds(odd5Legs)
        val odd510Total = OddComboSelector.computeCombinedOdds(odd510Legs)
        val odd10Total = OddComboSelector.computeCombinedOdds(odd10Legs)
        assertTrue(odd5Total >= 2.5)
        assertTrue(odd510Total >= odd5Total)
        assertTrue(odd10Total >= odd5Total)
    }

    @Test
    fun performanceStats_computesTicketAndLegRatesCorrectly() {
        val wonLeg = AiComboLeg(
            tipId = "1",
            leagueName = "Premier League",
            homeTeam = "Arsenal",
            homeAbbr = "ARS",
            homeLogo = null,
            awayTeam = "Chelsea",
            kickoffDisplay = "15:00",
            marketType = MarketType.ONE_X_TWO,
            pickLabel = "Arsenal Win",
            pickCode = "1",
            confidencePct = 80,
            decimalOdds = 2.25,
            outcome = TipOutcome.WON
        )
        val wonLeg2 = wonLeg.copy(tipId = "2", decimalOdds = 2.30, outcome = TipOutcome.WON)
        val lostLeg = wonLeg.copy(tipId = "3", decimalOdds = 2.00, outcome = TipOutcome.LOST)

        val records = listOf(
            AiComboRecord(
                id = "20261212_ODD_5",
                dateKey = "20261212",
                dateLabel = "Yesterday",
                tier = OddTargetTier.ODD_5,
                combinedOdds = 5.18,
                avgConfidencePct = 80,
                legs = listOf(wonLeg, wonLeg2),
                aiRationale = "Sample",
                isPlaceholderAi = true
            ),
            AiComboRecord(
                id = "20261211_ODD_5",
                dateKey = "20261211",
                dateLabel = "Dec 11",
                tier = OddTargetTier.ODD_5,
                combinedOdds = 4.90,
                avgConfidencePct = 78,
                legs = listOf(wonLeg, lostLeg),
                aiRationale = "Sample",
                isPlaceholderAi = true
            )
        )

        val stats = OddComboSelector.computePerformanceStats(OddTargetTier.ODD_5, records)
        assertEquals(2, stats.totalTickets)
        assertEquals(1, stats.wonTickets)
        assertEquals(1, stats.lostTickets)
        assertEquals(50, stats.ticketWinRatePct)
        assertEquals(3, stats.wonLegs)
        assertEquals(4, stats.gradedLegs)
        assertEquals(75, stats.legWinRatePct)
        assertEquals(3.18, stats.netUnits, 0.01)
    }
}

package com.example

import com.example.data.remote.EspnCompetition
import com.example.data.remote.EspnCompetitor
import com.example.data.remote.EspnEvent
import com.example.data.remote.EspnRecord
import com.example.data.remote.EspnStatus
import com.example.data.remote.EspnStatusType
import com.example.data.remote.EspnTeam
import com.example.data.remote.TrackedLeague
import com.example.domain.TipEngine
import com.example.domain.VipPackageEngine
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.TipOutcome
import com.example.model.VipPackageLeg
import com.example.model.VipPackageStatus
import com.example.model.VipPackageTicket
import com.example.model.VipPackageType
import com.example.model.formatOdds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TipEngineTest {

    private val premierLeague = TrackedLeague("soccer", "eng.1", "Premier League")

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
    fun oddsFormatting_decimalAndAmerican() {
        assertEquals("2.50", 2.5.formatOdds(OddsFormat.DECIMAL))
        assertEquals("+150", 2.5.formatOdds(OddsFormat.AMERICAN))
        assertEquals("-200", 1.5.formatOdds(OddsFormat.AMERICAN))
    }

    @Test
    fun vipPackageEngine_buildsOdd2Odd3Odd4Odd10AndPendingPackages() {
        val candidates = (1..7).mapNotNull { idx ->
            val event = EspnEvent(
                id = "vip_match_$idx",
                date = "2026-12-14T18:00Z",
                competitions = listOf(
                    EspnCompetition(
                        competitors = listOf(
                            EspnCompetitor(
                                homeAway = "home",
                                team = EspnTeam(displayName = "Home$idx", abbreviation = "HM$idx"),
                                records = listOf(EspnRecord(type = "total", summary = "${8 + (idx % 4)}-3-3")),
                                form = "WWDWL"
                            ),
                            EspnCompetitor(
                                homeAway = "away",
                                team = EspnTeam(displayName = "Away$idx", abbreviation = "AW$idx"),
                                records = listOf(EspnRecord(type = "total", summary = "${4 + (idx % 3)}-6-4")),
                                form = "LDWLW"
                            )
                        )
                    )
                ),
                status = EspnStatus(
                    type = EspnStatusType(state = "pre", completed = false, shortDetail = "18:00")
                )
            )
            TipEngine.analyzeEvent(event, premierLeague, "20261214")
        }

        val odd2 = VipPackageEngine.buildPackage(VipPackageType.ODD_2_PLUS, candidates, "20261214", "Today")
        val odd4 = VipPackageEngine.buildPackage(VipPackageType.ODD_4_PLUS, candidates, "20261214", "Today")
        val odd10 = VipPackageEngine.buildPackage(VipPackageType.ODD_10_PLUS, candidates, "20261214", "Today")
        val omega30 = VipPackageEngine.buildPackage(VipPackageType.OMEGA_30_PLUS, candidates, "20261214", "Today")
        val pending = VipPackageEngine.buildPendingPackage(listOf(odd2, odd4, odd10, omega30), candidates, "20261214", "Active Queue")

        assertTrue(odd2.legs.size >= 2)
        assertTrue(odd4.legs.size >= 2)
        assertTrue(odd10.legs.size >= 3)
        assertTrue(omega30.legs.size >= 4)
        assertEquals(odd2.legs.size, odd2.legs.map { it.tipId }.distinct().size)
        assertEquals(odd10.legs.size, odd10.legs.map { it.tipId }.distinct().size)
        assertEquals(omega30.legs.size, omega30.legs.map { it.tipId }.distinct().size)
        assertTrue(odd2.combinedOdds >= 2.0)
        assertTrue(odd4.combinedOdds >= 4.0)
        assertTrue(odd10.combinedOdds >= 10.0)
        assertTrue(omega30.combinedOdds >= 30.0)
        assertEquals(VipPackageStatus.PENDING, pending.status)
        assertTrue(pending.legs.isNotEmpty())
        assertTrue(pending.legs.all { it.outcome == TipOutcome.PENDING })
    }

    @Test
    fun vipPackageTicket_computesWonLostAndPendingStatuses() {
        val baseLeg = VipPackageLeg(
            tipId = "1",
            leagueName = "Premier League",
            homeTeam = "Arsenal",
            homeAbbr = "ARS",
            homeLogo = null,
            awayTeam = "Chelsea",
            kickoffDisplay = "15:00",
            matchStatus = MatchStatus.FINISHED,
            clockDisplay = "FT",
            marketType = MarketType.ONE_X_TWO,
            pickLabel = "Arsenal Win (1)",
            pickCode = "1",
            confidencePct = 82,
            decimalOdds = 1.65,
            outcome = TipOutcome.WON
        )
        val wonTicket = VipPackageTicket(
            id = "t_won",
            dateKey = "20261213",
            dateLabel = "Yesterday",
            packageType = VipPackageType.ODD_2_PLUS,
            combinedOdds = 2.72,
            avgConfidencePct = 81,
            legs = listOf(baseLeg, baseLeg.copy(tipId = "2")),
            analysisSummary = "Won"
        )
        val pendingTicket = wonTicket.copy(
            id = "t_pending",
            legs = listOf(baseLeg, baseLeg.copy(tipId = "2", outcome = TipOutcome.PENDING))
        )
        val lostTicket = wonTicket.copy(
            id = "t_lost",
            legs = listOf(baseLeg, baseLeg.copy(tipId = "2", outcome = TipOutcome.LOST))
        )

        assertEquals(VipPackageStatus.WON, wonTicket.status)
        assertEquals(VipPackageStatus.PENDING, pendingTicket.status)
        assertEquals(VipPackageStatus.LOST, lostTicket.status)
    }
}

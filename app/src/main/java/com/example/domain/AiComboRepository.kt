package com.example.domain

import com.example.model.AiComboLeg
import com.example.model.AiComboRecord
import com.example.model.AiPerformanceReview
import com.example.model.BetTip
import com.example.model.MarketPick
import com.example.model.MarketType
import com.example.model.OddTargetTier
import com.example.model.TierPerformanceStats
import kotlin.math.abs
import kotlin.math.roundToInt

interface AiComboRepository {
    suspend fun selectOddCombo(
        tier: OddTargetTier,
        candidates: List<BetTip>,
        dateKey: String,
        dateLabel: String,
        variationSeed: Int = 0
    ): AiComboRecord

    suspend fun reviewPerformance(
        odd5Stats: TierPerformanceStats,
        odd10Stats: TierPerformanceStats,
        records: List<AiComboRecord>
    ): AiPerformanceReview
}

object OddComboSelector {

    private data class CandidateLeg(
        val tip: BetTip,
        val pick: MarketPick,
        val score: Double
    )

    fun selectLegs(
        candidates: List<BetTip>,
        tier: OddTargetTier,
        variationSeed: Int = 0
    ): List<AiComboLeg> {
        val cleanCandidates = candidates.filter { !it.isCustom }
        val poolSource = cleanCandidates.ifEmpty { candidates }
        if (poolSource.isEmpty()) return emptyList()

        val allCandidateLegs = poolSource.flatMap { tip ->
            val allowedMarkets = when (tier) {
                OddTargetTier.ODD_5 -> listOf(tip.oneXTwo, tip.overs, tip.ggNg)
                OddTargetTier.ODD_5_10 -> listOf(tip.oneXTwo, tip.overs, tip.ggNg)
                OddTargetTier.ODD_10 -> listOf(tip.oneXTwo, tip.overs, tip.ggNg, tip.correctScore)
            }
            allowedMarkets
                .filter { it.decimalOdds >= 1.18 }
                .map { pick ->
                    val confBoost = pick.confidencePct.toDouble()
                    val targetBonus = when (tier) {
                        OddTargetTier.ODD_5 -> if (pick.decimalOdds in 1.35..2.35) 8.0 else 0.0
                        OddTargetTier.ODD_5_10 -> if (pick.decimalOdds in 1.45..2.65) 8.0 else 0.0
                        OddTargetTier.ODD_10 -> if (pick.decimalOdds in 1.50..3.10) 8.0 else 0.0
                    }
                    val rotationOffset = ((tip.id.hashCode() + pick.marketType.ordinal + variationSeed * 7) and 0x7) * 0.45
                    CandidateLeg(
                        tip = tip,
                        pick = pick,
                        score = confBoost + targetBonus - rotationOffset
                    )
                }
        }.sortedByDescending { it.score }

        if (allCandidateLegs.isEmpty()) return emptyList()

        // Keep at most top 2 market options per match to search combinations cleanly without exploding
        val topPool = allCandidateLegs
            .groupBy { it.tip.id }
            .values
            .flatMap { it.take(2) }
            .sortedByDescending { it.score }
            .take(18)

        var bestCombo: List<CandidateLeg> = emptyList()
        var bestComboScore = Double.NEGATIVE_INFINITY

        fun evaluateCombo(combo: List<CandidateLeg>) {
            val product = combo.fold(1.0) { acc, item -> acc * item.pick.decimalOdds }
            val avgConf = combo.map { it.pick.confidencePct }.average()
            val target = tier.targetOdds

            val distanceRatio = abs(product - target) / target
            val underPenalty = if (product < target * 0.72) (target - product) * 18.0 else 0.0
            val overPenalty = if (product > target * 1.45) (product - target * 1.45) * 12.0 else 0.0
            val legCountBonus = if (combo.size in tier.minLegs..tier.maxLegs) 14.0 else -12.0
            val totalScore = avgConf * 1.65 - distanceRatio * 48.0 - underPenalty - overPenalty + legCountBonus

            if (totalScore > bestComboScore) {
                bestComboScore = totalScore
                bestCombo = combo
            }
        }

        fun backtrack(
            startIndex: Int,
            usedTipIds: MutableSet<String>,
            current: MutableList<CandidateLeg>,
            currentProduct: Double
        ) {
            if (current.size >= tier.minLegs) {
                evaluateCombo(current.toList())
            }
            if (current.size >= tier.maxLegs || currentProduct >= tier.targetOdds * 1.35) {
                return
            }
            for (i in startIndex until topPool.size) {
                val cand = topPool[i]
                if (cand.tip.id in usedTipIds) continue
                usedTipIds.add(cand.tip.id)
                current.add(cand)
                backtrack(i + 1, usedTipIds, current, currentProduct * cand.pick.decimalOdds)
                current.removeAt(current.lastIndex)
                usedTipIds.remove(cand.tip.id)
            }
        }

        backtrack(0, mutableSetOf(), mutableListOf(), 1.0)

        // Fallback if fewer matches exist than minLegs
        if (bestCombo.isEmpty()) {
            val fallbackUsed = mutableSetOf<String>()
            val chosen = mutableListOf<CandidateLeg>()
            for (cand in topPool) {
                if (cand.tip.id !in fallbackUsed) {
                    fallbackUsed.add(cand.tip.id)
                    chosen.add(cand)
                    if (chosen.size >= tier.maxLegs) break
                }
            }
            bestCombo = chosen
        }

        return bestCombo.map { item ->
            AiComboLeg(
                tipId = item.tip.id,
                leagueName = item.tip.leagueName,
                homeTeam = item.tip.homeTeam,
                homeAbbr = item.tip.homeAbbr,
                homeLogo = item.tip.homeLogo,
                awayTeam = item.tip.awayTeam,
                kickoffDisplay = item.tip.kickoffDisplay,
                marketType = item.pick.marketType,
                pickLabel = item.pick.label,
                pickCode = item.pick.code,
                confidencePct = item.pick.confidencePct,
                decimalOdds = item.pick.decimalOdds,
                outcome = item.pick.outcome
            )
        }
    }

    fun computeCombinedOdds(legs: List<AiComboLeg>): Double {
        if (legs.isEmpty()) return 1.0
        val raw = legs.fold(1.0) { acc, leg -> acc * leg.decimalOdds }
        return ((raw * 100.0).roundToInt() / 100.0).coerceAtLeast(1.0)
    }

    fun computePerformanceStats(
        tier: OddTargetTier,
        records: List<AiComboRecord>
    ): TierPerformanceStats {
        val tierRecords = records.filter { it.tier == tier }
        val wonTickets = tierRecords.count { it.ticketOutcome == com.example.model.TipOutcome.WON }
        val lostTickets = tierRecords.count { it.ticketOutcome == com.example.model.TipOutcome.LOST }
        val pendingTickets = tierRecords.count { it.ticketOutcome == com.example.model.TipOutcome.PENDING }
        val allLegs = tierRecords.flatMap { it.legs }
        val wonLegs = allLegs.count { it.outcome == com.example.model.TipOutcome.WON }
        val gradedLegs = allLegs.count { it.outcome != com.example.model.TipOutcome.PENDING }
        val avgOdds = if (tierRecords.isNotEmpty()) {
            ((tierRecords.map { it.combinedOdds }.average() * 100.0).roundToInt() / 100.0)
        } else 0.0
        val netUnits = tierRecords.sumOf { record ->
            when (record.ticketOutcome) {
                com.example.model.TipOutcome.WON -> record.combinedOdds - 1.0
                com.example.model.TipOutcome.LOST -> -1.0
                com.example.model.TipOutcome.PENDING -> 0.0
            }
        }.let { ((it * 100.0).roundToInt() / 100.0) }

        return TierPerformanceStats(
            tier = tier,
            totalTickets = tierRecords.size,
            wonTickets = wonTickets,
            lostTickets = lostTickets,
            pendingTickets = pendingTickets,
            totalLegs = allLegs.size,
            wonLegs = wonLegs,
            gradedLegs = gradedLegs,
            avgTicketOdds = avgOdds,
            netUnits = netUnits
        )
    }
}

class PlaceholderAiComboRepository : AiComboRepository {

    override suspend fun selectOddCombo(
        tier: OddTargetTier,
        candidates: List<BetTip>,
        dateKey: String,
        dateLabel: String,
        variationSeed: Int
    ): AiComboRecord {
        val legs = OddComboSelector.selectLegs(candidates, tier, variationSeed)
        val combinedOdds = OddComboSelector.computeCombinedOdds(legs)
        val avgConf = if (legs.isNotEmpty()) legs.map { it.confidencePct }.average().roundToInt() else 0

        val marketMix = legs.groupBy { it.marketType.shortLabel }
            .entries
            .joinToString(", ") { "${it.value.size}x ${it.key}" }
            .ifBlank { "No eligible legs" }

        val rationale = if (legs.isEmpty()) {
            "Sample AI Preview: No eligible fixtures available for ${tier.label} yet. Sync today's slate to generate selections."
        } else {
            "Sample AI Preview: Built a ${legs.size}-leg ${tier.label} ticket at ${String.format(java.util.Locale.US, "%.2f", combinedOdds)}x total odds ($marketMix, avg confidence $avgConf%). Enable Firebase AI Logic for live Gemini reasoning."
        }

        return AiComboRecord(
            id = "${dateKey}_${tier.name}",
            dateKey = dateKey,
            dateLabel = dateLabel,
            tier = tier,
            combinedOdds = combinedOdds,
            avgConfidencePct = avgConf,
            legs = legs,
            aiRationale = rationale,
            isPlaceholderAi = true
        )
    }

    override suspend fun reviewPerformance(
        odd5Stats: TierPerformanceStats,
        odd10Stats: TierPerformanceStats,
        records: List<AiComboRecord>
    ): AiPerformanceReview {
        val allGradedLegs = records.flatMap { it.legs }
            .filter { it.outcome != com.example.model.TipOutcome.PENDING }
        val strongestMarket = allGradedLegs
            .groupBy { it.marketType }
            .maxByOrNull { (_, legs) ->
                val hits = legs.count { it.outcome == com.example.model.TipOutcome.WON }
                hits.toDouble() / legs.size.coerceAtLeast(1)
            }?.key?.shortLabel ?: "1X2"

        val odd510Stats = OddComboSelector.computePerformanceStats(OddTargetTier.ODD_5_10, records)
        val headline = "Sample AI Performance Review (${records.size} Tracked Tickets)"
        val summary = buildString {
            append("Odd 5 hit ${odd5Stats.wonTickets}/${odd5Stats.wonTickets + odd5Stats.lostTickets} (${odd5Stats.legWinRatePct}% legs, ${formatUnits(odd5Stats.netUnits)}u). ")
            append("5-10 Odds hit ${odd510Stats.wonTickets}/${odd510Stats.wonTickets + odd510Stats.lostTickets} (${odd510Stats.legWinRatePct}% legs, ${formatUnits(odd510Stats.netUnits)}u). ")
            append("Odd 10 hit ${odd10Stats.wonTickets}/${odd10Stats.wonTickets + odd10Stats.lostTickets} (${odd10Stats.legWinRatePct}% legs, ${formatUnits(odd10Stats.netUnits)}u).")
        }
        val recommendation = "Sample Preview Note: Strongest graded leg accuracy came from $strongestMarket picks. Keep Odd 5 focused on 2-3 high-confidence 1X2/Overs anchors; treat Odd 10 as higher-variance coverage. Connect Firebase AI Logic for live Gemini post-match reviews."

        return AiPerformanceReview(
            headline = headline,
            summary = summary,
            recommendation = recommendation,
            isPlaceholderAi = true
        )
    }

    private fun formatUnits(value: Double): String {
        val sign = if (value >= 0) "+" else ""
        return "$sign${String.format(java.util.Locale.US, "%.2f", value)}"
    }
}

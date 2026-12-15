package com.example.domain

import com.example.model.BetTip
import com.example.model.MarketPick
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.TipOutcome
import com.example.model.VipPackageLeg
import com.example.model.VipPackageTicket
import com.example.model.VipPackageType
import com.example.model.formatOdds
import kotlin.math.abs
import kotlin.math.roundToInt

object VipPackageEngine {

    private data class CandidateLeg(
        val tip: BetTip,
        val pick: MarketPick,
        val score: Double
    )

    fun buildPackage(
        type: VipPackageType,
        candidates: List<BetTip>,
        dateKey: String,
        dateLabel: String,
        variationSeed: Int = 0
    ): VipPackageTicket {
        if (type == VipPackageType.PENDING) {
            return buildPendingPackage(
                activeTickets = emptyList(),
                upcomingTips = candidates.filter { it.status != MatchStatus.FINISHED },
                dateKey = dateKey,
                dateLabel = dateLabel
            )
        }

        val legs = selectLegsForTier(
            type = type,
            candidates = candidates,
            variationSeed = variationSeed
        )
        val combinedOdds = computeCombinedOdds(legs)
        val avgConf = if (legs.isNotEmpty()) {
            (legs.sumOf { it.confidencePct } / legs.size.toDouble()).roundToInt()
        } else {
            0
        }

        val summary = if (legs.isEmpty()) {
            "Sync today's football slate to build ${type.displayTitle}."
        } else {
            val leagueList = legs.map { it.leagueName }.distinct().take(3).joinToString(", ")
            "${legs.size}-leg ${type.shortCode} ticket at ${String.format(java.util.Locale.US, "%.2f", combinedOdds)}x total odds across $leagueList (avg $avgConf% confidence)."
        }

        return VipPackageTicket(
            id = "${dateKey}_${type.name}",
            dateKey = dateKey,
            dateLabel = dateLabel,
            packageType = type,
            combinedOdds = combinedOdds,
            avgConfidencePct = avgConf,
            legs = legs,
            analysisSummary = summary
        )
    }

    fun buildPendingPackage(
        activeTickets: List<VipPackageTicket>,
        upcomingTips: List<BetTip>,
        dateKey: String,
        dateLabel: String
    ): VipPackageTicket {
        val pendingFromPackages = activeTickets
            .filter { it.packageType != VipPackageType.PENDING }
            .flatMap { it.legs }
            .filter { it.outcome == TipOutcome.PENDING }
            .distinctBy { "${it.tipId}_${it.marketType.name}" }

        val usedTipIds = pendingFromPackages.map { it.tipId }.toMutableSet()
        val extraUpcoming = upcomingTips
            .filter { it.status != MatchStatus.FINISHED && it.id !in usedTipIds }
            .sortedWith(
                compareByDescending<BetTip> { it.bestPick.confidencePct }
                    .thenBy { it.kickoffIso }
            )
            .take((8 - pendingFromPackages.size).coerceAtLeast(0))
            .map { tip ->
                usedTipIds.add(tip.id)
                toLeg(tip, tip.bestPick)
            }

        val combinedLegs = (pendingFromPackages + extraUpcoming).take(8)
        val combinedOdds = computeCombinedOdds(combinedLegs)
        val avgConf = if (combinedLegs.isNotEmpty()) {
            (combinedLegs.sumOf { it.confidencePct } / combinedLegs.size.toDouble()).roundToInt()
        } else {
            0
        }

        val summary = if (combinedLegs.isEmpty()) {
            "No pending fixtures awaiting settlement right now. Sync slate for upcoming kickoff windows."
        } else {
            val liveCount = combinedLegs.count { it.matchStatus == MatchStatus.LIVE }
            val upcomingCount = combinedLegs.size - liveCount
            "$upcomingCount upcoming and $liveCount live VIP selection(s) currently pending full-time grading."
        }

        return VipPackageTicket(
            id = "${dateKey}_${VipPackageType.PENDING.name}",
            dateKey = dateKey,
            dateLabel = dateLabel,
            packageType = VipPackageType.PENDING,
            combinedOdds = combinedOdds,
            avgConfidencePct = avgConf,
            legs = combinedLegs,
            analysisSummary = summary
        )
    }

    fun selectLegsForTier(
        type: VipPackageType,
        candidates: List<BetTip>,
        variationSeed: Int = 0
    ): List<VipPackageLeg> {
        if (candidates.isEmpty() || type == VipPackageType.PENDING) return emptyList()

        val includeCorrectScore = type == VipPackageType.ODD_10_PLUS || type == VipPackageType.OMEGA_30_PLUS
        val allOptions = candidates.flatMap { tip ->
            val markets = buildList {
                add(tip.oneXTwo)
                add(tip.overs)
                add(tip.ggNg)
                if (includeCorrectScore) {
                    add(tip.correctScore)
                }
            }
            markets.map { pick ->
                val targetSingleOdd = when (type) {
                    VipPackageType.ODD_2_PLUS -> 1.46
                    VipPackageType.ODD_4_PLUS -> 1.68
                    VipPackageType.ODD_10_PLUS -> 2.15
                    VipPackageType.OMEGA_30_PLUS -> 3.10
                    VipPackageType.PENDING -> 1.45
                }
                val oddFit = 1.0 / (1.0 + abs(pick.decimalOdds - targetSingleOdd))
                val confWeight = pick.confidencePct / 100.0
                val marketBonus = when (pick.marketType) {
                    MarketType.CORRECT_SCORE -> when (type) {
                        VipPackageType.OMEGA_30_PLUS -> 0.24
                        VipPackageType.ODD_10_PLUS -> 0.14
                        else -> -0.40
                    }
                    else -> 0.10
                }
                val score = (confWeight * 0.72) + (oddFit * 0.28) + marketBonus
                CandidateLeg(tip = tip, pick = pick, score = score)
            }
        }.sortedByDescending { it.score }

        if (allOptions.isEmpty()) return emptyList()

        // Rotate among top-ranked distinct options when user requests a new variation
        val rotatedOptions = if (variationSeed > 0 && allOptions.size > 4) {
            val shift = (variationSeed * 2) % allOptions.size
            val head = allOptions.take(shift)
            val tail = allOptions.drop(shift)
            tail + head
        } else {
            allOptions
        }

        val maxLegs = when (type) {
            VipPackageType.ODD_2_PLUS -> 3
            VipPackageType.ODD_4_PLUS -> 4
            VipPackageType.ODD_10_PLUS -> 5
            VipPackageType.OMEGA_30_PLUS -> 6
            VipPackageType.PENDING -> 6
        }
        val minLegs = when (type) {
            VipPackageType.OMEGA_30_PLUS -> 4
            VipPackageType.ODD_10_PLUS -> 3
            else -> 2
        }

        val chosen = mutableListOf<CandidateLeg>()
        val usedTipIds = mutableSetOf<String>()
        var product = 1.0

        // First pass: pick highest-scoring distinct matches until targetMinOdds is met
        for (option in rotatedOptions) {
            if (option.tip.id in usedTipIds) continue
            if (chosen.size >= maxLegs) break

            if (!includeCorrectScore && option.pick.marketType == MarketType.CORRECT_SCORE) {
                continue
            }

            // Avoid picking ultra-low odds for ODD10+ / OMEGA30+ on the first legs if richer options exist
            if (type == VipPackageType.ODD_10_PLUS && option.pick.decimalOdds < 1.50 && chosen.size < 3) {
                continue
            }
            if (type == VipPackageType.OMEGA_30_PLUS && option.pick.decimalOdds < 1.70 && chosen.size < 4) {
                continue
            }

            chosen.add(option)
            usedTipIds.add(option.tip.id)
            product *= option.pick.decimalOdds

            if (chosen.size >= minLegs && product >= type.targetMinOdds) {
                break
            }
        }

        // Second pass: if product is still below targetMinOdds, upgrade existing legs to higher-odds markets or add remaining matches
        if (product < type.targetMinOdds) {
            for (idx in chosen.indices) {
                val current = chosen[idx]
                val higherMarket = listOf(
                    current.tip.oneXTwo,
                    current.tip.overs,
                    current.tip.ggNg,
                    current.tip.correctScore
                )
                    .filter { it.decimalOdds > current.pick.decimalOdds }
                    .filter { includeCorrectScore || it.marketType != MarketType.CORRECT_SCORE }
                    .maxByOrNull {
                        if (type == VipPackageType.OMEGA_30_PLUS) it.decimalOdds else it.confidencePct.toDouble()
                    }

                if (higherMarket != null) {
                    val candidateProduct = (product / current.pick.decimalOdds) * higherMarket.decimalOdds
                    chosen[idx] = current.copy(pick = higherMarket)
                    product = candidateProduct
                    if (product >= type.targetMinOdds && chosen.size >= minLegs) break
                }
            }
        }

        if (product < type.targetMinOdds && chosen.size < maxLegs) {
            for (option in allOptions) {
                if (option.tip.id in usedTipIds) continue
                if (chosen.size >= maxLegs) break
                chosen.add(option)
                usedTipIds.add(option.tip.id)
                product *= option.pick.decimalOdds
                if (product >= type.targetMinOdds) break
            }
        }

        // Final boost pass if slate is small and high-multiplier tiers need Correct Score upgrades
        if (includeCorrectScore && product < type.targetMinOdds && chosen.isNotEmpty()) {
            for (idx in chosen.indices.reversed()) {
                val leg = chosen[idx]
                val cs = leg.tip.correctScore
                if (cs.decimalOdds > leg.pick.decimalOdds) {
                    product = (product / leg.pick.decimalOdds) * cs.decimalOdds
                    chosen[idx] = leg.copy(pick = cs)
                    if (product >= type.targetMinOdds) break
                }
            }
        }

        // Sparse-slate fallback: only if fewer distinct matches exist than needed, allow additional distinct markets
        if ((chosen.size < minLegs || product < type.targetMinOdds) && chosen.size < maxLegs) {
            val usedPairs = chosen.map { it.tip.id to it.pick.marketType }.toMutableSet()
            for (option in allOptions) {
                if (chosen.size >= maxLegs) break
                val key = option.tip.id to option.pick.marketType
                if (key in usedPairs) continue
                if (!includeCorrectScore && option.pick.marketType == MarketType.CORRECT_SCORE) continue
                chosen.add(option)
                usedPairs.add(key)
                product *= option.pick.decimalOdds
                if (chosen.size >= minLegs && product >= type.targetMinOdds) break
            }
        }

        return chosen.map { toLeg(it.tip, it.pick) }
    }

    fun computeCombinedOdds(legs: List<VipPackageLeg>): Double {
        if (legs.isEmpty()) return 0.0
        val raw = legs.fold(1.0) { acc, leg -> acc * leg.decimalOdds }
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun formatSingleTicketMessage(
        ticket: VipPackageTicket,
        oddsFormat: OddsFormat = OddsFormat.DECIMAL
    ): String {
        val sb = StringBuilder()
        sb.appendLine("SUREPICK VIP · ${ticket.packageType.displayTitle}")
        sb.appendLine("Release: ${ticket.dateLabel} (8:30 AM Daily)")
        val totalOddsText = if (ticket.combinedOdds > 0.0) ticket.combinedOdds.formatOdds(oddsFormat) else "--"
        sb.appendLine("Status: ${ticket.status.label} | Total Odds: $totalOddsText")
        sb.appendLine()
        if (ticket.legs.isEmpty()) {
            sb.appendLine(ticket.analysisSummary)
        } else {
            ticket.legs.forEachIndexed { index, leg ->
                sb.appendLine(
                    "${index + 1}. ${leg.homeTeam} vs ${leg.awayTeam} (${leg.leagueName} · ${leg.kickoffDisplay})"
                )
                sb.appendLine(
                    "   Pick: ${leg.marketType.shortLabel} - ${leg.pickLabel} @ ${leg.decimalOdds.formatOdds(oddsFormat)} [${leg.outcome.name}]"
                )
            }
        }
        return sb.toString().trim()
    }

    fun formatDailyReleaseDigestMessage(
        tickets: List<VipPackageTicket>,
        pendingTicket: VipPackageTicket?,
        oddsFormat: OddsFormat = OddsFormat.DECIMAL
    ): String {
        val allPackages = buildList {
            addAll(tickets)
            if (pendingTicket != null && pendingTicket.legs.isNotEmpty()) {
                add(pendingTicket)
            }
        }
        if (allPackages.isEmpty()) {
            return "SurePick VIP 8:30 AM Daily Tickets are updating. Open SurePick to sync today's slate."
        }
        val sb = StringBuilder()
        sb.appendLine("SUREPICK VIP DAILY TICKETS · 8:30 AM RELEASE")
        sb.appendLine("1 Daily Ticket Per Package")
        sb.appendLine()
        allPackages.forEach { ticket ->
            val oddsStr = if (ticket.combinedOdds > 0.0) {
                ticket.combinedOdds.formatOdds(oddsFormat)
            } else {
                "--"
            }
            sb.appendLine("== ${ticket.packageType.displayTitle} | Odds: $oddsStr | ${ticket.status.label} ==")
            ticket.legs.forEachIndexed { idx, leg ->
                sb.appendLine(
                    "  ${idx + 1}) ${leg.homeTeam} vs ${leg.awayTeam}: ${leg.pickLabel} (${leg.decimalOdds.formatOdds(oddsFormat)}) [${leg.outcome.name}]"
                )
            }
            sb.appendLine()
        }
        return sb.toString().trim()
    }

    private fun toLeg(tip: BetTip, pick: MarketPick): VipPackageLeg {
        return VipPackageLeg(
            tipId = tip.id,
            leagueName = tip.leagueName,
            homeTeam = tip.homeTeam,
            homeAbbr = tip.homeAbbr,
            homeLogo = tip.homeLogo,
            awayTeam = tip.awayTeam,
            kickoffDisplay = tip.kickoffDisplay,
            matchStatus = tip.status,
            clockDisplay = tip.clockDisplay,
            marketType = pick.marketType,
            pickLabel = pick.label,
            pickCode = pick.code,
            confidencePct = pick.confidencePct,
            decimalOdds = pick.decimalOdds,
            outcome = pick.outcome
        )
    }
}

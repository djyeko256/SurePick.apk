package com.example.model

enum class OddTargetTier(
    val label: String,
    val targetOdds: Double,
    val minConfidencePct: Int,
    val minLegs: Int,
    val maxLegs: Int
) {
    ODD_5(
        label = "Odd 5",
        targetOdds = 5.0,
        minConfidencePct = 72,
        minLegs = 2,
        maxLegs = 4
    ),
    ODD_5_10(
        label = "5-10 Odds",
        targetOdds = 7.5,
        minConfidencePct = 68,
        minLegs = 3,
        maxLegs = 5
    ),
    ODD_10(
        label = "Odd 10",
        targetOdds = 10.0,
        minConfidencePct = 65,
        minLegs = 3,
        maxLegs = 5
    )
}

data class AiComboLeg(
    val tipId: String,
    val leagueName: String,
    val homeTeam: String,
    val homeAbbr: String,
    val homeLogo: String?,
    val awayTeam: String,
    val kickoffDisplay: String,
    val marketType: MarketType,
    val pickLabel: String,
    val pickCode: String,
    val confidencePct: Int,
    val decimalOdds: Double,
    val outcome: TipOutcome = TipOutcome.PENDING
)

data class AiComboRecord(
    val id: String,
    val dateKey: String,
    val dateLabel: String,
    val tier: OddTargetTier,
    val combinedOdds: Double,
    val avgConfidencePct: Int,
    val legs: List<AiComboLeg>,
    val aiRationale: String,
    val isPlaceholderAi: Boolean,
    val createdAt: Long = System.currentTimeMillis()
) {
    val ticketOutcome: TipOutcome
        get() = when {
            legs.isEmpty() -> TipOutcome.PENDING
            legs.any { it.outcome == TipOutcome.LOST } -> TipOutcome.LOST
            legs.all { it.outcome == TipOutcome.WON } -> TipOutcome.WON
            else -> TipOutcome.PENDING
        }

    val wonLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.WON }

    val lostLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.LOST }

    val pendingLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.PENDING }
}

data class TierPerformanceStats(
    val tier: OddTargetTier,
    val totalTickets: Int,
    val wonTickets: Int,
    val lostTickets: Int,
    val pendingTickets: Int,
    val totalLegs: Int,
    val wonLegs: Int,
    val gradedLegs: Int,
    val avgTicketOdds: Double,
    val netUnits: Double
) {
    val ticketWinRatePct: Int
        get() {
            val graded = wonTickets + lostTickets
            return if (graded > 0) ((wonTickets * 100.0) / graded).toInt() else 0
        }

    val legWinRatePct: Int
        get() = if (gradedLegs > 0) ((wonLegs * 100.0) / gradedLegs).toInt() else 0
}

data class AiPerformanceReview(
    val headline: String,
    val summary: String,
    val recommendation: String,
    val isPlaceholderAi: Boolean,
    val generatedAt: Long = System.currentTimeMillis()
)

package com.example.model

enum class VipPackageType(
    val shortCode: String,
    val displayTitle: String,
    val targetMinOdds: Double,
    val targetMaxOdds: Double,
    val description: String
) {
    ODD_2_PLUS(
        shortCode = "ODD2+",
        displayTitle = "Package (ODD2+)",
        targetMinOdds = 2.00,
        targetMaxOdds = 2.95,
        description = "High-confidence 2.00+ odds double built from top daily bankers."
    ),
    ODD_4_PLUS(
        shortCode = "ODD4+",
        displayTitle = "Package (ODD4+)",
        targetMinOdds = 4.00,
        targetMaxOdds = 6.95,
        description = "Balanced 4.00+ odds VIP slip pairing 1X2, Overs, and GG/NG picks."
    ),
    ODD_10_PLUS(
        shortCode = "ODD10+",
        displayTitle = "Package (ODD10+)",
        targetMinOdds = 10.00,
        targetMaxOdds = 24.00,
        description = "High-multiplier 10.00+ odds VIP accumulator across tracked leagues."
    ),
    OMEGA_30_PLUS(
        shortCode = "OMEGA30+",
        displayTitle = "Package (OMEGA30+)",
        targetMinOdds = 30.00,
        targetMaxOdds = 90.00,
        description = "Ultra-high 30.00+ odds Omega VIP multi combining value edges and correct scores."
    ),
    PENDING(
        shortCode = "PENDING",
        displayTitle = "Package (PENDING)",
        targetMinOdds = 1.50,
        targetMaxOdds = 50.00,
        description = "Active VIP selections awaiting kickoff or full-time match settlement."
    )
}

enum class VipPackageStatus(val label: String) {
    PENDING("PENDING"),
    WON("WON"),
    LOST("LOST")
}

data class VipPackageLeg(
    val tipId: String,
    val leagueName: String,
    val homeTeam: String,
    val homeAbbr: String,
    val homeLogo: String?,
    val awayTeam: String,
    val kickoffDisplay: String,
    val matchStatus: MatchStatus,
    val clockDisplay: String?,
    val marketType: MarketType,
    val pickLabel: String,
    val pickCode: String,
    val confidencePct: Int,
    val decimalOdds: Double,
    val outcome: TipOutcome
)

data class VipPackageTicket(
    val id: String,
    val dateKey: String,
    val dateLabel: String,
    val packageType: VipPackageType,
    val combinedOdds: Double,
    val avgConfidencePct: Int,
    val legs: List<VipPackageLeg>,
    val analysisSummary: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    val status: VipPackageStatus
        get() = when {
            legs.isEmpty() -> VipPackageStatus.PENDING
            legs.any { it.outcome == TipOutcome.LOST } -> VipPackageStatus.LOST
            legs.all { it.outcome == TipOutcome.WON } -> VipPackageStatus.WON
            else -> VipPackageStatus.PENDING
        }

    val wonLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.WON }

    val lostLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.LOST }

    val pendingLegsCount: Int
        get() = legs.count { it.outcome == TipOutcome.PENDING }
}

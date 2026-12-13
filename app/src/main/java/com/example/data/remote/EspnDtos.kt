package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EspnScoreboardResponse(
    val events: List<EspnEvent>? = null,
    val leagues: List<EspnLeagueInfo>? = null
)

@JsonClass(generateAdapter = true)
data class EspnLeagueInfo(
    val name: String? = null,
    val abbreviation: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnEvent(
    val id: String? = null,
    val date: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val competitions: List<EspnCompetition>? = null,
    val status: EspnStatus? = null
)

@JsonClass(generateAdapter = true)
data class EspnCompetition(
    val id: String? = null,
    val venue: EspnVenue? = null,
    val competitors: List<EspnCompetitor>? = null,
    val odds: List<EspnOdds>? = null
)

@JsonClass(generateAdapter = true)
data class EspnVenue(
    val fullName: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnCompetitor(
    val id: String? = null,
    val homeAway: String? = null,
    val winner: Boolean? = null,
    val score: String? = null,
    val team: EspnTeam? = null,
    val records: List<EspnRecord>? = null,
    val form: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnTeam(
    val id: String? = null,
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val abbreviation: String? = null,
    val logo: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnRecord(
    val name: String? = null,
    val type: String? = null,
    val summary: String? = null
)

@JsonClass(generateAdapter = true)
data class EspnOdds(
    val details: String? = null,
    val overUnder: Double? = null
)

@JsonClass(generateAdapter = true)
data class EspnStatus(
    val displayClock: String? = null,
    val type: EspnStatusType? = null
)

@JsonClass(generateAdapter = true)
data class EspnStatusType(
    val name: String? = null,
    val state: String? = null,
    val completed: Boolean? = null,
    val shortDetail: String? = null
)

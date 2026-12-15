package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EspnApiService {
    @GET("apis/site/v2/sports/{sport}/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("dates") dates: String
    ): EspnScoreboardResponse
}

data class TrackedLeague(
    val sportPath: String,
    val leagueCode: String,
    val displayName: String
)

object TrackedLeagues {
    val all = listOf(
        TrackedLeague("soccer", "eng.1", "Premier League"),
        TrackedLeague("soccer", "esp.1", "La Liga"),
        TrackedLeague("soccer", "ita.1", "Serie A"),
        TrackedLeague("soccer", "ger.1", "Bundesliga"),
        TrackedLeague("soccer", "fra.1", "Ligue 1"),
        TrackedLeague("soccer", "uefa.champions", "Champions League"),
        TrackedLeague("soccer", "uefa.europa", "Europa League"),
        TrackedLeague("soccer", "uefa.europa.conf", "Conference League"),
        TrackedLeague("soccer", "ned.1", "Eredivisie"),
        TrackedLeague("soccer", "por.1", "Liga Portugal"),
        TrackedLeague("soccer", "eng.2", "Championship"),
        TrackedLeague("soccer", "usa.1", "MLS")
    )
}

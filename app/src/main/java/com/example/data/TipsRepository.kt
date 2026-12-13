package com.example.data

import com.example.data.local.BetTipDao
import com.example.data.local.SlipItemEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.remote.EspnApiService
import com.example.data.remote.TrackedLeagues
import com.example.domain.AiComboRepository
import com.example.domain.PlaceholderAiComboRepository
import com.example.domain.TipEngine
import com.example.model.AiComboRecord
import com.example.model.BetTip
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddTargetTier
import com.example.model.SlipItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object NetworkClient {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val espnApi: EspnApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://site.api.espn.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(EspnApiService::class.java)
    }
}

class TipsRepository(
    private val api: EspnApiService,
    private val dao: BetTipDao,
    private val aiComboRepository: AiComboRepository = PlaceholderAiComboRepository()
) {
    val upcomingAndLiveTips: Flow<List<BetTip>> = dao.observeTipsByStatus(
        listOf(MatchStatus.UPCOMING.name, MatchStatus.LIVE.name)
    ).map { list -> list.map { it.toDomain() } }

    val finishedTips: Flow<List<BetTip>> = dao.observeFinishedTips()
        .map { list -> list.map { it.toDomain() } }

    val slipItems: Flow<List<SlipItem>> = dao.observeSlipItems()
        .map { list -> list.map { it.toDomain() } }

    val aiCombos: Flow<List<AiComboRecord>> = dao.observeAiCombos()
        .map { list -> list.map { it.toDomain() } }

    suspend fun refreshDailySlate(): Result<Int> {
        return try {
            val dateKeys = buildDateKeys()
            var successfulCalls = 0

            val fetchedTips = coroutineScope {
                val jobs = TrackedLeagues.all.flatMap { league ->
                    dateKeys.map { dateKey ->
                        async {
                            try {
                                val response = api.getScoreboard(
                                    sport = league.sportPath,
                                    league = league.leagueCode,
                                    dates = dateKey
                                )
                                successfulCalls++
                                response.events.orEmpty().mapNotNull { event ->
                                    TipEngine.analyzeEvent(
                                        event = event,
                                        league = league,
                                        dateKey = dateKey
                                    )
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    }
                }
                jobs.awaitAll().flatten()
            }

            if (successfulCalls == 0) {
                return Result.failure(IllegalStateException("Unable to reach live match data."))
            }

            val deduplicatedTips = fetchedTips
                .associateBy { it.id }
                .values
                .toList()

            if (deduplicatedTips.isNotEmpty()) {
                dao.upsertTips(deduplicatedTips.map { it.toEntity() })
            }
            val threeDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3)
            dao.deleteStaleTips(threeDaysAgo)

            ensureDailyAiCombos(deduplicatedTips)

            Result.success(deduplicatedTips.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun ensureDailyAiCombos(allTips: List<BetTip>) {
        val dateKeys = buildDateKeys()
        val yesterdayKey = dateKeys.getOrNull(0)
        val todayKey = dateKeys.getOrNull(1) ?: return
        val tomorrowKey = dateKeys.getOrNull(2)

        val upcomingPool = allTips.filter {
            !it.isCustom && (it.status == MatchStatus.UPCOMING || it.status == MatchStatus.LIVE) &&
                (it.matchDateKey == todayKey || it.matchDateKey == tomorrowKey)
        }.ifEmpty {
            allTips.filter { !it.isCustom && it.status != MatchStatus.FINISHED }
        }

        if (upcomingPool.isNotEmpty()) {
            val todayLabel = formatDayLabel(0, "Today")
            for (tier in OddTargetTier.entries) {
                val id = "${todayKey}_${tier.name}"
                if (dao.countAiCombo(id) == 0) {
                    val combo = aiComboRepository.selectOddCombo(
                        tier = tier,
                        candidates = upcomingPool,
                        dateKey = todayKey,
                        dateLabel = todayLabel
                    )
                    if (combo.legs.isNotEmpty()) {
                        dao.upsertAiCombo(combo.toEntity())
                    }
                }
            }
        }

        if (yesterdayKey != null) {
            val yesterdayPool = allTips.filter {
                !it.isCustom && it.status == MatchStatus.FINISHED && it.matchDateKey == yesterdayKey
            }.ifEmpty {
                allTips.filter { !it.isCustom && it.status == MatchStatus.FINISHED }
            }
            if (yesterdayPool.size >= 2) {
                val yesterdayLabel = formatDayLabel(-1, "Yesterday")
                for (tier in OddTargetTier.entries) {
                    val id = "${yesterdayKey}_${tier.name}"
                    if (dao.countAiCombo(id) == 0) {
                        val combo = aiComboRepository.selectOddCombo(
                            tier = tier,
                            candidates = yesterdayPool,
                            dateKey = yesterdayKey,
                            dateLabel = "$yesterdayLabel · Settled"
                        )
                        if (combo.legs.isNotEmpty()) {
                            dao.upsertAiCombo(combo.toEntity())
                        }
                    }
                }
            }
        }
    }

    suspend fun generateTodayAiCombo(
        tier: OddTargetTier,
        candidates: List<BetTip>,
        variationSeed: Int
    ): AiComboRecord {
        val todayKey = buildDateKeys()[1]
        val combo = aiComboRepository.selectOddCombo(
            tier = tier,
            candidates = candidates,
            dateKey = todayKey,
            dateLabel = formatDayLabel(0, "Today"),
            variationSeed = variationSeed
        )
        if (combo.legs.isNotEmpty()) {
            dao.upsertAiCombo(combo.toEntity())
        }
        return combo
    }

    suspend fun loadAiComboIntoSlip(record: AiComboRecord) {
        if (record.legs.isEmpty()) return
        dao.clearSlip()
        record.legs.forEach { leg ->
            val itemId = "${leg.tipId}_${leg.marketType.name}"
            dao.upsertSlipItem(
                SlipItemEntity(
                    id = itemId,
                    tipId = leg.tipId,
                    leagueName = leg.leagueName,
                    homeTeam = leg.homeTeam,
                    homeAbbr = leg.homeAbbr,
                    homeLogo = leg.homeLogo,
                    awayTeam = leg.awayTeam,
                    marketType = leg.marketType.name,
                    marketLabel = leg.pickLabel,
                    marketCode = leg.pickCode,
                    confidencePct = leg.confidencePct,
                    decimalOdds = leg.decimalOdds
                )
            )
        }
    }

    suspend fun saveCustomTip(tip: BetTip) {
        dao.upsertTip(tip.toEntity())
    }

    suspend fun clearCachedTips() {
        dao.clearCachedTips()
    }

    suspend fun toggleSlipPick(tip: BetTip, marketType: MarketType) {
        val pick = tip.pickFor(marketType)
        val itemId = "${tip.id}_${marketType.name}"
        if (dao.countSlipItem(itemId) > 0) {
            dao.deleteSlipItem(itemId)
        } else {
            dao.upsertSlipItem(
                SlipItemEntity(
                    id = itemId,
                    tipId = tip.id,
                    leagueName = tip.leagueName,
                    homeTeam = tip.homeTeam,
                    homeAbbr = tip.homeAbbr,
                    homeLogo = tip.homeLogo,
                    awayTeam = tip.awayTeam,
                    marketType = marketType.name,
                    marketLabel = pick.label,
                    marketCode = pick.code,
                    confidencePct = pick.confidencePct,
                    decimalOdds = pick.decimalOdds
                )
            )
        }
    }

    suspend fun removeSlipItem(itemId: String) {
        dao.deleteSlipItem(itemId)
    }

    suspend fun clearSlip() {
        dao.clearSlip()
    }

    private fun buildDateKeys(): List<String> {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US)
        return listOf(-1, 0, 1).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.let {
                formatter.format(it.time)
            }
        }
    }

    private fun formatDayLabel(offsetDays: Int, prefix: String): String {
        val formatter = SimpleDateFormat("MMM d", Locale.US)
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
        return "$prefix (${formatter.format(cal.time)})"
    }
}

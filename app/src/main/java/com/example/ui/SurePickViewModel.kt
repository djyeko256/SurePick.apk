package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TipsRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.VipPackageEngine
import com.example.domain.WeekDayEntry
import com.example.domain.WeekDayFilter
import com.example.domain.WeekSchedule
import com.example.model.BetTip
import com.example.model.ConfidenceTier
import com.example.model.MarketType
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.TipOutcome
import com.example.model.VipPackageTicket
import com.example.model.VipPackageType
import com.example.notifications.VipNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TierFilter(val label: String) {
    ALL("All Picks"),
    BANKER_ONLY("Bankers 84%+"),
    HIGH_PLUS("Safe 75%+")
}

enum class MarketFilter(val label: String, val marketType: MarketType?) {
    ALL("All Markets", null),
    ONE_X_TWO("1X2", MarketType.ONE_X_TWO),
    OVERS("Overs", MarketType.OVERS),
    GG_NG("GG / NG", MarketType.GG_NG),
    CORRECT_SCORE("C/S", MarketType.CORRECT_SCORE)
}

data class SurePickUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val upcomingTips: List<BetTip> = emptyList(),
    val filteredTips: List<BetTip> = emptyList(),
    val bankerOfTheDay: BetTip? = null,
    val finishedTips: List<BetTip> = emptyList(),
    val wonCount: Int = 0,
    val lostCount: Int = 0,
    val winRatePct: Int = 0,
    val tierFilter: TierFilter = TierFilter.ALL,
    val marketFilter: MarketFilter = MarketFilter.ALL,
    val selectedWeekDay: WeekDayFilter? = null,
    val selectedLeagueCode: String? = null,
    val weekDays: List<WeekDayEntry> = WeekSchedule.buildMondayToSundayWeek(),
    val weekDayCounts: Map<WeekDayFilter, Int> = emptyMap(),
    val leagueCounts: Map<String, Int> = emptyMap(),
    val selectedCardMarkets: Map<String, MarketType> = emptyMap(),
    val oddsFormat: OddsFormat = OddsFormat.DECIMAL,
    val defaultMarket: MarketFilter = MarketFilter.ALL,
    val selectedTip: BetTip? = null,
    val selectedVipFilter: VipPackageType? = null,
    val activeVipPackages: List<VipPackageTicket> = emptyList(),
    val pendingVipPackage: VipPackageTicket? = null,
    val settledVipPackages: List<VipPackageTicket> = emptyList(),
    val vipNotificationsEnabled: Boolean = true
) {
    fun activeMarketFor(tip: BetTip): MarketType {
        return selectedCardMarkets[tip.id]
            ?: marketFilter.marketType
            ?: tip.primaryMarketType
    }
}

class SurePickViewModel(
    private val repository: TipsRepository,
    private val preferences: UserPreferencesRepository,
    private val appContext: Context? = null
) : ViewModel() {

    private val isInitialLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val tierFilter = MutableStateFlow(TierFilter.ALL)
    private val marketFilter = MutableStateFlow(MarketFilter.ALL)
    private val selectedWeekDay = MutableStateFlow<WeekDayFilter?>(null)
    private val selectedLeagueCode = MutableStateFlow<String?>(null)
    private val selectedCardMarkets = MutableStateFlow<Map<String, MarketType>>(emptyMap())
    private val selectedTipId = MutableStateFlow<String?>(null)
    private val selectedVipFilter = MutableStateFlow<VipPackageType?>(null)
    private var vipVariationSeed = 1

    private data class RawFilterInputs(
        val tier: TierFilter,
        val market: MarketFilter,
        val weekDay: WeekDayFilter?,
        val leagueCode: String?
    )

    private data class FilterState(
        val tier: TierFilter,
        val market: MarketFilter,
        val weekDay: WeekDayFilter?,
        val leagueCode: String?,
        val cardMarkets: Map<String, MarketType>,
        val oddsFormat: OddsFormat,
        val defaultMarket: MarketFilter,
        val vipNotificationsEnabled: Boolean
    )

    private val savedPrefsFlow = combine(
        preferences.oddsFormat,
        preferences.defaultMarket,
        preferences.vipNotificationsEnabled
    ) { odds, defMarket, vipAlerts ->
        Triple(odds, defMarket, vipAlerts)
    }

    private val filterFlow = combine(
        combine(tierFilter, marketFilter, selectedWeekDay, selectedLeagueCode) { tier, market, weekDay, leagueCode ->
            RawFilterInputs(
                tier = tier,
                market = market,
                weekDay = weekDay,
                leagueCode = leagueCode
            )
        },
        selectedCardMarkets,
        savedPrefsFlow
    ) { raw, cards, (odds, defMarket, vipAlerts) ->
        FilterState(
            tier = raw.tier,
            market = raw.market,
            weekDay = raw.weekDay,
            leagueCode = raw.leagueCode,
            cardMarkets = cards,
            oddsFormat = odds,
            defaultMarket = defMarket,
            vipNotificationsEnabled = vipAlerts
        )
    }

    private data class ModalAndSyncState(
        val initialLoading: Boolean,
        val refreshing: Boolean,
        val error: String?,
        val selectedId: String?,
        val vipFilter: VipPackageType?
    )

    private val modalAndSyncFlow = combine(
        combine(isInitialLoading, isRefreshing, errorMessage) { initLoad, refresh, err ->
            Triple(initLoad, refresh, err)
        },
        selectedTipId,
        selectedVipFilter
    ) { (initLoad, refresh, err), selId, vipFilter ->
        ModalAndSyncState(
            initialLoading = initLoad,
            refreshing = refresh,
            error = err,
            selectedId = selId,
            vipFilter = vipFilter
        )
    }

    val uiState: StateFlow<SurePickUiState> = combine(
        repository.upcomingAndLiveTips,
        repository.finishedTips,
        repository.vipPackages,
        filterFlow,
        modalAndSyncFlow
    ) { upcoming, finished, storedVipPackages, filters, modalSync ->
        val focusMarket = filters.market.marketType
        val sortedUpcoming = upcoming.sortedWith(
            compareByDescending<BetTip> { tip ->
                if (focusMarket != null) tip.pickFor(focusMarket).confidencePct
                else tip.bestPick.confidencePct
            }.thenBy { it.kickoffIso }
        )

        val banker = sortedUpcoming.firstOrNull()

        val weekDays = WeekSchedule.buildMondayToSundayWeek()
        val weekKeys = weekDays.map { it.dateKey }.toSet()
        val allKnown = (sortedUpcoming + finished).distinctBy { it.id }

        val tierAndMarketMatching = allKnown.filter { tip ->
            val activePick = if (focusMarket != null) tip.pickFor(focusMarket) else tip.bestPick
            when (filters.tier) {
                TierFilter.ALL -> true
                TierFilter.BANKER_ONLY -> activePick.confidencePct >= 84 || tip.tier == ConfidenceTier.BANKER
                TierFilter.HIGH_PLUS -> activePick.confidencePct >= 75
            }
        }

        val selectedDayEntry = filters.weekDay?.let { targetDay ->
            weekDays.firstOrNull { it.day == targetDay }
        }

        val weekDayCounts = weekDays.associate { entry ->
            entry.day to tierAndMarketMatching.count { tip ->
                tip.matchDateKey == entry.dateKey &&
                    (filters.leagueCode == null || tip.leagueCode == filters.leagueCode)
            }
        }

        val dayMatching = tierAndMarketMatching.filter { tip ->
            if (selectedDayEntry != null) {
                tip.matchDateKey == selectedDayEntry.dateKey
            } else {
                tip.matchDateKey in weekKeys || tip.status != MatchStatus.FINISHED
            }
        }

        val leagueCounts = dayMatching
            .groupingBy { it.leagueCode }
            .eachCount()

        val filtered = dayMatching
            .filter { tip ->
                filters.leagueCode == null || tip.leagueCode == filters.leagueCode
            }
            .sortedWith(
                compareBy<BetTip> {
                    when (it.status) {
                        MatchStatus.LIVE -> 0
                        MatchStatus.UPCOMING -> 1
                        MatchStatus.FINISHED -> 2
                    }
                }.thenBy { it.matchDateKey }
                    .thenBy { it.kickoffIso }
            )

        val won = finished.count { it.bestPick.outcome == TipOutcome.WON }
        val lost = finished.count { it.bestPick.outcome == TipOutcome.LOST }
        val totalGraded = won + lost
        val winRate = if (totalGraded > 0) ((won * 100.0) / totalGraded).toInt() else 0

        val allKnownById = allKnown.associateBy { it.id }
        val activeSelected = modalSync.selectedId?.let { id -> allKnownById[id] }

        val todayKey = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())

        val syncedVipTickets = storedVipPackages.map { ticket ->
            val updatedLegs = ticket.legs.map { leg ->
                val latestTip = allKnownById[leg.tipId]
                val latestPick = latestTip?.pickFor(leg.marketType)
                if (latestTip != null && latestPick != null) {
                    leg.copy(
                        outcome = latestPick.outcome,
                        matchStatus = latestTip.status,
                        clockDisplay = latestTip.clockDisplay
                    )
                } else {
                    leg
                }
            }
            ticket.copy(legs = updatedLegs)
        }

        val oddsTiers = listOf(
            VipPackageType.ODD_2_PLUS,
            VipPackageType.ODD_4_PLUS,
            VipPackageType.ODD_10_PLUS,
            VipPackageType.OMEGA_30_PLUS
        )

        val activeVipByTier = oddsTiers.mapNotNull { tier ->
            val todayStored = syncedVipTickets.firstOrNull {
                it.dateKey == todayKey && it.packageType == tier
            }

            if (todayStored != null && todayStored.legs.isNotEmpty()) {
                todayStored
            } else if (sortedUpcoming.isNotEmpty()) {
                VipPackageEngine.buildPackage(
                    type = tier,
                    candidates = sortedUpcoming,
                    dateKey = todayKey,
                    dateLabel = "Today · 8:30 AM"
                ).takeIf { it.legs.isNotEmpty() }
            } else {
                syncedVipTickets.firstOrNull { it.packageType == tier && it.legs.isNotEmpty() }
            }
        }

        val pendingPackage = VipPackageEngine.buildPendingPackage(
            activeTickets = activeVipByTier,
            upcomingTips = sortedUpcoming,
            dateKey = todayKey,
            dateLabel = "Active Queue"
        )

        val settledVips = syncedVipTickets
            .filter { it.dateKey != todayKey }
            .sortedWith(compareByDescending<VipPackageTicket> { it.dateKey }.thenBy { it.packageType.ordinal })

        SurePickUiState(
            isInitialLoading = modalSync.initialLoading && sortedUpcoming.isEmpty() && finished.isEmpty(),
            isRefreshing = modalSync.refreshing,
            errorMessage = if (sortedUpcoming.isEmpty() && finished.isEmpty()) modalSync.error else null,
            upcomingTips = sortedUpcoming,
            filteredTips = filtered,
            bankerOfTheDay = banker,
            finishedTips = finished,
            wonCount = won,
            lostCount = lost,
            winRatePct = winRate,
            tierFilter = filters.tier,
            marketFilter = filters.market,
            selectedWeekDay = filters.weekDay,
            selectedLeagueCode = filters.leagueCode,
            weekDays = weekDays,
            weekDayCounts = weekDayCounts,
            leagueCounts = leagueCounts,
            selectedCardMarkets = filters.cardMarkets,
            oddsFormat = filters.oddsFormat,
            defaultMarket = filters.defaultMarket,
            selectedTip = activeSelected,
            selectedVipFilter = modalSync.vipFilter,
            activeVipPackages = activeVipByTier,
            pendingVipPackage = pendingPackage,
            settledVipPackages = settledVips,
            vipNotificationsEnabled = filters.vipNotificationsEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SurePickUiState()
    )

    init {
        viewModelScope.launch {
            marketFilter.value = preferences.defaultMarket.first()
            val ctx = appContext
            if (ctx != null && preferences.vipNotificationsEnabled.first() &&
                VipNotificationHelper.hasNotificationPermission(ctx)
            ) {
                VipNotificationHelper.scheduleDaily830Am(ctx)
            }
        }
        refresh()
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            val result = repository.refreshDailySlate()
            result.onSuccess {
                checkAndNotifyFinishingVipMatches()
            }.onFailure { throwable ->
                errorMessage.value = throwable.message ?: "Unable to fetch daily fixtures."
            }
            isRefreshing.value = false
            isInitialLoading.value = false
        }
    }

    private suspend fun checkAndNotifyFinishingVipMatches() {
        val ctx = appContext ?: return
        if (!preferences.vipNotificationsEnabled.first()) return
        if (!VipNotificationHelper.hasNotificationPermission(ctx)) return

        val todayKey = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())
        val alreadyNotified = preferences.notifiedSettledKeys.first()
        val allTipsById = (repository.upcomingAndLiveTips.first() + repository.finishedTips.first())
            .associateBy { it.id }

        val todayPackages = repository.vipPackages.first()
            .filter { it.dateKey == todayKey }
            .map { ticket ->
                val updatedLegs = ticket.legs.map { leg ->
                    val latestPick = allTipsById[leg.tipId]?.pickFor(leg.marketType)
                    if (latestPick != null) leg.copy(outcome = latestPick.outcome) else leg
                }
                ticket.copy(legs = updatedLegs)
            }

        val newlySettledKeys = mutableSetOf<String>()
        val affectedPackages = mutableListOf<VipPackageTicket>()
        for (ticket in todayPackages) {
            var ticketChanged = false
            for (leg in ticket.legs) {
                val key = "${ticket.id}_${leg.tipId}"
                if (leg.outcome != TipOutcome.PENDING && key !in alreadyNotified) {
                    newlySettledKeys.add(key)
                    ticketChanged = true
                }
            }
            if (ticketChanged) {
                affectedPackages.add(ticket)
            }
        }

        if (newlySettledKeys.isNotEmpty()) {
            val sent = VipNotificationHelper.notifyFinishingUpdate(
                context = ctx,
                settledTickets = affectedPackages,
                newlySettledMatchCount = newlySettledKeys.size
            )
            if (sent) {
                preferences.markSettledNotified(newlySettledKeys)
            }
        }
    }

    fun setTierFilter(filter: TierFilter) {
        tierFilter.value = filter
    }

    fun setMarketFilter(filter: MarketFilter) {
        marketFilter.value = filter
        selectedCardMarkets.value = emptyMap()
    }

    fun setWeekDayFilter(day: WeekDayFilter?) {
        selectedWeekDay.value = if (day != null && selectedWeekDay.value == day) null else day
    }

    fun setLeagueFilter(leagueCode: String?) {
        selectedLeagueCode.value = if (leagueCode != null && selectedLeagueCode.value == leagueCode) null else leagueCode
    }

    fun selectCardMarket(tipId: String, marketType: MarketType) {
        selectedCardMarkets.value = selectedCardMarkets.value + (tipId to marketType)
    }

    fun toggleOddsFormat() {
        viewModelScope.launch {
            val next = if (uiState.value.oddsFormat == OddsFormat.DECIMAL) {
                OddsFormat.AMERICAN
            } else {
                OddsFormat.DECIMAL
            }
            preferences.setOddsFormat(next)
        }
    }

    fun setOddsFormat(format: OddsFormat) {
        viewModelScope.launch {
            preferences.setOddsFormat(format)
        }
    }

    fun setDefaultMarket(market: MarketFilter) {
        marketFilter.value = market
        selectedCardMarkets.value = emptyMap()
        viewModelScope.launch {
            preferences.setDefaultMarket(market)
        }
    }

    fun clearCacheAndResync() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            repository.clearCachedTips()
            val result = repository.refreshDailySlate()
            result.onFailure { throwable ->
                errorMessage.value = throwable.message ?: "Unable to fetch daily fixtures."
            }
            isRefreshing.value = false
            isInitialLoading.value = false
        }
    }

    fun openTipDetail(tip: BetTip) {
        selectedTipId.value = tip.id
    }

    fun openTipDetailById(tipId: String) {
        val exists = (uiState.value.upcomingTips + uiState.value.finishedTips).any { it.id == tipId }
        if (exists) {
            selectedTipId.value = tipId
        }
    }

    fun closeTipDetail() {
        selectedTipId.value = null
    }

    fun selectVipFilter(type: VipPackageType?) {
        selectedVipFilter.value = if (selectedVipFilter.value == type) null else type
    }

    fun openVipFilter(type: VipPackageType?) {
        selectedVipFilter.value = type
    }

    fun regenerateVipPackage(type: VipPackageType) {
        if (type == VipPackageType.PENDING) {
            refresh()
            return
        }
        val candidates = uiState.value.upcomingTips
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            vipVariationSeed++
            repository.regenerateVipPackage(
                type = type,
                candidates = candidates,
                variationSeed = vipVariationSeed
            )
        }
    }

    fun setVipNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setVipNotificationsEnabled(enabled)
            val ctx = appContext ?: return@launch
            if (enabled) {
                VipNotificationHelper.ensureChannels(ctx)
                VipNotificationHelper.scheduleDaily830Am(ctx)
            } else {
                VipNotificationHelper.cancelDaily830Am(ctx)
            }
        }
    }

    fun sendDailyVipAlertNow(context: Context): Boolean {
        val snapshot = uiState.value
        return VipNotificationHelper.notifyDailyRelease(
            context = context,
            tickets = snapshot.activeVipPackages,
            pendingTicket = snapshot.pendingVipPackage,
            oddsFormat = snapshot.oddsFormat
        )
    }
}

class SurePickViewModelFactory(
    private val repository: TipsRepository,
    private val preferences: UserPreferencesRepository,
    private val appContext: Context? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SurePickViewModel(repository, preferences, appContext) as T
    }
}

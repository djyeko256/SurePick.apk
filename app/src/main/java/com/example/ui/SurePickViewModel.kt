package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TipsRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.AiComboRepository
import com.example.domain.OddComboSelector
import com.example.domain.PlaceholderAiComboRepository
import com.example.domain.TipEngine
import com.example.model.AiComboRecord
import com.example.model.AiPerformanceReview
import com.example.model.BetTip
import com.example.model.ConfidenceTier
import com.example.model.MarketType
import com.example.model.OddTargetTier
import com.example.model.OddsFormat
import com.example.model.SlipItem
import com.example.model.SportType
import com.example.model.TierPerformanceStats
import com.example.model.TipOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SportFilter(val label: String) {
    ALL("All Sports"),
    SOCCER("Football"),
    BASKETBALL("Basketball")
}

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
    val safeDoublePicks: List<BetTip> = emptyList(),
    val slipItems: List<SlipItem> = emptyList(),
    val slipItemIds: Set<String> = emptySet(),
    val finishedTips: List<BetTip> = emptyList(),
    val wonCount: Int = 0,
    val lostCount: Int = 0,
    val winRatePct: Int = 0,
    val sportFilter: SportFilter = SportFilter.ALL,
    val tierFilter: TierFilter = TierFilter.ALL,
    val marketFilter: MarketFilter = MarketFilter.ALL,
    val selectedCardMarkets: Map<String, MarketType> = emptyMap(),
    val oddsFormat: OddsFormat = OddsFormat.DECIMAL,
    val defaultMarket: MarketFilter = MarketFilter.ALL,
    val defaultSport: SportFilter = SportFilter.ALL,
    val stakeInput: String = "20",
    val selectedTip: BetTip? = null,
    val isCustomSheetOpen: Boolean = false,
    val customAnalysisTip: BetTip? = null,
    val aiComboRecords: List<AiComboRecord> = emptyList(),
    val todayOdd5Combo: AiComboRecord? = null,
    val todayOdd510Combo: AiComboRecord? = null,
    val todayOdd10Combo: AiComboRecord? = null,
    val odd5Stats: TierPerformanceStats = TierPerformanceStats(
        tier = OddTargetTier.ODD_5,
        totalTickets = 0,
        wonTickets = 0,
        lostTickets = 0,
        pendingTickets = 0,
        totalLegs = 0,
        wonLegs = 0,
        gradedLegs = 0,
        avgTicketOdds = 0.0,
        netUnits = 0.0
    ),
    val odd510Stats: TierPerformanceStats = TierPerformanceStats(
        tier = OddTargetTier.ODD_5_10,
        totalTickets = 0,
        wonTickets = 0,
        lostTickets = 0,
        pendingTickets = 0,
        totalLegs = 0,
        wonLegs = 0,
        gradedLegs = 0,
        avgTicketOdds = 0.0,
        netUnits = 0.0
    ),
    val odd10Stats: TierPerformanceStats = TierPerformanceStats(
        tier = OddTargetTier.ODD_10,
        totalTickets = 0,
        wonTickets = 0,
        lostTickets = 0,
        pendingTickets = 0,
        totalLegs = 0,
        wonLegs = 0,
        gradedLegs = 0,
        avgTicketOdds = 0.0,
        netUnits = 0.0
    ),
    val aiPerformanceReview: AiPerformanceReview? = null,
    val isGeneratingAiCombo: Boolean = false,
    val isReviewingPerformance: Boolean = false
) {
    fun activeMarketFor(tip: BetTip): MarketType {
        return selectedCardMarkets[tip.id]
            ?: marketFilter.marketType
            ?: tip.primaryMarketType
    }

    fun isInSlip(tipId: String, marketType: MarketType): Boolean {
        return slipItemIds.contains("${tipId}_${marketType.name}")
    }
}

class SurePickViewModel(
    private val repository: TipsRepository,
    private val preferences: UserPreferencesRepository,
    private val aiComboRepository: AiComboRepository = PlaceholderAiComboRepository()
) : ViewModel() {

    private val isInitialLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val sportFilter = MutableStateFlow(SportFilter.ALL)
    private val tierFilter = MutableStateFlow(TierFilter.ALL)
    private val marketFilter = MutableStateFlow(MarketFilter.ALL)
    private val selectedCardMarkets = MutableStateFlow<Map<String, MarketType>>(emptyMap())
    private val stakeInput = MutableStateFlow("20")
    private val selectedTipId = MutableStateFlow<String?>(null)
    private val isCustomSheetOpen = MutableStateFlow(false)
    private val customAnalysisTipId = MutableStateFlow<String?>(null)
    private val aiPerformanceReview = MutableStateFlow<AiPerformanceReview?>(null)
    private val isGeneratingAiCombo = MutableStateFlow(false)
    private val isReviewingPerformance = MutableStateFlow(false)
    private var comboVariationSeed = 1

    private data class FilterState(
        val sport: SportFilter,
        val tier: TierFilter,
        val market: MarketFilter,
        val cardMarkets: Map<String, MarketType>,
        val stake: String,
        val oddsFormat: OddsFormat,
        val defaultMarket: MarketFilter,
        val defaultSport: SportFilter
    )

    private val savedPrefsFlow = combine(
        preferences.oddsFormat,
        preferences.defaultMarket,
        preferences.defaultSport
    ) { odds, defMarket, defSport ->
        Triple(odds, defMarket, defSport)
    }

    private val filterFlow = combine(
        combine(sportFilter, tierFilter, marketFilter) { sport, tier, market ->
            Triple(sport, tier, market)
        },
        combine(selectedCardMarkets, stakeInput) { cards, stake ->
            cards to stake
        },
        savedPrefsFlow
    ) { (sport, tier, market), (cards, stake), (odds, defMarket, defSport) ->
        FilterState(
            sport = sport,
            tier = tier,
            market = market,
            cardMarkets = cards,
            stake = stake,
            oddsFormat = odds,
            defaultMarket = defMarket,
            defaultSport = defSport
        )
    }

    private data class ModalAndSyncState(
        val initialLoading: Boolean,
        val refreshing: Boolean,
        val error: String?,
        val selectedId: String?,
        val customSheetOpen: Boolean,
        val customTipId: String?
    )

    private val modalAndSyncFlow = combine(
        combine(isInitialLoading, isRefreshing, errorMessage) { initLoad, refresh, err ->
            Triple(initLoad, refresh, err)
        },
        combine(selectedTipId, isCustomSheetOpen, customAnalysisTipId) { selId, customOpen, customId ->
            Triple(selId, customOpen, customId)
        }
    ) { (initLoad, refresh, err), (selId, customOpen, customId) ->
        ModalAndSyncState(
            initialLoading = initLoad,
            refreshing = refresh,
            error = err,
            selectedId = selId,
            customSheetOpen = customOpen,
            customTipId = customId
        )
    }

    private data class AiFlowState(
        val combos: List<AiComboRecord>,
        val review: AiPerformanceReview?,
        val generating: Boolean,
        val reviewing: Boolean
    )

    private val aiStateFlow = combine(
        repository.aiCombos,
        combine(aiPerformanceReview, isGeneratingAiCombo, isReviewingPerformance) { rev, gen, reviewing ->
            Triple(rev, gen, reviewing)
        }
    ) { combos, (rev, gen, reviewing) ->
        AiFlowState(
            combos = combos,
            review = rev,
            generating = gen,
            reviewing = reviewing
        )
    }

    private val slipAndAiFlow = combine(repository.slipItems, aiStateFlow) { slip, ai ->
        slip to ai
    }

    val uiState: StateFlow<SurePickUiState> = combine(
        repository.upcomingAndLiveTips,
        repository.finishedTips,
        slipAndAiFlow,
        filterFlow,
        modalAndSyncFlow
    ) { upcoming, finished, (slip, aiState), filters, modalSync ->
        val focusMarket = filters.market.marketType
        val sortedUpcoming = upcoming.sortedWith(
            compareByDescending<BetTip> { tip -> tip.isCustom }
                .thenByDescending { tip ->
                    if (focusMarket != null) tip.pickFor(focusMarket).confidencePct
                    else tip.bestPick.confidencePct
                }
                .thenBy { it.kickoffIso }
        )

        val banker = sortedUpcoming.firstOrNull { !it.isCustom } ?: sortedUpcoming.firstOrNull()
        val safeDouble = sortedUpcoming.filter { !it.isCustom }.take(2)
            .ifEmpty { sortedUpcoming.take(2) }

        val filtered = sortedUpcoming.filter { tip ->
            val sportOk = when (filters.sport) {
                SportFilter.ALL -> true
                SportFilter.SOCCER -> tip.sport == SportType.SOCCER
                SportFilter.BASKETBALL -> tip.sport == SportType.BASKETBALL
            }
            val activePick = if (focusMarket != null) tip.pickFor(focusMarket) else tip.bestPick
            val tierOk = when (filters.tier) {
                TierFilter.ALL -> true
                TierFilter.BANKER_ONLY -> activePick.confidencePct >= 84 || tip.tier == ConfidenceTier.BANKER
                TierFilter.HIGH_PLUS -> activePick.confidencePct >= 75
            }
            sportOk && tierOk
        }

        val won = finished.count { it.bestPick.outcome == TipOutcome.WON }
        val lost = finished.count { it.bestPick.outcome == TipOutcome.LOST }
        val totalGraded = won + lost
        val winRate = if (totalGraded > 0) ((won * 100.0) / totalGraded).toInt() else 0

        val allKnown = sortedUpcoming + finished
        val allKnownById = allKnown.associateBy { it.id }
        val activeSelected = modalSync.selectedId?.let { id -> allKnownById[id] }
        val activeCustom = modalSync.customTipId?.let { id -> allKnownById[id] }

        // Reactively sync every AI combo leg's live outcome against latest ESPN fixtures
        val syncedCombos = aiState.combos.map { record ->
            val updatedLegs = record.legs.map { leg ->
                val latestPick = allKnownById[leg.tipId]?.pickFor(leg.marketType)
                if (latestPick != null) leg.copy(outcome = latestPick.outcome) else leg
            }
            record.copy(legs = updatedLegs)
        }

        val todayKey = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())
        val todayOdd5 = syncedCombos.firstOrNull {
            it.dateKey == todayKey && it.tier == OddTargetTier.ODD_5
        } ?: syncedCombos.firstOrNull { it.tier == OddTargetTier.ODD_5 }
        val todayOdd510 = syncedCombos.firstOrNull {
            it.dateKey == todayKey && it.tier == OddTargetTier.ODD_5_10
        } ?: syncedCombos.firstOrNull { it.tier == OddTargetTier.ODD_5_10 }
        val todayOdd10 = syncedCombos.firstOrNull {
            it.dateKey == todayKey && it.tier == OddTargetTier.ODD_10
        } ?: syncedCombos.firstOrNull { it.tier == OddTargetTier.ODD_10 }

        val odd5Stats = OddComboSelector.computePerformanceStats(OddTargetTier.ODD_5, syncedCombos)
        val odd510Stats = OddComboSelector.computePerformanceStats(OddTargetTier.ODD_5_10, syncedCombos)
        val odd10Stats = OddComboSelector.computePerformanceStats(OddTargetTier.ODD_10, syncedCombos)

        SurePickUiState(
            isInitialLoading = modalSync.initialLoading && sortedUpcoming.isEmpty() && finished.isEmpty(),
            isRefreshing = modalSync.refreshing,
            errorMessage = if (sortedUpcoming.isEmpty() && finished.isEmpty()) modalSync.error else null,
            upcomingTips = sortedUpcoming,
            filteredTips = filtered,
            bankerOfTheDay = banker,
            safeDoublePicks = safeDouble,
            slipItems = slip,
            slipItemIds = slip.map { it.id }.toSet(),
            finishedTips = finished,
            wonCount = won,
            lostCount = lost,
            winRatePct = winRate,
            sportFilter = filters.sport,
            tierFilter = filters.tier,
            marketFilter = filters.market,
            selectedCardMarkets = filters.cardMarkets,
            oddsFormat = filters.oddsFormat,
            defaultMarket = filters.defaultMarket,
            defaultSport = filters.defaultSport,
            stakeInput = filters.stake,
            selectedTip = activeSelected,
            isCustomSheetOpen = modalSync.customSheetOpen,
            customAnalysisTip = activeCustom,
            aiComboRecords = syncedCombos,
            todayOdd5Combo = todayOdd5,
            todayOdd510Combo = todayOdd510,
            todayOdd10Combo = todayOdd10,
            odd5Stats = odd5Stats,
            odd510Stats = odd510Stats,
            odd10Stats = odd10Stats,
            aiPerformanceReview = aiState.review,
            isGeneratingAiCombo = aiState.generating,
            isReviewingPerformance = aiState.reviewing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SurePickUiState()
    )

    init {
        viewModelScope.launch {
            val savedStake = preferences.stakeUnit.first()
            val formatted = if (savedStake % 1.0 == 0.0) savedStake.toInt().toString() else savedStake.toString()
            stakeInput.value = formatted
            marketFilter.value = preferences.defaultMarket.first()
            sportFilter.value = preferences.defaultSport.first()
        }
        refresh()
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            val result = repository.refreshDailySlate()
            result.onFailure { throwable ->
                errorMessage.value = throwable.message ?: "Unable to fetch daily fixtures."
            }
            isRefreshing.value = false
            isInitialLoading.value = false
        }
    }

    fun setSportFilter(filter: SportFilter) {
        sportFilter.value = filter
    }

    fun setTierFilter(filter: TierFilter) {
        tierFilter.value = filter
    }

    fun setMarketFilter(filter: MarketFilter) {
        marketFilter.value = filter
        selectedCardMarkets.value = emptyMap()
    }

    fun selectCardMarket(tipId: String, marketType: MarketType) {
        selectedCardMarkets.value = selectedCardMarkets.value + (tipId to marketType)
    }

    fun toggleSlipPick(tip: BetTip, marketType: MarketType) {
        viewModelScope.launch {
            repository.toggleSlipPick(tip, marketType)
        }
    }

    fun removeSlipItem(itemId: String) {
        viewModelScope.launch {
            repository.removeSlipItem(itemId)
        }
    }

    fun clearSlip() {
        viewModelScope.launch {
            repository.clearSlip()
        }
    }

    fun loadSafeDoubleIntoSlip() {
        val topTwo = uiState.value.safeDoublePicks
        if (topTwo.isEmpty()) return
        val activeFilterMarket = uiState.value.marketFilter.marketType
        viewModelScope.launch {
            repository.clearSlip()
            topTwo.forEach { tip ->
                val market = activeFilterMarket ?: tip.primaryMarketType
                repository.toggleSlipPick(tip, market)
            }
        }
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

    fun setDefaultSport(sport: SportFilter) {
        sportFilter.value = sport
        viewModelScope.launch {
            preferences.setDefaultSport(sport)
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

    fun updateStakeInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == '.' }
        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 7) {
            stakeInput.value = cleaned
            cleaned.toDoubleOrNull()?.let { value ->
                if (value > 0) {
                    viewModelScope.launch { preferences.setStakeUnit(value) }
                }
            }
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

    fun regenerateAiCombo(tier: OddTargetTier) {
        val candidates = uiState.value.upcomingTips.filter { !it.isCustom }
            .ifEmpty { uiState.value.upcomingTips }
        if (candidates.isEmpty() || isGeneratingAiCombo.value) return
        viewModelScope.launch {
            isGeneratingAiCombo.value = true
            try {
                comboVariationSeed++
                repository.generateTodayAiCombo(
                    tier = tier,
                    candidates = candidates,
                    variationSeed = comboVariationSeed
                )
            } finally {
                isGeneratingAiCombo.value = false
            }
        }
    }

    fun loadAiComboIntoSlip(record: AiComboRecord) {
        viewModelScope.launch {
            repository.loadAiComboIntoSlip(record)
        }
    }

    fun generatePerformanceReview() {
        if (isReviewingPerformance.value) return
        viewModelScope.launch {
            isReviewingPerformance.value = true
            try {
                val snapshot = uiState.value
                aiPerformanceReview.value = aiComboRepository.reviewPerformance(
                    odd5Stats = snapshot.odd5Stats,
                    odd10Stats = snapshot.odd10Stats,
                    records = snapshot.aiComboRecords
                )
            } finally {
                isReviewingPerformance.value = false
            }
        }
    }

    fun openCustomSheet() {
        isCustomSheetOpen.value = true
    }

    fun closeCustomSheet() {
        isCustomSheetOpen.value = false
    }

    fun analyzeCustomMatch(
        homeTeam: String,
        awayTeam: String,
        sport: SportType,
        homeWins: Int,
        homeDraws: Int,
        homeLosses: Int,
        awayWins: Int,
        awayDraws: Int,
        awayLosses: Int
    ) {
        val tip = TipEngine.analyzeCustomMatch(
            homeTeamName = homeTeam,
            awayTeamName = awayTeam,
            sport = sport,
            homeWins = homeWins,
            homeDraws = homeDraws,
            homeLosses = homeLosses,
            awayWins = awayWins,
            awayDraws = awayDraws,
            awayLosses = awayLosses
        )
        viewModelScope.launch {
            repository.saveCustomTip(tip)
            customAnalysisTipId.value = tip.id
        }
    }
}

class SurePickViewModelFactory(
    private val repository: TipsRepository,
    private val preferences: UserPreferencesRepository,
    private val aiComboRepository: AiComboRepository = PlaceholderAiComboRepository()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SurePickViewModel(repository, preferences, aiComboRepository) as T
    }
}

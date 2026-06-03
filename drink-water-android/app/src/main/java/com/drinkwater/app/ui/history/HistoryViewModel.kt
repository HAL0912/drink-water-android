package com.drinkwater.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drinkwater.app.data.local.AppDatabase
import com.drinkwater.app.data.model.*
import com.drinkwater.app.data.repository.WaterRepository
import com.drinkwater.app.domain.DrinkWaterEngine
import com.drinkwater.app.i18n.I18n
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDateTime

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = WaterRepository(AppDatabase.getInstance(application))

    private val _history = MutableStateFlow<List<HistoryItem>>(emptyList())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private val _gardenState = MutableStateFlow(GardenState())
    val gardenState: StateFlow<GardenState> = _gardenState.asStateFlow()

    private val _toastMessage = MutableStateFlow("")
    val toastMessage: StateFlow<String> = _toastMessage.asStateFlow()

    // Rest countdown: seconds remaining until the current rest break ends
    private val _restRemainingSeconds = MutableStateFlow(0)
    val restRemainingSeconds: StateFlow<Int> = _restRemainingSeconds.asStateFlow()

    // Rest cooldown: seconds remaining until cooldown expires (0 = ready)
    private val _restCooldownRemainingSeconds = MutableStateFlow(0)
    val restCooldownRemainingSeconds: StateFlow<Int> = _restCooldownRemainingSeconds.asStateFlow()

    // Show rest duration picker dialog
    private val _showRestDurationDialog = MutableStateFlow(false)
    val showRestDurationDialog: StateFlow<Boolean> = _showRestDurationDialog.asStateFlow()

    // Available rest duration options
    val restBreakOptions = DrinkWaterEngine.restBreakOptions()

    // Currently selected seed type for planting (direct-click mode)
    private val _selectedSeedType = MutableStateFlow(GardenState.BASIC_SEED_TYPE)
    val selectedSeedType: StateFlow<String> = _selectedSeedType.asStateFlow()

    // Available seed entries with count > 0
    val availableSeeds: StateFlow<List<Pair<String, Int>>> = combine(
        _gardenState, _selectedSeedType
    ) { garden, selected ->
        garden.seeds
            .filter { it.count > 0 }
            .map { it.seedType to it.count }
            .also { entries ->
                // Auto-select first available seed if current selection has none
                if (entries.none { it.first == selected } && entries.isNotEmpty()) {
                    _selectedSeedType.value = entries.first().first
                }
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedProduceForExchange = MutableStateFlow<String?>(null)
    val selectedProduceForExchange: StateFlow<String?> = _selectedProduceForExchange.asStateFlow()

    // Countdown job
    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            refresh()
            startCountdownIfNeeded()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _history.value = repo.getHistory(90)
            _gardenState.value = repo.getGardenState()
        }
    }

    private fun startCountdownIfNeeded() {
        countdownJob?.cancel()
        val rest = _gardenState.value.rest
        if (rest.active) {
            countdownJob = viewModelScope.launch {
                while (isActive) {
                    tickRestCountdown()
                    delay(1000)
                }
            }
        } else {
            countdownJob = viewModelScope.launch {
                while (isActive) {
                    tickCooldown()
                    delay(1000)
                }
            }
        }
    }

    private fun tickRestCountdown() {
        val garden = _gardenState.value
        val rest = garden.rest
        if (!rest.active) {
            countdownJob?.cancel()
            startCountdownIfNeeded()
            return
        }
        val endsAt = DrinkWaterEngine.parseDateTime(rest.endsAt)
        val now = LocalDateTime.now()
        val remaining = if (endsAt != null) {
            java.time.Duration.between(now, endsAt).seconds.coerceAtLeast(0)
        } else 0

        _restRemainingSeconds.value = remaining.toInt()

        // Auto-complete when finished
        if (remaining <= 0) {
            viewModelScope.launch {
                try {
                    _gardenState.value = repo.completeRestBreak()
                    _restRemainingSeconds.value = 0
                    showToast("message.restCompleted", "ok", "")
                    countdownJob?.cancel()
                    startCountdownIfNeeded()
                } catch (_: Exception) {}
            }
        }
    }

    private fun tickCooldown() {
        val garden = _gardenState.value
        val rest = garden.rest
        if (rest.active) {
            countdownJob?.cancel()
            startCountdownIfNeeded()
            return
        }
        val cooldownEnd = DrinkWaterEngine.parseDateTime(rest.cooldownEndsAt)
        val now = LocalDateTime.now()
        val remaining = if (cooldownEnd != null && cooldownEnd.isAfter(now)) {
            java.time.Duration.between(now, cooldownEnd).seconds.coerceAtLeast(0)
        } else 0
        _restCooldownRemainingSeconds.value = remaining.toInt()
    }

    fun setSelectedSeedType(seedType: String) { _selectedSeedType.value = seedType }

    fun plantSeed(dayKey: String, seedType: String) {
        viewModelScope.launch {
            try {
                _gardenState.value = repo.plantSeed(dayKey, seedType)
                showToast("message.seedPlanted", "day", I18n.formatShortDay(dayKey))
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun harvestCrop(dayKey: String) {
        viewModelScope.launch {
            try {
                _gardenState.value = repo.harvestCrop(dayKey)
                showToast("message.cropHarvested", "day", I18n.formatShortDay(dayKey))
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun exchangeProduce(sourceCropType: String, targetSeedType: String) {
        viewModelScope.launch {
            try {
                val seedName = DrinkWaterEngine.seedDisplayName(targetSeedType, I18n.locale.name.lowercase().replace("_", "-"))
                _gardenState.value = repo.exchangeProduce(sourceCropType, targetSeedType)
                _selectedProduceForExchange.value = null
                showToast("message.exchangeSuccess", "seed", seedName)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun showRestDurationDialog() { _showRestDurationDialog.value = true }
    fun dismissRestDurationDialog() { _showRestDurationDialog.value = false }

    fun startRestBreak(durationSeconds: Int) {
        viewModelScope.launch {
            try {
                dismissRestDurationDialog()
                _gardenState.value = repo.startRestBreak(durationSeconds)
                startCountdownIfNeeded()
                showToast("message.restStarted", "ok", "")
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun cancelRestBreak() {
        viewModelScope.launch {
            try {
                _gardenState.value = repo.cancelRestBreak()
                _restRemainingSeconds.value = 0
                countdownJob?.cancel()
                startCountdownIfNeeded()
                showToast("message.restCancelled", "ok", "")
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun showExchangeDialog(cropType: String) { _selectedProduceForExchange.value = cropType }
    fun dismissExchangeDialog() { _selectedProduceForExchange.value = null }

    private fun showToast(key: String, argKey: String, argValue: Any) {
        val msg = I18n.get(key, argKey to argValue)
        _toastMessage.value = msg
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000)
            if (_toastMessage.value == msg) _toastMessage.value = ""
        }
    }
}

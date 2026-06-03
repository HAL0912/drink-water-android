package com.drinkwater.app.ui.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drinkwater.app.data.local.AppDatabase
import com.drinkwater.app.data.model.*
import com.drinkwater.app.data.remote.ApiClient
import com.drinkwater.app.data.remote.UpsertStatsRequest
import com.drinkwater.app.data.repository.WaterRepository
import com.drinkwater.app.i18n.I18n
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = WaterRepository(AppDatabase.getInstance(application))
    private val api = ApiClient.apiService

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _entries = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val entries: StateFlow<List<LeaderboardEntry>> = _entries.asStateFlow()

    private val _circles = MutableStateFlow<List<CircleSummary>>(emptyList())
    val circles: StateFlow<List<CircleSummary>> = _circles.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _circleCodeInput = MutableStateFlow("")
    val circleCodeInput: StateFlow<String> = _circleCodeInput.asStateFlow()

    private val _circleNameInput = MutableStateFlow("")
    val circleNameInput: StateFlow<String> = _circleNameInput.asStateFlow()

    private val _metric = MutableStateFlow("intake")
    val metric: StateFlow<String> = _metric.asStateFlow()

    private val _displayName = MutableStateFlow("")
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private val _toastMessage = MutableStateFlow("")
    val toastMessage: StateFlow<String> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val s = repo.getSettings()
            _settings.value = s
            _displayName.value = s.displayName
            if (s.deviceId.isNotBlank()) loadCircles()
            if (s.activeCircleCode.isNotBlank()) refreshLeaderboard()
        }
    }

    fun setCircleCodeInput(v: String) { _circleCodeInput.value = v }
    fun setCircleNameInput(v: String) { _circleNameInput.value = v }
    fun setDisplayName(v: String) { _displayName.value = v }
    fun setMetric(v: String) {
        _metric.value = v
        viewModelScope.launch { refreshLeaderboard() }
    }

    fun refreshLeaderboard() {
        viewModelScope.launch {
            val s = _settings.value
            if (s.activeCircleCode.isBlank()) return@launch
            _loading.value = true
            try {
                val now = java.time.LocalDateTime.now()
                val dayKey = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                // Sync stats first
                val status = repo.getTodayStatus()
                api.upsertStats(UpsertStatsRequest(
                    s.deviceId, s.activeCircleCode, dayKey,
                    status.actualIntakeMl, status.targetMl
                ))
                val result = api.getLeaderboard(s.activeCircleCode, dayKey, _metric.value)
                _entries.value = result.leaderboard
            } catch (_: Exception) {}
            _loading.value = false
        }
    }

    private suspend fun loadCircles() {
        try {
            _circles.value = api.listCircles(_settings.value.deviceId).circles
        } catch (_: Exception) {}
    }

    fun saveDisplayName() {
        viewModelScope.launch {
            try {
                val name = _displayName.value.trim().take(32)
                val s = _settings.value.copy(displayName = name)
                val saved = repo.saveSettings(s)
                _settings.value = saved
                // Sync to cloud
                try {
                    api.bootstrap(
                        com.drinkwater.app.data.remote.BootstrapRequest(saved.deviceId, name)
                    )
                } catch (_: Exception) {}
                showToast("leaderboard.displayNameSaved", "name", name)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun createCircle() {
        viewModelScope.launch {
            try {
                // Re-read settings to get latest deviceId (auto-generated if first run)
                val s = repo.getSettings()
                _settings.value = s
                if (s.deviceId.isBlank()) {
                    showToast("common.error", "error", "Device ID is empty, please restart the app.")
                    return@launch
                }
                val name = _circleNameInput.value.trim()
                val result = api.createCircle(
                    com.drinkwater.app.data.remote.CreateCircleRequest(s.deviceId, name.ifEmpty { null })
                )
                val saved = repo.saveSettings(s.copy(
                    activeCircleCode = result.circleCode,
                    activeCircleName = result.circleName ?: ""
                ))
                _settings.value = saved
                _circleNameInput.value = ""
                loadCircles()
                refreshLeaderboard()
                showToast("message.circleCreated", "code", result.circleCode)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun joinCircle() {
        viewModelScope.launch {
            try {
                // Re-read settings to get latest deviceId (auto-generated if first run)
                val s = repo.getSettings()
                _settings.value = s
                if (s.deviceId.isBlank()) {
                    showToast("common.error", "error", "Device ID is empty, please restart the app.")
                    return@launch
                }
                val code = _circleCodeInput.value.trim().uppercase()
                val result = api.joinCircle(
                    com.drinkwater.app.data.remote.JoinCircleRequest(s.deviceId, code)
                )
                val saved = repo.saveSettings(s.copy(
                    activeCircleCode = result.circleCode,
                    activeCircleName = result.circleName ?: ""
                ))
                _settings.value = saved
                _circleCodeInput.value = ""
                loadCircles()
                refreshLeaderboard()
                showToast("message.circleJoined", "code", result.circleCode)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun selectCircle(circle: CircleSummary) {
        viewModelScope.launch {
            val saved = repo.saveSettings(_settings.value.copy(
                activeCircleCode = circle.circleCode,
                activeCircleName = circle.circleName ?: ""
            ))
            _settings.value = saved
            refreshLeaderboard()
        }
    }

    private fun showToast(key: String, argKey: String, argValue: Any) {
        val msg = I18n.get(key, argKey to argValue)
        _toastMessage.value = msg
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000)
            if (_toastMessage.value == msg) _toastMessage.value = ""
        }
    }
}

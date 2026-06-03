package com.drinkwater.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drinkwater.app.data.local.AppDatabase
import com.drinkwater.app.data.model.Settings
import com.drinkwater.app.data.repository.WaterRepository
import com.drinkwater.app.i18n.I18n
import com.drinkwater.app.i18n.Locale as AppLocale
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = WaterRepository(AppDatabase.getInstance(application))

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _draft = MutableStateFlow(Settings())
    val draft: StateFlow<Settings> = _draft.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _toastMessage = MutableStateFlow("")
    val toastMessage: StateFlow<String> = _toastMessage.asStateFlow()

    // Derived reminder meta
    val reminderMeta: StateFlow<Pair<Int, Int>> = _draft.map { d ->
        val interval = Settings.derivedReminderInterval(d.dailyTargetMl, d.cupSizeMl, d.activeStartHour, d.activeEndHour)
        val drinksPerDay = ((d.dailyTargetMl + d.cupSizeMl.coerceAtLeast(1) - 1) / d.cupSizeMl.coerceAtLeast(1)).coerceAtLeast(1)
        drinksPerDay to interval
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 8 to 60)

    init {
        viewModelScope.launch {
            val s = repo.getSettings()
            _settings.value = s
            _draft.value = s
        }
    }

    fun updateDraft(transform: (Settings) -> Settings) {
        _draft.value = transform(_draft.value)
    }

    fun save() {
        viewModelScope.launch {
            _saving.value = true
            try {
                val sanitized = _draft.value.sanitize()
                val saved = repo.saveSettings(sanitized)
                _settings.value = saved
                _draft.value = saved

                // Apply locale
                val locale = if (saved.locale == "en-US") AppLocale.EN_US else AppLocale.ZH_CN
                I18n.locale = locale

                showToast("message.settingsSaved", "ok", "")
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            } finally {
                _saving.value = false
            }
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

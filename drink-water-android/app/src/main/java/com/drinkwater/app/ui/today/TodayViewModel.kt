package com.drinkwater.app.ui.today

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drinkwater.app.data.local.AppDatabase
import com.drinkwater.app.data.model.Settings
import com.drinkwater.app.data.model.TodayStatus
import com.drinkwater.app.data.repository.WaterRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TodayViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = WaterRepository(AppDatabase.getInstance(application))
    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _status = MutableStateFlow<TodayStatus?>(null)
    val status: StateFlow<TodayStatus?> = _status.asStateFlow()

    private val _quickAmount = MutableStateFlow(250)
    val quickAmount: StateFlow<Int> = _quickAmount.asStateFlow()

    private val _toastMessage = MutableStateFlow("")
    val toastMessage: StateFlow<String> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _settings.value = repo.getSettings()
            _status.value = repo.getTodayStatus()
        }
    }

    fun setQuickAmount(amount: Int) {
        _quickAmount.value = amount.coerceAtLeast(_settings.value.cupStepMl.coerceAtLeast(10))
    }

    fun refresh() {
        viewModelScope.launch {
            _settings.value = repo.getSettings()
            _status.value = repo.getTodayStatus()
        }
    }

    fun logDrink(amountMl: Int) {
        viewModelScope.launch {
            try {
                _status.value = repo.logDrink(amountMl)
                showToast("message.logged", "amount", amountMl)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun undoLastDrink() {
        viewModelScope.launch {
            try {
                val prevAmount = _status.value?.lastLoggedAmountMl ?: 0
                _status.value = repo.undoLastDrink()
                showToast("message.undo", "amount", prevAmount)
            } catch (e: Exception) {
                showToast("common.error", "error", e.message.orEmpty())
            }
        }
    }

    fun snooze() {
        viewModelScope.launch {
            _status.value = repo.dismissOrSnooze()
        }
    }

    private fun showToast(key: String, argKey: String, argValue: Any) {
        val msg = com.drinkwater.app.i18n.I18n.get(key, argKey to argValue)
        _toastMessage.value = msg
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000)
            if (_toastMessage.value == msg) _toastMessage.value = ""
        }
    }
}

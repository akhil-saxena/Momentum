package com.momentum.app.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.util.NotificationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(false)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(20)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(0)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    init {
        viewModelScope.launch {
            _darkMode.value = settingsDao.get("dark_mode") == "true"
            _notificationsEnabled.value = settingsDao.get("notifications_enabled") == "true"
            _reminderHour.value = settingsDao.get("reminder_hour")?.toIntOrNull() ?: 20
            _reminderMinute.value = settingsDao.get("reminder_minute")?.toIntOrNull() ?: 0
        }
    }

    fun setDarkMode(enabled: Boolean) {
        _darkMode.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("dark_mode", enabled.toString()))
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("notifications_enabled", enabled.toString()))
            if (enabled) {
                NotificationUtils.createChannel(context)
                NotificationUtils.scheduleDailyReminder(context, _reminderHour.value, _reminderMinute.value)
            } else {
                NotificationUtils.cancelAll(context)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        _reminderHour.value = hour
        _reminderMinute.value = minute
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("reminder_hour", hour.toString()))
            settingsDao.set(SettingsEntity("reminder_minute", minute.toString()))
            if (_notificationsEnabled.value) {
                NotificationUtils.scheduleDailyReminder(context, hour, minute)
            }
        }
    }
}

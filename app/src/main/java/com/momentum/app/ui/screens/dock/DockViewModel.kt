package com.momentum.app.ui.screens.dock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.ui.components.Dest
import com.momentum.app.ui.components.DockOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Holds the order of the dock as the user arranged it. */
@HiltViewModel
class DockViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
) : ViewModel() {
    val order: StateFlow<List<Dest>> = settingsDao.observeValue(DockOrder.KEY)
        .map { DockOrder.parse(it?.value) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DockOrder.default)

    fun setOrder(order: List<Dest>) {
        viewModelScope.launch { settingsDao.set(SettingsEntity(DockOrder.KEY, DockOrder.format(order))) }
    }

    fun reset() = setOrder(DockOrder.default)
}

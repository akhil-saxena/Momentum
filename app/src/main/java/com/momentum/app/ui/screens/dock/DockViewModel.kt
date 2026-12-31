package com.momentum.app.ui.screens.dock

import androidx.compose.runtime.snapshotFlow
import com.momentum.app.ui.theme.AppLook
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.ui.components.Dest
import com.momentum.app.ui.components.DockOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Holds the order of the dock as the user arranged it. */
@HiltViewModel
class DockViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
) : ViewModel() {
    // The order nobody has changed depends on the look, so a change of look is a new order.
    val order: StateFlow<List<Dest>> = combine(
        settingsDao.observeValue(DockOrder.KEY),
        snapshotFlow { AppLook.current },
    ) { saved, _ -> DockOrder.parse(saved?.value) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DockOrder.default)

    fun setOrder(order: List<Dest>) {
        viewModelScope.launch { settingsDao.set(SettingsEntity(DockOrder.KEY, DockOrder.format(order))) }
    }

    /** Forgets the arrangement, rather than saving today's default as if it had been chosen. */
    fun reset() {
        viewModelScope.launch { settingsDao.set(SettingsEntity(DockOrder.KEY, "")) }
    }
}

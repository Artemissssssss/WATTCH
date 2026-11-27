
package com.wattch.app.ui.screens.appliances

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.data.SampleData
import com.wattch.app.model.Appliance
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppliancesUiState(
    val items: List<Appliance> = emptyList(),
    val ratePerKwh: Double = SampleData.ratePerKwh
) {
    val totalKwh: Double
        get() = items.sumOf { it.monthlyKwh }

    val totalCost: Double
        get() = totalKwh * ratePerKwh
}

class AppliancesViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository =
        getApplication<WattchApplication>().applianceRepository

    val uiState: StateFlow<AppliancesUiState> =
        repository.appliances
            .map { appliances ->
                AppliancesUiState(
                    items = appliances
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = AppliancesUiState(
                    items = repository.appliances.value
                )
            )

    val errorMessage: StateFlow<String?> =
        repository.errorMessage

    fun clearError() {
        repository.clearError()
    }

    // CHECK WHETHER THE CURRENT USER CAN MANAGE AN APPLIANCE
    fun canManage(appliance: Appliance): Boolean {
        return repository.canManage(appliance)
    }

    // DELETE APPLIANCE
    fun delete(
        key: String,
        onResult: (Appliance?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val deleted = repository.delete(key)
                onResult(deleted)
            } catch (e: Exception) {
                onResult(null)
            }
        }
    }

    // RESTORE APPLIANCE
    fun restore(
        appliance: Appliance,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.restore(appliance)
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }
}


package com.wattch.app.ui.screens.appliances

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.wattch.app.WattchApplication
import com.wattch.app.model.Appliance
import com.wattch.app.model.ApplianceCategory
import com.wattch.app.model.ApplianceInput
import com.wattch.app.model.ApplianceOwnership
import com.wattch.app.model.ApplianceSuggestion
import com.wattch.app.util.toHoursText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApplianceFormState(
    val isEdit: Boolean = false,
    val notFound: Boolean = false,
    val isLoading: Boolean = false,

    val name: String = "",
    val category: ApplianceCategory? = null,
    val wattage: String = "",
    val quantity: String = "1",
    val hours: String = "",
    val days: String = "30",
    val description: String = "",

    val ownership: ApplianceOwnership = ApplianceOwnership.PERSONAL,

    val nameError: String? = null,
    val categoryError: String? = null,
    val wattageError: String? = null,
    val quantityError: String? = null,
    val hoursError: String? = null,
    val daysError: String? = null,
    val descriptionError: String? = null,

    val saveError: String? = null,
    val submitted: Boolean = false,
    val isSaving: Boolean = false
) {

    // Live estimated monthly kWh.
    val estimatedKwh: Double?
        get() {
            if (
                ApplianceValidation.wattage(wattage) != null ||
                ApplianceValidation.quantity(quantity) != null ||
                ApplianceValidation.hours(hours) != null ||
                ApplianceValidation.days(days) != null
            ) return null

            val parsedHours =
                ApplianceValidation.parseHours(hours) ?: return null

            return Appliance(
                id = 0,
                name = name,
                category = category?.label.orEmpty(),
                wattage = wattage.trim().toInt(),
                quantity = quantity.trim().toInt(),
                hoursPerDay = parsedHours,
                daysPerMonth = days.trim().toInt()
            ).monthlyKwh
        }
}

class ApplianceFormViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository =
        getApplication<WattchApplication>().applianceRepository

    // Composite appliance key.
    private val editKey: String? =
        savedStateHandle.get<String>("id")

    private val _uiState = MutableStateFlow(
        ApplianceFormState(
            isEdit = editKey != null,
            isLoading = editKey != null
        )
    )

    val uiState: StateFlow<ApplianceFormState> =
        _uiState.asStateFlow()

    private val _saved = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val saved: SharedFlow<Unit> =
        _saved.asSharedFlow()

    init {
        if (editKey != null) {
            loadAppliance(editKey)
        }
    }

    // LOAD EXISTING APPLIANCE

    private fun loadAppliance(key: String) {
        viewModelScope.launch {
            try {
                repository.isReady.first { ready -> ready }

                val appliance = repository.get(key)

                if (appliance == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            notFound = true
                        )
                    }
                } else {
                    _uiState.value = appliance.toFormState()
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        saveError = e.localizedMessage
                            ?: "Unable to load appliance."
                    )
                }
            }
        }
    }

    private fun Appliance.toFormState() = ApplianceFormState(
        isEdit = true,
        name = name,
        category = ApplianceCategory.fromLabel(category),
        wattage = wattage.toString(),
        quantity = quantity.toString(),
        hours = hoursPerDay.toHoursText(),
        days = daysPerMonth.toString(),
        description = description,
        ownership = ownership
    )

    // INPUT HANDLERS

    fun onNameChange(v: String) = _uiState.update {
        it.copy(
            name = v,
            nameError = if (it.submitted) {
                ApplianceValidation.name(v)
            } else null,
            saveError = null
        )
    }

    fun onCategoryChange(v: ApplianceCategory) = _uiState.update {
        it.copy(
            category = v,
            categoryError = null,
            saveError = null
        )
    }

    fun onWattageChange(v: String) {
        val text = v.filter { it.isDigit() }.take(5)

        _uiState.update {
            it.copy(
                wattage = text,
                wattageError = if (it.submitted) {
                    ApplianceValidation.wattage(text)
                } else null,
                saveError = null
            )
        }
    }

    fun onQuantityChange(v: String) {
        val text = v.filter { it.isDigit() }.take(2)

        _uiState.update {
            it.copy(
                quantity = text,
                quantityError = if (it.submitted) {
                    ApplianceValidation.quantity(text)
                } else null,
                saveError = null
            )
        }
    }

    fun onHoursChange(v: String) {
        val text = limitDecimal(v)

        _uiState.update {
            it.copy(
                hours = text,
                hoursError = if (it.submitted) {
                    ApplianceValidation.hours(text)
                } else null,
                saveError = null
            )
        }
    }

    fun onDaysChange(v: String) {
        val text = v.filter { it.isDigit() }.take(2)

        _uiState.update {
            it.copy(
                days = text,
                daysError = if (it.submitted) {
                    ApplianceValidation.days(text)
                } else null,
                saveError = null
            )
        }
    }

    fun onDescriptionChange(v: String) = _uiState.update {
        it.copy(
            description = v,
            descriptionError = if (it.submitted) {
                ApplianceValidation.description(v)
            } else null,
            saveError = null
        )
    }

    // OWNERSHIP
    // Ownership cannot be changed after an appliance is created.

    fun onOwnershipChange(value: ApplianceOwnership) {
        _uiState.update { current ->
            if (current.isEdit) {
                current
            } else {
                current.copy(
                    ownership = value,
                    saveError = null
                )
            }
        }
    }

    // APPLIANCE SUGGESTIONS

    fun applySuggestion(s: ApplianceSuggestion) = _uiState.update {
        it.copy(
            name = s.name,
            category = s.category,
            wattage = s.wattage.toString(),
            quantity = "1",
            hours = s.hoursPerDay.toHoursText(),
            days = "30",
            nameError = null,
            categoryError = null,
            wattageError = null,
            quantityError = null,
            hoursError = null,
            daysError = null,
            saveError = null
        )
    }

    // SAVE APPLIANCE

    fun save() {
        val s = _uiState.value

        if (s.isSaving || s.isLoading || s.notFound) return

        val nameError = ApplianceValidation.name(s.name)
        val categoryError = ApplianceValidation.category(s.category)
        val wattageError = ApplianceValidation.wattage(s.wattage)
        val quantityError = ApplianceValidation.quantity(s.quantity)
        val hoursError = ApplianceValidation.hours(s.hours)
        val daysError = ApplianceValidation.days(s.days)
        val descriptionError =
            ApplianceValidation.description(s.description)

        val category = s.category
        val hours = ApplianceValidation.parseHours(s.hours)

        if (
            listOf(
                nameError,
                categoryError,
                wattageError,
                quantityError,
                hoursError,
                daysError,
                descriptionError
            ).any { it != null } ||
            category == null ||
            hours == null
        ) {
            _uiState.update {
                it.copy(
                    submitted = true,
                    nameError = nameError,
                    categoryError = categoryError,
                    wattageError = wattageError,
                    quantityError = quantityError,
                    hoursError = hoursError,
                    daysError = daysError,
                    descriptionError = descriptionError
                )
            }
            return
        }

        val input = ApplianceInput(
            name = s.name.trim().replace(Regex("\\s+"), " "),
            category = category.label,
            wattage = s.wattage.trim().toInt(),
            quantity = s.quantity.trim().toInt(),
            hoursPerDay = hours,
            daysPerMonth = s.days.trim().toInt(),
            description = s.description.trim(),
            ownership = s.ownership

            // Room and tenant assignments are handled
            // automatically by ApplianceRepository.
        )

        _uiState.update {
            it.copy(
                isSaving = true,
                saveError = null
            )
        }

        viewModelScope.launch {
            try {
                if (editKey != null) {
                    val updated = repository.update(editKey, input)

                    if (!updated) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                notFound = true
                            )
                        }
                        return@launch
                    }
                } else {
                    repository.add(input)
                }

                _saved.emit(Unit)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = e.localizedMessage
                            ?: "Unable to save appliance. Please try again."
                    )
                }
            }
        }
    }

    // Keeps digits and one decimal separator.

    private fun limitDecimal(raw: String): String {
        val cleaned = raw.replace(',', '.')
            .filter { it.isDigit() || it == '.' }

        val dot = cleaned.indexOf('.')

        if (dot == -1) return cleaned.take(3)

        val whole = cleaned.substring(0, dot).take(3)
        val fraction = cleaned.substring(dot + 1)
            .filter { it.isDigit() }
            .take(2)

        return "$whole.$fraction"
    }
}

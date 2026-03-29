/*
 * Copyright 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this dailyBPMData except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.measuredatacompose.presentation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.health.services.client.data.DataTypeAvailability
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.data.HighImpactState
import com.example.measuredatacompose.data.MeasureMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

class MeasureDataViewModel(
    private val healthServicesRepository: HealthServicesRepository,
) : ViewModel() {
    val enabled: MutableStateFlow<Boolean> = MutableStateFlow(false)

    val hr = mutableDoubleStateOf(0.0)
    val availability: MutableState<DataTypeAvailability> =
        mutableStateOf(DataTypeAvailability.UNKNOWN)

    val uiState: MutableState<UiState> = mutableStateOf(UiState.Startup)

    val alertMessage: MutableState<String?> = mutableStateOf(null)

    val highImpactState: StateFlow<HighImpactState> = healthServicesRepository.highImpactState

    /** Can record is a companion class that is being used to circumvent an inability to add additional
     *   data to the CallBack object. A more refined technique may be desired in the future, as this only
     *  works as long as the data is being recorded at the same time as it is being scanned.
     **/
    class CanRecord {
        companion object {
            private var canRecord: Boolean = false

            fun get(): Boolean {
                return canRecord
            }
            fun set(value: Boolean) {
                canRecord = value
            }
        }
    }
    var availableTime = 0

    init {
        viewModelScope.launch {
            val supported = healthServicesRepository.hasHeartRateCapability()
            uiState.value = if (supported) {
                UiState.Supported
            } else {
                UiState.NotSupported
            }
        }

        /** This section checks if the pulse is available, and counts until 10 seconds of availability
         *  has passed before sending a go ahead to record the data
         */
        viewModelScope.launch {
            while(true) {
                if (availability.value == DataTypeAvailability.AVAILABLE) {
                    availableTime++
                    if (availableTime >= 10) {
                        CanRecord.set(true)
                    }
                } else {
                    availableTime = 0
                    CanRecord.set(false)
                }
                delay(1000)
            }
        }

        viewModelScope.launch {
            enabled.collect {
                if (it) {
                    healthServicesRepository.heartRateMeasureFlow()
                        .takeWhile { enabled.value }
                        .collect { measureMessage ->
                            when (measureMessage) {
                                is MeasureMessage.MeasureData -> {
                                    measureMessage.data.lastOrNull()?.let { bpm ->
                                        hr.doubleValue = bpm.value!!
                                        availability.value = bpm.availability
                                    }
                                }
                                is MeasureMessage.MeasureAvailability -> {
                                    availability.value = measureMessage.availability
                                }
                            }
                        }
                }
            }
        }

        viewModelScope.launch {
            healthServicesRepository.alerts.collect { message ->
                alertMessage.value = message
            }
        }
    }

    fun toggleEnabled() {
        enabled.value = !enabled.value
        if (!enabled.value) {
            availability.value = DataTypeAvailability.UNKNOWN
        }
    }

    fun dismissAlert() {
        alertMessage.value = null
    }
}

class MeasureDataViewModelFactory(
    private val healthServicesRepository: HealthServicesRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeasureDataViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeasureDataViewModel(
                healthServicesRepository = healthServicesRepository,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

sealed class UiState {
    data object Startup : UiState()
    data object NotSupported : UiState()
    data object Supported : UiState()
}

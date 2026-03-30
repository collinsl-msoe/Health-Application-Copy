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
package com.example.measuredatacompose.data

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.SystemClock
import android.util.Log
import androidx.concurrent.futures.await
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.DeltaDataType
import com.example.measuredatacompose.TAG
import com.example.measuredatacompose.presentation.MeasureDataViewModel
import java.time.Instant
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.runBlocking

/**
 * Entry point for [HealthServicesClient] APIs. This also provides suspend functions around
 * those APIs to enable use in coroutines.
 */
class HealthServicesRepository(context: Context) {
    private val healthServicesClient = HealthServices.getClient(context)
    private val measureClient = healthServicesClient.measureClient

    val bpmDataManager = BpmDataManager(context.filesDir)

    init {
        bpmDataManager.reloadHighImpactInfo()
    }

    suspend fun hasHeartRateCapability(): Boolean {
        val capabilities = measureClient.getCapabilitiesAsync().await()
        return (DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure)
    }

    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    val  mp = MediaPlayer.create(context, alarmSound)

    /**
     * Returns a cold flow of [MeasureMessage] containing heart rate data.
     *
     * When the flow is collected, it registers a `MeasureCallback` to receive heart rate
     * data from Health Services. The callback is unregistered when the consuming coroutine is
     * cancelled.
     *
     * The flow emits [MeasureMessage.MeasureData] containing a list of [Bpm] objects, or
     * [MeasureMessage.MeasureAvailability] when the availability of the heart rate sensor
     * changes.
     *
     * [callbackFlow] is used to bridge the callback-based API of Health Services with Kotlin
     * Flows.
     *
     * @return a [Flow] of [MeasureMessage]
     */
    fun heartRateMeasureFlow(): Flow<MeasureMessage> = callbackFlow {
        var currentAvailability: DataTypeAvailability = DataTypeAvailability.UNKNOWN


        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability,
            ) {
                // only send back DataTypeAvailability (not LocationAvailability)
                if (availability is DataTypeAvailability) {
                    currentAvailability = availability
                    trySendBlocking(MeasureMessage.MeasureAvailability(currentAvailability))
                }
            }
            //Added a canRecord variable to Bpm that is required in the writeHeartRateData function
            override fun onDataReceived(data: DataPointContainer) {
                val bootTime = System.currentTimeMillis() - SystemClock.elapsedRealtime()
                val bpmEvents = data.getData(DataType.HEART_RATE_BPM).map {
                    Bpm(
                        value = it.value,
                        timestamp = Instant.ofEpochMilli(bootTime + it.timeDurationFromBoot.toMillis()),
                        availability = currentAvailability,
                        isAccurate = currentAvailability == DataTypeAvailability.AVAILABLE
                    )
                }
                mp.start()
                if (bpmEvents.isNotEmpty()) {
                    trySendBlocking(MeasureMessage.MeasureData(bpmEvents))
                    bpmDataManager.writeHeartRateData(bpmEvents)
                    bpmDataManager.trackHighImpactActivity(bpmEvents)
                    bpmDataManager.saveHighImpactInfo()
                }
            }
        }

        Log.d(TAG, "Registering for data")
        measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)

        awaitClose {
            Log.d(TAG, "Unregistering for data")
            runBlocking {
                measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, callback)
                    .await()
            }
        }
    }

}

sealed class MeasureMessage {
    class MeasureAvailability(val availability: DataTypeAvailability) : MeasureMessage()
    class MeasureData(val data: List<Bpm>) : MeasureMessage()
}

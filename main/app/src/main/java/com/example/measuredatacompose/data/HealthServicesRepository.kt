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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Entry point for [HealthServicesClient] APIs. This also provides suspend functions around
 * those APIs to enable use in coroutines.
 */
class HealthServicesRepository(context: Context) {
    private val healthServicesClient = HealthServices.getClient(context)
    private val measureClient = healthServicesClient.measureClient

    private val directory = context.filesDir

    private val dailyBPMAverages = File(directory, "bpmAverages.bin")

    suspend fun hasHeartRateCapability(): Boolean {
        val capabilities = measureClient.getCapabilitiesAsync().await()
        return (DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure)
    }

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
                        isAccurate = currentAvailability == DataTypeAvailability.AVAILABLE,
                        canRecord = MeasureDataViewModel.CanRecord.get()
                    )
                }
                if (bpmEvents.isNotEmpty()) {
                    writeHeartRateData(bpmEvents)
                    trySendBlocking(MeasureMessage.MeasureData(bpmEvents))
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

    private fun writeHeartRateData(heartRateBpm: List<Bpm>) {

        CoroutineScope(Dispatchers.IO).launch {

            val todayFile = File(directory, "${LocalDate.now()}.bin")

            try {

                if (!todayFile.exists()) {

                    if (isFileOneYearOld(dailyBPMAverages)) {
                        dailyBPMAverages.delete()
                    }

                    val lastDay = getMostRecentPreviousFile(directory)

                    if (lastDay != null) {
                        val dailyAverage = getDailyBPMAverage(lastDay)

                        if (dailyAverage != null) {
                            DataOutputStream(BufferedOutputStream(FileOutputStream(dailyBPMAverages, true)))
                                .use {
                                    it.writeDouble(dailyAverage)
                                }
                        }

                        // The previous day's file is deleted when a new day's file is created.
                        lastDay.delete()
                    }

                }

                // Each BPM object's value, timestamp, and isAccurate boolean are written to a binary file.
                DataOutputStream(BufferedOutputStream(FileOutputStream(todayFile, true))).use { output ->
                    heartRateBpm.forEach { bpm ->
                        if (bpm.value != null) {
                            output.writeDouble(bpm.value)
                            output.writeLong(bpm.timestamp.toEpochMilli())
                            output.writeBoolean(bpm.isAccurate)
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e(TAG, "File write error", e)
            }
        }
    }

    fun getDailyBPMAverage(dailyBPMData: File = File(directory, "${LocalDate.now()}.bin")): Double? {
        var bpmSum = 0.0
        var sampleCount = 0

        try {
            // The dailyBPMData files are read to calculate the average heart rate.
            DataInputStream(BufferedInputStream(FileInputStream(dailyBPMData))).use { input ->
                while (true) {
                    val value = input.readDouble()
                    val timestamp = input.readLong()
                    val isAccurate = input.readBoolean()

                    // Only accurate data is used to calculate the average.
                    if (isAccurate) {
                        bpmSum += value
                        sampleCount++
                    }

                }
            }
        } catch (e: EOFException) {

        } catch (e: Exception) {
            Log.e(TAG, "File read error", e)
            return null
        }

        if (sampleCount < 20) {
            return null
        }
        return bpmSum / sampleCount
    }

    private fun isFileOneYearOld(file: File): Boolean {
        if (!file.exists()) return false

        val lastModifiedInstant = Instant.ofEpochMilli(file.lastModified())
        val oneYearAgo = Instant.now().minus(365, ChronoUnit.DAYS)

        return lastModifiedInstant.isBefore(oneYearAgo)
    }

    private fun getMostRecentPreviousFile(directory: File): File? {
        val today = LocalDate.now()
        val dateRegex = Regex("\\d{4}-\\d{2}-\\d{2}")

        return directory.listFiles()
            ?.filter { file ->
                dateRegex.matches(file.nameWithoutExtension)
            }
            ?.mapNotNull { file ->
                val date = LocalDate.parse(file.nameWithoutExtension)
                if (date.isBefore(today)) Pair(date, file) else null
            }
            ?.maxByOrNull { it.first }
            ?.second
    }

}

sealed class MeasureMessage {
    class MeasureAvailability(val availability: DataTypeAvailability) : MeasureMessage()
    class MeasureData(val data: List<Bpm>) : MeasureMessage()
}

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
import android.util.Log
import androidx.concurrent.futures.await
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.DeltaDataType
import androidx.health.services.client.data.SampleDataPoint
import com.example.measuredatacompose.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Instant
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
     * Returns a cold flow. When activated, the flow will register a callback for heart rate data
     * and start to emit messages. When the consuming coroutine is cancelled, the measure callback
     * is unregistered.
     *
     * [callbackFlow] is used to bridge between a callback-based API and Kotlin flows.
     */
    fun heartRateMeasureFlow() = callbackFlow {

        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability,
            ) {
                // Only send back DataTypeAvailability (not LocationAvailability)
                if (availability is DataTypeAvailability) {
                    trySendBlocking(MeasureMessage.MeasureAvailability(availability))
                }
            }

            override fun onDataReceived(data: DataPointContainer) {
                val heartRateBpm = data.getData(DataType.HEART_RATE_BPM)

                writeHeartRateData(directory, heartRateBpm)

                trySendBlocking(MeasureMessage.MeasureData(heartRateBpm))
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

    private fun writeHeartRateData(directory: File, heartRateBpm: List<SampleDataPoint<Double>>) {

        CoroutineScope(Dispatchers.IO).launch {

            val todayFile = File(directory, "${LocalDate.now()}.txt")

            try {

                if (!todayFile.exists()) {
                    deleteFilesOlderThanThirtyDays(directory)

                    if (isFileOneYearOld(dailyBPMAverages)) {
                        dailyBPMAverages.delete()
                    }

                    var lastDay = getMostRecentPreviousFile(directory)

                    if (lastDay != null) {
                        val dailyAverage = getDailyBPMAverage(lastDay)

                        if (dailyAverage != null) {
                            DataOutputStream(BufferedOutputStream(FileOutputStream(dailyBPMAverages, true)))
                                .use {
                                    it.writeDouble(dailyAverage)
                                }
                        }
                    }
                }

                val textToAppend = buildString {
                    heartRateBpm.forEach { sample ->
                        append("${sample.value} ${sample.timeDurationFromBoot}\n")
                    }
                }

                todayFile.appendText(textToAppend)

            } catch (e: Exception) {
                Log.e(TAG, "File write error", e)
            }
        }
    }

    fun getDailyBPMAverage(dailyBPMData: File = File(directory, "${LocalDate.now()}.txt")): Double? {
        var bpmSum = 0.0
        var sampleCount = 0

        try {
            dailyBPMData.forEachLine { line ->
                val bpm = line.trim().substringBefore(" ").toDouble()
                bpmSum += bpm
                sampleCount++
            }
        } catch (e: Exception) {
            Log.e(TAG, "file reading error", e)
            return null
        }

        if (sampleCount < 20) {
            return null
        }
        return bpmSum / sampleCount
    }

    private fun deleteFilesOlderThanThirtyDays(directory: File) {
        val cutoffDate = LocalDate.now().minusDays(30)

        directory.listFiles()?.forEach { file ->
            val nameWithoutExtension = file.nameWithoutExtension

            try {
                val fileDate = LocalDate.parse(nameWithoutExtension)

                if (fileDate.isBefore(cutoffDate)) {
                    file.delete()
                }
            } catch (e: Exception) {

            }
        }
    }

    private fun isFileOneYearOld(file: File): Boolean {
        if (!file.exists()) return false

        val lastModifiedInstant = Instant.ofEpochMilli(file.lastModified())
        val oneYearAgo = Instant.now().minus(365, ChronoUnit.DAYS)

        return lastModifiedInstant.isBefore(oneYearAgo)
    }

    private fun getMostRecentPreviousFile(directory: File): File? {
        val today = LocalDate.now()

        return directory.listFiles()
            ?.mapNotNull { file ->
                try {
                    val date = LocalDate.parse(file.nameWithoutExtension)
                    if (date.isBefore(today)) Pair(date, file) else null
                } catch (e: Exception) {
                    null
                }
            }
            ?.maxByOrNull { it.first }
            ?.second
    }

}

sealed class MeasureMessage {
    class MeasureAvailability(val availability: DataTypeAvailability) : MeasureMessage()
    class MeasureData(val data: List<SampleDataPoint<Double>>) : MeasureMessage()
}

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

import android.Manifest
import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.annotation.VisibleForTesting
import androidx.concurrent.futures.await
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.DeltaDataType
import com.example.measuredatacompose.TAG
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.LocalDate

/**
 * Entry point for [HealthServicesClient] APIs. This also provides suspend functions around
 * those APIs to enable use in coroutines.
 */
class HealthServicesRepository(context: Context) {
    private val healthServicesClient = HealthServices.getClient(context)
    private val measureClient = healthServicesClient.measureClient
    private val vibrator = context.getSystemService(Vibrator::class.java)

    private val directory = context.filesDir
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Using replay = 1 ensures the latest alert is preserved even if there's no active collector at the moment of emission.
    private val _alerts = MutableSharedFlow<String>(replay = 1, extraBufferCapacity = 10)
    /**
     * A [SharedFlow] that emits alerts when heart rate exceeds the threshold.
     */
    val alerts: SharedFlow<String> = _alerts.asSharedFlow()

    // Alert queue for handling cases where there is no connection
    // This could be persisted out of short term memory if needed, but for now well keep it in memory?
    private val alertQueue = mutableListOf<String>()

    val dailyAverageBPM: Double?
        get() {
            var bpmSum = 0.0
            var sampleCount = 0

            val dailyBPMData = File(directory, "${LocalDate.now()}.txt")

            try {
                if (dailyBPMData.exists()) {
                    dailyBPMData.forEachLine { line ->
                        val bpm = line.trim().substringBefore(" ").toDouble()
                        bpmSum += bpm
                        sampleCount++
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reading daily BPM data", e)
            }

            if (sampleCount < 20) {
                return null
            }
            return bpmSum / sampleCount
        }

    suspend fun hasHeartRateCapability(): Boolean {
        val capabilities = measureClient.getCapabilitiesAsync().await()
        return (DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure)
    }

    /**
     * Returns a hot flow of [MeasureMessage] containing heart rate data.
     *
     * The underlying cold flow registers a `MeasureCallback` to receive heart rate
     * data from Health Services. `shareIn` is used to make it a hot flow shared by multiple
     * collectors.
     */
    val heartRateMeasureFlow: SharedFlow<MeasureMessage> = callbackFlow {
        var currentAvailability: DataTypeAvailability = DataTypeAvailability.UNKNOWN

        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability,
            ) {
                if (availability is DataTypeAvailability) {
                    currentAvailability = availability
                    trySendBlocking(MeasureMessage.MeasureAvailability(currentAvailability))
                }
            }

            /**
             * This function gets called by health services via the callback object when a new data point is available.
             * it creates the BPM object, then sends it to the flow.
             */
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
                // TODO add step tracking data?
                if (bpmEvents.isNotEmpty()) {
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
        // using onEach seperates concerns and allows the flow to just
        // manage producing data. The onEach block fires once per sensor ouput
        .onEach @androidx.annotation.RequiresPermission(android.Manifest.permission.VIBRATE) { message ->
            if (message is MeasureMessage.MeasureData) {
                // save the data
                writeHeartRateData(message.data)

                // check for alert
                val latestBpm = message.data.lastOrNull()?.value
                val average = dailyAverageBPM
                if (isHeartRateInAlertRange(latestBpm, average)) {
                    safetyAlert(latestBpm!!, average!!)
                }
            }
        }
        .shareIn(
            scope = repositoryScope,
            started = SharingStarted.WhileSubscribed(5000),
            replay = 1
        )

    /**
     * Checks the alert threshold to see if it needs to send an alert out.
     * If so, it will trigger the haptic feedback and place the alert in the alert queue
     * for Front-end to process & for messaging class to process
     * @param latestBpm The latest heart rate reading
     * @param averageBpm The average heart rate reading
     */
    @VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
    @RequiresPermission(Manifest.permission.VIBRATE)
    internal fun safetyAlert(latestBpm: Double, averageBpm: Double) {
        val alertType = if (latestBpm > averageBpm + 20) "High" else "Low"
        val alertMsg = "$alertType HR Alert: $latestBpm (Avg: ${averageBpm.toInt()})"
        triggerAlertHaptics()
        queueAlert(alertMsg)
        _alerts.tryEmit(alertMsg)
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
    internal fun isHeartRateInAlertRange(latestBpm: Double?, averageBpm: Double?): Boolean {
        return latestBpm != null && averageBpm != null &&
            (latestBpm > averageBpm + 20 || latestBpm < averageBpm - 20)
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
    @RequiresPermission(Manifest.permission.VIBRATE)
    internal fun triggerAlertHaptics() {
        vibrator?.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Adds an alert to the queue. This can be used when there's no connection
     * to ensure alerts are eventually processed
     */
    fun queueAlert(alert: String) {
        alertQueue.add(alert)
    }

    /**
     * Returns and clears the current alert queue
     */
    fun flushAlertQueue(): List<String> {
        val pending = alertQueue.toList()
        alertQueue.clear()
        return pending
    }

    /**
     * This function writes heart rate data to the filesystem
     */
    @VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
    internal fun writeHeartRateData(heartRateBpm: List<Bpm>) {
        repositoryScope.launch(Dispatchers.IO) {
            val todayFile = File(directory, "${LocalDate.now()}.txt")
            try {
                if (!todayFile.exists()) {
                    deleteFilesOlderThanThirtyDays(directory)
                }
                val textToAppend = buildString {
                    heartRateBpm.forEach { bpm ->
                        if (bpm.value != null) {
                            append("${bpm.value} ${bpm.timestamp}\n")
                        }
                    }
                }
                todayFile.appendText(textToAppend)
            } catch (e: Exception) {
                Log.e(TAG, "File write error", e)
            }
        }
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
                // Ignore non-date files
            }
        }
    }
}

sealed class MeasureMessage {
    class MeasureAvailability(val availability: DataTypeAvailability) : MeasureMessage()
    class MeasureData(val data: List<Bpm>) : MeasureMessage()
}

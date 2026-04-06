package com.example.measuredatacompose.data

import android.util.Log
import androidx.health.services.client.data.DataTypeAvailability
import com.example.measuredatacompose.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class BpmDataManager(private val directory: File) {
    private val dailyBPMAverages = File(directory, "bpmAverages.bin")

    private var previous: Bpm? = null
    var totalDailyHIDuration = Duration.ZERO
    var burstHIDuration = Duration.ZERO

    fun writeHeartRateData(heartRateBpm: List<Bpm>) {

        CoroutineScope(Dispatchers.IO).launch {

            val todayFile = File(directory, "${LocalDate.now()}.bin")

            try {
                if (!todayFile.exists()) {

                    totalDailyHIDuration = Duration.ZERO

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

    fun getDailyBPMAverage(bpmData: File = File(directory, "${LocalDate.now()}.bin")): Double? {
        var bpmSum = 0.0
        var sampleCount = 0

        try {
            // The dailyBPMData files are read to calculate the average heart rate.
            DataInputStream(BufferedInputStream(FileInputStream(bpmData))).use { input ->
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

    fun getHeartRateData(bpmData: File = File(directory, "${LocalDate.now()}.bin")): List<Bpm> {
        val heartRateBPM = mutableListOf<Bpm>()

        try {
            DataInputStream(BufferedInputStream(FileInputStream(bpmData))).use { input ->
                while (true) {
                    val value = input.readDouble()
                    val timestamp = input.readLong()
                    val isAccurate = input.readBoolean()

                    heartRateBPM.add(Bpm(value, Instant.ofEpochMilli(timestamp), DataTypeAvailability.AVAILABLE, isAccurate, true))
                }
            }
        } catch (_: EOFException) {

        } catch (e: Exception) {
            Log.e(TAG, "File read error", e)
        }

        return heartRateBPM
    }

    fun trackHighImpactActivity(heartRateBPM: List<Bpm>) {
        heartRateBPM.forEach { current ->
            if(previous != null) {
                val duration = Duration.between(previous!!.timestamp, current.timestamp)

                if(current.isAccurate && current.value != null && current.value >= 140
                    && duration <= Duration.ofSeconds(5)) {
                    if (previous!!.value != null && previous!!.value!! < 140) {
                        burstHIDuration = Duration.ZERO
                    }
                    totalDailyHIDuration += duration
                    burstHIDuration += duration
                }
            }
            previous = current
        }
    }

    fun saveHighImpactInfo() {
        CoroutineScope(Dispatchers.IO).launch {
            val highImpactInfo = File(directory, "highImpactInfo.txt")
            try {
                highImpactInfo.writeText("$totalDailyHIDuration $burstHIDuration")
            } catch (e: Exception) {
                Log.e(TAG, "Can't write HI activity", e)
            }
        }
    }

    fun reloadHighImpactInfo() {
        val highImpactInfo = File(directory, "highImpactInfo.txt")
        if (highImpactInfo.exists()) {
            try {
                val lines = highImpactInfo.readLines()
                val parts = lines[0].trim().split(Regex("\\s+"))
                val daily = Duration.parse(parts[0])
                val burst = Duration.parse(parts[1])
                totalDailyHIDuration = daily
                burstHIDuration = burst
            } catch (e: Exception) {
                Log.e(TAG, "Can't reload HI activity", e)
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

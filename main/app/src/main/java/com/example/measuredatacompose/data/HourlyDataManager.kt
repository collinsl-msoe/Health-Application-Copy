package com.example.measuredatacompose.data

import java.time.ZoneId

class HourlyDataManager {
    @JvmRecord
    data class HourlyAggregate(val avgBPM: Double, val entries: Int)

    var hourlyData: MutableMap<Int?, HourlyAggregate?>

    constructor() {
        this.hourlyData = HashMap<Int?, HourlyAggregate?>()
    }
    constructor(hourlyDataList: MutableList<Bpm>) {
        this.hourlyData = HashMap<Int?, HourlyAggregate?>()
        addAll(hourlyDataList)
    }

    /**
     * Adds a list of Bpm data to the hourly data manager.
     * @param bpmDataList The list of Bpm objects to be added to the hourly data manager.
     */
    fun addAll(bpmDataList: MutableList<Bpm>) {
        for (bpm in bpmDataList) {
            add(bpm)
        }
    }

    fun add(bpm: Bpm) {
        val bpmValue = bpm.value
        if (bpmValue != null && bpmValue > 0) {
            val hour = getBpmHour(bpm)
            if(hour !in 0..<24) {
                throw IllegalArgumentException("Invalid hour extracted from Bpm timestamp: $hour")
            }
            val currentAggregate = hourlyData[hour]

            if (currentAggregate == null) {
                hourlyData[hour] = HourlyAggregate(bpmValue, 1)
            } else {
                val newAvg =
                    (currentAggregate.avgBPM * currentAggregate.entries + bpmValue) / (currentAggregate.entries + 1)
                hourlyData[hour] = HourlyAggregate(newAvg, currentAggregate.entries + 1)
            }
        }
    }

    /**
     * Returns a string representation of the hourly data, showing the average BPM.
     * @return A string representation of the hourly data.
     */
     override
    fun toString(): String {
        val stringBuilder = StringBuilder()
        for ((hour, aggregate) in hourlyData) {
            if (aggregate != null) {
                stringBuilder.append("$hour:00 - ${aggregate.avgBPM}BPM\n")
            }
        }
        return stringBuilder.toString()
    }

    fun size(): Int {
        return hourlyData.size
    }

    fun get(hour: Int): Double {
        val bpm = hourlyData[hour]?.avgBPM
        if (bpm != null) {
            return bpm
        } else {
            throw IllegalArgumentException("No data for hour: $hour")
        }
    }

    /**
     * Extracts the hour from the timestamp of a Bpm object.
     * @param bpm The Bpm object from which to extract the hour.
     * @return The hour (0-23) extracted from the Bpm's timestamp.
     */
    private fun getBpmHour(bpm: Bpm): Int {
        return bpm.timestamp
            .atZone(ZoneId.systemDefault())
            .hour
    }

}
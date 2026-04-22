package com.example.measuredatacompose.data

import androidx.health.services.client.data.DataTypeAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

class BpmDataManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var bpmDataManager: BpmDataManager

    @Before
    fun setUp() {
        bpmDataManager = BpmDataManager(tempFolder.newFolder())
    }

    @Test
    fun trackDailyBPMAverage_calculatesCorrectAverage() {
        val bpms = listOf(
            Bpm(value = 70.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 80.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 90.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true)
        )

        bpmDataManager.trackDailyBPMAverage(bpms)

        assertEquals(80.0, bpmDataManager.dailyAverage!!, 0.01)
    }

    @Test
    fun trackDailyBPMAverage_ignoresInaccurateData() {
        val bpms = listOf(
            Bpm(value = 70.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 200.0, timestamp = Instant.now(), availability = DataTypeAvailability.ACQUIRING, isAccurate = false, canRecord = true)
        )

        bpmDataManager.trackDailyBPMAverage(bpms)

        assertEquals(70.0, bpmDataManager.dailyAverage!!, 0.01)
    }

    @Test
    fun trackHighImpactActivity_detectsHighImpact() {
        val start = Instant.now()
        val bpms = listOf(
            Bpm(value = 150.0, timestamp = start, availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 155.0, timestamp = start.plusSeconds(2), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 135.0, timestamp = start.plusSeconds(4), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 145.0, timestamp = start.plusSeconds(6), availability = DataTypeAvailability.ACQUIRING, isAccurate = false, canRecord = true),
            Bpm(value = 150.0, timestamp = start.plusSeconds(8), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 155.0, timestamp = start.plusSeconds(10), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
        )

        bpmDataManager.trackHighImpactActivity(bpms)

        assertEquals(4, bpmDataManager.totalDailyHIDuration.seconds)
        assertEquals(2, bpmDataManager.burstHIDuration.seconds)
    }
}

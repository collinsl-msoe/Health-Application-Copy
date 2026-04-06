package com.example.measuredatacompose.data

import androidx.health.services.client.data.DataTypeAvailability
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.function.ThrowingRunnable
import java.time.Instant
import java.time.ZoneId

class HourlyDataManagerTest {
    private var manager: HourlyDataManager? = null
    private var emptyManager: HourlyDataManager? = null

    @Before
    fun setUp() {
        // Initialize HourlyDataManager before each test
        emptyManager = HourlyDataManager()
        manager = HourlyDataManager(TEST_BPM_LIST)
    }

    @After
    fun tearDown() {
        // Clean up after each test
        manager = null
        emptyManager = null
    }

    @Test
    fun testAddBpm() {
        val data1: Bpm = getBpm(3.0, 8)
        val data2: Bpm = getBpm(6.0, 13)
        val newData = listOf<Bpm?>(data1, data2) as MutableList<Bpm>

        emptyManager!!.addAll(newData)
        Assert.assertEquals(newData.size.toLong(), emptyManager!!.size().toLong())
        Assert.assertEquals(3.0, emptyManager!!.get(8), 0.001)
        Assert.assertEquals(6.0, emptyManager!!.get(13), 0.001)

        manager!!.addAll(newData)
        Assert.assertEquals(6, manager!!.size().toLong())
        Assert.assertEquals(2.0, manager!!.get(8), 0.001) // Existing value should remain unchanged
        Assert.assertEquals(6.0, manager!!.get(13), 0.001) // New value should be added
    }

    @Test
    fun testGetBpm() {
        Assert.assertEquals(1.0, manager!!.get(8), 0.001)
        Assert.assertEquals(2.0, manager!!.get(9), 0.001)
        Assert.assertEquals(3.0, manager!!.get(10), 0.001)
        Assert.assertEquals(4.0, manager!!.get(11), 0.001)
        Assert.assertEquals(5.0, manager!!.get(12), 0.001)

        // Test for hour with no data
        Assert.assertThrows<IllegalArgumentException?>(
            IllegalArgumentException::class.java,
            ThrowingRunnable { manager!!.get(7) })
    }

    @Test
    fun testSize() {
        Assert.assertEquals(TEST_BPM_LIST.size.toLong(), manager!!.size().toLong())
        Assert.assertEquals(0, emptyManager!!.size().toLong())
    }

    @Test
    fun testToString() {
        val expected = "08:00\t\t1.0\tBPM\n" +
                "09:00\t\t2.0\tBPM\n" +
                "10:00\t\t3.0\tBPM\n" +
                "11:00\t\t4.0\tBPM\n" +
                "12:00\t\t5.0\tBPM\n"
        Assert.assertEquals(expected, manager.toString())
        Assert.assertEquals("No data available", emptyManager.toString())
    }

    companion object {
        private fun getTimestamp(hour: Int): Instant? {
            val zone = ZoneId.systemDefault()
            return Instant.now()
                .atZone(zone)
                .toLocalDate()
                .atTime(hour, 0, 0)
                .atZone(zone)
                .toInstant()
        }

        private fun getBpm(value: Double, hour: Int): Bpm {
            return Bpm(
                value,
                getTimestamp(hour)!!,
                DataTypeAvailability.AVAILABLE,
                true,
                true
            )
        }

        private val TEST_BPM_LIST: MutableList<Bpm> = listOf<Bpm?>(
            getBpm(1.0, 8),
            getBpm(2.0, 9),
            getBpm(3.0, 10),
            getBpm(4.0, 11),
            getBpm(5.0, 12)
        ) as MutableList<Bpm>
    }
}
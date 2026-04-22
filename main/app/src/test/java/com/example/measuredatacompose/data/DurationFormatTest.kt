package com.example.measuredatacompose.data

import com.example.measuredatacompose.presentation.formatClock
import org.junit.Assert
import org.junit.Test
import java.time.Duration

class DurationFormatTest {
    @Test
    fun formatClock_formatsZeroAsMinutesAndSeconds() {
        val result = Duration.ZERO.formatClock()

        Assert.assertEquals("0:00", result)
    }

    @Test
    fun formatClock_formatsMinutesAndSeconds() {
        val result = Duration.ofSeconds(65).formatClock()

        Assert.assertEquals("1:05", result)
    }

    @Test
    fun formatClock_formatsOneHourWithMinutesAndSeconds() {
        val result = Duration.ofSeconds(3605).formatClock()

        Assert.assertEquals("1:00:05", result)
    }

    @Test
    fun formatClock_formatsMultipleHours() {
        val result = Duration.ofSeconds(10_865).formatClock()

        Assert.assertEquals("3:01:05", result)
    }

    @Test
    fun formatClock_formatsNegativeDurations() {
        val result = Duration.ofSeconds(-61).formatClock()

        Assert.assertEquals("-1:01", result)
    }
}
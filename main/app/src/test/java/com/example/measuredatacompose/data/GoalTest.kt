package com.example.measuredatacompose.data

import org.junit.Assert
import org.junit.Test
import java.time.Duration

class GoalTest {
    @Test
    fun testIsAchieved_withNulls() {
        val nullTarget = Goal(null, 10)
        val nullCurrent = Goal(5, null)
        val bothNull = Goal<Int>(null, null)

        Assert.assertFalse(nullTarget.isAchieved)
        Assert.assertFalse(nullCurrent.isAchieved)
        Assert.assertFalse(bothNull.isAchieved)
    }

    @Test
    fun testIsAchieved_whenEqual() {
        val intGoal = Goal(100, 100)
        val charGoal = Goal('Z', 'Z')
        val durationGoal = Goal(Duration.ofMinutes(30), Duration.ofMinutes(30))

        Assert.assertTrue(intGoal.isAchieved)
        Assert.assertTrue(charGoal.isAchieved)
        Assert.assertTrue(durationGoal.isAchieved)
    }

    @Test
    fun testIsAchieved_whenBelowTarget() {
        val intGoal = Goal(10, 1)
        val charGoal = Goal('Z', 'A')
        val durationGoal = Goal(Duration.ofHours(1), Duration.ofMinutes(10))

        Assert.assertFalse(intGoal.isAchieved)
        Assert.assertFalse(charGoal.isAchieved)
        Assert.assertFalse(durationGoal.isAchieved)
    }

    @Test
    fun testIsAchieved_whenAboveTarget() {
        val intGoal = Goal(10, 100)
        val charGoal = Goal('A', 'Z')
        val durationGoal = Goal(Duration.ofMinutes(10), Duration.ofHours(1))

        Assert.assertTrue(intGoal.isAchieved)
        Assert.assertTrue(charGoal.isAchieved)
        Assert.assertTrue(durationGoal.isAchieved)
    }

    @Test
    fun testIsAchieved_withEmptyStrings() {
        val emptyEqual = Goal("", "")
        val emptyBelow = Goal("a", "")
        val emptyAbove = Goal("", "b")

        Assert.assertTrue(emptyEqual.isAchieved)
        Assert.assertFalse(emptyBelow.isAchieved)
        Assert.assertTrue(emptyAbove.isAchieved)
    }
}


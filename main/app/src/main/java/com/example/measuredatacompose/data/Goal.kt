package com.example.measuredatacompose.data

/**
 * Represents a goal for a particular health metric, such as heart rate or step count.
 *
 * @param E The type of the metric, which must be comparable (e.g., Int, Double).
 * @param data The current value of the metric.
 * @param target The target value for the metric that the user aims to achieve.
 */
class Goal<E : Comparable<E>>(var data: E?, var target: E?) {
    val isCompleted: Boolean
        get() {
            val d = data
            val t = target
            return d != null && t != null && d >= t
        }
}
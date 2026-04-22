package com.example.measuredatacompose.data

class Goal<E : Comparable<E>>(targetValue: E?, currentValue: E?) {
    var targetValue: E? = null
    var currentValue: E? = null

    init {
        this.targetValue = targetValue
        this.currentValue = currentValue
    }

    val isAchieved: Boolean
        get() {
            if (targetValue == null || currentValue == null) {
                return false
            }
            return currentValue!! >= targetValue!!
        }
}
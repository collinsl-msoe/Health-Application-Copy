/*
 * File Name: CircularList.kt
 * Author: Jamie Martig
 * Last Modified: 03-25-2026
 */

package com.example.measuredatacompose

/**
 * A circular list implementation that allows cycling through a list of items indefinitely.
 *
 * @since 03-25-2026
 * @param T The type of items stored in the circular list.
 * @param items An array of items to be stored in the circular list. The list can contain null values.
 */
class CircularList<T>(private val items: Array<T?>) {
    private var currentIndex = 0

    val current: T?
        get() {
            check(items.isNotEmpty()) { "CircularList is empty" }
            return items[currentIndex]
        }

    /**
     * Moves to the next item in the circular list. If the end is reached, it wraps to the beginning.
     * @since 03-25-2026
     */
    fun next() {
        if (items.isNotEmpty()) {
            currentIndex = (currentIndex + 1) % items.size
        }
    }

    /**
     * Moves to the previous item in the circular list. If the beginning is reached, it wraps to the end.
     * @since 03-25-2026
     */
    fun previous() {
        if (items.isNotEmpty()) {
            currentIndex = (currentIndex - 1 + items.size) % items.size
        }
    }
}
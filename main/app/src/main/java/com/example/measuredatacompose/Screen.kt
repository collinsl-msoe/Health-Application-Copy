/*
 * File Name: Screen.kt
 * Author: Jamie Martig
 * Last Modified: 03-25-2026
 */

package com.example.measuredatacompose

import androidx.compose.runtime.Composable

/**
 * A simple Screen class that holds a composable content function. This class is used to represent individual screens in the Navigator.
 *
 * @since 03-25-2026
 * @param content A composable function that defines the UI content of the screen.
 */
class Screen(private val content: @Composable () -> Unit) {

    /** Composable function that returns the content of the screen. This function can be invoked to display the screen's UI.
     *
     * @since 03-25-2026
     * @return A composable function that represents the content of the screen.
     */
    @Composable
    fun getContent(): @Composable () -> Unit {
        return content
    }
}


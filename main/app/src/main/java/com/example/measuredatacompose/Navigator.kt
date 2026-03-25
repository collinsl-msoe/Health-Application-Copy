/*
 * File Name: Navigator.kt
 * Author: Jamie MArtig
 * Last Modified: 03-25-2026
 */


package com.example.measuredatacompose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Text

/**
 * A Navigator class that manages a 2D grid of screens and allows navigation through them using directional buttons.
 *
 * @since 03-25-2026
 * @param screens A vararg of arrays of Screen objects, representing the grid of screens. Each array represents a row of screens.
 */
class Navigator(vararg screens: Array<Screen?>?) {
    private val screens: CircularList<CircularList<Screen?>?>
    private var navigationVersion by mutableIntStateOf(0)

    init {
        val screenLists: Array<CircularList<Screen?>?> =
            arrayOfNulls<CircularList<Screen?>>(screens.size)
        for (i in screens.indices) {
            screenLists[i] = CircularList(screens[i] ?: emptyArray())
        }
        this.screens = CircularList(screenLists)
    }

    /**
     * Composable function that displays the current screen content along with overlay buttons for navigation.
     * The overlay buttons allow the user to navigate up, down, left, and right through the grid of screens.
     *
     * @since 03-25-2026
     */
    @Composable
    fun CurrentScreenWithOverlayButtons() {

        //exists so when the variable is updated it calls this function again
        //TODO find another way to call this function without having an unused variable
        val navigationVersionSnapshot = navigationVersion

        Box(modifier = Modifier.fillMaxSize()) {
            //ignore syntax highlighting, works as expected to display the screen w/o the overlay buttons
            getCurrentScreenContent().invoke()
            OverlayButtons()
        }
    }

    /**
     * Composable function that defines the overlay buttons for navigation.
     * The buttons are arranged in a directional pad layout, with up, down, left, & right buttons.
     * Each button triggers the corresponding navigation function when clicked.
     * @since 03-25-2026
     */
    @Composable
    private fun OverlayButtons() {
        //TODO fix misaligned overlay buttons
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(64.dp, Alignment.CenterVertically),
            ) {
                //up button
                DirectionButton(label = "^") { up() }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(150.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DirectionButton(label = "<") { left() }
                    DirectionButton(label = ">") { right() }
                }
                DirectionButton(label = "v") { down() }
            }
        }
    }

    /**
     * Composable function that creates a directional button with the specified label and click action.
     * The button is styled as a filled icon button and has a fixed size.
     *
     * @since 03-25-2026
     * @param label The text label to display on the button (e.g., "^", "v", "<", ">").
     * @param onClick The lambda function to execute when the button is clicked, which triggers the corresponding navigation action.
     */
    @Composable
    private fun DirectionButton(label: String, onClick: () -> Unit) {
        FilledIconButton(
            onClick = onClick,
            modifier = Modifier.size(24.dp),
        ) {
            Text(label)
        }
    }

    /**
     * Composable function that retrieves the content of the current screen.
     *
     * @since 03-25-2026
     * @return A composable function representing the content of the current screen, or an empty composable if no screen is available.
     */
    @Composable
    fun getCurrentScreenContent(): @Composable () -> Unit {
        return screens.current?.current?.getContent() ?: { }
    }

    /**
     * Navigation function that moves to the next screen in the current row (right direction).
     * It updates the navigation version to trigger a recomposition of the UI.
     * @since 03-25-2026
     */
    fun right() {
        screens.current?.next()
        navigationVersion += 1
    }

    /**
     * Navigation function that moves to the previous screen in the current row (left direction).
     * It updates the navigation version to trigger a recomposition of the UI.
     * @since 03-25-2026
     */
    fun left() {
        screens.current?.previous()
        navigationVersion += 1
    }

    /**
     * Navigation function that moves to the next row of screens (down direction).
     * It updates the navigation version to trigger a recomposition of the UI.
     * @since 03-25-2026
     */
    fun up() {
        screens.next()
        navigationVersion += 1
    }

    /**
     * Navigation function that moves to the previous row of screens (up direction).
     * It updates the navigation version to trigger a recomposition of the UI.
     * @since 03-25-2026
     */
    fun down() {
        screens.previous()
        navigationVersion += 1
    }
}
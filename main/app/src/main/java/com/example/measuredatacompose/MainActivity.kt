/*
 * File Name: MainActivity.kt
 * Author: Jamie Martig
 * Last Modified: 03-25-2026
 */

package com.example.measuredatacompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.measuredatacompose.presentation.MeasureDataApp
import com.example.measuredatacompose.presentation.NotSupportedScreen
import com.example.measuredatacompose.presentation.Screen1
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.presentation.MeasureDataApp

/**
 * Sets up the content view & initializes the navigation system for the app.
 *
 * @since 03-25-2026
 */
class MainActivity : ComponentActivity() {
    val healthServicesRepository by lazy { HealthServicesRepository(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val healthServicesRepository = (application as MainApplication).healthServicesRepository

        setContent {
            //MeasureDataApp(healthServicesRepository = healthServicesRepository)
            ScreenTest()
        }
    }

    /**
     * An example composable function that shows how the Navigator class manages screen navigation.
     * It initializes a Navigator w/2 screens & displays the current screen w/overlay buttons for navigation.
     */
    @Composable
    fun ScreenTest() {
        val navigator = remember {
            Navigator(
                arrayOf(
                    Screen { MeasureDataApp(healthServicesRepository = healthServicesRepository)},
                    Screen { Screen1() },
                    Screen { NotSupportedScreen() }
                )
            )
        }
        navigator.CurrentScreenWithOverlayButtons()
    }
}

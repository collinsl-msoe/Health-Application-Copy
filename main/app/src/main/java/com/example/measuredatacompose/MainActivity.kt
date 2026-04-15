/*
 * File Name: MainActivity.kt
 * Author: Jamie Martig
 * Last Modified: 03-25-2026
 */

package com.example.measuredatacompose

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.data.HeartRateService
import com.example.measuredatacompose.presentation.MeasureDataApp

/**
 * Sets up the content view & initializes the navigation system for the app.
 *
 * @since 03-27-2026
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val healthServicesRepository = (application as MainApplication).healthServicesRepository

        setContent {
            MeasureDataApp(healthServicesRepository = healthServicesRepository)
        }
    }
}

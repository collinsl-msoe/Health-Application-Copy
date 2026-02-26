/*
 * Copyright 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this dailyBPMData except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.measuredatacompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.BlendMode.Companion.Screen
import com.example.measuredatacompose.presentation.MeasureDataApp
import com.example.measuredatacompose.presentation.NotSupportedScreen
import com.example.measuredatacompose.presentation.Screen1
import com.example.measuredatacompose.Navigator
import com.example.measuredatacompose.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val healthServicesRepository = (application as MainApplication).healthServicesRepository

        setContent {
            //MeasureDataApp(healthServicesRepository = healthServicesRepository)
            screenTest().invoke()
        }
    }

    @Composable
    fun screenTest(): @Composable () -> Unit{
        val navigator = Navigator(
            arrayOf(
                Screen{ Screen1() },
                Screen{ NotSupportedScreen() }
            )
        )
        navigator.right()
        return navigator.getCurrentScreenContent()
    }
}

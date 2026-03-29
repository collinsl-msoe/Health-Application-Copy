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
package com.example.measuredatacompose.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ScreenScaffold
import com.example.measuredatacompose.PERMISSION
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.theme.MeasureDataTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MeasureDataApp(
    healthServicesRepository: HealthServicesRepository,
) {
    MeasureDataTheme {
        val viewModel: MeasureDataViewModel = viewModel(
            factory = MeasureDataViewModelFactory(
                healthServicesRepository = healthServicesRepository,
            ),
        )
        val enabled by viewModel.enabled.collectAsState()
        val hr by viewModel.hr
        val availability by viewModel.availability
        val uiState by viewModel.uiState
        val alertMessage by viewModel.alertMessage
        val highImpactState by viewModel.highImpactState.collectAsState()

        AppScaffold {
            if (uiState == UiState.Supported) {
                val permissionState = rememberPermissionState(
                    permission = PERMISSION,
                    onPermissionResult = { granted ->
                        if (granted) viewModel.toggleEnabled()
                    },
                )
                
                // Outer Vertical Pager for Categories (Data vs Settings)
                val verticalPagerState = rememberPagerState(pageCount = { 2 })

                VerticalPager(
                    state = verticalPagerState,
                    modifier = Modifier.fillMaxSize()
                ) { verticalPage ->
                    when (verticalPage) {
                        0 -> {
                            // Inner Horizontal Pager for Measurement and Stats
                            val horizontalPagerState = rememberPagerState(pageCount = { 2 })
                            HorizontalPager(
                                state = horizontalPagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { horizontalPage ->
                                ScreenScaffold {
                                    when (horizontalPage) {
                                        0 -> MeasureDataScreen(
                                            hr = hr,
                                            availability = availability,
                                            enabled = enabled,
                                            onButtonClick = { viewModel.toggleEnabled() },
                                            permissionState = permissionState,
                                            alertMessage = alertMessage,
                                            onDismissAlert = { viewModel.dismissAlert() }
                                        )

                                        1 -> HighImpactScreen(
                                            totalDailyHIDuration = highImpactState.totalDailyDuration.toString(),
                                            burstHIDuration = highImpactState.burstDuration.toString()
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Category 2: Settings
                            ScreenScaffold {
                                SettingsScreen()
                            }
                        }
                    }
                }
            } else if (uiState == UiState.NotSupported) {
                NotSupportedScreen()
            }
        }
    }
}

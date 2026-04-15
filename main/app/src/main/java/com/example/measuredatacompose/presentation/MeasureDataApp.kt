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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import com.example.measuredatacompose.PERMISSION
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.theme.MeasureDataTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MeasureDataApp(
    healthServicesRepository: HealthServicesRepository,
) {
    MeasureDataTheme {
        AppScaffold(
            modifier = Modifier.fillMaxSize(),
        ) {
            val viewModel: MeasureDataViewModel = viewModel(
                factory = MeasureDataViewModelFactory(
                    healthServicesRepository = healthServicesRepository,
                ),
            )
            val hr by viewModel.hr
            val availability by viewModel.availability
            val uiState by viewModel.uiState
            val alertMessage by viewModel.alertMessage
            // Observe high impact state to make stats reactive
            val highImpactState by viewModel.highImpactState.collectAsState()
            val hourlyUi by viewModel.hourlyUi.collectAsState()

            val permissionState = rememberPermissionState(
                permission = PERMISSION,
            )

            // Automatically request permission on startup.
            LaunchedEffect(permissionState.status) {
                if (!permissionState.status.isGranted) {
                    permissionState.launchPermissionRequest()
                }
            }

            val pagerState = rememberPagerState(pageCount = { 2 })

            if (uiState == UiState.Supported) {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> HorizontalPager(
                            state = rememberPagerState(pageCount = { 3 }),
                            modifier = Modifier.fillMaxSize()
                        ) { page2 ->
                            when (page2) {
                                0 -> MeasureDataScreen(
                                    hr = hr,
                                    availability = availability,
                                    alertMessage = alertMessage,
                                    onDismissAlert = { viewModel.dismissAlert() }
                                )
                                1 -> HighImpactScreen(
                                    totalDailyHIDuration = highImpactState.totalDailyDuration.toString(),
                                    burstHIDuration = highImpactState.burstDuration.toString()
                                )
                                2 -> HourlyDataScreen(hourlyUi)
                            }
                        }
                        1 -> HorizontalPager(
                            state = rememberPagerState(pageCount = { 1 }),
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> SettingsScreen({viewModel.dismissAlert()},
                                    healthServicesRepository)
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

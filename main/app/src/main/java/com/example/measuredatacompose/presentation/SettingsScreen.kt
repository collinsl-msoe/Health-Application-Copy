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

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.Text
import com.example.measuredatacompose.data.HealthServicesRepository
import com.example.measuredatacompose.data.HeartRateService

@Composable
fun SettingsScreen(
    onDismissRequest: () -> Unit,
    healthServicesRepository: HealthServicesRepository,
    isRunning: Boolean
) {
    val context = LocalContext.current
    var ageSet by remember { mutableStateOf(false) }
    var manualSet by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var tempLowerBound by remember { mutableStateOf(healthServicesRepository.alertLowerBound.toInt().toString()) }
    var tempUpperBound by remember { mutableStateOf(healthServicesRepository.alertUpperBound.toInt().toString()) }
    var stagedLowerBound by remember {mutableStateOf("")}
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        //Users can turn the background service on or off by checking this checkbox
        CheckboxButton(
            checked = isRunning,
            onCheckedChange = {
                val intent = Intent(context, HeartRateService::class.java).apply {
                    if (isRunning) {
                        action = HeartRateService.ACTION_STOP_SERVICE
                    } else {
                        action = Intent.ACTION_RUN
                    }
                }
                context.startService(intent)
            }
        ) {
            Text(
                text = "Background Data Collection"
            )
        }
        Text(
            text = "HR Zone Configuration\nL: $tempLowerBound U:$tempUpperBound",
            textAlign = TextAlign.Center,
        )
        //Row containing buttons to select age or manual setting of the bounds
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Button(onClick = { ageSet = true }) {
                Text(
                   "Age"
                )
            }
            Button(onClick = { manualSet = true }) {
                Text(
                    "Manual"
                    )
                }
            }


        }
        //The popup for the age setting of the lower and upper alert bounds.
        Dialog(
            visible = ageSet,
            onDismissRequest = {
                ageSet = false
                input = ""
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Age: $input"
                )
                //Numpad simplified to close after only one input
                Numpad(
                    onNumberClick = { if (input.length < 3) input += it.toString() },
                    onDelete = { input = input.dropLast(1) },
                    onEnter = {
                        if (input.isNotEmpty() && input.toInt() <= 100) {
                            healthServicesRepository.setAlertBounds(input.toInt())
                            tempLowerBound = if(input.toInt() >= 13) "60" else "75"
                            tempUpperBound = (220 - input.toInt()).toString()
                        }
                        ageSet = false
                        input = ""
                    }
                )
            }
        }
        //The popup that allows for the manual setting of the lower and upper alert bounds
        Dialog(
            visible = manualSet,
            onDismissRequest = {
                manualSet = false
                input = ""
                stagedLowerBound = ""
            }
        ) {

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                //Displays the thus-far entered bounds and the current input from the user
                Text(
                    text = "L: $stagedLowerBound, U: $tempUpperBound, Input: $input",
                    fontSize = 2.em
                )
                //Numpad modified to allow for two inputs in succession
                Numpad(
                    onNumberClick = { if (input.length < 3) input += it.toString() },
                    onDelete = { input = input.dropLast(1) },
                    onEnter = {
                        if (stagedLowerBound.isEmpty()) {
                            stagedLowerBound = input
                            input = ""
                        } else {
                            val finalLower = stagedLowerBound.toDouble()
                            val finalUpper = input.toDouble()

                            healthServicesRepository.setAlertBounds(finalLower, finalUpper)

                            tempLowerBound = finalLower.toInt().toString()
                            tempUpperBound = finalUpper.toInt().toString()

                            input = ""
                            tempLowerBound = ""
                            tempUpperBound = ""
                            manualSet = false
                        }
                    }
                )
            }
        }
    }

    //Modifiable Numpad that can be implemented using 3 functions, onNumberClick, onDelete,
    //and onEnter.
    @Composable
    fun Numpad(
        onNumberClick: (Int) -> Unit,
        onDelete: () -> Unit,
        onEnter: () -> Unit
    ) {
        val numbers = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6),
            listOf(7, 8, 9),
            listOf(-1, 0, -2) // -1 = delete, -2 = enter
        )

        Column {
            numbers.forEach { row ->
                Row {
                    row.forEach { num ->
                        Button(
                            onClick = {
                                when (num) {
                                    -1 -> onDelete()
                                    -2 -> onEnter()
                                    else -> onNumberClick(num)
                                }
                            },
                            modifier = Modifier
                                .size(35.dp, 35.dp),
                        ) {
                            Text(
                                text = when (num) {
                                    -1 -> "⌫"
                                    -2 -> "↵"
                                    else -> num.toString()
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
/*
@Preview(
    device = WearDevices.SMALL_ROUND,
    showSystemUi = true,
)
@Composable
fun Screen1Preview() {
    MeasureDataTheme {
        SettingsScreen(onDismissRequest = {}, HealthServicesRepository())
    }
}
*/

package com.example.measuredatacompose.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.example.measuredatacompose.data.Goal
import kotlin.time.Duration


@Composable
fun KeyMetricsScreen(
    stepGoal: Goal<Int>,
    highImpactTimeGoal: Goal<Duration>,
) {
    val stepGoalIcon = if (stepGoal.isCompleted) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank
    val highImpactTimeGoalIcon = if (highImpactTimeGoal.isCompleted) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank



    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            modifier = Modifier.padding(bottom = 16.dp),
            text = "Key Metrics",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Absolute.Left,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.padding(horizontal = 8.dp),
                imageVector = stepGoalIcon,
                contentDescription = "Step Goal",
            )
            Button(
                onClick = { /* TODO: Navigate to step goal details */ },
            ) {
                Text(
                    text = "Steps:\n${stepGoal.data ?: "N/A"} / ${stepGoal.target ?: "N/A"}",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Left
                )
            }

        }
        Row(
            horizontalArrangement = Arrangement.Absolute.Left,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.padding(horizontal = 8.dp),
                imageVector = highImpactTimeGoalIcon,
                contentDescription = "High Impact Time Goal",
            )
            Button(
                onClick = { /* TODO: Navigate to high impact time goal details */ },
            ) {
                Text(
                    text = "HI Time:\n${highImpactTimeGoal.data ?: "N/A"} / ${highImpactTimeGoal.target ?: "N/A"}",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Left
                )
            }
        }
    }
}

@Preview(
    device = WearDevices.SMALL_ROUND,
    showBackground = false,
    showSystemUi = true,
)
@Composable
fun KeyMetricsScreenPreview() {
    KeyMetricsScreen(
        stepGoal = Goal(data = 100, target = 100),
        highImpactTimeGoal = Goal(data = Duration.ZERO, target = Duration.parse("30m")),
    )
}


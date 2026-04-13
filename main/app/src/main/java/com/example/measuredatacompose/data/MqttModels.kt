package com.example.measuredatacompose.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Root MQTT message structure required by the Employee Health Manager Dashboard.
 * All messages sent between the watch and the manager must be serialized as JSON 
 * strings based on this envelope.
 *
 * For more details on the messaging protocol, see the "Watch App Integration Guide" 
 * on the project wiki.
 *
 * @property topic The type of message (e.g., "data", "status", "heart_rate_data")
 * @property from The sender's ID (e.g., "watch-001")
 * @property to The receiver's ID (e.g., "manager")
 * @property payload The actual data payload, which can be a string, number, or nested JSON object.
 */
@Serializable
data class MqttEnvelope(
    val topic: String,
    val from: String,
    val to: String,
    val payload: JsonElement
)

/**
 * Specific payload schema for health metric telemetry.
 * Published to the watch/{watchId}/data topic.
 *
 * @property employeeId The unique identifier of the device/worker.
 * @property heartRate Current beats per minute (BPM).
 * @property steps Current step count (defaults to 0 if null).
 * @property readiness Readiness score estimate (defaults to 0 if null).
 * @property timestamp Epoch timestamp in milliseconds.
 */
@Serializable
data class HealthDataPayload(
    val employeeId: String,
    val heartRate: Double?, // Nullable to handle missing sensor data
    val steps: Int?,
    val readiness: Int?,
    val timestamp: Long
)

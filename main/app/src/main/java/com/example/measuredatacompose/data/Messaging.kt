package com.example.measuredatacompose.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.hivemq.client.mqtt.mqtt5.Mqtt5AsyncClient
import com.hivemq.client.mqtt.mqtt5.Mqtt5Client
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import java.util.UUID

/**
 * Singleton utility for MQTT messaging over Wi-Fi.
 * Implements an inactivity timeout and responds to network changes to save battery.
 */
object Messaging {
    private const val TAG = "Messaging"
    private var mqttClient: Mqtt5AsyncClient? = null
    private var terminationJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var connectivityManager: ConnectivityManager? = null

    // Unique identifier for this watch
    private var watchId: String = "watch-001" //TODO this will need to be changed
    
    // Default broker address - 10.0.2.2 is the host machine when running in Android Emulator
    private const val DEFAULT_BROKER = "10.0.2.2" 
    private const val DEFAULT_PORT = 1883

    private val _incomingCommands = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val incomingCommands: SharedFlow<String> = _incomingCommands.asSharedFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            Log.d(TAG, "Wi-Fi lost, disconnecting MQTT client")
            disconnect()
        }
    }

    fun setWatchId(id: String) {
        watchId = id
    }

    private fun isWifiAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun connect(context: Context, brokerAddress: String = DEFAULT_BROKER) {
        val appContext = context.applicationContext
        if (!isWifiAvailable(appContext)) {
            Log.w(TAG, "Wi-Fi not available, skipping connection")
            return
        }

        if (mqttClient?.state?.isConnected == true) return

        if (connectivityManager == null) {
            connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }

        mqttClient = Mqtt5Client.builder()
            .identifier(watchId)
            .serverHost(brokerAddress)
            .serverPort(DEFAULT_PORT)
            .automaticReconnectWithDefaultConfig()
            .buildAsync()

        mqttClient?.connect()?.whenComplete { _, throwable ->
            if (throwable != null) {
                Log.e(TAG, "Failed to connect to broker", throwable)
            } else {
                Log.d(TAG, "Connected to MQTT broker at $brokerAddress as $watchId")
                subscribeToCommands()
                startTerminationTimer()
                sendStatus("online")
            }
        }
    }

    private fun subscribeToCommands() {
        val topic = "watch/$watchId/commands"
        mqttClient?.subscribeWith()
            ?.topicFilter(topic)
            ?.callback { publish ->
                val payload = String(publish.payloadAsBytes)
                Log.d(TAG, "Received command: $payload")
                scope.launch {
                    _incomingCommands.emit(payload)
                }
            }
            ?.send()
            ?.whenComplete { _, throwable ->
                if (throwable != null) {
                    Log.e(TAG, "Failed to subscribe to $topic", throwable)
                } else {
                    Log.d(TAG, "Subscribed to $topic")
                }
            }
    }

    /**
     * Sends health telemetry data to the manager portal.
     */
    fun sendHealthData(heartRate: Double?, steps: Int? = null, readiness: Int? = null) {
        val payload = HealthDataPayload(
            employeeId = watchId,
            heartRate = heartRate,
            steps = steps,
            readiness = readiness,
            timestamp = System.currentTimeMillis()
        )
        
        val envelope = MqttEnvelope(
            topic = "data",
            from = watchId,
            to = "manager",
            payload = Json.encodeToJsonElement(payload)
        )

        publish("watch/$watchId/data", Json.encodeToString(envelope))
    }

    /**
     * Sends a status update message.
     */
    fun sendStatus(status: String) {
        val envelope = MqttEnvelope(
            topic = "status",
            from = watchId,
            to = "manager",
            payload = Json.encodeToJsonElement(status)
        )
        publish("watch/$watchId/status", Json.encodeToString(envelope))
    }

    /**
     * Sends rapid heart rate updates to the dedicated topic.
     */
    fun sendHeartRateUpdate(heartRate: Int) {
        val envelope = MqttEnvelope(
            topic = "heart_rate_data",
            from = watchId,
            to = "manager",
            payload = Json.encodeToJsonElement(heartRate)
        )
        publish("watch/$watchId/heart_rate_data", Json.encodeToString(envelope))
    }

    private fun publish(topic: String, jsonPayload: String) {
        val client = mqttClient ?: run {
            Log.w(TAG, "Client not connected, cannot publish")
            return
        }
        
        client.publishWith()
            .topic(topic)
            .payload(jsonPayload.toByteArray())
            .send()
            .whenComplete { _, throwable ->
                if (throwable != null) {
                    Log.e(TAG, "Failed to publish message to $topic", throwable)
                } else {
                    Log.d(TAG, "Published to $topic")
                    startTerminationTimer()
                }
            }
    }

    private fun startTerminationTimer() {
        terminationJob?.cancel()
        terminationJob = scope.launch {
            delay(60_000) // 1 minute inactivity timeout
            Log.d(TAG, "Inactivity timeout reached, disconnecting MQTT")
            disconnect()
        }
    }

    fun disconnect() {
        terminationJob?.cancel()
        mqttClient?.disconnect()
        mqttClient = null
        Log.d(TAG, "MQTT Disconnected")
    }
}

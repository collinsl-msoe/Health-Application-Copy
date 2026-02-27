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
import kotlinx.coroutines.launch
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

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            Log.d(TAG, "Wi-Fi lost, disconnecting MQTT client")
            disconnect()
        }
    }

    private fun isWifiAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /**
     * Connects to the MQTT broker if Wi-Fi is available.
     * @param context Application context
     * @param brokerAddress IP or hostname of the broker
     */
    fun connect(context: Context, brokerAddress: String) {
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
            .identifier("WearOS-${UUID.randomUUID().toString().take(8)}")
            .serverHost(brokerAddress)
            .serverPort(1883)
            .automaticReconnectWithDefaultConfig()
            .buildAsync()

        mqttClient?.connect()?.whenComplete { _, throwable ->
            if (throwable != null) {
                Log.e(TAG, "Failed to connect to broker", throwable)
            } else {
                Log.d(TAG, "Connected to MQTT broker at $brokerAddress")
                startTerminationTimer()
            }
        }
    }

    /**
     * Publishes a JSON payload to a specific topic.
     * Resets the inactivity timer upon success.
     */
    fun publish(topic: String, jsonPayload: String) {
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
                    Log.e(TAG, "Failed to publish message", throwable)
                } else {
                    Log.d(TAG, "Published to $topic: $jsonPayload")
                    startTerminationTimer()
                }
            }
    }
    /**
     * Starts the termination timer that closes the MQTT connection with the broker.
     * A kept-alive connection can unnecessarily drain the watch battery
     */
    private fun startTerminationTimer() {
        terminationJob?.cancel()
        terminationJob = scope.launch {
            delay(30_000) // 30 seconds inactivity timeout
            Log.d(TAG, "Inactivity timeout reached, disconnecting MQTT")
            disconnect()
        }
    }

    /**
     * Manually disconnects the MQTT client and cancels the inactivity timer.
     */
    fun disconnect() {
        terminationJob?.cancel()
        mqttClient?.disconnect()
        mqttClient = null
        Log.d(TAG, "MQTT Disconnected")
    }
}

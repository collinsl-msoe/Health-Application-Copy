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
 * Logs system operations to the Android log.
 * Object keyword enforces singleton pattern
 * Exponential backoff is handled by the HiveMQ library.
 */
// TODO add pending queue to to store messages
//  if they are published while the client is connecting or disconnected
// maybe set it up where the listener is a queue object
// and we have an internal listener attached to that queue? then we only remove it from the queue
// if it actually gets published
object Messaging {
    private const val TAG = "Messaging"
    private var mqttClient: Mqtt5AsyncClient? = null
    // used for termination timer, job class allows for timer reset
    private var terminationJob: Job? = null
    // like with health services, this allows for async processing so we dont block the UI
    // when sending data
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    // this notifies the app when Wi-Fi is lost
    private var connectivityManager: ConnectivityManager? = null

    // network callback for when wifi is lost, gets put back on the callstack
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        // onlost is called when wifi is lost to prevent silent disconnects
        override fun onLost(network: Network) {
            Log.d(TAG, "Wi-Fi lost, disconnecting MQTT client")
            disconnect()
        }
    }

    /**
     * Checks to see if a wifi connection is available.
     * @param context Application context
     * @return true if wifi is available, false otherwise
     */
    private fun isWifiAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /**
     * Connects to the MQTT broker if wifi is available.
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
            // only trigger callback for wifi changes
            connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }

        mqttClient = Mqtt5Client.builder()
            // sets random identifier to avoid collisions with other watches
            .identifier("WearOS-${UUID.randomUUID().toString().take(8)}")
            .serverHost(brokerAddress)
            .serverPort(1883)
            .automaticReconnectWithDefaultConfig()
            .buildAsync()

        //TODO add retry logic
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
     * Publishes a JSON payload to a broker.
     * Resets the inactivity timer upon successful publish
     * @param topic MQTT topic to publish to
     * @param jsonPayload JSON payload to publish
     */
    //TODO might need to change from JSON to something else depending on what portal teams are doing
    fun publish(topic: String, jsonPayload: String) {
        // check and see if the client is connected, if not, return
        val client = mqttClient ?: run {
            Log.w(TAG, "Client not connected, cannot publish")
            return
        }
        // otherwise publish data to broker
        // retry for timeout issues should be handled inside the HiveMQ lib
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

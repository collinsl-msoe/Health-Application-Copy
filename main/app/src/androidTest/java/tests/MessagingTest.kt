package tests

import android.content.Context
import android.util.Log
import androidx.health.services.client.data.DataType
import com.example.measuredatacompose.data.Bpm
import com.example.measuredatacompose.data.MeasureMessage
import com.example.measuredatacompose.data.Messaging
import androidx.health.services.client.data.DataTypeAvailability
import com.example.measuredatacompose.data.Steps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.Instant
import kotlin.random.Random

/**
 * MessageTest is a simulation to replicate the alert flow.
 * It generates fake Heart Rate bpmData, connects to the MQTT broker via the [Messaging] object,
 * then consumes the generated flow and publishes bpmData to the broker using the new schema.
 */
class MessageTest(private val context: Context) {

    /**
     * This function replicates the alert flow by connecting the fake bpmData generator
     * to the MQTT messaging utility
     */
    fun startMessagingTest(scope: CoroutineScope, brokerAddress: String) {
        // init the MQTT connection using the passed in broker address
        Messaging.connect(context, brokerAddress)

        // start collecting from the fake bpmData source
        scope.launch {
            testingMeasureFlow().collect { message ->
                when (message) {
                    is MeasureMessage.MeasureData -> {
                        val lastBpm = message.bpmData.lastOrNull()
                        if (lastBpm != null) {
                            // Use the new helper methods which handle the manager portal's schema
                            Messaging.sendHeartRateUpdate(lastBpm.value?.toInt() ?: 0)
                            Messaging.sendHealthData(heartRate = lastBpm.value)

                            // check for the alert condition & publish status if alerting
                            if ((lastBpm.value ?: 0.0) > 100.0) {
                                Messaging.sendStatus("alert: High Heart Rate Detected (${lastBpm.value})")
                            }
                        }
                    }
                    is MeasureMessage.MeasureAvailability -> {
                        Log.d("MessageTest", "Fake sensor availability: ${message.availability}")
                    }
                }
            }
        }
    }

    /**
     * Generates a flow of fake [MeasureMessage] objects
     */
    fun testingMeasureFlow(): Flow<MeasureMessage> = flow {
        // emit that the sensor is available
        emit(MeasureMessage.MeasureAvailability(DataType.HEART_RATE_BPM, DataTypeAvailability.AVAILABLE))

        // loop to generate heart rate readings
        while (true) {
            // Generate a random heart rate between 60 and 120 BPM
            val fakeBpmValue = Random.nextDouble(60.0, 125.0)
            
            val bpm = Bpm(
                value = fakeBpmValue,
                timestamp = Instant.now(),
                availability = DataTypeAvailability.AVAILABLE,
                isAccurate = true,
                canRecord = true
            )

            val steps = Steps(
                value = 10000,
                availability = DataTypeAvailability.AVAILABLE,
                isAccurate = true,
                canRecord = true
            )

            // emit the fake bpmData point
            emit(MeasureMessage.MeasureData(listOf(bpm), listOf(steps)))

            // wait 2 seconds before generating the next reading
            delay(2000)
        }
    }
}

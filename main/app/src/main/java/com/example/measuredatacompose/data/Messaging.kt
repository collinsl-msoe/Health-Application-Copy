package com.example.measuredatacompose.data

class Messaging {

    //use the ConnectivityManager to ensure the network is active before trying to connect.
    // use HiveMQ MQTT Client
    /*
    * set permissions in android manifest:
    * <uses-permission android:name="android.permission.INTERNET" />
    * <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    * */
    // add to gradle dependencies

    // something like
    /*
    val client = Mqtt5Client.builder()
    .identifier(UUID.randomUUID().toString())
    .serverHost("your.broker.address")
    .serverPort(1883)
    .buildAsync()

client.connect().whenComplete { connAck, throwable ->
    if (throwable != null) {
        // Handle connection failure
    } else {
        // Connected!
    }
}
     */
    /*
    // Publish
client.publishWith()
    .topic("wearos/status")
    .payload("Hello from Watch".toByteArray())
    .send()

// Subscribe
client.subscribeWith()
    .topicFilter("wearos/commands")
    .callback { publish ->
        val message = String(publish.payloadAsBytes)
        // Handle message
    }
    .send()
     */
    // really our goal is to send alerts here right? and we dont have the alert class set up yet,
    // so we can just use a dummy value
    // maybe for now I can test it as an event listener for the BPMflow
    // maybe we can set this up as event listener for a message flow? it gets registered,
    // then when a threshold or alert qualifying event occurs, it gets updated
    // the question is, do we keep the network connection alive?
    // MQTT has a built-in KeepAlive mechanism
    // When you configure the client, you set a keepAlive interval (in seconds)

}
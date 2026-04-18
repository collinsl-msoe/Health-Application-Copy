# ProGuard rules for HiveMQ MQTT Client and Netty

# Netty uses reflection and optional dependencies that are not available on Android
-dontwarn io.netty.**
-dontwarn com.hivemq.client.internal.netty.**

# Keep Netty classes that might be used via reflection
-keep class io.netty.** { *; }

# HiveMQ Client specific rules
-dontwarn com.hivemq.client.**
-keep class com.hivemq.client.** { *; }

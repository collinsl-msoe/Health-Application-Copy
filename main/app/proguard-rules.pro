# Netty & HiveMQ
-dontwarn io.netty.**
-dontwarn com.hivemq.client.internal.netty.**
-keep class io.netty.** { *; }
-keepclassmembers class io.netty.** { *; }
-keep class com.hivemq.client.** { *; }
-keepclassmembers class com.hivemq.client.** { *; }

# JCTools
-keep class org.jctools.** { *; }
-keepclassmembers class org.jctools.** { *; }

# KEEP MQTT DATA MODELS (Do not rename fields!)
-keep class com.example.measuredatacompose.data.MqttEnvelope { *; }
-keep class com.example.measuredatacompose.data.HealthDataPayload { *; }
-keep class com.example.measuredatacompose.data.EmployeeAssociationPayload { *; }

# Health Services & Protobuf (Fixes the Fatal Crash)
-keep class com.google.protobuf.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
  <fields>;
  <methods>;
}
-keep class androidx.health.services.client.data.** { *; }
-keep class androidx.health.services.client.proto.** { *; }
-dontwarn androidx.health.services.client.proto.**

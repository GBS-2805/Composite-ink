# Keep serialization classes intact
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.inkstudio.**$$serializer { *; }
-keepclassmembers class com.example.inkstudio.** {
    *** Companion;
}

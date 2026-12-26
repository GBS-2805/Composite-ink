# Keep serialization classes intact
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.inkstudio.**$$serializer { *; }
-keepclassmembers class com.example.inkstudio.** {
    *** Companion;
}

# kotlinx.serialization: generated serializers looked up from the Companion.
-keepclasseswithmembers class com.example.inkstudio.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Enum names are saved in board JSON. Keep the enum members so a board saved by
# one build still loads after the next R8 pass renames classes.
-keepclassmembers enum com.example.inkstudio.** {
    *;
}

# pdfbox-android refers to the optional JP2 codec, which the app does not ship.
-dontwarn com.gemalto.jp2.**

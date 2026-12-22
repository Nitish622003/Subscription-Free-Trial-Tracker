# Enum constant names are persisted by name in Room converters, backup JSON,
# form drafts and reminder extras. Renaming them would orphan existing data.
-keepclassmembers enum * {
    *;
}

# WorkManager instantiates workers reflectively from the class name saved in its DB.
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Kotlin serialization: generated serializers and companions are looked up by name
# (navigation type-safe routes, form drafts, sync models).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.app.myapplication.**$$serializer { *; }
-keepclassmembers class com.app.myapplication.** {
    *** Companion;
}
-keepclasseswithmembers class com.app.myapplication.** {
    kotlinx.serialization.KSerializer serializer(...);
}

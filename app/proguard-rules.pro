# Keep kotlinx.serialization generated serializers for navigation routes and backup payloads.
-keepclassmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Time4J loads calendar data, resources and providers via ServiceLoader/reflection.
-keep class net.time4j.** { *; }
-keep class io.github.swopnil.birthmark.core.calendar.Time4JResourceLoader { *; }
-keepnames class * implements net.time4j.base.ResourceLoader
-dontwarn net.time4j.**
-dontwarn javax.annotation.**

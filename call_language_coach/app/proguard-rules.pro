# Keep kotlinx.serialization generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.langcoach.call.llm.** {
    *** Companion;
}
-keepclasseswithmembers class com.langcoach.call.llm.** {
    kotlinx.serialization.KSerializer serializer(...);
}

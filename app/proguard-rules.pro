# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.metromini.wear.model.**$$serializer { *; }
-keepclassmembers class com.metromini.wear.model.** { *** Companion; }
-keepclasseswithmembers class com.metromini.wear.model.** { kotlinx.serialization.KSerializer serializer(...); }

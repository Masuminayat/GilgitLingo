# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the Android SDK.

# Keep Room entities
-keep class com.gilgitlingo.app.data.model.** { *; }

# Keep Gson models
-keep class com.gilgitlingo.app.utils.JsonWord { *; }
-keep class com.gilgitlingo.app.utils.JsonPhrase { *; }
-keep class com.gilgitlingo.app.utils.JsonDataset { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**

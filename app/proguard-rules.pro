# Keep Gson/Retrofit models if minification is enabled later.
-keepattributes Signature, *Annotation*
-keep class com.tripdirect.data.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**

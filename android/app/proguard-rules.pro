-keep class com.getcapacitor.** { *; }
-keep class com.capacitorjs.** { *; }
-keep class ee.forgr.biometric.** { *; }
-keep class com.capgo.** { *; }
-keep class androidx.biometric.** { *; }
-keep class com.prernareels.studio.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.getcapacitor.PluginMethod <methods>;
}
-keepclassmembers class * extends com.getcapacitor.Plugin {
    public *;
}
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn androidx.biometric.**

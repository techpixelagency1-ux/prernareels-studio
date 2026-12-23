-keep class com.getcapacitor.** { *; }
-keep class com.capacitorjs.** { *; }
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

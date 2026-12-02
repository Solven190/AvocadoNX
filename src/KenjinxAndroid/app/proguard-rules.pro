# ProGuard / R8 rules for this app.
# Minification is off (minifyEnabled false in app/build.gradle), so these
# rules are inert today. They apply only if minification is ever enabled.

# Android components
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends androidx.fragment.app.Fragment

# Native methods and JNI entry points
-keepclasseswithmembernames class * {
    native <methods>;
}

# JNA bridge to the native library (KenjinxNativeJna)
-keep interface org.kenjinx.android.KenjinxNativeJna { *; }
-keep class org.kenjinx.android.KenjinxNative { *; }
-keep class org.kenjinx.android.viewmodels.GameInfo { *; }
-keep class com.sun.jna.** { *; }
-keep interface com.sun.jna.** { *; }
-dontwarn com.sun.jna.**

# Gson models (reflected field access)
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-keep class org.kenjinx.android.viewmodels.DlcContainerList { *; }
-keep class org.kenjinx.android.viewmodels.DlcContainer { *; }
-keep class org.kenjinx.android.viewmodels.DlcItem { *; }
-keep class org.kenjinx.android.viewmodels.TitleUpdateMetadata { *; }
-keep class org.kenjinx.android.viewmodels.DriverMetadata { *; }

# Compose
-keepattributes SourceFile,LineNumberTable
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }

# Serialization / enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

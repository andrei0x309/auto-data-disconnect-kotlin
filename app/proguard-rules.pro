# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Preserve line numbers and source file names for crash stack traces
-keepattributes SourceFile,LineNumberTable

# --- Shizuku & Binder IPC ---
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# --- AIDL & Shizuku UserService ---
# ShellUserService is instantiated via reflection by Shizuku using its full class name
-keep class eu.flashsoft.automatic_data_disconnect.ShellUserService { *; }
-keep interface eu.flashsoft.automatic_data_disconnect.IShellService { *; }
-keep class eu.flashsoft.automatic_data_disconnect.IShellService$* { *; }

# --- WorkManager Workers ---
# Instantiated via reflection by WorkManager
-keep class eu.flashsoft.automatic_data_disconnect.DisconnectWorker { *; }
-keep class eu.flashsoft.automatic_data_disconnect.ServiceMonitorWorker { *; }

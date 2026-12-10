# RingBlock R8 rules.
#
# Keep this file minimal. AGP, Room, Compose, Navigation and coroutines already ship the
# consumer rules they need, and components declared in AndroidManifest.xml (MainActivity,
# CallBlockerService, CallBlockerApp) are kept automatically by AAPT-generated rules.
# Broad -keep rules here would only disable shrinking and obfuscation for no benefit.

# Keep line numbers so Play Console / mapping.txt can de-obfuscate crash stack traces,
# but hide the original source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip verbose and debug logging from release builds (phone-number privacy, less work on
# the call-screening path). Warnings and errors are kept.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

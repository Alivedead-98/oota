# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep Gson-serialised domain models
-keep class com.autome.domain.models.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Keep Room entities/DAOs and Kotlin metadata safe if needed by reflection
-keepclassmembers class * extends androidx.room.RoomDatabase {
    void clearAllTables();
}

# Keep Firebase/ML Kit ComponentRegistrars and their no-arg constructors under R8 full mode
-keep interface com.google.firebase.components.ComponentRegistrar { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    java.util.List getComponents();
}

# Keep ML Kit Barcode Scanning & Vision Common internals used by MlKitContext / reflection
-keep class com.google.mlkit.vision.barcode.internal.** { *; }
-keep class com.google.mlkit.vision.barcode.common.** { *; }
-keep class com.google.mlkit.vision.common.internal.** { *; }
-keep class com.google.mlkit.common.internal.** { *; }
-keep class com.google.photos.vision.barhopper.** { *; }
-keep class com.google.android.libraries.barhopper.** { *; }

# Keep CameraX Config Provider instantiated via manifest/reflection
-keep class * implements androidx.camera.core.CameraXConfig$Provider {
    <init>();
    androidx.camera.core.CameraXConfig getCameraXConfig();
}

-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.**

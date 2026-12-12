# R8 full mode (AGP default) release rules.
# ONNX Runtime: Java classes are created and called from native code via JNI.
-keep class ai.onnxruntime.** { *; }
# OpenCV: native methods and JNI-constructed classes.
-keep class org.opencv.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }
# Ledger/backup codec uses org.json (platform) with hand-written encode/decode,
# so no reflection keep rules are needed for app models.
-dontwarn org.opencv.**

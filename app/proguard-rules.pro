# Keep generic signatures, annotations, and Firestore data model fields for release builds
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepclassmembers class com.example.data.** { *; }
-keep class com.example.data.** { *; }
-keepattributes SourceFile,LineNumberTable

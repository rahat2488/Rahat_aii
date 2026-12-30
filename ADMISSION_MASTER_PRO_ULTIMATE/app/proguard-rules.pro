# Keep all app packages & Firestore POJO models intact for serialization/reflection
-dontobfuscate
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keep class com.example.** { *; }
-keepclassmembers class com.example.** { *; }

# Keep Firebase / Google Play Services / Credential Manager / Protobuf reflection targets
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

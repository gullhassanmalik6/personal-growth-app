# Personal Growth – release ProGuard / R8 rules

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Retrofit / OkHttp / Gson
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class com.ghm.personalgrowth.model.** { *; }
-keep class com.ghm.personalgrowth.network.** { *; }
-keep class com.ghm.personalgrowth.api.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }

# AI agent DTOs (Gson)
-keep class com.ghm.personalgrowth.agent.** { *; }
-keep class com.ghm.personalgrowth.challenges.** { *; }

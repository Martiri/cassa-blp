-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class it.agesci.cassablp.data.sheets.** { *; }
-keep,includedescriptorclasses class it.agesci.cassablp.domain.** { *; }
-keepclassmembers class it.agesci.cassablp.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class kotlinx.serialization.json.** { *; }
-keep class dev.chrisbanes.haze.** { *; }
-keep class it.agesci.cassablp.data.sync.SyncQueueWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn retrofit2.**
-dontwarn kotlinx.serialization.**


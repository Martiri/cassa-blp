-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class it.agesci.cassablp.data.sheets.** { *; }
-keep,includedescriptorclasses class it.agesci.cassablp.domain.** { *; }

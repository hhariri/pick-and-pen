# R8 rules for the release build. The libraries we use (Compose, DataStore, kotlinx.serialization)
# ship their own rules, so this file only covers what they can't know about.

# Songs and settings are saved as JSON through kotlinx.serialization. Keep the generated serializers
# of our own @Serializable classes, so songs saved by one version still load in the next.
-keepclassmembers @kotlinx.serialization.Serializable class com.hadihariri.pickandpen.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.hadihariri.pickandpen.**$$serializer { *; }

# Enum names are what we store in settings (handedness, guitar sound, ...), so keep them as written.
-keepclassmembers enum com.hadihariri.pickandpen.** { *; }

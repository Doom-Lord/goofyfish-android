# R8 rules for the release build.

# Any future JS bridge (WebView.addJavascriptInterface): keep the methods JavaScript calls by name.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# games.json / upstream.json models (kotlinx-serialization). The library ships its own rules; these keep
# our @Serializable classes and their generated serializers explicitly so a rename can't break parsing.
-keep,includedescriptorclasses class com.vikasdeswal.goofyfish.**$$serializer { *; }
-keepclassmembers class com.vikasdeswal.goofyfish.** {
    *** Companion;
}
-keepclasseswithmembers class com.vikasdeswal.goofyfish.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.vikasdeswal.goofyfish.** { *; }

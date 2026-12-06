# Keep annotations and Shizuku UserService + AIDL binders in Release builds
-keepattributes *Annotation*

-keep @androidx.annotation.Keep class * {
    *;
}
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Shizuku UserService and AIDL interfaces
-keep class com.example.shizuku.GameBoostUserService {
    <init>(...);
    *;
}
-keep class com.example.IGameBoostService {
    *;
}
-keep class com.example.IGameBoostService$Stub {
    *;
}
-keep class com.example.IGameBoostService$Stub$Proxy {
    *;
}
-keep class rikka.shizuku.** {
    *;
}
-dontwarn rikka.shizuku.**
-keep class moe.shizuku.** {
    *;
}
-dontwarn moe.shizuku.**

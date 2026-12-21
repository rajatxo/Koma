# Kyant backdrop (frosted-glass nav)
-keep class com.kyant.backdrop.** { *; }

# Glasmio is compiled against API 31+. Keep it intact so R8 never merges its bodies into
# classes that Android 10/11 load at startup; it is only called behind an SDK_INT >= 31 check.
-keep,allowshrinking class io.github.neoruaa.glasmio.** { *; }

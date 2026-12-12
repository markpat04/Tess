# Only for the "minified" test build type: the instrumentation APK calls app
# APIs directly, so keep their names. Libraries stay fully shrunk.
-keep class th.family.slipledger.** { *; }

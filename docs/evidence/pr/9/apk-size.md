# Release APK size: R8 full mode + resource shrinking (#9)

Measured locally with `:app:assembleRelease` (unsigned, per-ABI splits) on this branch,
with `isMinifyEnabled`/`isShrinkResources` toggled off for the baseline.

| ABI | Minify/shrink off | Minify/shrink on | Saved |
|---|---|---|---|
| arm64-v8a | 75.9 MB (75,920,710 B) | 51.8 MB (51,813,021 B) | 24.1 MB (32%) |
| x86_64 | 112.1 MB (112,071,231 B) | 88.0 MB (87,963,542 B) | 24.1 MB (21%) |

CI builds `:app:assembleRelease` and runs the instrumentation suite against the minified
build (`:app:connectedMinifiedAndroidTest -PtessTestMinified=true`).

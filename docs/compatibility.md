# Compatibility and verification

## Candidate scope

| Item | Current status |
| --- | --- |
| Download | Signed `1.1.0-rc.1` ARM64 APK and AAB; prerelease |
| Minimum Android | Android 12, API 31 |
| Primary target | Samsung Galaxy S22, SM-S901 family |
| Executed environment | Android 15 x86_64 emulator |
| OCR format | Upright digital MAKE by KBank transfer slips; other layouts are not certified |
| Processing | Bundled OpenThai 2.0, CPU inference; no OCR server |
| Interface | English; original bank text remains as extracted |
| Categories | Food, Home, Fashion, Other |
| Other phones | No physical-device compatibility claim |
| Store availability | Direct APK; Play Store review pending |

## Recorded checks

The [candidate evidence](https://github.com/markpat04/Tess/tree/v1.1.0-rc.1/docs/evidence) records:

- Twenty local emulator tests, including two owner-only real-slip fixture cases, with zero failures, errors, or skips.
- Eighteen public Android tests with private fixtures explicitly excluded. [Recorded CI run](https://github.com/markpat04/Tess/actions/runs/48792014638).
- Signed x86 release smoke: gallery permission, selected MAKE album, actual local OCR, review, confirmed THB1,000 in Home, Flow, and Graph, and persistence after a cold restart.
- Signed ARM64 package checks for model and font hashes, certificate, restricted permissions, non-debuggable packaging, and 16 KB native alignment.
- Actual native screenshots, a real interaction recording, and sixteen browser/native image comparisons.

## Open acceptance gates

Physical S22 installation, OCR latency, gallery permission behavior, accessibility, and Samsung background scheduling still require device validation. Emulator timing does not establish phone performance.

Exact browser/native visual and motion equivalence remains open. Native glass, glow, rasterization, live Home geometry, and graph simulation differ from the supplied website. Diagnostic image metrics are recorded without a fabricated passing threshold.

Custom categories and daily or weekly bar charts are proposed work. Local query agents are bookkeeping tools, not bank integrations. OCR results are not evidence of transfer authenticity. No independent security audit or Play Store approval is claimed.

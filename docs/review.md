# Native TESS review

## Review basis

The code-review skill ran independent Standards and Spec agents against `cceb2609e35a655e8089c62bed4bba5618d978ba...c04aa88`. The fixed point is the original main branch. The originating specification is [tess-native-parity.md](specs/tess-native-parity.md). Standards sources were CONTRIBUTING, SECURITY, PRIVACY and ADR-0001.

## Standards

The initial independent review found three material findings and one maintainability heuristic:

1. Existing-card editing was not reachable from the selected card. Fixed with an explicit Edit account and limits action and validated monthly-cap field. Stable account names preserve existing ledger references.
2. Fixed scene geometry could hide larger text. Flow/Graph now scroll above navigation; Home uses a scrolling large-font layout while retaining readable stable chart coordinates. Settings already scrolls. Physical-device accessibility still needs validation.
3. Changed approval thresholds lacked boundary/migration coverage. Four instrumented approval tests now cover THB1,000, THB1,000.01, disabled approval, legacy missing-field policies, codec, encrypted backup and persisted repository behavior.
4. The approval predicate was duplicated. AgentPolicy.requiresApproval is now shared by editor labeling and repository enforcement.

No new credential-handling or CI privilege issue was found in the initial independent review. The primary agent implemented and inspected the fixes. An earlier follow-up was interrupted by a service limit. A final independent Standards follow-up on 2026-12-11 reviewed changes against b4d95dc and found no remaining material correctness, privacy or standards blocker. It specifically checked adaptive text/navigation, empty-state actions, wheel accessibility, emulator-only motion capture, restoration after recorder EOF and production exclusion of test fixtures.

## Spec

The initial independent review found four findings:

1. Flow detail rows always grouped by payer, and Show all was absent. Fixed stage-dependent payer/category/shop breakdowns and a clear action. Flow's long-tail aggregation is shared with details, retaining real totals and entry IDs.
2. Home focused states did not switch to AI PAID, and center taps did not reset the carousel. Both behaviors were corrected.
3. Exact visual acceptance was incomplete. Improvements now include source SVG strand control points, canonical source pill bounds, native gradients/glows, per-node 280ms color/opacity transitions and a 500ms tap pulse. This finding remains **partially open**: the Home raster exports were reconstructed as live native geometry, arbitrary real-data strands interpolate source templates, and native glass/glow differs from browser filters. No pixel-perfect certification is claimed.
4. Theme panel styling ignored dark themes. The panel and circular controls now choose reference light/dark treatments from sampled background luminance.

## Acceptance decision

Functional tests and APK integrity are separate from exact visual acceptance. The PR must retain explicit visual differences and physical S22 limitations. Do not mark the source-parity parent issue complete or merge on a claim of 100% matching until the open visual contract has been accepted with evidence. Release artifacts are candidates for direct installation, not proof of Play Store review.

## Final independent Spec follow-up (2026-12-11)

The separate Spec reviewer found no new functional blocker in the latest changes. Large-font selection resets the carousel, navigation clears stale queries, reduced-motion controls reflect disabled rotation, and native empty-state actions are documented. Two acceptance gates remain: exact visual equivalence (P1) and physical S22 validation. The 16-pair image report records actual differences without a fabricated pass threshold. Local default instrumentation executed 20 tests with zero failures, errors or skips; public CI excludes two owner-private fixture tests.

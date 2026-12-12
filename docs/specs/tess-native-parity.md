# TESS native reference parity

## Problem Statement

The existing Android app processes real slips but its layout, fonts, controls and transitions diverge from the complete user-owned website. Users need the same understandable visual flow in an installable, offline Android application.

## Solution

Port the authoritative repo website's four screens and interaction states to native Kotlin/Compose, driven by the existing encrypted ledger and OpenThai 2.0. Brand the installed app TESS with a Blue Phoenix identity. Publish reproducible source and review evidence publicly.

## User Stories

1. As a user, I want Home's reference ring hierarchy and summary carousel so that I recognize the website layout.
2. As a user, I want selecting category/account/payer to focus related amounts and reset the details page.
3. As a user, I want center tapping to clear focus before toggling Total and AI Paid.
4. As a user, I want alerts and bell to reveal the alerts carousel page.
5. As a user, I want Home's plus action to open Settings as in the reference.
6. As a user, I want reference navigation, theme swatches and persisted theme across all tabs.
7. As a user, I want the same 14 gradients, accent families, font faces, spacing and icon shapes.
8. As a user, I want Flow's labeled, weighted paths to use real confirmed entries.
9. As a user, I want tapping a Flow node or payer row to focus and toggle related paths.
10. As a user, I want Graph's reference camera, drag sensitivity, spin, reset and node selection.
11. As a user, I want Ask Muse to highlight the local answer path and stop rotation.
12. As a user, I want the reference card-folder expansion and card selection to work with my accounts.
13. As a user, I want Add card, card limits, users and agent permissions to persist.
14. As a user, I want category goals and agent rules to update real summaries and alerts.
15. As a user, I want matching reference durations, easing, fades, card fan and sheet transitions.
16. As a user, I want to grant photo access and select a MAKE album without a server.
17. As a user, I want offline OpenThai 2.0 to parse slips into pending review and prevent duplicate totals.
18. As a user, I want to inspect, correct, confirm and delete entries without losing evidence.
19. As a user, I want truthful empty and error states rather than reference demo balances.
20. As a returning user, I want signed APK updates to retain my encrypted data.
21. As a user, I want encrypted backup and restore with clear photo exclusions.
22. As a user, I want readable controls, Android back behavior and system permission handling.
23. As a contributor, I want source, licenses, build/test guidance and CI without private credentials.
24. As a reviewer, I want public synthetic screenshots, behavior tests and honest device/parity limitations in the PR.

## Implementation Decisions

- Native Compose and Canvas; no WebView, no static screenshot used as a live finance chart.
- Only the repo directory is visual authority. Keep it unchanged and record its provenance hashes.
- Preserve package identity, release signing and ledger schema; keep production data empty on first install.
- Use the served page's original font per element, including IBM Plex Sans on non-Home surfaces.
- Shared design coordinates use the 390×844 reference. Scale widths uniformly, respect Android insets and allow overflow scrolling. Font accessibility can intentionally reflow non-chart controls.
- Translate reference CSS durations and cubic-bezier curves to centralized native motion specs. Disable autonomous rotation when lifecycle inactive or system animation scale is zero.
- Home reference plus opens Settings; reference alerts open carousel alerts. Real OCR/review/backup tools are accessible from Settings and a clearly separate ledger sheet so reference controls keep their meanings.
- Graph uses the reference camera/scatter/force and focus behavior while deriving nodes from real entries.
- A source-styled empty summary offers Gallery/import or pending-slip review; the populated reference screen is unchanged. This fills the prototype's unspecified empty state so a new user can reach the actual core workflow.
- All monetary aggregation uses integer satang and existing confirmation/refund/fee semantics.
- TESS Blue Phoenix branding is confined to launcher/launch identity and project material to preserve reference layouts.
- Retain pinned current working dependencies, verify offline model hashes, permissions, signing and 16KB native compatibility.

## Testing Decisions

- Test observable native flows over the real ledger: selection, theme persistence, navigation, goals, account editing, agent policies and OCR-to-confirmed-total.
- Use deterministic synthetic entries for public screenshot evidence and matching reference states. Private actual-slip fixtures remain excluded.
- Compare reference and native screens at matching content dimensions and record differences. Passing functional tests does not imply pixel identity.
- Run instrumented tests, release lint/build, signed APK integrity checks, cold-restart persistence and device inventory. Physical S22 claims require a connected physical S22.
- Independently review standards and specification adherence against origin/main; fix material findings before merge.

## Out of Scope

Real bank connections, payment authorization, cloud agents, server OCR, paid services, replacing the pinned OCR, unrelated new analytics/category screens, and claiming Play approval without review.

## Further Notes

The user authorized autonomous decisions, issue creation, parallel work, public PR evidence and merge after checks. Any unresolved visual/functional requirement must remain explicitly open and must not be described as 100% complete. Native rasterization and OS surfaces are assessed separately from the reference layout.

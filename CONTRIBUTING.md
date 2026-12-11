# Contributing to TESS

TESS welcomes contributions in English or Thai. Keep the app useful without an account, paid service, or OCR server. Read the [code of conduct](CODE_OF_CONDUCT.md) before participating.

## Find a contribution

- Improve documentation or report a reproducible bug using synthetic data.
- Verify permissions, CPU OCR, and background behavior on a physical Samsung phone.
- Add synthetic slip cases that reveal extraction or duplicate-detection errors.
- Improve native accessibility and reference fidelity without hiding real ledger values.
- Discuss a new bank format, category model, or larger feature before implementing it.

Use [Discussions](https://github.com/markpat04/Tess/discussions) for questions and proposals. Use an [issue form](https://github.com/markpat04/Tess/issues/new/choose) for confirmed bugs and scoped requests. A `good first issue` label means a maintainer has identified work suitable for a new contributor; it does not promise a particular difficulty.

## Set up and verify

Follow [development setup](docs/development.md) for the released candidate or current baseline. The candidate source is tagged `v1.1.0-rc.1`; its native port is tracked in PR #6.

Build the app and run checks appropriate to your change. For public Android instrumentation, exclude the two owner-only fixtures with the documented runner flag. Missing private data must never be reported as proof of real-bank accuracy. Never add an original bank slip to Git, a public test artifact, or an issue.

Documentation contributions can be checked with `npx --yes markdownlint-cli2@0.24.2` from the repository root. The community workflow uses a pinned action to run the same Markdown rules.

## Submit a pull request

1. Fork the repository and create a branch for one change.
2. Link the issue and explain what a user can do after the change.
3. State the checks you ran and their actual results.
4. For UI changes, attach synthetic-data screenshots or recordings and name the device, API, theme, font scale, and remaining differences.
5. Open a draft PR while work is incomplete, then request review when it is ready.

Keep amounts as integer satang. Preserve existing records, migration behavior, duplicate handling, and encrypted backup restoration. Do not send slip data to remote services. Model changes require checksum, provenance, runtime, and license review. Preserve the original fonts and the locked website reference in the native port.

CI has read-only repository permissions. Pull request workflows must not receive production signing credentials. Keep release signing keys outside Git. A fork must use its own signing key and cannot replace an existing installation signed by the project key.

## Licensing and review

By submitting original contributions, you agree to distribute them under [Apache-2.0](LICENSE). Retain third-party notices and add a license and source for new assets or dependencies. Do not copy proprietary app assets or bank branding into fixtures.

The maintainer reviews scope, behavior, privacy, compatibility, and evidence. Volunteer review has no guaranteed response deadline. See [governance](GOVERNANCE.md) for merge and release decisions.

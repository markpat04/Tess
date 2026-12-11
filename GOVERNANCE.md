# Project governance

TESS is a maintainer-led project. [@markpat04](https://github.com/markpat04) is the repository owner and release maintainer. Contributors participate through issues, Discussions, and pull requests. This document describes the current project; it does not imply a foundation, company, or elected technical committee.

## Decisions and review

Small fixes can proceed through a focused PR. Discuss changes to ledger storage, migrations, OCR models, bank formats, permissions, or third-party services before implementation. Record significant decisions in repository documentation.

The maintainer decides whether to merge based on user value, correctness, privacy, compatibility, licensing, and reproducible evidence. Self-authored changes must state their checks and limitations. A passing CI run does not establish physical-device acceptance or bank-transfer authenticity.

## Releases

Releases are tagged source snapshots with versioned artifacts. Candidates remain marked as prereleases until their acceptance gates are met. The current candidate's physical S22 checks and visual fidelity remain open. Release notes must distinguish emulator checks from device checks.

Keep signing credentials private and preserve the signing identity for compatible updates. Contributors and forks can build and distribute under the project license using their own signing identity. No contributor receives access to another user's financial data or signing key by participating.

## Community

Follow the [code of conduct](CODE_OF_CONDUCT.md). The maintainer handles reports, moderation, and access decisions. Maintainer roles or release authority may change through a documented announcement in the repository. Contributions and discussion do not require payment, a CLA, or an account with an external AI provider.

# Owner decisions (handoff A7)

Recorded 2026-12-02 from the owner's reply in the agent session.

| # | Question | Decision |
|---|---|---|
| 1 | Instagram builds in scope | **457.0.0.55.73 only** is the release gate. 458 is not a gate. |
| 2 | Clone packages | Left to the agent. **Out of scope for new work. Existing behavior is preserved** (scope.list and clone trust stay as they are). |
| 3 | Update source | **The GitHub Releases API is the single source.** `version.json` stays readable for one release as a fallback, then is removed with owner OK. |
| 4 | Telegram community | `https://t.me/Eclipse2discussion` is **official**. |
| 5 | APKs | Owner authorized online download. The Instagram 457 arm64 build 386314291 comes from APKMirror. MyInsta 27.1.1 comes from the official site myinsta.dev. Hashes are in `docs/agent/APK_PROVENANCE.md`. APKs are never committed. |

Owner instruction: the agent continues autonomously and reports back only when every requirement is ready for final device testing.

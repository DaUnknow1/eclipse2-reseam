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

## Phase 6 decisions (2026-12-02)

The owner delegated these to "what an engineer would do". The agent decided as follows.

| # | Question | Decision |
|---|---|---|
| 6 | `REQUEST_INSTALL_PACKAGES` permission | **Kept.** Android requires it for an app to open the installer for an APK. It is used only after the user taps Install, and the app explains it first. Without it, the update manager could only link to the Releases page. |
| 7 | Reminder after "Later" | **3 days**, unless a newer release appears. |
| 8 | Signer pinning (`ApkDownloader.PINNED_SIGNERS`) | **Left empty.** The update must be signed by the same key as the installed app. Debug and release CI builds share the release key (`RELEASING.md`), and Android itself refuses an install over a different signer, so a pin adds nothing today. Add the release cert SHA-256 only if the key is ever rotated with a proof-of-rotation. |
| 9 | Version | **0.10.0, versionCode 25.** It's a minor bump because the framework changed (API 102) and there are new features. Package ID and signing are unchanged. |
| 10 | Release target in the app | `ExportBrand.STABLE_INSTAGRAM` = 457.0.0.55.73 (gate). `TARGET_INSTAGRAM` stays 458.0.0.0.67 for the "newest checked" label, as before. |
| 11 | PR stack | Phases 0–6 were reviewed as stacked draft PRs #24 and #26–#33. They are merged into one release-candidate PR into `main`. The stacked PRs are closed as superseded and their branches deleted. All commits are kept in the RC branch. |
| 12 | Releasing | **Not done by the agent.** After device testing, the owner merges the RC PR, then tags `v0.10.0` as described in `RELEASING.md`. `version.json` is bumped by the release workflow. |
| 13 | Gate APK build | **2026-12-03, owner:** the APKMirror upload with versionCode **386314284** (base.apk SHA-256 `1349762b…d0be7`) is the reference for the 457.0.0.55.73 gate. Hook-verify results for it are in `docs/hook-verify/report-457.0.0.55.73-386314284-api102.md`. Older reports for 386314291 are historical. |
| 14 | MyInsta code reuse | **2026-12-03, owner (chat):** copying MyInsta code is allowed; copying MyInsta branding (name, logo, icons, illustrations, texts that name it) is not. Supersedes the earlier "never copy MyInsta code" rule for code only. Assets stay out. Anything taken must keep a note of its origin in the commit message, and the repo stays GPL-3.0 compatible (the agent cannot verify MyInsta's license, so this rests on the owner's statement). |
| 15 | MyInsta drawings | **2026-12-03, owner (chat):** the MyInsta menu drawings (section icons and grid illustrations) may also be copied. Still excluded: the MyInsta name, logo, wordmark, app icon and any text that names it. Each copied drawable is listed in `docs/agent/batches/menu-redesign.md` with its source path in the APK. The agent cannot verify MyInsta's rights; this rests on the owner's statement. |

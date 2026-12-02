# Reference APKs (verified 2026-12-02)

Neither APK is redistributed with Eclipse2. Both are kept only in the local test environment.
The sandbox could not reach APKMirror or myinsta.dev (egress policy), so the owner downloaded
both on a phone and uploaded them to the session.

## Instagram 457.0.0.55.73 — primary compatibility target

| Field | Value |
|---|---|
| Source | APKMirror release page: https://www.apkmirror.com/apk/instagram/instagram-instagram/instagram-457-0-0-55-73-release/ (owner download) |
| Bundle file | `com_instagram_android_457_0_0_55_73-386314284_1dpi_…_apkmirror_com.apkm` |
| Bundle SHA-256 | `116aadcc555943f1d5869a34af0f70073acd3bcfa8b041708d122ab540634c6b` |
| APKMirror variant | arm64-v8a, 480dpi, Android 9.0+ (posted 2026-11-28, apk_id 17562867) |
| Package | `com.instagram.android` |
| versionName / versionCode | 457.0.0.55.73 / **386314284** |
| min / target SDK | 28 / 37 |
| Native ABI | arm64-v8a only |
| Contents | `base.apk` (33 dex) + `split_config.xxhdpi.apk` |
| base.apk SHA-256 | `1349762bcb17188091a6a55762039b4e4f5a102c08f80b94e5f5033dbe8d0be7` |
| split_config.xxhdpi.apk SHA-256 | `10a8ffb67c534ff5ec8e6976d5bdf52045a066f382689288d2bbcb4d4b411082` |
| Signing | APK v2 + v3; cert SHA-256 `5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305` (CN=Kevin Systrom, O=Instagram Inc — Instagram's official signing certificate). Not repackaged. |

Note: earlier hook-verify reports used split versionCodes 386314291 and 386314341. This upload is
a third variant (386314284). The hook-verify checker must be re-run against this `base.apk`
before its results are cited as covering it.

## MyInsta 27.1.1 — feature reference only

| Field | Value |
|---|---|
| Source | Official site https://myinsta.dev/releases/myinsta-v27-1-1 (released 2026-12-01). myinsta.dev states it is the only official source; myinsta.app is unaffiliated. |
| Variant | Unclone, arm64-v8a (`Unclone-ARM64.apk`) |
| File SHA-256 | `44341d8603cf4df745aa3d05d5b36e7719b4fecd07b9e291f82698e05781cf99` — matches the hash published on the official release page for this variant |
| Package | `com.instagram.android` (replaces Instagram) |
| versionName / versionCode | 454.0.0.54.77 / 999999999 (MyInsta's own version is not in the manifest; identity confirmed by the published hash) |
| min / target SDK | 28 / 37 |
| Native ABI | arm64-v8a |
| Signing | v1 + v2 + v3; cert SHA-256 `5f2dc419cd20d0f12ca2f0311c3be6f53f317ee7547de51d9866f0699c4ff431` (CN=Bluepapilte, O=MyInsta) — matches the cert published on the release page |

**Base mismatch:** MyInsta 27.1.1 is built on Instagram **454.0.0.54.77**, not 457. Use it for
feature behaviour and UX reference only. Its obfuscated class/method names will not match 457,
and its code must not be copied into Eclipse2.

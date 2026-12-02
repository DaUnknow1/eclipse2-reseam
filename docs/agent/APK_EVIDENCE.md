# APK evidence (agent, 2026-12-02)

APKs are kept outside the repo (proprietary binaries). Owner authorised online acquisition on 2026-12-02.

| APK | Source | Package / version / versionCode | ABI | SHA-256 | Signing cert SHA-256 |
|---|---|---|---|---|---|
| Instagram 457 XAPK | APKFab, `download?sha1=d0cb9871cf2a7ca54e19df8fe8a9ea036beb414d` (SHA-1 matches the listing) | — | arm64-v8a | XAPK SHA-1 `d0cb9871cf2a7ca54e19df8fe8a9ea036beb414d` | — |
| └ base `com.instagram.android.apk` | from the XAPK | com.instagram.android / 457.0.0.55.73 / 386314291 | arm64-v8a | `231847e87963bf891052f0e32d7f52b820728b0b226d298811beec8de8bf6fca` | `5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305` (SHA-1 `c56fb7d591ba6704df047fd98f535372fea00211`, v2+v3) |
| └ `config.xxxhdpi.apk` | from the XAPK | split | — | `da14a03361f02e62e5b8e524757b0e0bb418c9b867e5bb04e019a2ef907742e6` | — |
| Instagram 457 APKMirror bundle (owner upload 2026-12-03, sibling build C) | APKMirror `.apkm`, uploaded by the owner | com.instagram.android / 457.0.0.55.73 / **386314284** (arm64-v8a, 480dpi) | arm64-v8a | base.apk `1349762bcb17188091a6a55762039b4e4f5a102c08f80b94e5f5033dbe8d0be7`; bundle `116aadcc555943f1d5869a34af0f70073acd3bcfa8b041708d122ab540634c6b` | API 24-32: `5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305` (**matches**); API 33+: Meta rotation cert `3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014` |
| Instagram 457 (sibling build A) | Uptodown file `1246991442` (SHA-256 matches the listing) | com.instagram.android / 457.0.0.55.73 / **386413691** | arm64-v8a | `6dc3824eb9774f926ecf78472ee8010cc962843d288383179609cca29d08a353` | `5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305` (Instagram, **matches**) |
| Instagram 457 (sibling build B) | Uptodown file `1246934277` | com.instagram.android / 457.0.0.55.73 / **386413689** | arm64-v8a | `617c518ef3ebbaedb0dca54b4a7bc57cf3cf959f2fa244dfed3f171558710318` | same Instagram cert |
| MyInsta 27.1.1 Unclone ARM64 | myinsta.dev official release page → `dl.myinsta.dev/cb073847-…` | com.instagram.android / 454.0.0.54.77 (MyInsta 27.1.1) / 999999999 | arm64-v8a | `44341d8603cf4df745aa3d05d5b36e7719b4fecd07b9e291f82698e05781cf99` (**matches** the release page) | `5f2dc419cd20d0f12ca2f0311c3be6f53f317ee7547de51d9866f0699c4ff431` (**matches** the release page) |

Notes
- The committed 457 report records SHA-256 `956023e1…60152d6` for `ig457-386314291.apk`. The base APK above has the same versionCode and Instagram's signature but a different SHA-256. It is probably a different container or repack of the same build (the original file's provenance is not recorded). The Phase 2 report records both hashes and diffs the hook-verify output against the committed report.
- MyInsta 27.1.1 is built on Instagram **454**, not 457. Parity mapping therefore uses MyInsta for behaviour evidence and the 457 APK for class/method mappings.
- Re-check on 2026-12-02 (androguard 4.x, no JDK). MyInsta's package, version, versionCode 999999999 and signer were all confirmed again.
- The Uptodown 457 files are **sibling builds** (versionCodes 386413691 and 386413689), not the gate build 386314291. They have the same versionName and Instagram's signer, but 32 of 33 `classes*.dex` files differ even between A and B. So obfuscated class and method names are **not** guaranteed to match the gate build. Use them only for string and endpoint discovery (DexKit string matchers). Class-name mappings must still come from the 386314291 report or a device run. The gate build stays 386314291 (OWNER_DECISIONS #5). APKMirror and APKFab were behind Cloudflare checks during this pass.

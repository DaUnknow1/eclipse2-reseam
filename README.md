<p align="center">
  <img src="upstream/docs/images/hero.png" alt="Eclipse 2 feature screens" width="640" />
</p>

<h1 align="center">Eclipse2 Reseam patches</h1>

<p align="center">
  <b>Eclipse-2's Instagram features, rebuilt as static <a href="https://reseam.app">Reseam</a> patches.</b><br/>
  No LSPosed, no Xposed, no runtime hooking — patch the APK once, install it, done.
</p>

<p align="center">
  <a href="https://github.com/somilkhan/Eclipse-2">Upstream Eclipse-2</a> ·
  <a href="docs/eclipse2-parity.md">Parity matrix</a> ·
  <a href="https://reseam.app/docs/">Reseam docs</a>
</p>

---

## What this is

This repository is a fork of [somilkhan/Eclipse-2](https://github.com/somilkhan/Eclipse-2) that has been
restructured into a **Reseam patch bundle**. The original LSPosed module source is preserved under
[`upstream/`](upstream/) for reference and attribution. The ported patches live in
[`apps/instagram/`](apps/instagram/).

| | Upstream Eclipse-2 | This repo |
|---|---|---|
| Delivery | LSPosed/Xposed module APK | Reseam bundle (`.reseam`) |
| Activation | Runtime `XposedBridge.hookMethod` + DexKit | Compile-time `method { }` targets + injected code |
| Settings | Companion app + in-IG dialog | Reseam settings screen inside Instagram |
| Target | IG 452–457 | **`com.instagram.android` 457.0.0.55.73** |
| License | GPL-3.0-only | AGPL-3.0-or-later (see [License](#license)) |

> [!WARNING]
> Ghost-mode features can get an Instagram account limited or banned. They are off by default and
> labelled. Use an account you can afford to lose.

## Use it

1. Install [Reseam Manager](https://reseam.app/download/) (or use the `reseam` CLI).
2. Add this repository as a patch source: `https://github.com/DaUnknow1/eclipse2-reseam`.
3. Load **Instagram 457.0.0.55.73** (`.xapk`/`.apkm`/`.apk` supported).
4. Pick patches, patch, sign, install.

With the CLI:

```bash
reseam patch Instagram.xapk \
  --bundle eclipse2.reseam \
  --trust <bundle public key> \
  --enable recommendation \
  --output Instagram-patched.apks
```

## Layout

```text
apps/instagram/patch/        Reseam patches (one patch per Eclipse-2 area)
apps/instagram/settings/     Eclipse-2's settings, section by section
apps/instagram/extensions/   Kotlin code injected into Instagram
  shim/                      reflection/settings/logging facade for ported hook bodies
  ghost/ download/ feed/ ... ported Eclipse-2 engines
shared/                      in-app settings runtime and shared helpers
manifest.toml                bundle name: eclipse2
upstream/                    original Eclipse-2 LSPosed source (reference only)
docs/eclipse2-parity.md      feature-by-feature porting status
```

## Signer

Every release of this bundle is signed with the `eclipse2` key. Trust it once in Reseam
Manager, or pass it to the CLI:

```text
e298c8b91ae1fb118b6459075109df5cd0d03d71df6366b8c0dc798ecb202582
```

## Known limitations on IG 457

Four upstream Reseam patches still have fingerprints that drifted on 457 and are skipped by the
engine: `feed.hideFeedUnits`, `feed.likedPostsFeed`, `metaai.hideMetaAi` and
`stories.hideStorySuggestions`. The Reels download menu is skipped because its helper class moved.
Everything else in [the parity matrix](docs/eclipse2-parity.md) applies. Use `--leave-out-failed`
to build without them.

## Build

Requirements: JDK 17, Android SDK (`ANDROID_HOME`), the `reseam` CLI matching the workspace plugin
version, and a bundle signing key.

```bash
reseam bundle keygen --out ~/.reseam/bundle-signing.key
./gradlew bundle
# build/reseam/eclipse2.reseam
```

```bash
reseam bundle list build/reseam/eclipse2.reseam
```

## Porting status

See [docs/eclipse2-parity.md](docs/eclipse2-parity.md) for the live matrix. In short:

- **Ported**: settings skeleton (38 of 115 toggles wired), ads/tracking/analytics, airplane mode,
  build-expired popup, Notes tray, view-once handling, GPS spoof, header buttons, feed UFI buttons,
  network distraction rules, downloads (feed/story/reel/voice/Instants), and the Reseam base
  (ghost receipts, feed filters, navigation, stories) retargeted to 457.
- **In progress**: DM locks/header buttons, theme engine, downloader quality options, reels player
  controls, profile tools. See the matrix for every toggle and status.
- **Not portable**: the companion app, XSharedPreferences IPC, runtime DexKit resilience,
  module self-update.

## Contributing

The per-feature recipe is in [CONTRIBUTING.md](CONTRIBUTING.md). Ported files keep their original
copyright and `SPDX` headers; new files are `AGPL-3.0-or-later`.

## License

- `upstream/` and files derived from Eclipse-2: **GPL-3.0-only**, © Eclipse-2 contributors.
- New bundle code, patches, and settings: **AGPL-3.0-or-later**, © this repository's contributors.
- The combined distributed bundle is conveyed under **AGPL-3.0-or-later**, with the GPL-3.0 terms
  continuing to apply to the Eclipse-2-derived parts (GPLv3 §13).

See [LICENSE](LICENSE), [NOTICE](NOTICE), and [upstream/LICENSE](upstream/LICENSE).

Not affiliated with Instagram, Meta, Eclipse-2, or Reseam.

# Push plan — 1.0.0 candidate

Status: planning only. Nothing in this plan has been pushed. No branch, tag or
remote ref has been created for 1.0.0 yet, and `main` is not touched by this plan.

Owner rules this plan follows:

1. No direct push to `main`. The candidate goes to a separate remote branch,
   then a pull request. Merge only after the owner personally says yes.
2. Code and docs are split deliberately: some things stay offline (local only),
   the rest goes online. The table in section 3 is the split, with a reason per row.
3. No mistakes in what gets uploaded: no secrets, private keys, personal paths
   or build junk.
4. The repo must not look AI-managed: commit messages, authors and history stay
   natural. No AI trailers or footers anywhere.

Inventory snapshot below was taken at HEAD `e1659cd6` on branch
`wip/atlas-9174-verify`. Re-run the same commands on push day; numbers will
have moved if more local work lands.

## 1. Inventory (read-only checks, commands and results)

### 1.1 Git state

| Check | Command | Result |
|---|---|---|
| Branch | `git branch --show-current` | `wip/atlas-9174-verify` |
| HEAD | `git rev-parse --short HEAD` | `e1659cd6` |
| Commits ahead of `origin/main` | `git rev-list --count origin/main..HEAD` | **154** |
| Commits behind | `git rev-list --count HEAD..origin/main` | **0** |
| Merge base | `git merge-base HEAD origin/main` | `78024eab` — the current tip of `origin/main` itself |
| Remote-tip subject | `git log --oneline -1 origin/main` | `78024eab fix: make automatic update detection reliable` |
| Remote | `git remote -v` | `origin` → `https://github.com/somilkhan/Eclipse-2.git` (fetch and push) |
| Remote branches known locally | `git branch -r` | `origin/main` plus older `origin/agent/*`, `origin/docs/*`, `origin/feature/*`, `origin/fix/*` refs. No remote ref for the current work branch or for `dev/v1.0.0-candidate`. (Refs are as of the last fetch on this machine; push day starts with a fresh `git fetch origin`.) |
| Tags | `git tag --list` (tail) | `v0.10.0-beta.1`, `v0.9.1`, `v0.9.0`, `v0.8.4`. No `v1.0.0` tag exists yet. |

Because the merge base is `origin/main` itself and the branch is 0 behind,
the first push is a clean fast-forward of a new branch: no divergence to
resolve, as long as nobody else moves `origin/main` in the meantime. Push day
must re-check this (section 4).

### 1.2 Working tree (`git status --short`)

No modified or staged files. 15 untracked status rows, 244 untracked files:

| Untracked group | Count | Notes |
|---|---|---|
| `docs/audit/master-*.md` | 6 | architecture, baseline-build, device-verify, fix-plan-1.0.0, hooks, ui audits |
| `docs/audit/ig-menu-*.md` | 3 | older menu papers from before the current mission |
| `docs/audit/persona-ig-*.md` | 2 | older persona papers; tracked counterparts already exist (`persona-nontech-female.md`, `persona-poweruser-male.md`) |
| `docs/audit/screens/device-verify/*.png` | 230 | raw device screenshots |
| `docs/screenshots/{53,55,78}-*.png` | 3 | curated-style captures, also present inside the raw folder |

### 1.3 Sizes (`du -sh`)

| Path | Size |
|---|---|
| `docs/audit` | 84M |
| `docs/audit/screens` | 83M |
| `docs/audit/screens/device-verify` | 82M (230 png files) |
| `docs/screenshots` | 6.2M (34 png files on disk: 31 tracked png + 3 untracked above; tracked files total 32 including the folder index) |

Scratch files outside the repo (in `$TMPDIR`) are not part of the repo and are
excluded from every number here.

### 1.4 Tracked audit docs (`git ls-files docs/audit`)

21 files already tracked: 17 markdown reports/notes (including the B3, B4 and
B10 reports and the tracked persona reviews) plus `screens/HISTORICAL_NOTE.md`
and four tracked screen pngs (`appearance.png`, `home.png`, `theme.png`,
`update.png`). The master-*.md papers in the untracked list are **not** tracked
yet — section 3 decides their fate.

### 1.5 `.gitignore` audit

Root `.gitignore` (29 lines) plus `app/.gitignore` (`/build`).

Already covered (verified with `git check-ignore -v`):

- `local.properties` — ignored.
- `.gradle` — ignored.
- `app/build/...` — ignored via `app/.gitignore` `/build`.
- `/app/release`, `/app/debug`, `/build/`, `/APK`, `/captures` — ignored.
- `*.jks`, `*.keystore`, `keystore.b64` — ignored ("Release signing material").
- `.idea/`, `.claude`, `__pycache__/`, `*.pyc`, `*.iml`, `.DS_Store` — ignored.

Gaps found (fix is in the pre-push checklist; **not** edited as part of this plan):

| Probe path | `git check-ignore` result | Risk |
|---|---|---|
| `docs/audit/screens/device-verify/01-ig-home.png` | **NOT IGNORED** | 82M of raw screenshots one `git add -A` away from being committed |
| `foo.p12` | **NOT IGNORED** | PKCS12 signing material could slip in |
| `foo.pem`, `foo.key` | **NOT IGNORED** | key/cert files not covered |
| `key.properties`, `app/keystore.properties` | **NOT IGNORED** | signing-config files commonly hold keystore path/password properties |

Proposed `.gitignore` additions (to apply in a separate, owner-approved step
before push — listed here only):

```gitignore
# Raw device captures: keep offline, curated screenshots live in docs/screenshots/
docs/audit/screens/device-verify/

# Signing material beyond .jks/.keystore
*.p12
*.pem
*.key
key.properties
*/keystore.properties
```

Note: adding the screenshots folder to `.gitignore` does not delete anything;
the files stay on disk locally. Curated screenshots under `docs/screenshots/`
stay tracked as today.

### 1.6 Secrets scan

Method: filename-only greps (`grep -l`) over tracked files, one pattern type at
a time, so no matched line (and no possible secret value) is ever printed.
Untracked markdown papers were scanned the same way.

| Pattern type | Tracked hits | Verdict |
|---|---|---|
| `BEGIN PRIVATE KEY` | 0 files | clean |
| `ghp_` token prefix | 0 files | clean |
| `AKIA` + 16 chars (cloud key shape) | 0 files | clean |
| `api_key` | 0 files | clean |
| `passwd` | 2 test files | word only — path-traversal fixture strings for `/etc/passwd` in download-name tests, not passwords |
| `password` | 16 files | word only — license texts, docs about the patcher built-in key, UI-guideline data files under `tools/`, and the patcher worker's own keystore-handling code (variable names). No credential values found |

Untracked papers: `api_key`/`password` appear in exactly one file
(`master-architecture-audit.md`, lines 98 and 345–352) and both hits are
documentation prose describing the pattern-based scan itself and env-var
names — no values.

**Verdict: no secret values in tracked or to-be-committed files.** This is a
pattern scan, not a proof: the pre-push checklist re-runs it on the final file
list, per pattern, filenames only.

Personal-path scan (filenames only): `/storage/emulated/...` and `/sdcard/...`
hits are standard public Android paths in code and tests — fine. One real
finding: `docs/PATCHER_DESIGN.md:52` contains the owner's local home path of
the dev machine (app-private sandbox path). That line must be scrubbed before
push; it is not a secret, but it is a personal path and rule 3 forbids it.
Scrub wording is proposed in the checklist; the edit itself is a separate step.

### 1.7 Patcher built-in keystore

The in-app patcher ships a built-in key inside the patcher jar
(`unzip -l app/libs/lspatch-v1.2-487-patcher.jar` shows entry
`assets/new_keystore`, 2185 bytes, plus `org/lsposed/patch/KeystoreSpec.class`).
This is intentionally bundled with the app — the upstream patcher and the
original module this work builds on do the same. It will go online as part of
the source tree, and it is safe to publish because:

- It is a public-by-design patching key: its whole job is to sign APKs the
  user patches on their own phone. Anyone with the app already has it.
- It is **not** the 1.0.0 release signing key. Release signing material never
  enters the repo (`.gitignore` covers `*.jks`/`*.keystore`; the release
  workflow decodes its key from CI secrets and deletes it after the build).

The risk the owner accepts knowingly: every APK patched by the in-app patcher
is signed with this same built-in key, so anyone can produce a patched APK
with an identical signature. Signature proves "patched by this app", not
"patched by the owner". If that trade-off is ever unwanted, the fix is a
user-supplied keystore flow — out of scope for this push.

## 2. Curated docs already in place

Verified present and tracked: `README.md`, `CONTRIBUTING.md`, `SECURITY.md`,
`RELEASING.md`, `CHANGELOG.md` (1.0.0 section already written, versionCode 27,
Instagram 457.0.0.55.73), `docs/DELIVERY-REPORT-1.0.0.md`,
`docs/GESTURE_HOOKS_MAPPING.md`, and this plan once committed. Both CI
workflows (`.github/workflows/main.yml`, `release.yml`) already set up JDK 21.

## 3. Online vs offline split

| Category | Decision | Reason |
|---|---|---|
| Source code, `res/`, Gradle files, wrapper, CI workflows | **ONLINE** | This is the release. Without it there is no 1.0.0. |
| Curated docs: README, CONTRIBUTING, SECURITY, RELEASING, CHANGELOG, DELIVERY-REPORT-1.0.0, this PUSH-PLAN, GESTURE_HOOKS_MAPPING | **ONLINE** | Public-facing release story and the evidence behind the 1.0.0 claims. |
| Master audit reports (`docs/audit/master-*.md`, 6 files, currently untracked) | **ONLINE (recommended)** | Valuable engineering documentation of how 1.0.0 was audited and verified; they explain the delivery report. Small text files, no secrets (scan in 1.6). Owner confirms — see decisions. |
| Tracked audit notes already online (B3/B4/B10 reports, personas, reviews) | **ONLINE (already there)** | Already tracked on `main`-line history; removing them would be a bigger, noisier change than keeping them. |
| Older untracked papers (`ig-menu-*.md` ×3, `persona-ig-*.md` ×2) | **DECIDE-BY-OWNER** (recommendation: stays **OFFLINE**) | Pre-mission drafts. The persona topics already have tracked versions; the menu papers predate the current menu. Tracking duplicates invites stale-doc confusion. Offline archive keeps them available locally. |
| Raw device screenshots (`docs/audit/screens/device-verify/`, 230 png, 82M) | **OFFLINE** | Size alone would bloat every clone forever. They also show real account screens from the test device. Curated set (below) carries the public story. Proposed `.gitignore` entry keeps them out by accident-proofing, not by deletion. |
| Curated screenshots (`docs/screenshots/`, 31 tracked png + index, 3 png untracked) | **ONLINE** for the tracked set; the 3 untracked (`53-…`, `55-…`, `78-…`) are **DECIDE-BY-OWNER** | The tracked set is the README/delivery evidence. The 3 new ones match that curated style and are the only untracked images worth considering; owner picks. |
| Patcher built-in keystore (inside the patcher jar) | **ONLINE, by design** | See 1.7. Public patching key, not the release key. Owner acknowledges the known-signature trade-off. |
| Release signing materials (release keystore, key properties — category only, no names/values here) | **OFFLINE, always** | Never in the repo. CI holds them as secrets; locally they stay in ignored paths. `.gitignore` gaps for `*.p12`/`key.properties` get closed per checklist. |
| `local.properties`, build outputs (`app/build`, `.gradle`, release/debug dirs) | **OFFLINE, always** | Machine-local and regenerable. Already ignored and untracked. |
| Scratch/temp files outside the repo (`$TMPDIR`) | **OFFLINE, always** | Outside the repo by definition; nothing to do. |
| Local home path inside `docs/PATCHER_DESIGN.md:52` | **SCRUB BEFORE PUSH** | Personal path, rule 3. One-line edit in a separate step, then re-scan. |

Summary counts: 6 categories ONLINE (one of them by-design special), 4
categories OFFLINE (one already-ignored), 3 DECIDE-BY-OWNER rows
(master reports recommended online; old papers recommended offline; 3 new
curated screenshots open).

## 4. Branch and PR plan

### 4.1 Remote branch name — owner decision point

- **Option A (default, recommended): `dev/v1.0.0-candidate`.** Clean,
  descriptive, says exactly what the branch is. History reads as a deliberate
  release candidate, not as someone's scratch branch.
- Option B: push the current local name `wip/atlas-9174-verify` as-is. Zero
  renaming, but the internal codename/number in the name is meaningless to
  anyone reading the repo later and hints the branch was machine-managed.

Default chosen here: **Option A**. The owner can overrule in the decisions list.

### 4.2 Push sequence (runs only after the checklist in section 6 is green)

```bash
# 0. Fresh remote state first; nothing else before this.
git fetch origin

# 1. Divergence re-check (expect: merge-base == origin/main, 0 behind).
git rev-list --count origin/main..HEAD        # commits going up
git rev-list --count HEAD..origin/main        # must be 0
git merge-base HEAD origin/main               # must equal origin/main tip

# 2. If the target branch already exists on the remote, stop and inspect:
git ls-remote origin dev/v1.0.0-candidate     # expect: no output
#    (If it exists: compare with git rev-list both ways. Never force-push.
#     --force is not used anywhere in this plan, at any step.)

# 3. Create the clean-named local branch at the verified HEAD and push only it.
git branch dev/v1.0.0-candidate HEAD
git push -u origin dev/v1.0.0-candidate
```

`main` receives nothing in this step. The only new remote ref is the
candidate branch.

### 4.3 Pull request

- Base: `main`. Head: `dev/v1.0.0-candidate`.
- Draft title and body (owner's plain voice; used as-is unless the owner edits):

> Title: `1.0.0 release candidate`
>
> Body:
> ```
> Merging the 1.0.0 work into main.
>
> What is in it:
> - libxposed API 102 only, Instagram 457.0.0.55.73
> - Full-page in-Instagram menu with search, list/grid and counts
> - Privacy, feed, profile, messaging and gesture switches (all off by default)
> - Legacy features merged in, companion app rebuilt to match
> - In-app patcher for unrooted phones (LSPatch flow, CloneTrust approval)
> - Nothing known-broken is claimed as working; see Known issues in README
>
> Testing: 740 unit tests (733 runnable locally; full run needs CI/x86_64),
> debug + release builds pass, device pass done 2026-12-13.
> Details: docs/DELIVERY-REPORT-1.0.0.md and CHANGELOG.md.
>
> This is a big one (154 commits) because it is the whole 1.0.0 cycle,
> verified locally first. Not requesting merge until CI is green here.
> ```

### 4.4 CI expectations on the PR

`main.yml` runs, in order: parity-matrix check, menu-index check, feature
registry check, JDK 21 setup, unit tests, debug APK build, API 102 APK scan,
16 KB native alignment check, APK packaging scan, signer display, artifact
upload. `release.yml` also uses JDK 21. All of these must pass on the PR
before merge is even proposed. The unit-test job is the one place a full-pass
claim becomes possible, because CI is x86_64 and the Robolectric native helper
that ARM lacks will load there.

### 4.5 Merge and tag (two separate owner approvals)

1. Merge happens **only** when the owner personally says yes after: checklist
   green, CI green, PR body final. Squash-vs-merge choice is the owner's at
   that moment; this plan takes no position.
2. Tag `v1.0.0` is a **separate later step**, after the merge, on the merged
   commit — never on the candidate branch, never in the same breath as the merge.

### 4.6 Rollback

- Before merge: close the PR and delete the remote candidate branch
  (`git push origin --delete dev/v1.0.0-candidate`). Nothing else changes.
- `main` is never directly touched by this plan, so there is no "revert on
  main" scenario. If `main` moves during the PR's life, rebase or re-push the
  candidate branch normally (no force), or close and redo the PR.

## 5. Commit hygiene audit

Checked: `git log --format="%an <%ae> %s" origin/main..HEAD` for authors, and
the full message bodies (`git log --format="%B" origin/main..HEAD`) grepped
for `co-authored-by`, `generated with`, `claude`, `chatgpt`, `copilot`,
`assistant`.

Results:

- **154 commits, exactly 1 distinct author.** No second identity, no bot author.
- **Trailer grep: zero hits.** No `Co-Authored-By` AI lines, no "Generated
  with" footers, nothing. History is clean as-is; **no rewrite is needed and
  none is proposed.**
- Honest style read (one line, deliberately plain): the messages are short,
  mostly lowercase fragments, some with `fix:`/`docs:` prefixes like the
  existing `origin/main` history — they read like a human working fast, not
  like templated output; the thing that looks unusual is the volume (154
  commits landing as one PR), not the wording.

If a future check ever did find AI trailers, the agreed procedure would be:
stop, show the owner the exact commit list, and only on the owner's yes run an
interactive rebase over `origin/main..HEAD` stripping trailer lines commit by
commit, then re-verify the tree is byte-identical (`git diff` old-vs-new HEAD
empty) before any push. That procedure is **not** triggered today and history
was not rewritten for this plan.

## 6. Pre-push checklist

Every box must be ticked, in order, on push day — with the owner driving.
This plan ticking none of them is correct: it is the plan, not the push.

- [ ] Secrets scan re-run on the final to-be-pushed file list (patterns in 1.6), filenames only, zero values found.
- [ ] `.gitignore` gaps closed with the proposed additions (raw screenshots folder, `*.p12`, `*.pem`, `*.key`, key-properties files).
- [ ] `docs/PATCHER_DESIGN.md:52` local home path scrubbed; personal-path scan re-run clean.
- [ ] Untracked offline items confirmed absent from the push: `git status` shows device-verify screenshots and decided-offline papers still untracked/ignored, and `git ls-files --others --exclude-standard` matches the decided list exactly.
- [ ] Master-report decision applied (tracked if owner said online, absent if offline).
- [ ] JDK 21 present in both workflows (`main.yml`, `release.yml`).
- [ ] Registry, parity and menu-index checks exit 0 locally.
- [ ] Lint baseline intact (471 baseline entries) and lint gate behaviour unchanged.
- [ ] APK gates (allowlist-based packaging scans) pass on an APK built from current HEAD.
- [ ] README claims match final counts (740 authored / 733 runnable / ARM run numbers, device status, Instagram 457.0.0.55.73).
- [ ] CHANGELOG 1.0.0 section final (no stale "in progress" wording at release time).
- [ ] `git fetch origin` done; branch divergence re-checked (0 behind `origin/main`, merge-base == `origin/main` tip, target remote branch absent).
- [ ] Commit hygiene grep re-run: no AI trailers in `origin/main..HEAD`.
- [ ] Owner's final explicit signal: "haan, push karo" — given for the branch push only. Merge needs its own later yes; the `v1.0.0` tag needs its own yes after that.

## 7. Owner decisions needed

1. **Branch name:** `dev/v1.0.0-candidate` (default) or push `wip/atlas-9174-verify` as-is?
2. **Master audit reports** (`master-*.md` ×6, untracked): online as recommended, or offline?
3. **Raw device screenshots** (230 png, 82M): confirm offline + `.gitignore` addition?
4. **Older untracked papers** (`ig-menu-*.md` ×3, `persona-ig-*.md` ×2): confirm offline (recommended), or track them?
5. **3 new curated screenshots** (`53-…`, `55-…`, `78-…`): add to the online curated set, or leave offline with the raw folder?
6. **Patcher design doc path scrub** (`PATCHER_DESIGN.md:52`): approve the one-line scrub edit before push?
7. **Patcher built-in key:** accept that patched APKs carry the known built-in signature (section 1.7)?
8. **History rewrite:** not needed today (zero trailers found) — confirm no rewrite, i.e. push history exactly as it stands?
9. **Final signals, kept separate:** (a) "push the branch", (b) later "merge the PR", (c) later still "tag v1.0.0". This plan assumes all three arrive separately, in that order.

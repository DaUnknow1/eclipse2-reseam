# Device test results (owner-reported)

Build: agent/integration 70fc3514, debug APK. Instagram 457.0.0.55.73. Results are owner reports from a live device; nothing here is agent-verified.

| # | Test | Result | Note |
|---|---|---|---|
| 1 | Module loads, hook count in Hook health | partial | first launch after install: hooks not ready at startup, long-press on Search did nothing at first; menu worked after Instagram stayed open a while. Expected for a cold launch (new build, background sweep). Hook health count not reported yet |
| 2 | Warm launch: hooks apply at app start | FAIL (cause found) | log 06:10: 'first launch (previous run unfinished) - installing in background'. Cold sweep on this device runs >2 min (06:07:05 to ~06:09:15+) and each restart killed it before the COMPLETE marker was set, so launch never became warm. Retest: leave Instagram open 3-4 min untouched, then restart |
| 3 | Search long-press opens full-screen menu | pending | |
| 4 | Menu icons visible | pending | |
| 5 | List/Grid toggle | pending | |
| 6 | Bottom bar Backup / About / Advanced | pending | |
| 7 | Companion Features tab List/Grid, Back | pending | |

Test 2 retest (06:14): warm launch ran sync on attach thread -> startup ANR (Instagram froze on splash, then crashed). Fixed in next build: all launches use the worker thread. Companion Features tab: List/Grid buttons show, labels were cut off (shortened).

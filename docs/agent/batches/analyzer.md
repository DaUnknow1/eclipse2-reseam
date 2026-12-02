# Analyzer batch notes

Rows: analyzer_settings (container), analyzer_open, analyzer_quick_check, analyzer_profile_changes,
analyzer_keep_changes, analyzer_keep_list, analyzer_update_log, analyzer_own_actions, analyzer_reminder,
analyzer_full_update, analyzer_full_ready_notify, analyzer_safety, analyzer_profile_button,
analyzer_clear_account, biometric_analyzer, security_analyzer. Code: `app/src/main/java/.../mods/analyzer/`.

Local-only tool for the signed-in user's own account. Snapshots of your own Followers / Following
lists are taken from the rows Instagram has already loaded (FollowListExportHook) and stored in
`files/eclipse/analyzer/analyzer.db` inside Instagram's data folder. Nothing is uploaded or shared.

| Row | Status id | Implementation |
|---|---|---|
| analyzer_quick_check | AnalyzerSnapshot | AnalyzerLists: on leaving your own list (Fragment.onPause) the loaded rows are compared with the stored baseline (AnalyzerDiff) and saved (AnalyzerStore). No extra requests |
| analyzer_profile_changes | AnalyzerSnapshot | AnalyzerDiff USERNAME / NAME events |
| analyzer_keep_changes | AnalyzerSnapshot | AnalyzerStore.prune with the "Keep changes for" choice (7/30/90/365 days, forever) |
| analyzer_keep_list | (viewer) | keep table; kept accounts are ignored by AnalyzerDiff both ways |
| analyzer_update_log | (viewer) | runs table (last 500 runs) |
| analyzer_own_actions | AnalyzerOwnActions | IGNetworkInterceptor passes your own friendships/create, destroy, remove_follower requests; they are logged and not reported as losses later |
| analyzer_reminder | AnalyzerReminder | Activity.onResume check (at most every 10 min), in-app toast |
| analyzer_full_update | AnalyzerFullUpdate (risky) | Off by default, Risk label. Red "Full update · Risk" pill on your own list; confirm dialog; pages via the list's own pager with 1.2 s + SafePacer delay; Stop button |
| analyzer_full_ready_notify | AnalyzerFullUpdate (risky) | one notice once the wait passed; never starts an update |
| analyzer_safety (+ analyzer_full_max_pages) | AnalyzerFullUpdate (risky) | interval ≥ 6 h (default 24 h), ≤ 2 per rolling day, page cap 5–200 (default 40); the rate limit survives Clear data |
| analyzer_profile_button | AnalyzerProfileButton | icon in your own profile's top bar (`right_action_bar_buttons`) |
| analyzer_open | (menu) | AnalyzerViewer: summary, change log filters, keep list, update log |
| analyzer_clear_account | (menu) | AnalyzerStore.clearAccount, behind the Analyzer lock |
| biometric_analyzer / security_analyzer | AnalyzerLock | `LockGate.require(ctx, "biometric_analyzer", ...)` from the security batch |

Diff rules: gains are only reported when the baseline was complete; losses only when the new
snapshot is complete (you scrolled to the end or ran a Full update). A partial snapshot is merged into
the baseline. The first snapshot of a list only creates the baseline.

## Changelog lines

- Analyzer (new section): Quick check saves your own Followers / Following lists when you leave them and shows who followed or unfollowed you since last time. Stored only on this device; no extra requests.
- Analyzer: profile changes (username / name), keep list of ignored accounts, change log with filters, update log, retention choice and "Clear this account's data".
- Analyzer: records your own follows, unfollows and removed followers so they are not reported as changes.
- Analyzer: optional refresh reminder and an Analyzer button on your own profile.
- Analyzer: optional lock with the Eclipse passcode, biometrics or device screen lock.
- Analyzer: optional Full update (off by default, marked Risk): loads every page of your own list only when you tap it, slowly, at most every 6 h and twice a day, with a page cap.

## README lines

- Analyzer: local follower / following snapshots of your own account with change log, keep list and update log
- Analyzer reminder, profile button and lock; optional rate-limited Full update (Risk)

## Device test script

1. Settings > Analyzer: all switches off; Full update, its notice and both Safety limits show the Risk badge. Turn on Quick check. Hook health shows AnalyzerSnapshot hooked after opening a list.
2. Open your own profile > Followers, scroll a little, go back. Analyzer > Open Analyzer: one account, Followers "N seen so far, partial list", change log empty (first snapshot).
3. Open Followers again and scroll to the end, go back. Update log shows a second quick-check run marked complete.
4. With a second account, follow your main account; on the main account open Followers, scroll to the end, go back: change log shows "@x followed you". Unfollow with the second account, repeat: "@x unfollowed you".
5. Open someone else's Followers list and go back: nothing new in the Update log (only your own lists).
6. Tap an entry in the change log > Add to keep list. Repeat step 4: no entry for that account. Keep list tab shows it; tap it to remove.
7. Change the second account's username, refresh the list completely: Profile changes shows "@new is now ... (old)". Turn off "Notice profile changes": no such entry next time.
8. From your Following list unfollow someone with Instagram's button, then refresh Following completely: Your own actions shows "You unfollowed @x" and no "You no longer follow" entry. AnalyzerOwnActions shows hooked.
9. Turn on "Analyzer on your profile": icon in your own profile's top bar opens the Analyzer; not shown on other profiles. AnalyzerProfileButton hooked.
10. Turn on "Protect Analyzer" (with a passcode/biometric set up in Security): opening from the menu, the profile icon and "Clear this account's data" ask to unlock once per foreground session. AnalyzerLock hooked.
11. Set Update reminder to Every day; set the device clock 2 days forward and reopen Instagram: reminder toast once; not again within a day.
12. Turn on Full update. Open your own Followers: red "Full update · Risk" pill bottom-left. Tap: confirm dialog with the risk warning and the page cap. Start: progress with Stop; pages load slowly. Result dialog shows counts; Update log shows a "full update" run.
13. Tap the pill again at once: toast "Safety limit: the next Full update is possible in ~24 h". Set Safety limits hours to 6 and pages to 5: next run stops after 5 pages and is saved as partial.
14. Turn on "Notify when Full update is available", wait out the interval (or move the clock): one notice; no repeat until another Full update runs.
15. Analyzer > Clear this account's data > Delete: toast with the row count, Open Analyzer shows the empty text; the Full update wait is still active.
16. Check no new network request appears in a proxy for steps 2–11 (only Instagram's own list pages and your own follow actions).

## 457 lookups

No new obfuscated Instagram lookup. The batch reuses what FollowListExportHook already resolves
(follow list fragment class, loaded rows, the list's own pager), the AndroidX `Fragment`
lifecycle (onViewCreated/onPause/onResume), `Activity.onResume`, the fragment argument keys
`IgSessionManager.SESSION_TOKEN_KEY` / `FollowListFragment.FollowListData` already used by
FollowListExportHook, and the resource ids `profile_header_create_button` /
`right_action_bar_buttons` used by the history batch for the own-profile check and toolbar.
String evidence from the 457.0.0.55.73 sibling build (`/tmp/apks/ig457.apk`, vc 386413691; strings
only, its DEX differs from the gate build):

- `FollowListFragment.FollowListData` literal in classes20.dex; `IgSessionManager.SESSION_TOKEN_KEY` in classes.dex.
- `friendships/create/` and `friendships/destroy/` literals in classes3.dex; `remove_follower` is a bare
  literal (classes7/12/19.dex), so the path is assembled at runtime. AnalyzerOwnActions matches the final
  request path (`/api/vN/friendships/<action>/<id>/`), not the literals.
- `profile_header_create_button` and `right_action_bar_buttons` present in resources.arsc.

## Shared-file edits

- `mods/misc/FollowListExportHook.java`: +4 small package-public accessors (`fragmentClass()`, `loadedUsers(View)`, `hasMorePages(Object)`, `requestNextPage(Object)`) so the Analyzer reuses its resolved fragment, rows and pager instead of duplicating them.
- `mods/network/IGNetworkInterceptor.java`: +1 call `AnalyzerOwnActions.onRequest(uri)` next to the FollowStatusHook call (cheap no-op when the switch is off).

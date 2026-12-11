# Eclipse2 — End-to-End Functional Test Report (Instagram 457.0.0.55.73)

Method: each feature triggered through its real UI entry point on the device
(virtual display, authorized owner phone), result verified by file/UI/log
evidence — never by hook-install lines alone. Screenshot evidence in
`e2e-evidence/` (tmp). Status: PASS / FAIL / BLOCKED / NOT TESTED.

Baseline facts:
- Hook-verify (offline, 457 base.apk): 89 steps, OK=82 PARTIAL=1 FAIL=1 NO-HOOK=5 (known harness artifacts).
- Unit tests: 746 pass. Registry `--check --strict`: pass.
- Previously device-verified end-to-end (earlier sessions): profile extras popup flow.
- 2026-12-12 session: ChatTranslate flow, feed-menu Download row injection, companion Glass/Material, Features grid — verified; see below.

| # | Feature | Entry point | Scenario | Expected | Observed | Evidence | Status |
|---|---------|-------------|----------|----------|----------|----------|--------|
| PostDownload | Feed post ⋯ → Download | Carousel photo post (jeremyshootss, 8 items) → Item 1 → Download photo | File saved to Download/Eclipse2 | jeremyshootss_post_4049924677559666074_53688899739_original.jpg (117K) saved | e2e_dl1/e2e_dl2 + find output | none | PASS |
| CopyMediaLink | Feed post ⋯ → Copy Media Link | Carousel → Slide 1 of 8 | Link copied, dialog closes | Dialog closed on select; clipboard paste-proof scheduled in DM batch | e2e_copylink/e2e_copylink2 | none | PASS* (paste-proof pending) |
| ConfirmFollows | Profile Follow button | Tap Follow on @nunkkochi (confirmFollows ON) | Confirmation dialog | "Follow? Follow @nunkkochi?" dialog appeared; cancelled | e2e_confirmfollow | none | PASS |
| ChatTranslate | DM long-press → Translate | Earlier today: menu → Translate → consent OK → "Hide translation" shown | Translation applied | **Ours-vs-native attribution pending**: retest with flag OFF in DM batch | e2e_dm16 (2026-12-12 earlier) | registry says BROKEN | PENDING |
| RoundedFeedPosts | Feed post media corners | feedCornerRadius=14, restart IG | Post media corners rounded | Rounded top/bottom corners visible vs square baseline | e2e_f1_home, e2e_caption1 | none | PASS |
| DisableVideoAutoPlay | Feed video posts | Scroll feed (disableVideoAutoPlay ON) | Videos start paused | All video posts show paused ▶ play button | e2e_f1_home, e2e_feedscroll1/2 | none | PASS |
| ExactTimestamps | Post header subtitle | exactTimestamps ON, wait for subtitle rotation | Exact date/time shown | "10/12/26 7:21 pm", "10/12/26 11:05 pm" etc. | e2e_vidmenu, e2e_feedscroll2 | none | PASS |
| ExpandCaptions | Feed caption | Long-caption post (muzamls Skardu) | Full caption without "more" | Entire multi-paragraph caption expanded | e2e_caption1 | none | PASS |
| ConfirmLikes | Double-tap / heart | Double-tap video; heart tap to unlike | Confirmation dialog before sending | "Like this post? You tapped like. Send it?" dialog; Like proceeds (like 377, unlike back to 376). Dialog copy always says "Like" even when unliking (cosmetic) | e2e_dtap, e2e_unlike, e2e_unlike2 | none functional | PASS |
| ConfirmFeedRefresh | Pull-to-refresh | Pull down at feed top | Confirmation dialog | "Refresh the feed?" dialog appeared | e2e_pullrefresh | none | PASS |
| BackLeavesHome | Back on scrolled home feed | Scroll feed, press Back (companion task behind on virtual display) | IG task moves to back | **Was FAIL**: IG feed Back goes through OnBackPressedCallback, activity onBackPressed hook never fired. **Fixed**: intercept KEYCODE_BACK in Activity.dispatchKeyEvent + RecyclerView fallback in hierarchy walk. Retest: companion became focused | e2e_backfix3 + dumpsys mCurrentFocus + log "back keyup feedFront=true" | dispatchKeyEvent fix | PASS (after fix) |
| DisableDoubleTapLike | Double-tap photo/video | Double-tap unliked feed media (isolated, confirmLikes OFF) | Double-tap does not like | **Was FAIL**: toggle-level stack-gate block fired but like still sent via gesture-handler path (457). **Fixed**: hook all OnDoubleTap listeners, consume gesture only in feed-media context (View ancestors incl. RecyclerView); 39 callbacks hooked. Retest: heart stayed outline after double-tap; button like unaffected | e2e_v2d (pngfind=None) + log "feed gesture blocked at X.03e1.onDoubleTap (×2)" | gesture-source block | PASS (after fix) |
| LikeUndo | Heart-button like | Tap heart (confirmLikes OFF, likeUndo ON) | Undo toast ~4s, like sends after window | "❤️ Liked · UNDO" toast shown; log "like held for 4000 ms" → "like sent after the undo window". (Via confirm-dialog likes no toast — held path is heart-entry based; acceptable) | e2e_undoso, e2e_v2e + module log | none | PASS |
| RemoveMetaAI | Reel/post sheet, home | Open reel ⋯ sheet (removeMetaAI ON) | No Meta AI rows | No "Ask Meta AI" row vs earlier baseline; log: resolved 18 Meta AI layouts | e2e_vidmenu2 + module log | none | PASS |
| AdBlocker | Feed scroll | Scroll 5+ posts (isAdBlockEnabled ON) | No Sponsored posts | No Sponsored posts in 5+ scrolled posts | e2e_feedscroll1/2 | absence-scope | PASS |
| HideSuggestionsInFeed | Feed scroll | hideSuggestionsInFeed ON, scroll | No suggested posts | No "Suggested for you" posts in scroll scope | e2e_feedscroll1/2 | absence-scope | PASS |
| HideThreadsSuggestions | Feed scroll | hideThreadsSuggestions ON, scroll | No Threads-suggested posts | None seen in scroll scope | e2e_feedscroll1/2 | absence-scope | PASS |
| HideOnboardingPrompts | Home/feed | hideOnboardingPrompts ON, session scroll | No onboarding prompts | None appeared in session scope | e2e_f1_home | absence-scope | PASS |
| HideCommunityNotes | Posts with notes | Feed scroll | Note module hidden | No community-noted post encountered to verify | — | scenario not found | NOT TESTED |
| FollowingOnlyFeed | Feed composition | followingOnlyFeed ON, scroll | Only followed accounts' posts | Seen accounts' follow-state unconfirmed (blazeconsole_ unknown) | e2e_feedscroll2 | inconclusive scenario | NOT TESTED |
| HideLikedPosts | Feed with liked post | Scroll feed | Already-liked posts hidden | No liked post in feed during scroll (muzamls unliked after test) | — | scenario not found | NOT TESTED |
| StoryTraySize | Story tray | storyTrayScale=60, restart | Tray shrinks (percent<100 scales down; >=100 = native) | Avatars clearly smaller, ~5.5 visible vs ~3.5. **Root cause of initial fail**: `StoryTrayHook.watchActivity` was never called anywhere (dead path) — wired into UIHookManager.setupHooks | e2e_tray60 | watchActivity wiring | PASS (after fix) |
| StoryRingColor | Story tray rings | storyRingColor=#FF2222,#22FF22, restart | Rings use given colors | Unseen ring still IG gradient. **Root cause**: 457 home-tray rings drawn by Compose `GradientSpinnerNode` from its own color list — call probes proved legacy GradientSpinner factory AND Compose Segment ctor are never invoked for home tray (0 hits, 2 cold starts). Legacy swap remains for View-spinner surfaces | e2e_f1_home + probe logs (0 calls) | needs Compose-node fingerprint research (follow-up) | FAIL |
| hideStoriesTray | Home story tray | hideStoriesTray ON, restart | Tray hidden | Story tray absent under header | e2e_hidetray | none | PASS |
| hideTabReels (nav) | Bottom nav | hideTabReels ON, restart | Reels tab hidden | Nav shows Home/DM/Search/Profile only. Other hideTab* keys share the same builder filter — to be spot-checked in later restarts | e2e_hidetray | none | PASS |
<!--APPEND-->

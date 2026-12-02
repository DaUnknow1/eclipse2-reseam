# Alerts batch notes

Rows: unlimited_pinned_chats, conversation_sounds, confirm_calls, disable_calls,
ghostmod_status_navbar, ghostmod_status_quick_only, biometric_unsent, unsent_own,
unsent_notifications, unsent_preview. All opt-in, off by default, all local (no extra requests,
so no risky(...) pill).

## Changelog lines

- New: Pin any number of chats. Pin from the new chat-options button in a chat header; pinned chats stay at the top of the inbox on this device.
- New: Sound per chat. Pick a notification sound (or Silent) for any chat; each chat gets its own Android notification channel under "Eclipse chat sounds".
- New: Confirm before calling. Audio and video call buttons ask first.
- New: Silence incoming calls. No ringing and no full-screen call screen; a quiet notification keeps Answer and Decline.
- New: Ghost status icon beside the home inbox button (bright = ghost mode on, tap = quick toggle), with an option to count only quick-toggle options.
- New: Lock the unsent log behind the Eclipse lock (passcode, fingerprint or device lock).
- New: Log messages you unsend yourself (marked "You").
- New: Notify on unsent messages, optionally with the message text.

## README lines

- **Inbox and alerts**: unlimited local pinned chats, per-chat notification sounds, call confirmation, silenced incoming calls.
- **Ghost status icon**: see at a glance whether ghost mode is on, tap to toggle.
- **Unsent log extras**: lock it, include your own unsends, get a notification (with or without the text) when something new is saved.

## Device test script

Instagram 457.0.0.55.73 arm64, LSPosed with Eclipse enabled. Open Eclipse menu > search each setting.

1. Pinned chats: turn on "Pin any number of chats". Open chat A, tap the pin button in the header, choose "Pin to top of inbox". Go back: A is first. Pin B and C as well (more than Instagram's own limit): C, B, A are at the top in that order, others keep Instagram's order. Unpin B: it drops back to its normal place. Turn the setting off: native order returns. Log: "(IE|Pins) pinned chats sorted to top"; Hook health "PinnedChats" observed.
2. Sound per chat: turn on "Sound per chat". In chat A tap the header button > "Notification sound" > pick a ringtone (a 2 s preview plays). From another account send A a message with Instagram in the background: the picked sound plays. Android Settings > Apps > Instagram > Notifications shows group "Eclipse chat sounds" with A. Pick "Silent": next message is silent. Pick "Instagram default": channel removed, normal sound. Log: "(IE|ChatSounds) DM notification moved to its chat channel". If the sound does not change, send the ModuleLog to the team (matching by id/title needs confirmation on device).
3. Confirm calls: turn on. In a chat tap the audio and then the video call button: "Start a call?" appears; Cancel = nothing happens; Call = the call starts. Log: "(IE|Calls) call starter hooked: ...".
4. Silence calls: turn on. Call this account from another device, with Instagram in the background and with the screen locked: no ringing, no full-screen screen; a quiet "Incoming call ... Silenced by Eclipse" notification with Decline/Answer appears. Tap Answer: the call connects. Repeat with Instagram open: the incoming call screen closes right away (the quiet notification remains). Log: "(IE|Calls) incoming call notification silenced" / "incoming call screen closed".
5. Ghost status icon: turn on. Home tab: a small ghost icon sits left of the inbox (messenger) button, faded while ghost mode is off. Tap it: quick toggle runs (toast) and the icon brightens. Turn on "Quick-toggle options only" and enable a ghost option that is not in the quick toggle: icon stays faded.
6. Unsent lock: turn on "Lock the unsent log". Open the unsent log (Eclipse menu or the bin button in a chat): passcode / fingerprint / device-lock prompt appears; it opens after success, stays unlocked until Instagram is backgrounded (fallback: 60 s). With no passcode and no device lock: an explanation dialog, log stays closed.
7. Unsent own: turn on Keep unsent messages and "Log messages you unsend". Send and unsend a message: it appears in the unsent log as "You". Bulk unsend from Eclipse is still not logged.
8. Unsent notifications: turn on. From another account send then unsend a message: notification "<name> unsent a message" with "Saved to your Eclipse unsent log." Turn on "Show the message text": the next one shows the text. Your own unsends never notify.

## 457 lookups

- Inbox order: `classes2/com/instagram/direct/store/impl/DirectThreadStoreImpl.smali` `A0e(Ljava/util/List;)Ljava/util/ArrayList;` logs "DirectThreadStoreImpl.getSortedCopyOfThreadSummaries" (same anchor as HiddenInboxFilter). DexKit: usingStrings(anchor), non-static, List/ArrayList return. Rows: HiddenInboxFilter.threadIdOfRow (DirectThreadKey field / accessor). Refresh: HideChatsHook.refreshAccount.
- Call start: `classes4/X/07Es.smali` `A02(LX/0RD4;LX/0RDm;Lcom/instagram/model/rtc/cowatch/RtcStartCoWatchPlaybackArguments;Z)V`, the only method with that signature, contains "itas-android"; callers X/07QN (thread header audio A0Q / video A0R), 0EwM, 08NK, 08Nq. Header click handler `classes19/X/0dZp.smali` (strings "standalone_audio"/"standalone_video"). DexKit: usingStrings("itas-android"), void, 4 params, verified by reflection (param 3 = RtcStartCoWatchPlaybackArguments, param 4 = boolean); fallback paramTypes(null, null, ARGS, "boolean").
- Incoming calls: `classes20/X/0ddb.smali` (RtcCallNotificationFactory) builds CallStyle.forIncomingCall on channel "ig_direct_video_chat", category "call", setFullScreenIntent. `classes20/X/0ce9.smali` (RtcCallNotificationManager) starts com.instagram.android.RtcCallActivity with action "rtc_call_activity_intent_action_incoming_call" ("USE_FULL_SCREEN_INTENT permission revoked; falling back to compat ring"). Hooked at the framework level (NotificationManager.notify, Service.startForeground, Activity.onCreate, Ringtone.play while a silenced call is ringing), so no obfuscated names are used.
- DM notifications: channel "ig_direct" (21 refs), posted through NotificationManager.notify(String,int,Notification) via X/00Jb. The thread id location is not fixed, so ChatSoundRules matches by id token in tag/shortcut/group/extras first, then by chat title on DM channels.
- Home top bar: resource ids `action_bar_inbox_button` (0x7f0b00c3) inside `action_bar_end_action_buttons` (LinearLayout); chat header `direct_thread_header` / `header_right_buttons`.

## Shared-file edits (minimal)

- `mods/ghost/HiddenInboxFilter.java`: class made `public` (1 word) to reuse `threadIdOfRow`.
- `mods/ghost/KeepUnsentMessagesHook.java`: own-message branch calls `UnsentOwn.record(...)` when unsent_own is on; `logMessage` gets a sender overload.
- `utils/ghost/UnsentLog.java`: `Listener` interface + `listener` field, called after each add.
- `utils/dialog/DialogUtils.java`: one `UnsentGate.pass(...)` line at the top of `showThreadUnsent` and `showUnsentMessages`.

## Duplicates noticed

- GhostEmojiManager already tints the inbox button gold when ghost mode is on; the ghost status icon is a separate opt-in badge with tap-to-toggle.
- HideChatCallButtons hides call buttons; confirm_calls/disable_calls are complementary (ask / silence incoming).
- unsent_own needs Keep unsent messages on (it hooks the same removal path).

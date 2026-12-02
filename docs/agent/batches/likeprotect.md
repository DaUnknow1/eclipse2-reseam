# LikeProtect batch notes

## Changelog lines

- Like Protection: the Like undo window is now adjustable (2–10 s, default 4) and works per area. Feed, Reels, opened posts and other likes each have their own switch, and all are on by default. Optional notices tell you when a held like was sent or cancelled.
- Like Protection for comment likes (off by default): a comment like waits behind the same UNDO bar.
- Story, note and DM-reaction like protection are not in this release (see the device trace below).

## README lines

- **Like Protection**: likes wait a few seconds behind an UNDO bar before Instagram gets them. You can set the delay and pick which areas are protected: feed, Reels, posts, other and comments. Turn it on with "Like undo" in Likes & comments.

## Device test script

| # | Step | Expected |
|---|---|---|
| LP1 | Turn on Like undo, set Undo window = 6 s, like a feed post | UNDO bar for about 6 s, then "Like sent". The log shows `FEED like held for 6000 ms` |
| LP2 | Like again and tap UNDO | "Like cancelled". The post's likers list (from another account) does not show the like |
| LP3 | Turn off "Protect Reels likes", then like a reel | The like is sent at once with no bar |
| LP4 | Like a post opened from a profile grid / from Explore | The log area shows POSTS / OTHER. If an area is wrong, note the module name from the log |
| LP5 | Turn on "Protect comment likes", then like and unlike a comment | The like is held behind the UNDO bar and the unlike goes out at once. The log shows `LikeProtectComments ✅ Hooked` |
| LP6 | Trace for the deferred rows: like a story, a note and a DM message with Network logs on | Record the request path or GraphQL friendly name for each, so the stories, notes and direct rows can be built |

## 457 lookups

- Media like sender (unchanged): X.0Sm8.A03(Context, X.09rh analytics module, …, Media, …) in sibling build 386413691. The area comes from the analytics module's unobfuscated `getModuleName()`.
- Comment like sender: X.065F.FOO(Media, X.010B, X.09pI), found by the strings `media/%s/comment_like/` and `media/%s/comment_unlike/`. It reads has_liked as sub-tree 1558301791, then Boolean 2143988456. TRUE sends comment_unlike. The getters are resolved from DexKit invokes, so no obfuscated names are hard-coded.
- Stories: `send_story_like` / `unsend_story_like` only appear in a local pending-likes cache (X.02ps.A0S), and StoryLikeRepository is obfuscated. Notes and DM reactions have no REST path (they go through GraphQL or the MQTT mutation queue). These rows are deferred until a device trace is done.

## Shared-file edits

- `mods/misc/LikeUndoHook.java`: the hold, bar and fixed 4 s delay moved to `mods/likeprotect/LikeHold`. The hook adds the area gate (`LikeRules.areaOf` and the per-area switch). Behaviour is unchanged with default settings.

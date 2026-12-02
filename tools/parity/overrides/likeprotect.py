# Parity rows resolved by the LikeProtect batch: MyInsta id -> (status, eclipse_impl, decision, reason)
_H = "LikeUndo (mods/misc/LikeUndoHook.java + mods/likeprotect/LikeHold.java)"
_NO_REST = ("457 sends these through GraphQL / the Direct (MQTT) mutation queue, not a REST path; the sender "
            "could not be pinned offline (StoryLikeRepository and the notes like are obfuscated Kotlin MVVM). "
            "Needs a device trace (DEVICE_TEST_SCRIPTS 3.8 likeprotect) before a hook can be written safely")
MAP = {
 "like_protection_enabled": ("existing", "likeUndo " + _H, "keep", "master switch stays the existing likeUndo flag (key migration, no duplicate toggle)"),
 "like_protection_delay": ("existing", "like_protection_delay " + _H, "port", "2-10 s slider (default 4) read by LikeHold.delayMs via LikeRules.delayMs"),
 "like_protection_notice": ("existing", "like_protection_notice " + _H, "port", "UNDO bar always shown; this switch adds the sent / cancelled notices"),
 "like_protection_feed": ("existing", "like_protection_feed " + _H, "port", "LikeRules.areaOf(getModuleName()) = FEED (feed_timeline...)"),
 "like_protection_reels": ("existing", "like_protection_reels " + _H, "port", "LikeRules.areaOf = REELS (clips_viewer_*)"),
 "like_protection_posts": ("existing", "like_protection_posts " + _H, "port", "LikeRules.areaOf = POSTS (feed_contextual_*, profile, single media)"),
 "like_protection_other": ("existing", "like_protection_other " + _H, "port", "LikeRules.areaOf = OTHER (any other or unknown module)"),
 "like_protection_comments": ("existing", "like_protection_comments (mods/likeprotect/CommentLikeHook.java)", "port", "457 sender found by media/%s/comment_like/ + comment_unlike/; has_liked read from the comment tree, unknown = send now"),
 "like_protection_direct": ("missing", "-", "defer", _NO_REST),
 "like_protection_notes": ("missing", "-", "defer", _NO_REST),
 "like_protection_stories": ("missing", "-", "defer", _NO_REST),
}

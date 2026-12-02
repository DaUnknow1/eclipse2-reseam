# Read-receipt extras (manager): MyInsta id -> (status, eclipse_impl, decision, reason)
MAP = {
 "seen_after_reacting": ("existing", "InteractionReceipts (seen_after_reacting)", "port", "reaction mutation success releases the chat's held receipt (MarkReadAfterReply store)"),
 "story_seen_after_interaction": ("existing", "InteractionReceipts (story_seen_after_interaction)", "port", "story like sender / story reply mutation -> GhostStorySeenHook.markSeen for that story"),
}

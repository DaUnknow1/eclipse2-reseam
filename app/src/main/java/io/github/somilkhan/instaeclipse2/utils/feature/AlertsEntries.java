package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Catalog entries of the Alerts parity batch. Wrap account-risky entries in {@code risky(...)}. */
final class AlertsEntries {
    private AlertsEntries() {}

    static Entry[] build() {
        // All local (no extra requests to Instagram), so none of these needs risky(...).
        return flatten(
                hook("PinnedChats", bool("unlimited_pinned_chats", S_MESSAGES, R.string.cat_unlimited_pinned_chats, R.string.cat_unlimited_pinned_chats_s, R.drawable.ic_ui_pin)),
                hook("ConfirmCalls", bool("confirm_calls", S_MESSAGES, R.string.cat_confirm_calls, R.string.cat_confirm_calls_s, R.drawable.ic_ui_check_circle)),
                hook("ConversationSounds", bool("conversation_sounds", S_ALERTS, R.string.cat_conversation_sounds, R.string.cat_conversation_sounds_s, R.drawable.ic_ui_notification)),
                hook("DisableCalls", bool("disable_calls", S_ALERTS, R.string.cat_disable_calls, R.string.cat_disable_calls_s, R.drawable.ic_ui_block)),
                hook("UnsentNotifications",
                bool("unsent_notifications", S_ALERTS, R.string.cat_unsent_notifications, R.string.cat_unsent_notifications_s, R.drawable.ic_ui_notification),
                sub("unsent_preview", "unsent_notifications", S_ALERTS, R.string.cat_unsent_preview, R.string.cat_unsent_preview_s, R.drawable.ic_ui_chat)),
                hook("UnsentLock", bool("biometric_unsent", S_UNSENT, R.string.cat_biometric_unsent, R.string.cat_biometric_unsent_s, R.drawable.ic_ui_lock)),
                hook("UnsentOwn", bool("unsent_own", S_UNSENT, R.string.cat_unsent_own, R.string.cat_unsent_own_s, R.drawable.ic_ui_chat)),
                hook("GhostStatusIcon",
                bool("ghostmod_status_navbar", S_GHOST, R.string.cat_ghostmod_status_navbar, R.string.cat_ghostmod_status_navbar_s, R.drawable.ic_ui_eye_off),
                sub("ghostmod_status_quick_only", "ghostmod_status_navbar", S_GHOST, R.string.cat_ghostmod_status_quick_only, R.string.cat_ghostmod_status_quick_only_s, R.drawable.ic_ui_eye_off)));
    }
}

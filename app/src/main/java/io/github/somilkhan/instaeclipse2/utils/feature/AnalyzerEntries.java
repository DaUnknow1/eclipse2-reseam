package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Catalog entries of the Analyzer parity batch (mods/analyzer). Local-only: snapshots of your own
 * Followers / Following lists are taken from what Instagram already loaded, and stored on the
 * device. Per the owner decision, every Analyzer option carries the visible account-risk label;
 * only Full update makes Instagram load more pages and it remains off by default, user-started
 * and rate-limited.
 */
final class AnalyzerEntries {
    private AnalyzerEntries() {}

    static Entry[] build() {
        return flatten(
                hook("AnalyzerSnapshot", risky(
                bool("analyzer_quick_check", S_ANALYZER, R.string.cat_analyzer_quick_check, R.string.cat_analyzer_quick_check_s, R.drawable.ic_ui_search),
                subOn("analyzer_profile_changes", "analyzer_quick_check", S_ANALYZER, R.string.cat_analyzer_profile_changes, R.string.cat_analyzer_profile_changes_s, R.drawable.ic_ui_at),
                choice("analyzer_keep_changes", S_ANALYZER, R.string.cat_analyzer_keep_changes, R.string.cat_analyzer_keep_changes_s, R.drawable.ic_ui_delete, 3,
                        R.string.analyzer_keep_forever, R.string.analyzer_days_7, R.string.analyzer_days_30, R.string.analyzer_days_90, R.string.analyzer_days_365))),
                hook("AnalyzerOwnActions", risky(
                subOn("analyzer_own_actions", "analyzer_quick_check", S_ANALYZER, R.string.cat_analyzer_own_actions, R.string.cat_analyzer_own_actions_s, R.drawable.ic_ui_check))),
                hook("AnalyzerReminder", risky(
                choice("analyzer_reminder", S_ANALYZER, R.string.cat_analyzer_reminder, R.string.cat_analyzer_reminder_s, R.drawable.ic_ui_notification, 0,
                        R.string.analyzer_reminder_off, R.string.analyzer_every_day, R.string.analyzer_every_3_days, R.string.analyzer_every_week, R.string.analyzer_every_month))),
                hook("AnalyzerFullUpdate", risky(
                sub("analyzer_full_update", "analyzer_quick_check", S_ANALYZER, R.string.cat_analyzer_full_update, R.string.cat_analyzer_full_update_s, R.drawable.ic_ui_refresh),
                sub("analyzer_full_ready_notify", "analyzer_full_update", S_ANALYZER, R.string.cat_analyzer_full_ready_notify, R.string.cat_analyzer_full_ready_notify_s, R.drawable.ic_ui_notification),
                number("analyzer_safety", "analyzer_full_update", S_ANALYZER, R.string.cat_analyzer_safety, R.string.cat_analyzer_safety_s, R.drawable.ic_ui_timer, 24, 6, 168, 6),
                number("analyzer_full_max_pages", "analyzer_full_update", S_ANALYZER, R.string.cat_analyzer_full_max_pages, R.string.cat_analyzer_full_max_pages_s, R.drawable.ic_ui_tune, 40, 5, 200, 5))),
                hook("AnalyzerProfileButton", risky(
                bool("analyzer_profile_button", S_ANALYZER, R.string.cat_analyzer_profile_button, R.string.cat_analyzer_profile_button_s, R.drawable.ic_ui_home))),
                hook("AnalyzerLock",
                bool("biometric_analyzer", S_ANALYZER, R.string.cat_biometric_analyzer, R.string.cat_biometric_analyzer_s, R.drawable.ic_ui_lock)));
    }
}

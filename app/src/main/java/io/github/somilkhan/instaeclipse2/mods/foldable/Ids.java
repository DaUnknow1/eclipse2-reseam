package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.content.Context;
import android.view.View;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Instagram view ids looked up by resource name at runtime (resource names are not obfuscated, so
 * this survives Instagram updates that move the numeric ids). Names verified in the 457.0.0.55.73
 * resource table (aapt dump resources), see docs/agent/batches/foldable.md.
 */
final class Ids {
    private Ids() {}

    // main activity shell: layout_activity_main_internal_viewpager2 (res/out.xml in 457)
    static final String TAB_BAR = "tab_bar", TAB_BAR_SHADOW = "tab_bar_shadow",
            MAIN = "layout_container_main", WRAPPER = "layout_container_main_wrapper",
            TAB_PAGER = "swipeable_tab_view_pager", TAB_LABEL = "tab_button_name_text";
    // screens
    static final String FEED_MARKER = "main_feed_action_bar";
    static final String INBOX_LIST = "inbox_refreshable_thread_list_recyclerview", INBOX_BAR = "direct_inbox_action_bar";
    static final String THREAD_HEADER = "direct_thread_header", THREAD_HOST = "direct_thread_lazy_column_host";
    static final String REELS_PAGER = "clips_viewer_view_pager", REELS_TWO_PANE = "clips_viewer_comments_two_pane_layout";
    static final String STORY_ROOT = "reel_viewer_root";
    static final String[] COMMENT_MARKERS = {"comment_composer_edit_text", "layout_comment_composer_container", "comment_composer"};
    static final String[] SHEET_CONTAINERS = {"bottom_sheet_container", "bottom_sheet_container_view", "compose_bottom_sheet_container"};
    // tab buttons
    static final String[] TAB_BUTTONS = {"", "feed_tab", "clips_tab", "direct_tab", "search_tab", "profile_tab"};
    /** Tab enum names of StartupTabHook, same order as {@link #TAB_BUTTONS}. */
    static final String[] TAB_ENUMS = {"", "FEED", "CLIPS", "DIRECT", "SEARCH", "PROFILE"};

    private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();

    static int id(Context c, String name) {
        if (name == null || name.isEmpty()) return 0;
        Integer v = CACHE.get(name);
        if (v != null) return v;
        int id = c.getResources().getIdentifier(name, "id", c.getPackageName());
        if (id == 0) id = c.getResources().getIdentifier(name, "id", "com.instagram.android");
        CACHE.put(name, id);
        return id;
    }

    static View find(View root, String name) {
        if (root == null) return null;
        int id = id(root.getContext(), name);
        return id == 0 ? null : root.findViewById(id);
    }
}

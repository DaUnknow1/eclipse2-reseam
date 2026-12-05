package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.ui.ResIds;

/**
 * Feed and profile declutter switches ported from InstaEclipse 0.8.3 (FeedDeclutterHook,
 * ProfileDeclutterHook). Pure view-id hiding: after each Activity resume a layout listener hides
 * the views whose resource names are listed below. Every id was confirmed in Instagram 457's
 * resources. Highlights, save button and like count are not here: ProfileHighlightsHook and
 * FeedUfiButtonsHook already cover them.
 */
public final class DeclutterHooks {

    private static final String TAG = "(InstaEclipse | Declutter): ";

    /** Switch key to the id names it hides. Order is irrelevant; names missing on a build are skipped. */
    static final String[][] FEED = {
            {"hide_feed_follow_button", "inline_follow_button", "follow_in_header", "subscribe_button",
                    "subscribe_shortcut_button", "subscribe_shortcut_stub"},
            {"hide_feed_like_button", "row_feed_button_like", "like_button"},
            {"hide_feed_activity_bubbles", "row_feed_collaborative_profile_facepile_stub",
                    "feed_su_end_card_facepile_view", "additional_text_facepiles"},
            {"hide_feed_audio_icon", "fixed_media_header_audio_icon_stub", "mk_header_audio_icon_view_stub",
                    "audio_icon", "audio_icon_view_stub"},
            {"hide_feed_made_with_edits", "clips_attribution_label", "clips_attribution"},
            {"hide_feed_captions", "media_caption_component", "clips_caption_component"},
    };

    static final String[][] PROFILE = {
            {"hide_profile_song", "profile_header_music"},
            {"hide_profile_bio_links", "profile_links_view", "profile_links_inset_banner"},
            {"hide_profile_interests", "interests_row", "afi_view_container", "profile_header_business_category"},
    };

    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    public void install() {
        try {
            XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!anyOn() || !(param.thisObject instanceof Activity a)) return;
                    View decor = a.getWindow().getDecorView();
                    synchronized (WATCHED) {
                        if (!WATCHED.add(decor)) return;
                    }
                    ViewTreeObserver.OnGlobalLayoutListener l = () -> scan(decor);
                    decor.getViewTreeObserver().addOnGlobalLayoutListener(l);
                    scan(decor);
                }
            });
            FeatureStatusTracker.setHooked("HideFeedClutter");
            FeatureStatusTracker.setHooked("HideProfileClutter");
            ModuleLog.line(TAG + "✅ installed on Activity.onResume");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    static boolean anyOn() {
        for (String[] g : FEED) if (FeatureCatalog.on(g[0])) return true;
        for (String[] g : PROFILE) if (FeatureCatalog.on(g[0])) return true;
        return FeatureCatalog.on("hide_profile_banners");
    }

    static void scan(View root) {
        try {
            for (String[] g : FEED) if (FeatureCatalog.on(g[0])) hideNames(root, g);
            for (String[] g : PROFILE) if (FeatureCatalog.on(g[0])) hideNames(root, g);
            if (FeatureCatalog.on("hide_profile_banners")) hideBanners(root);
        } catch (Throwable ignored) {
        }
    }

    private static void hideNames(View root, String[] group) {
        for (int i = 1; i < group.length; i++) {
            int id = ResIds.id(root.getContext(), group[i]);
            if (id == 0) continue;
            List<View> found = new ArrayList<>();
            collectById(root, id, found);
            for (View v : found) gone(v);
        }
    }

    /** Profile banners: the row view, plus the parent of every banner icon in the header. */
    private static void hideBanners(View root) {
        int rowId = ResIds.id(root.getContext(), "banner_row");
        if (rowId != 0) {
            View row = root.findViewById(rowId);
            if (row != null) gone(row);
        }
        int iconId = ResIds.id(root.getContext(), "profile_header_banner_item_icon");
        if (iconId == 0) return;
        View scope = null;
        int fixed = ResIds.id(root.getContext(), "profile_header_fixed_list");
        if (fixed != 0) scope = root.findViewById(fixed);
        if (scope == null) {
            int container = ResIds.id(root.getContext(), "profile_header_container");
            if (container != 0) scope = root.findViewById(container);
        }
        hideIconParents(scope != null ? scope : root, iconId);
    }

    private static void hideIconParents(View v, int iconId) {
        if (v.getId() == iconId) {
            if (v.getParent() instanceof View p) gone(p);
            return;
        }
        if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) hideIconParents(g.getChildAt(i), iconId);
        }
    }

    private static void collectById(View v, int id, List<View> out) {
        if (v.getId() == id) out.add(v);
        if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) collectById(g.getChildAt(i), id, out);
        }
    }

    private static void gone(View v) {
        if (v != null && v.getVisibility() != View.GONE) v.setVisibility(View.GONE);
    }
}

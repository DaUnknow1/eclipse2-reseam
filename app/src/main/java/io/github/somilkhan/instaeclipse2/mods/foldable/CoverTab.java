package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.view.View;

import java.lang.reflect.Method;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * foldable_flip_start_tab: when Instagram's main screen shows up on a flip phone's small cover
 * screen (opened there, or the phone closed while it was open), it jumps to the chosen tab. Uses
 * the bottom bar's tab button (resource id, survives updates) and falls back to the main tab
 * controller used by the startup-tab feature.
 */
final class CoverTab {
    private CoverTab() {}

    private static final String TAG = "(InstaEclipse | Foldable): ";

    static void onState(Activity a, FoldState st, FoldableLayout.Host h) {
        boolean cover = st.cover();
        Boolean was = h.wasCover;
        h.wasCover = cover;
        int tab = FeatureCatalog.num("foldable_flip_start_tab");
        if (!cover || Boolean.TRUE.equals(was) || tab <= 0 || tab >= Ids.TAB_BUTTONS.length) return;
        if (!isMain(a)) return;
        View button = Ids.find(a.getWindow().getDecorView(), Ids.TAB_BUTTONS[tab]);
        if (button != null && button.isShown() && button.performClick()) {
            ModuleLog.line(TAG + "cover screen: opened " + Ids.TAB_ENUMS[tab]);
            return;
        }
        try {
            Class<?> c = Class.forName("io.github.somilkhan.instaeclipse2.mods.ui.StartupTabHook");
            Method m = c.getDeclaredMethod("switchTab", Activity.class, String.class);
            m.setAccessible(true);
            m.invoke(null, a, Ids.TAB_ENUMS[tab]);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "cover tab switch failed: " + t);
        }
    }

    static boolean isMain(Activity a) {
        String n = a.getClass().getName();
        return n.equals("com.instagram.mainactivity.InstagramMainActivity")
                || n.equals("com.instagram.android.activity.MainTabActivity")
                || (a.getComponentName() != null && "com.instagram.android.activity.MainTabActivity".equals(a.getComponentName().getClassName()));
    }
}

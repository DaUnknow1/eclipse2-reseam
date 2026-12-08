package io.github.somilkhan.instaeclipse2.mods.ui;

import android.view.View;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Asks before a follow, unfollow or follow-request cancel. Hooks {@link View#performClick()}
 * and only acts on instances of Instagram's {@code FollowButtonBase}; the original tap is
 * consumed, and replayed once if the user confirms. Lookup evidence (IG 457):
 * {@code com.instagram.user.follow.FollowButtonBase} implements an interface declaring
 * {@code getCurrentTextType()} whose enum constants are FOLLOW / FOLLOW_BACK / FOLLOWING /
 * UNFOLLOW / REQUESTED / ...
 */
public final class ConfirmFollowHook {
    private static final String TAG = "(IE|ConfirmFollow) ";
    public static final String FEATURE = "ConfirmFollow";
    static final String BUTTON = "com.instagram.user.follow.FollowButtonBase";

    private final Set<View> bypass = Collections.newSetFromMap(new WeakHashMap<>());

    public void install(ClassLoader cl) {
        try {
            Class<?> button = cl.loadClass(BUTTON);
            Method textType = button.getMethod("getCurrentTextType");
            XposedBridge.hookMethod(View.class.getDeclaredMethod("performClick"), new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (!FeatureFlags.confirmFollow && !FeatureFlags.confirmUnfollow) return;
                    Object self = param.thisObject;
                    if (!button.isInstance(self)) return;
                    View v = (View) self;
                    if (bypass.remove(v)) return;
                    FollowConfirm.Action action;
                    try {
                        Object t = textType.invoke(v);
                        action = FollowConfirm.actionFor(t instanceof Enum ? ((Enum<?>) t).name() : null);
                    } catch (Throwable t) {
                        return; // never block a tap we cannot classify
                    }
                    if (!FollowConfirm.shouldConfirm(action, FeatureFlags.confirmFollow, FeatureFlags.confirmUnfollow)) return;
                    param.setResult(true);
                    try {
                        ask(v, action);
                        FeatureStatusTracker.setRuntimeObserved(FEATURE);
                    } catch (Throwable t) {
                        // Dialog failed: fall back to performing the original action.
                        ModuleLog.line(TAG + "dialog failed: " + t);
                        bypass.add(v);
                        v.performClick();
                    }
                }
            });
            FeatureStatusTracker.setHooked("ConfirmFollow"); // literal key: FeatureStatusCoverageTest
            ModuleLog.line(TAG + "performClick hook installed");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ install failed: " + t);
            FeatureStatusTracker.setBroken(FEATURE, t.toString());
        }
    }

    private void ask(View v, FollowConfirm.Action action) {
        int title, ok;
        switch (action) {
            case FOLLOW: title = R.string.ig_confirm_follow_title; ok = R.string.ig_confirm_follow_action; break;
            case UNFOLLOW: title = R.string.ig_confirm_unfollow_title; ok = R.string.ig_confirm_unfollow_action; break;
            default: title = R.string.ig_confirm_cancel_request_title; ok = R.string.ig_confirm_cancel_request_action; break;
        }
        android.content.Context c = v.getContext();
        IeDialog d = new IeDialog(c).title(I18n.t(c, title));
        d.secondary(I18n.t(c, R.string.ig_confirm_follow_keep), null);
        d.primary(I18n.t(c, ok), () -> {
            if (!v.isAttachedToWindow()) return;
            bypass.add(v);
            v.performClick();
        });
        d.show();
    }
}

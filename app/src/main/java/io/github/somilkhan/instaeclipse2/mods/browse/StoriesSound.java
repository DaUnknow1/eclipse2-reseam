package io.github.somilkhan.instaeclipse2.mods.browse;

import android.media.AudioManager;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Start Stories with sound. Instagram starts Stories muted while the phone is on silent or vibrate:
 * it reads the framework AudioManager ringer mode. While the Story viewer is open, the ringer mode is
 * reported as normal to Instagram, so Stories play with sound at the media volume. The phone's real
 * ringer setting is not changed.
 */
final class StoriesSound {
    private StoriesSound() {}

    /** Pure: the ringer mode Instagram should see. */
    static int ringerFor(int real, Surface s, boolean on) {
        return on && s == Surface.STORIES ? AudioManager.RINGER_MODE_NORMAL : real;
    }

    static void install() {
        XC_MethodHook h = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                Object r = param.getResult();
                if (!(r instanceof Integer)) return;
                int want = ringerFor((Integer) r, SurfaceTracker.current(), Keys.on(Keys.STORIES_SOUND));
                if (want != (Integer) r) param.setResult(want);
            }
        };
        XposedHelpers.findAndHookMethod(AudioManager.class, "getRingerMode", h);
        ModuleLog.line("(InstaEclipse | Browse.StoriesSound): ✅ Hooked AudioManager.getRingerMode");
        FeatureStatusTracker.setHooked("StoriesSound");
    }
}

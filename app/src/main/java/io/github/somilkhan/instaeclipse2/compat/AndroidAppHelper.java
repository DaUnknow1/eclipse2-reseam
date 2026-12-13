package io.github.somilkhan.instaeclipse2.compat;

import android.app.Application;

/**
 * Delegates to {@link io.github.somilkhan.instaeclipse2.xposedcompat.AndroidAppHelper}, which is
 * set by Legacy Module in Application.attach.before.
 */
public final class AndroidAppHelper {
    private AndroidAppHelper() {}

    public static Application currentApplication() {
        return io.github.somilkhan.instaeclipse2.xposedcompat.AndroidAppHelper.currentApplication();
    }
}

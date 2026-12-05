package io.github.somilkhan.instaeclipse2.compat;

import android.app.Application;

public final class AndroidAppHelper {
    private AndroidAppHelper() {}

    /**
     * The host Application. Module.currentApplication() is filled from the Application.attach
     * hook, but that hook reads attach's argument (the base ContextImpl, whose
     * getApplicationContext() is still null during attach), so it can stay null for the whole
     * process. Every caller (module resources, icons, toasts) then failed. Fall back to the
     * framework's own current Application, which is set once attach returns.
     */
    public static Application currentApplication() {
        Application app = io.github.somilkhan.instaeclipse2.Xposed.Module.currentApplication();
        if (app != null) return app;
        try {
            return (Application) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }
}

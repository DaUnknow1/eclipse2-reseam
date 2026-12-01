package io.github.somilkhan.instaeclipse2.utils.i18n;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.annotation.StringRes;

import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Loads string resources from the InstaEclipse module APK while running inside
 * the host app (Instagram) process.
 *
 * createPackageContext already inherits the device's current locale/configuration,
 * so Android's resource system automatically picks the correct values-xx folder.
 * No manual locale override needed. Some frameworks (Vector v2.2) hide the module
 * package from the host, so createPackageContext throws; then the module APK is
 * opened directly (XModuleResources on Module.moduleSourceDir) with the host's
 * configuration, which keeps the same locale selection.
 */
public final class I18n {

    private static volatile Resources apkResources;
    private static volatile Configuration apkConfig;
    private static volatile boolean resourceFailureLogged;

    private I18n() {}

    public static String t(Context hostContext, @StringRes int resId, Object... args) {
        try {
            Resources res = moduleResources(hostContext);
            return args.length == 0 ? res.getString(resId) : res.getString(resId, args);
        } catch (Exception e) {
            if (!resourceFailureLogged) {
                resourceFailureLogged = true;
                ModuleLog.line("(IE|I18n) ❌ module string lookup failed: " + e);
            }
            // A blank menu row is worse than an English fallback: it is invisible and cannot
            // be tapped reliably. Keep the downloader labels usable even if a framework hides
            // the module package/resources from the Instagram process.
            if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_dl_title) return "Download";
            if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_highlight_download_all)
                return "Download all";
            String fallback = fallbackLabel(resId);
            return fallback != null ? fallback : "";
        }
    }

    private static String fallbackLabel(@StringRes int resId) {
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_dl_title) return "Download";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_highlight_download_all) return "Download all";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_playback_speed_title) return "Playback speed";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_copy_link_title) return "Copy media link";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_media_info_title) return "Media info";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_external_downloader_title) return "Open in external downloader";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_download_choice_copy_image) return "Copy image";
        if (resId == io.github.somilkhan.instaeclipse2.R.string.ig_story_mark_seen) return "Mark as seen";
        return null;
    }

    /** The module's Resources, localized like the host context. */
    public static Resources moduleResources(Context hostContext) throws Exception {
        try {
            return hostContext.getPackageManager()
                    .getResourcesForApplication(CommonUtils.MY_PACKAGE_NAME);
        } catch (Exception notVisible) {
            try {
                return hostContext.createPackageContext(
                        CommonUtils.MY_PACKAGE_NAME, Context.CONTEXT_IGNORE_SECURITY).getResources();
            } catch (Exception ignored) {
                Configuration cfg = hostContext.getResources().getConfiguration();
                Resources res = apkResources;
                if (res == null || apkConfig == null || !apkConfig.equals(cfg)) {
                    String apk = io.github.somilkhan.instaeclipse2.Xposed.Module.moduleSourceDir;
                    if (apk == null) throw notVisible;
                    io.github.somilkhan.instaeclipse2.compat.XModuleResources x = io.github.somilkhan.instaeclipse2.compat.XModuleResources.createInstance(apk, null);
                    res = new Resources(x.getAssets(), hostContext.getResources().getDisplayMetrics(), cfg);
                    apkConfig = new Configuration(cfg);
                    apkResources = res;
                }
                return res;
            }
        }
    }
}

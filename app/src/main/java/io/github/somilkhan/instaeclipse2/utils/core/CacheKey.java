package io.github.somilkhan.instaeclipse2.utils.core;

import java.io.File;

/**
 * Key of the persisted DexKit lookup cache (DexKitCache stores it and clears every entry when it
 * differs): Instagram versionCode, the exact base.apk (path, size, mtime) and this module build.
 * A same-versionCode rebuild, a reinstall to a new path or a module update therefore all miss.
 */
public final class CacheKey {
    private CacheKey() { }

    public static String of(long igVersionCode, String baseApkPath, String moduleBuildId) {
        long size = 0, mtime = 0;
        if (baseApkPath != null) {
            File f = new File(baseApkPath);
            size = f.length();
            mtime = f.lastModified();
        }
        return igVersionCode + "|" + baseApkPath + "|" + size + "-" + mtime + "|" + moduleBuildId;
    }
}

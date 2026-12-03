package io.github.somilkhan.instaeclipse2.utils.core;

import android.annotation.SuppressLint;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Owns the one {@link DexKitBridge} of the process and creates it only when a hook really needs a
 * lookup.
 *
 * <p>Why: {@code DexKitBridge.create} opens and parses every dex file of the Instagram APK
 * (hundreds of MB). On the owner's device that alone made a launch where every lookup was already
 * cached cost tens of seconds. Hooks read {@link DexKitCache} first and only touch DexKit on a
 * miss, so on a warm launch (valid, complete cache) {@link #kit()} is never called and no dex file
 * is read at all. A cold launch, or a single stale entry, pays the cost once, when it is needed.
 *
 * <p>Every DexKit query in the module goes through {@link #kit()}; nothing else creates a bridge.
 */
@SuppressLint("UnsafeDynamicallyLoadedCode")
public final class Dex {

    private static volatile String apkPath;
    private static volatile String libDir;
    /** Set when creation threw: do not retry it on every hook for the rest of the process. */
    private static volatile boolean broken;
    /** Which steps asked for a lookup, and how many times. Device evidence for startup cost. */
    private static final java.util.Map<String, Integer> QUERIES =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());
    private static volatile String openedBy;
    private static volatile long openMs;

    private Dex() {
    }

    /** Called once per package load, before any hook installs. Cheap: stores paths only. */
    public static void configure(String igApkPath, String moduleLibDir) {
        apkPath = igApkPath;
        libDir = moduleLibDir;
        broken = false;
        QUERIES.clear();
        StringTables.init(igApkPath);
    }

    /** The bridge if it was already created, else null. Never creates one. */
    public static DexKitBridge peek() {
        return io.github.somilkhan.instaeclipse2.Xposed.Module.dexKitBridge;
    }

    /**
     * The process bridge, created on first use. Returns null only when DexKit is unusable (no APK
     * path yet, or the native library or the bridge failed), in which case callers behave as they
     * did when initialization failed before: the lookup finds nothing and the hook is skipped.
     */
    public static synchronized DexKitBridge kit() {
        String step = io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader.currentStep();
        QUERIES.merge(step, 1, Integer::sum);
        DexKitBridge existing = io.github.somilkhan.instaeclipse2.Xposed.Module.dexKitBridge;
        if (existing != null) return existing;
        if (broken || apkPath == null || libDir == null) return null;
        long started = System.currentTimeMillis();
        try {
            System.load(libDir + "/libdexkit.so");
            DexKitBridge created = DexKitBridge.create(apkPath);
            int cores = Runtime.getRuntime().availableProcessors();
            try { created.setThreadNum(Math.max(1, cores / 2)); } catch (Throwable ignored) { }
            io.github.somilkhan.instaeclipse2.Xposed.Module.dexKitBridge = created;
            StringTables.init(apkPath);
            openMs = System.currentTimeMillis() - started;
            openedBy = step;
            ModuleLog.line("(InstaEclipse): DexKit opened on demand by " + step + " in " + openMs + " ms");
            return created;
        } catch (UnsatisfiedLinkError e) {
            // An Error, not an Exception: e.g. a native lib the kernel's page size cannot map
            // (16 KB-page devices need 16 KB-aligned segments).
            broken = true;
            ModuleLog.line("(InstaEclipse): ❌ libdexkit.so failed to load (lookups will find nothing): " + e);
            return null;
        } catch (Throwable t) {
            broken = true;
            ModuleLog.line("(InstaEclipse): ❌ Failed to initialize DexKitBridge: " + t);
            return null;
        }
    }

    /** True when a lookup has already forced the bridge open (used by the startup timing log). */
    public static boolean opened() {
        return io.github.somilkhan.instaeclipse2.Xposed.Module.dexKitBridge != null;
    }

    /**
     * One line for the startup log: whether DexKit had to be opened, who opened it, and the steps
     * that asked for lookups, most first. On a warm launch this should read {@code not opened}; any
     * step listed here is a step whose lookup is not cached and that therefore costs a dex parse.
     */
    public static String report() {
        java.util.List<java.util.Map.Entry<String, Integer>> top;
        synchronized (QUERIES) {
            top = new java.util.ArrayList<>(QUERIES.entrySet());
        }
        top.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        StringBuilder sb = new StringBuilder();
        sb.append(opened() ? "opened by " + openedBy + " in " + openMs + " ms" : "not opened");
        if (!top.isEmpty()) {
            sb.append(", lookups from ");
            for (int i = 0; i < top.size() && i < 8; i++) {
                if (i > 0) sb.append(", ");
                sb.append(top.get(i).getKey()).append('=').append(top.get(i).getValue());
            }
            if (top.size() > 8) sb.append(", +").append(top.size() - 8).append(" more");
        }
        return sb.toString();
    }
}

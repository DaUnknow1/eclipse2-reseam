package io.github.somilkhan.instaeclipse2.utils.hooks;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import io.github.somilkhan.instaeclipse2.utils.feature.DiagnosticTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook loading for Eclipse 2. {@code Module.isolatedInstall} routes every install through here.
 *
 * <ol>
 *   <li><b>Isolation.</b> Each install has its own try/catch. A throw loses only that hook.</li>
 *   <li><b>Crash guard.</b> See {@link HookGuardPolicy}: in-flight markers, crash attribution,
 *       quarantine and safe mode. State is stored in Instagram's files dir, keyed by Instagram
 *       versionCode and module build.</li>
 *   <li><b>Timing.</b> Install time per hook goes to the diagnostic report, so slow lookups show.</li>
 *   <li><b>On demand.</b> {@link #onDemand} hooks install only while their feature is on. One
 *       that is off at startup installs as soon as the user switches it on ({@link #refresh}),
 *       with no restart. A feature that is never used costs nothing.</li>
 * </ol>
 */
public final class HookLoader {

    private static final String DIR = "eclipse2";
    private static final String STATE_FILE = "hook_guard.txt";
    private static final String INFLIGHT_FILE = "hook_inflight.txt";

    /** Hooks that always install, even in safe mode: without them the user can't reach settings. */
    private static final Set<String> CORE = Set.of(
            "SettingsBridge", "MenuEntry", "CrashReporter", "UpdateCheck", "UIHookManager", "EclipseMenu");

    private static volatile HookGuardPolicy policy = new HookGuardPolicy();
    private static volatile File dir;
    private static volatile boolean initialized;
    /** Monotonic ms; System.nanoTime works in Instagram's process and on the JVM (tests, hook-verify). */
    private static long nowMs() { return System.nanoTime() / 1_000_000L; }

    private static final long processStart = nowMs();
    private static final Map<String, Long> timings = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final List<Pending> pending = new CopyOnWriteArrayList<>();

    private static final class Pending {
        final String name;
        final BooleanSupplier enabled;
        final Runnable install;
        volatile boolean done;

        Pending(String name, BooleanSupplier enabled, Runnable install) {
            this.name = name;
            this.enabled = enabled;
            this.install = install;
        }
    }

    private HookLoader() { }

    /** Call once per process before the first install. {@code buildKey}: IG versionCode + module build. */
    public static synchronized void init(Context context, String buildKey) {
        if (initialized || context == null) return;
        try {
            File d = new File(context.getFilesDir(), DIR);
            if (!d.isDirectory() && !d.mkdirs()) return;
            dir = d;
            HookGuardPolicy p = HookGuardPolicy.parse(read(new File(d, STATE_FILE)));
            String inflight = read(new File(d, INFLIGHT_FILE)).trim();
            if (!inflight.isEmpty()) {
                // A kill is not a crash: swiping Instagram away, "Restart Instagram" from the
                // companion or the system freeing memory during a long cold install used to give
                // that hook a strike, and two of those quarantined it (StoryDownloadHook on 457).
                String exit = lastExitReason(context);
                if (exit == null || HookGuardPolicy.isCrashExit(exit)) p.beginInstall(inflight); // replayed into onProcessStart below
                else ModuleLog.line("(InstaEclipse | HookLoader): previous process ended (" + exit
                        + ") while installing " + inflight + "; not counted as a crash");
            }
            p.onProcessStart(buildKey);
            policy = p;
            write(new File(d, INFLIGHT_FILE), "");
            persist();
            initialized = true;
            if (p.isSafeMode()) ModuleLog.line("(InstaEclipse | HookLoader): safe mode is on, only core hooks install");
            for (String q : p.describe()) ModuleLog.line("(InstaEclipse | HookLoader): " + q);
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                policy.onSurvivedEarlyWindow();
                persist();
            }, HookGuardPolicy.EARLY_WINDOW_MS);
        } catch (Throwable t) {
            ModuleLog.line("(InstaEclipse | HookLoader): init failed: " + t);
        }
    }

    /** Why this package's previous process ended (API 30+), e.g. "crash-native" or "user"; null if unknown. */
    private static String lastExitReason(Context context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return null;
        try {
            android.app.ActivityManager am = context.getSystemService(android.app.ActivityManager.class);
            List<android.app.ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(context.getPackageName(), 0, 1);
            if (list == null || list.isEmpty()) return null;
            return HookGuardPolicy.exitName(list.get(0).getReason());
        } catch (Throwable t) {
            return null;
        }
    }

    /** Install {@code install} as hook {@code name}. Never throws. */
    public static void run(String name, Runnable install) {
        boolean core = CORE.contains(HookGuardPolicy.baseName(name));
        if (policy.shouldSkip(name, core)) {
            DiagnosticTracker.skipped(name, policy.skipReason(name));
            ModuleLog.line("(InstaEclipse | HookLoader): skipped " + name + " (" + policy.skipReason(name) + ")");
            return;
        }
        DiagnosticTracker.pending(name);
        markInFlight(name);
        long t0 = nowMs();
        try {
            install.run();
            long took = nowMs() - t0;
            timings.put(name, took);
            DiagnosticTracker.pass(name, "installed in " + took + " ms");
        } catch (Throwable t) {
            DiagnosticTracker.fail(name, t);
            ModuleLog.line("(InstaEclipse | Install): ❌ " + name + ": " + t);
        } finally {
            clearInFlight(name);
        }
    }

    /**
     * Install {@code install} now if {@code enabled} is true. Otherwise install it the first time
     * {@link #refresh} sees {@code enabled} turn true. The hook body must still check its flag on
     * each call, because a hook stays installed after the feature is switched off again.
     */
    public static void onDemand(String name, BooleanSupplier enabled, Runnable install) {
        Pending p = new Pending(name, enabled, install);
        if (safeGet(enabled)) {
            p.done = true;
            run(name, install);
        } else {
            DiagnosticTracker.skipped(name, "off: installs when switched on");
            pending.add(p);
        }
    }

    /** Settings changed: install every on-demand hook whose feature is now on. */
    public static void refresh() {
        for (Pending p : pending) {
            if (p.done || !safeGet(p.enabled)) continue;
            synchronized (p) {
                if (p.done) continue;
                p.done = true;
            }
            run(p.name, p.install);
        }
    }

    /** From the crash reporter: blame a mods class (if any) and update safe-mode counting. */
    public static void onCrash(Throwable error) {
        try {
            List<String> classes = new ArrayList<>();
            for (Throwable t = error; t != null && classes.size() < 400; t = t.getCause()) {
                for (StackTraceElement e : t.getStackTrace()) classes.add(e.getClassName());
                if (t.getCause() == t) break;
            }
            String blamed = policy.onCrash(classes, nowMs() - processStart);
            if (blamed != null) ModuleLog.line("(InstaEclipse | HookLoader): crash blamed on " + blamed);
            persist();
        } catch (Throwable ignored) { }
    }

    public static boolean isSafeMode() { return policy.isSafeMode(); }

    public static Map<String, String> quarantined() { return policy.quarantined(); }

    public static void resetQuarantine() { policy.resetQuarantine(); persist(); }

    public static void exitSafeMode() { policy.exitSafeMode(); persist(); }

    /** Slowest installs first, for the diagnostic report. */
    public static List<String> slowest(int limit) {
        List<Map.Entry<String, Long>> list;
        synchronized (timings) { list = new ArrayList<>(timings.entrySet()); }
        list.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size() && i < limit; i++) out.add(list.get(i).getKey() + " " + list.get(i).getValue() + " ms");
        return out;
    }

    public static long totalInstallMs() {
        long sum = 0;
        synchronized (timings) { for (long v : timings.values()) sum += v; }
        return sum;
    }

    private static boolean safeGet(BooleanSupplier s) {
        try { return s.getAsBoolean(); } catch (Throwable t) { return false; }
    }

    private static void markInFlight(String name) {
        policy.beginInstall(name);
        File d = dir;
        if (d != null) write(new File(d, INFLIGHT_FILE), name);
    }

    private static void clearInFlight(String name) {
        policy.endInstall(name);
        File d = dir;
        if (d != null) write(new File(d, INFLIGHT_FILE), "");
    }

    private static void persist() {
        File d = dir;
        if (d != null) write(new File(d, STATE_FILE), policy.serialize());
    }

    private static String read(File f) {
        if (!f.isFile()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(f.length(), 256 * 1024)];
            int n = in.read(buf);
            return n <= 0 ? "" : new String(buf, 0, n, StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        }
    }

    private static void write(File f, String text) {
        try (FileOutputStream out = new FileOutputStream(f, false)) {
            // No fsync: a crashed process doesn't lose page-cache writes, and fsync per hook
            // would cost seconds on slow storage.
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) { }
    }
}

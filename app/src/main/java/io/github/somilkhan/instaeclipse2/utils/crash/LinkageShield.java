package io.github.somilkhan.instaeclipse2.utils.crash;

import android.os.Looper;
import android.os.SystemClock;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;


public final class LinkageShield {
    /** Contained errors allowed per window before the shield disarms for this process. */
    private static final int MAX_SWALLOWS = 40;
    private static final long WINDOW_MS = 120_000;
    /** Nested re-entered loops per thread; beyond this the unwind is allowed to proceed. */
    private static final int MAX_DEPTH = 25;
    /** Cap the stack excerpt written to the log: reports carry the full trace. */
    private static final int STACK_EXCERPT = 1600;

    private static final AtomicBoolean INSTALLED = new AtomicBoolean();
    private static final AtomicInteger SWALLOWS = new AtomicInteger();
    private static volatile long windowStart;
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private LinkageShield() {}

    /** Call once per process, as early as possible (next to {@link CrashReporter#install}). */
    public static void install() {
        if (!INSTALLED.compareAndSet(false, true)) return;
        try {
            XposedBridge.hookAllMethods(Looper.class, "loop", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    Throwable t = param.getThrowable();
                    if (!(t instanceof LinkageError) || !armed()) return;
                    swallow(Thread.currentThread(), t, "looper");
                    param.setResult(null); // the loop() call itself now returns normally
                    reenterLoop();
                }
            });
        } catch (Throwable t) {
            ModuleLog.line("(IE|Shield) looper install failed: " + t);
        }
        try {

            XposedBridge.hookAllMethods(Thread.class, "dispatchUncaughtException", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args.length == 0 || !(p.args[0] instanceof LinkageError) || !armed()) return;
                    swallow(Thread.currentThread(), (Throwable) p.args[0], "uncaught");
                    p.setResult(null); // the default handler that kills the process never runs
                    reenterLoop();
                }
            });
        } catch (Throwable t) {
            ModuleLog.line("(IE|Shield) uncaught install failed: " + t);
        }
        ModuleLog.line("(IE|Shield) installed: linkage errors on loopers and worker threads are contained");
    }

    private static void reenterLoop() {
        try {
            if (Looper.myLooper() == null) return;
        } catch (Throwable ignored) {
            return;
        }
        int[] depth = DEPTH.get();
        if (depth[0] >= MAX_DEPTH) {
            ModuleLog.line("(IE|Shield) loop re-enter depth " + depth[0]
                    + " reached; letting this thread unwind");
            return;
        }
        depth[0]++;
        try {
            Looper.loop(); // a fresh call, so it runs under the loop hook above as well
        } finally {
            depth[0]--;
        }
    }

    /** True while the swallow budget for the current window is not used up. */
    private static boolean armed() {
        long now = SystemClock.elapsedRealtime();
        long start = windowStart;
        if (start == 0 || now - start >= WINDOW_MS) {
            windowStart = now;
            SWALLOWS.set(0);
        }
        return SWALLOWS.get() < MAX_SWALLOWS;
    }

    private static void swallow(Thread thread, Throwable t, String via) {
        int n = SWALLOWS.incrementAndGet();
        String stack = android.util.Log.getStackTraceString(t);
        if (stack.length() > STACK_EXCERPT) stack = stack.substring(0, STACK_EXCERPT) + "\n…";
        ModuleLog.line("(IE|Shield) contained linkage error #" + n + " (" + via + ") on "
                + (thread == null ? "?" : thread.getName()) + ": " + t + "\n" + stack);
        Thread reporter = new Thread(() -> {
            try {
                CrashReporter.onUncaught(thread, t);
            } catch (Throwable ignored) {
            }
        }, "Eclipse2-LinkageReport");
        reporter.setDaemon(true);
        reporter.start();
    }
}

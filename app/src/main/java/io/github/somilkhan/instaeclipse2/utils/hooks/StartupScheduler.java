package io.github.somilkhan.instaeclipse2.utils.hooks;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Cold-launch prefetch for the startup hook sweep. Several workers each walk the same install
 * sequence in "resolve-only" mode, executing only their own share of the DexKit steps. Resolve-only
 * means no hook is applied and no status/log is written ({@link #resolveOnly()}); the lookups still
 * land in DexKitCache and in the hooks' own memo fields. The real sweep then applies every hook on
 * the startup thread against warm lookups.
 */
public final class StartupScheduler {
    private static final ThreadLocal<Set<String>> TARGETS = new ThreadLocal<>();

    private StartupScheduler() { }

    /** True on a prefetch worker: do not hook, do not report, do not touch process state. */
    public static boolean resolveOnly() { return TARGETS.get() != null; }

    /** True when this prefetch worker owns step {@code name} (a "Hook" name also matches "Hook.part"). */
    public static boolean wants(String name) {
        Set<String> t = TARGETS.get();
        if (t == null) return true;
        if (t.contains(name)) return true;
        for (String s : t) if (s.startsWith(name + ".")) return true;
        return false;
    }

    /** Runs {@code body} on this thread in resolve-only mode for {@code steps}. */
    public static void asResolveOnly(Set<String> steps, Runnable body) {
        TARGETS.set(steps);
        try { body.run(); } finally { TARGETS.remove(); }
    }

    /** Round-robin split into at most {@code workers} non-empty chunks, order kept within a chunk. */
    public static List<Set<String>> partition(List<String> steps, int workers) {
        int n = Math.max(1, Math.min(workers, steps.size()));
        List<Set<String>> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(new LinkedHashSet<>());
        for (int i = 0; i < steps.size(); i++) out.get(i % n).add(steps.get(i));
        return out;
    }

    /**
     * Runs every chunk through {@code worker}: the last on the calling thread, the others on new
     * daemon threads. Returns when all are done or {@code timeoutMs} passed, whichever is first; a
     * late worker only finishes filling caches. A throwing worker never affects the others.
     * @return true when every chunk finished in time
     */
    public static boolean runParallel(List<Set<String>> chunks, Consumer<Set<String>> worker, long timeoutMs) {
        if (chunks.isEmpty()) return true;
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < chunks.size() - 1; i++) {
            Set<String> chunk = chunks.get(i);
            Thread t = new Thread(() -> safe(worker, chunk), "InstaEclipse-Resolve-" + i);
            t.setDaemon(true);
            t.start();
            threads.add(t);
        }
        safe(worker, chunks.get(chunks.size() - 1));
        boolean all = true;
        for (Thread t : threads) {
            try {
                t.join(Math.max(1, (deadline - System.nanoTime()) / 1_000_000L));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
            if (t.isAlive()) all = false;
        }
        return all;
    }

    private static void safe(Consumer<Set<String>> worker, Set<String> chunk) {
        try { worker.accept(chunk); } catch (Throwable ignored) { }
    }
}

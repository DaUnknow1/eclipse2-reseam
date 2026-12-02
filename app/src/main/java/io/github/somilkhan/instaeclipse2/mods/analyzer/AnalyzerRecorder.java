package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.app.Application;
import android.content.Context;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Owns the Analyzer store and its single background thread. Every write is a local SQLite write in
 * Instagram's private files dir; nothing is sent anywhere.
 */
public final class AnalyzerRecorder {
    private AnalyzerRecorder() {}

    static final String TAG = "(IE|Analyzer) ";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ie-analyzer");
        t.setDaemon(true);
        return t;
    });
    private static volatile AnalyzerStore store;

    static void io(Runnable r) {
        IO.execute(() -> {
            try { r.run(); } catch (Throwable t) { ModuleLog.line(TAG + "⚠️ " + t); }
        });
    }

    /** The store (opened on first use; call from {@link #io} only). Null before Instagram has a context. */
    static AnalyzerStore store() {
        AnalyzerStore s = store;
        if (s != null) return s;
        synchronized (AnalyzerRecorder.class) {
            if (store != null) return store;
            Context c = appContext();
            if (c == null) return null;
            store = new AnalyzerStore(new File(new File(c.getFilesDir(), "eclipse"), "analyzer"));
            return store;
        }
    }

    static Context appContext() {
        try {
            Object a = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
            return a instanceof Application ? (Application) a : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Stores one snapshot of your own list {@code kind} and hands the result to {@code done} (IO thread). */
    static void snapshot(String self, String kind, Map<String, String[]> rows, boolean complete, String source,
                         Consumer<AnalyzerDiff.Result> done) {
        AnalyzerSettings s = AnalyzerSettings.fromCatalog();
        if (!s.enabled || self == null || kind == null) return;
        Map<String, AnalyzerDiff.Account> snap = AnalyzerDiff.fromRows(rows);
        if (snap.isEmpty()) return;
        io(() -> {
            AnalyzerStore st = store();
            if (st == null) return;
            long now = System.currentTimeMillis();
            AnalyzerDiff.Result r = st.applySnapshot(self, kind, snap, complete, source, s, now);
            st.prune(s.eventCutoff(now));
            ModuleLog.line(TAG + kind + " " + source + ": " + snap.size() + (complete ? " (complete)" : " (partial)")
                    + " +" + r.gained + " -" + r.lost + " ~" + r.renamed + (r.first ? " first" : ""));
            if (done != null) done.accept(r);
        });
    }

    /** analyzer_own_actions: logs your own follow / unfollow / remove-follower tap. */
    static void ownAction(String type, String userId) {
        AnalyzerSettings s = AnalyzerSettings.fromCatalog();
        if (!s.enabled || !s.ownActions || type == null || userId == null) return;
        io(() -> {
            AnalyzerStore st = store();
            if (st == null) return;
            String self = st.get("last_self");
            if (self == null) return; // no own list opened yet on this device: account unknown
            String username = null;
            for (String kind : new String[]{AnalyzerDiff.FOLLOWING, AnalyzerDiff.FOLLOWERS}) {
                AnalyzerDiff.Account a = st.baseline(self, kind).accounts.get(userId);
                if (a != null) { username = a.username; break; }
            }
            st.logOwnAction(self, type, userId, username, System.currentTimeMillis());
        });
    }
}

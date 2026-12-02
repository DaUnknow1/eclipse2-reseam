package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.ipc.CompanionBridge;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * "Extract all resolved names" / "Extract name list" (Security menu, developer tools): reads the
 * DexKit cache of this Instagram build and hands the JSON to the companion's save dialog
 * (JsonExportActivity), like the experiment export does.
 */
public final class ResolvedNamesExport {
    private ResolvedNamesExport() {}

    /** @param full true: every lookup with descriptors and a live check; false: the name list. */
    public static void export(Context context, boolean full) {
        Activity a = LockGate.activity(context);
        if (a == null) return;
        try {
            SharedPreferences prefs = a.getSharedPreferences("eclipse2_dexkit_cache", Context.MODE_PRIVATE);
            String version = prefs.getString("_v", "");
            List<ResolvedNames.Row> rows = ResolvedNames.parse(prefs.getAll());
            if (rows.isEmpty()) {
                IeToast.makeText(a, BiometricAuth.s(a, R.string.security_extract_empty,
                        "No resolved names yet: restart Instagram once so Eclipse can resolve them"), Toast.LENGTH_LONG).show();
                return;
            }
            ClassLoader cl = a.getClassLoader();
            String json = full
                    ? ResolvedNames.fullJson(version, rows, r -> resolves(r, cl))
                    : ResolvedNames.nameListJson(version, rows);
            String tag = version.replaceAll("[^0-9A-Za-z]+", "_");
            Intent i = new Intent();
            i.setComponent(new ComponentName("io.github.somilkhan.instaeclipse2",
                    "io.github.somilkhan.instaeclipse2.mods.devops.config.JsonExportActivity"));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("json_content", json);
            i.putExtra("file_name", (full ? "eclipse2_resolved_names_" : "eclipse2_name_list_") + tag + ".json");
            if (!CompanionBridge.launchActivity(a, i)) throw new IllegalStateException("companion not reachable");
            ModuleLog.line("(IE|ResolvedNames) exported " + rows.size() + " lookups (" + (full ? "full" : "names") + ")");
        } catch (Throwable t) {
            ModuleLog.line("(IE|ResolvedNames) ❌ export failed: " + t);
            IeToast.makeText(a, BiometricAuth.s(a, R.string.security_extract_failed, "Export failed") + ": " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static boolean resolves(ResolvedNames.Row r, ClassLoader cl) {
        try {
            if (r.member == null) {
                if (!ResolvedNames.looksLikeClass(r.owner)) return false;
                Class.forName(r.owner, false, cl);
                return true;
            }
            Method m = DexKitCache.loadMethod(r.key, cl);
            if (m != null) return true;
            // Multi-method entries ("key_0", ...) are stored under the list key.
            Class<?> c = Class.forName(r.owner, false, cl);
            for (Method x : c.getDeclaredMethods()) if (x.getName().equals(r.member)) return true;
            return false;
        } catch (Throwable t) {
            return false;
        }
    }
}

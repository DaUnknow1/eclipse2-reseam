package io.github.somilkhan.instaeclipse2.mods.alerts;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.mods.ghost.HiddenInboxFilter;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.ghost.CurrentConversation;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * unlimited_pinned_chats: chats pinned with Eclipse sort to the top of the inbox, in any number.
 * Hooks the inbox builder of DirectThreadStoreImpl (457: classes2 DirectThreadStoreImpl.A0e(List)
 * ArrayList, found by its "getSortedCopyOfThreadSummaries" log string) and reorders the result
 * locally. Nothing is pinned on Instagram's servers.
 */
final class PinnedInboxSort {
    static final String STATUS = "PinnedChats";
    static final String KEY = "unlimited_pinned_chats";
    private static final String ANCHOR = "DirectThreadStoreImpl.getSortedCopyOfThreadSummaries";
    private static final String CACHE = "Alerts_pinned_inbox_v1";
    private static volatile boolean observed, unknownRow;

    private PinnedInboxSort() {}

    static void install(DexKitBridge bridge, ClassLoader loader) {
        List<Method> methods = DexKitCache.isCacheValid() ? DexKitCache.loadMethods(CACHE, loader) : null;
        if (methods == null || methods.isEmpty()) {
            methods = new ArrayList<>();
            try {
                for (MethodData data : Dex.kit().findMethod(FindMethod.create()
                        .matcher(MethodMatcher.create().usingStrings(ANCHOR)))) {
                    Method m = data.getMethodInstance(loader);
                    if (valid(m)) methods.add(m);
                }
                if (!methods.isEmpty()) DexKitCache.saveMethods(CACHE, methods);
            } catch (Throwable t) { ModuleLog.line("(IE|Pins) inbox discovery failed"); }
        }
        int hooked = 0;
        for (Method method : methods) {
            try {
                XposedBridge.hookMethod(method, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam param) {
                        if (param.hasThrowable() || !FeatureCatalog.on(KEY)) return;
                        if (!(param.getResult() instanceof List<?> list) || list.size() < 2) return;
                        try {
                            String account = CurrentConversation.accountIdOf(param.thisObject);
                            List<String> pins = AlertsStore.pins(account);
                            if (pins.isEmpty()) return;
                            @SuppressWarnings("unchecked") List<Object> rows = (List<Object>) list;
                            List<Object> sorted = PinnedOrder.reorder(rows, pins, row -> {
                                String id = HiddenInboxFilter.threadIdOfRow(row);
                                if (id == null && !unknownRow) { unknownRow = true; ModuleLog.line("(IE|Pins) row id unresolved; row kept in place"); }
                                return id;
                            });
                            if (sorted == rows) return;
                            Object out = asReturnType(sorted, method.getReturnType());
                            if (out == null) return;
                            param.setResult(out);
                            if (!observed) {
                                observed = true;
                                FeatureStatusTracker.setRuntimeObserved(STATUS);
                                ModuleLog.line("(IE|Pins) pinned chats sorted to top");
                            }
                        } catch (Throwable t) { ModuleLog.line("(IE|Pins) sort skipped: " + t.getClass().getSimpleName()); }
                    }
                });
                hooked++;
            } catch (Throwable ignored) {}
        }
        if (hooked > 0) FeatureStatusTracker.setHooked("PinnedChats");
        else FeatureStatusTracker.setBroken(STATUS, "inbox builder not found");
    }

    private static Object asReturnType(List<Object> sorted, Class<?> type) {
        if (type.isAssignableFrom(ArrayList.class)) return new ArrayList<>(sorted);
        return null;
    }

    private static boolean valid(Method m) {
        if (m == null || Modifier.isStatic(m.getModifiers())) return false;
        Class<?> r = m.getReturnType();
        return r == List.class || r == ArrayList.class || r == Collection.class || r == Iterable.class;
    }

    /** Rebuild the inbox locally after a pin change. */
    static void refresh(String account) {
        try { io.github.somilkhan.instaeclipse2.mods.ghost.HideChatsHook.refreshAccount(account); } catch (Throwable ignored) {}
    }
}

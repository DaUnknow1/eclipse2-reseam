package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.os.Parcelable;
import android.view.View;
import android.view.ViewGroup;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * foldable_keep_place: Instagram handles size changes itself (configChanges includes screenSize),
 * so folding / unfolding re-lays out the open screen in place, and lists can jump to the top or
 * lose the item you were on. Just before a fold change reaches the activity, this saves the
 * scroll state of every visible list (RecyclerView's own saved state) and the page of every
 * visible pager (ViewPager2 current item), and hands them back right after, before the new layout
 * pass runs. The androidx methods used keep their public names in Instagram's build.
 */
final class KeepPlace {
    private KeepPlace() {}

    private static final class Saved {
        final Map<View, Parcelable> lists = new WeakHashMap<>();
        final Map<View, Integer> pages = new WeakHashMap<>();
    }

    private static final Map<Activity, Saved> SAVED = new WeakHashMap<>();

    static synchronized void capture(Activity a) {
        if (a.getWindow() == null) return;
        Saved s = new Saved();
        List<View> lists = new ArrayList<>(), pagers = new ArrayList<>();
        collect(a.getWindow().getDecorView(), lists, pagers, 0);
        for (View v : lists) {
            Parcelable p = save(v);
            if (p != null) s.lists.put(v, p);
        }
        for (View v : pagers) {
            try {
                s.pages.put(v, (Integer) v.getClass().getMethod("getCurrentItem").invoke(v));
            } catch (Throwable ignored) {}
        }
        if (!s.lists.isEmpty() || !s.pages.isEmpty()) SAVED.put(a, s);
    }

    static synchronized void restore(Activity a) {
        Saved s = SAVED.remove(a);
        if (s == null) return;
        for (Map.Entry<View, Integer> e : new ArrayList<>(s.pages.entrySet())) {
            View v = e.getKey();
            if (v == null) continue;
            try {
                int now = (Integer) v.getClass().getMethod("getCurrentItem").invoke(v);
                if (now != e.getValue()) v.getClass().getMethod("setCurrentItem", int.class, boolean.class).invoke(v, e.getValue(), false);
            } catch (Throwable ignored) {}
        }
        for (Map.Entry<View, Parcelable> e : new ArrayList<>(s.lists.entrySet())) {
            View v = e.getKey();
            if (v == null || !v.isAttachedToWindow()) continue;
            Method m = method(v.getClass(), "onRestoreInstanceState", Parcelable.class);
            if (m == null) continue;
            try {
                m.invoke(v, e.getValue());
                v.requestLayout();
            } catch (Throwable ignored) {}
        }
    }

    private static Parcelable save(View v) {
        Method m = method(v.getClass(), "onSaveInstanceState");
        if (m == null) return null;
        try {
            return (Parcelable) m.invoke(v);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method method(Class<?> c, String name, Class<?>... args) {
        for (Class<?> k = c; k != null && k != View.class; k = k.getSuperclass()) {
            if (!k.getName().endsWith("RecyclerView")) continue;
            try {
                Method m = k.getDeclaredMethod(name, args);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {}
        }
        return null;
    }

    static boolean isA(View v, String suffix) {
        for (Class<?> k = v.getClass(); k != null && k != View.class; k = k.getSuperclass()) {
            if (k.getName().endsWith(suffix)) return true;
        }
        return false;
    }

    private static void collect(View v, List<View> lists, List<View> pagers, int depth) {
        if (depth > 40 || v.getVisibility() != View.VISIBLE) return;
        if (isA(v, "ViewPager2")) pagers.add(v);
        else if (isA(v, "RecyclerView")) {
            // ViewPager2's internal RecyclerView is restored through the pager's item
            if (!(v.getParent() instanceof View && isA((View) v.getParent(), "ViewPager2"))) lists.add(v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), lists, pagers, depth + 1);
        }
    }
}

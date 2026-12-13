package io.github.somilkhan.instaeclipse2.mods.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

import io.github.somilkhan.instaeclipse2.xposedcompat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.xposedcompat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitQueryCache;
import io.github.somilkhan.instaeclipse2.utils.core.SafeReflect;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Story tray (#283): a smaller tray, so more stories fit in a row, and a custom color for the ring
 * around unseen stories.
 *
 * <p>Size: the tray (com.instagram.android:id/reels_tray_container) holds the horizontal list of
 * stories. That list is scaled from its top left and widened by the same factor, so it still spans
 * the screen and shows more items; the container's height shrinks to match, so the feed moves up.
 * Android maps touches through the scale, so taps land on the right story.
 *
 * <p>Ring color: every story ring gradient is built by GradientSpinner's static
 * (GradientSpinner, float[], float[], float[], int[] colors, int, int) -> LinearGradient; the colors
 * are swapped there. Close Friends' green ring is left alone, so it keeps its meaning.
 */
public final class StoryTrayHook {

    private static final String SPINNER = "com.instagram.ui.widget.gradientspinner.GradientSpinner";
    private static final String TAG = "(IE|StoryTray) ";
    /** Precompiled colour shape for {@link #parseColors}; {@code String.matches} recompiles per call. */
    private static final Pattern COLOR_VALUE = Pattern.compile("#?[0-9A-Fa-f]{6}");
    /** Tag on the tray list: its height before scaling. */
    private static final int ORIGINAL_HEIGHT_TAG = 0x7e1e0283;

    private static int trayId;
    private static final Set<View> watched = Collections.newSetFromMap(new WeakHashMap<>());
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Set<View> pending = Collections.newSetFromMap(new WeakHashMap<>());

    private StoryTrayHook() {}

    public static void install(ClassLoader cl) {
        try {
            Class<?> spinner = cl.loadClass(SPINNER);
            int hooked = 0;
            for (Method m : io.github.somilkhan.instaeclipse2.utils.core.SafeReflect.methods(spinner)) {
                if (m.getReturnType() != android.graphics.LinearGradient.class) continue;
                int colorsArg = -1;
                Class<?>[] p = m.getParameterTypes();
                for (int i = 0; i < p.length; i++) if (p[i] == int[].class) colorsArg = i;
                if (colorsArg < 0) continue;
                final int arg = colorsArg;
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                        int[] custom = parseColors(FeatureFlags.storyRingColor);
                        if (custom == null || !(param.args[arg] instanceof int[] colors) || colors.length == 0) return;
                        if (isCloseFriends(colors)) return;
                        param.args[arg] = spread(custom, colors.length);
                    }
                });
                hooked++;
            }
            ModuleLog.line(TAG + "ring gradient hooks=" + hooked);
            if (hooked > 0) FeatureStatusTracker.setHooked("StoryRingColor");
            else ModuleLog.line(TAG + "❌ ring gradient factory not found");
            // NOTE (457): home-tray rings are drawn on the Compose path — neither this legacy
            // factory nor Segment(int,float,float,int) is invoked for them (verified on device
            // with call probes: 0 hits across cold starts). The Compose brush factories that
            // build their gradients are hooked in installCompose below; this legacy swap still
            // applies to surfaces using the View GradientSpinner.
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ ring: " + t);
        }
    }

    /**
     * Full install entry: the legacy swap above, then the Compose brush factories, which
     * need a DexKit bridge to be found by shape. {@code Module} calls this overload.
     */
    public static void install(DexKitBridge bridge, ClassLoader cl) {
        install(cl);
        if (bridge != null) installCompose(bridge, cl);
    }

    // ---- ring color on the Compose path ----
    //
    // On 457 the story rings that the legacy View factory never sees are built as Compose
    // brushes: a static factory takes (color list, stop list, ...) and answers a
    // LinearGradient or SweepGradient shader, converting each packed Compose color in the
    // list to ARGB on the way. The color elements are one of three shapes: boxed Long
    // (packed Compose color, ARGB in the high 32 bits), boxed Integer (ARGB), or a small
    // wrapper value class holding one packed long. The factory identity is the identifier:
    // hookComposeFactory only hooks when the structural descriptor matches exactly one
    // static method, so the stops values are not compared against anything (the home-tray
    // stops differ from the default ring spec's stops, which left the old gate inert).
    // Replacement preserves the colour count and element shape and leaves the stops
    // argument untouched. When the factory shape is not found exactly once, an element
    // shape is not understood, or the colours are Close Friends greens, the call is left
    // untouched: this path stays inert and the legacy swap above still runs.

    private static volatile boolean composeFailureLogged;
    private static volatile boolean composeReplacementLogged;

    private static void installCompose(DexKitBridge bridge, ClassLoader cl) {
        try {
            int attached = 0;
            StringBuilder found = new StringBuilder();
            attached += hookComposeFactory(bridge, cl,
                    new String[]{"java.util.List", "java.util.List", "int", "long", "long"},
                    android.graphics.LinearGradient.class, "linear", found);
            attached += hookComposeFactory(bridge, cl,
                    new String[]{"java.util.List", "java.util.List", "long"},
                    android.graphics.SweepGradient.class, "sweep", found);
            if (attached > 0) {
                FeatureStatusTracker.setHooked("StoryRingColor");
                ModuleLog.line(TAG + "compose ring brush hooks=" + attached + " (" + found + ")");
            } else {
                ModuleLog.line(TAG + "compose ring brush factory not found, Compose rings unchanged");
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "compose ring: " + t);
        }
    }

    /** Hooks the one static (colors, stops, ...) factory of the given shape; inert unless exactly one matches. */
    private static int hookComposeFactory(DexKitBridge bridge, ClassLoader cl, String[] paramTypes,
                                          Class<?> returnType, String label, StringBuilder found) {
        Method candidate = null;
        int matches = 0;
        for (MethodData md : DexKitQueryCache.findMethod(bridge, FindMethod.create().matcher(MethodMatcher.create()
                .paramTypes(paramTypes).returnType(returnType.getName())))) {
            try {
                Method m = md.getMethodInstance(cl);
                if (!Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length != paramTypes.length || m.getReturnType() != returnType) continue;
                candidate = m;
                matches++;
            } catch (Throwable ignored) {
            }
        }
        if (matches != 1 || candidate == null) return 0;
        XposedBridge.hookMethod(candidate, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                try {
                    applyComposeColors(param);
                } catch (Throwable t) {
                    if (!composeFailureLogged) {
                        composeFailureLogged = true;
                        ModuleLog.line(TAG + "compose ring brush skipped: " + t);
                    }
                }
            }
        });
        if (found.length() > 0) found.append(", ");
        found.append(candidate.getDeclaringClass().getSimpleName()).append('.')
                .append(candidate.getName()).append(' ').append(label);
        return 1;
    }

    /**
     * Swaps the colour list of a brush factory call for the user's colours, rebuilt in the
     * same element shape and count Instagram passed in, using the same spread mapping as
     * the legacy swap (custom colours spread over every original colour position). The
     * stops argument is passed through untouched. Calls with no custom colours, an unknown
     * colour-element shape, or Close Friends greens are left as they were.
     */
    private static void applyComposeColors(XC_MethodHook.MethodHookParam param) {
        int[] custom = parseColors(FeatureFlags.storyRingColor);
        if (custom == null || param.args.length < 2) return;
        if (!(param.args[0] instanceof List<?> colors) || colors.isEmpty()) return;
        // Stops sanity only: a present stops argument must be a non-empty list. Its values
        // and size are not compared — the factory identity already identifies the call, and
        // the replacement preserves the colour count/shape, so the stops stay as passed.
        if (param.args[1] != null
                && !(param.args[1] instanceof List<?> stops && !stops.isEmpty())) return;
        int[] original = toArgbColors(colors);
        if (original == null || isCloseFriends(original)) return;
        List<Object> replaced = recoloredElements(colors.get(0), spread(custom, colors.size()));
        if (replaced == null) return;
        param.args[0] = replaced;
        if (!composeReplacementLogged) {
            composeReplacementLogged = true;
            ModuleLog.line(TAG + "compose ring brush colours replaced count=" + replaced.size());
        }
    }

    /** ARGB per element, or null when an element is not a boxed/wrapped packed color understood here. */
    private static int[] toArgbColors(List<?> colors) {
        int[] out = new int[colors.size()];
        for (int i = 0; i < colors.size(); i++) {
            Integer argb = toArgbColor(colors.get(i));
            if (argb == null) return null;
            out[i] = argb;
        }
        return out;
    }

    private static Integer toArgbColor(Object element) {
        if (element instanceof Integer n) return n;
        Long packed = packedColor(element);
        // Packed Compose colors carry ARGB in the high 32 bits; a non-zero low half is a
        // colour space this hook does not read, so the call stays untouched.
        if (packed == null || (packed & 0xFFFF_FFFFL) != 0) return null;
        return (int) (packed >>> 32);
    }

    /** The packed long of a Long element or a wrapper's long field, or null for other shapes. */
    private static Long packedColor(Object element) {
        if (element instanceof Long n) return n;
        if (element == null || element instanceof Number) return null;
        for (Field f : SafeReflect.fields(element.getClass())) {
            if (f.getType() != long.class) continue;
            try {
                f.setAccessible(true);
                return f.getLong(element);
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    /** The user's shades boxed/wrapped exactly like the sample element, or null when that shape cannot be rebuilt. */
    private static List<Object> recoloredElements(Object sample, int[] shades) {
        List<Object> out = new ArrayList<>(shades.length);
        if (sample instanceof Integer) {
            for (int argb : shades) out.add(argb);
            return out;
        }
        if (sample instanceof Long) {
            for (int argb : shades) out.add(((long) argb) << 32);
            return out;
        }
        if (sample == null || sample instanceof Number) return null;
        try {
            Constructor<?> ctor = sample.getClass().getDeclaredConstructor(long.class);
            ctor.setAccessible(true);
            for (int argb : shades) out.add(ctor.newInstance(((long) argb) << 32));
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---- ring color ----

    /** "#RRGGBB", or 2 to 4 of them for a gradient; null for Instagram's own colors or invalid input. */
    public static int[] parseColors(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        String[] parts = value.split(",");
        if (parts.length > 4) return null;
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (!COLOR_VALUE.matcher(p).matches()) return null;
            out[i] = 0xFF000000 | Integer.parseInt(p.startsWith("#") ? p.substring(1) : p, 16);
        }
        return out;
    }

    /** {@code count} colors running through the custom colors in order. */
    static int[] spread(int[] custom, int count) {
        int[] out = new int[count];
        for (int i = 0; i < count; i++) {
            if (custom.length == 1 || count == 1) { out[i] = custom[0]; continue; }
            float pos = (float) i / (count - 1) * (custom.length - 1);
            int from = Math.min((int) pos, custom.length - 2);
            out[i] = blend(custom[from], custom[from + 1], pos - from);
        }
        return out;
    }

    private static int blend(int a, int b, float f) {
        int r = Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Per-thread HSV scratch for {@link #isCloseFriends}; the hook may run off the main thread. */
    private static final ThreadLocal<float[]> HSV_SCRATCH = ThreadLocal.withInitial(() -> new float[3]);

    /** Close Friends' ring: every color a clear green. */
    private static boolean isCloseFriends(int[] colors) {
        float[] hsv = HSV_SCRATCH.get();
        for (int c : colors) {
            Color.colorToHSV(c, hsv);
            if (hsv[0] < 80 || hsv[0] > 170 || hsv[1] < 0.3f) return false;
        }
        return true;
    }

    // ---- tray size ----

    /** Containers we have scaled (weak): lets the >=100 restore path skip the decor walk. */
    private static final Set<View> scaledContainers = Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Called on every main / modal resume (UIHookManager); keeps the tray sized while it lays out.
     * Cheap when inactive: at scale >= 100 with nothing scaled it returns without touching the
     * hierarchy (a full decor walk on thread screens starved their layout and rendered black).
     */
    public static void watchActivity(Activity a) {
        if (a == null) return;
        try {
            if (FeatureFlags.storyTrayScale >= 100 && scaledContainers.isEmpty()) return;
            if (trayId == 0) {
                @SuppressLint("DiscouragedApi")
                int id = a.getResources().getIdentifier("reels_tray_container", "id", a.getPackageName());
                trayId = id;
            }
            if (trayId == 0) return;
            View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
            if (decor == null) return;
            apply(decor);
            if (!watched.add(decor)) return;
            decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                if (FeatureFlags.storyTrayScale >= 100 && scaledContainers.isEmpty()) return;
                if (!pending.add(decor)) return;
                MAIN.postDelayed(() -> {
                    pending.remove(decor);
                    try {
                        apply(decor);
                    } catch (Throwable t) {
                        ModuleLog.line(TAG + "⚠️ " + t);
                    }
                }, 150);
            });
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ " + t);
        }
    }

    private static void apply(View decor) {
        // Single-id lookup instead of a full-tree walk on every resume/layout.
        View tray = trayId != 0 ? decor.findViewById(trayId) : null;
        if (tray instanceof ViewGroup g) {
            scale(g, FeatureFlags.storyTrayScale);
            return;
        }
        // Tray id changed / not in this window yet: restore anything we scaled before.
        for (View v : new ArrayList<>(scaledContainers)) {
            if (v instanceof ViewGroup g && g.getRootView() == decor) scale(g, FeatureFlags.storyTrayScale);
        }
    }

    /** Scales the tray's list to {@code percent} of its size; 100 puts Instagram's layout back. */
    private static void scale(ViewGroup container, int percent) {
        if (container.getChildCount() == 0) return;
        View list = container.getChildAt(0);
        Object saved = list.getTag(ORIGINAL_HEIGHT_TAG);
        if (percent >= 100 || percent < 30) {
            if (saved == null) return;
            list.setScaleX(1f);
            list.setScaleY(1f);
            ViewGroup.LayoutParams lp = list.getLayoutParams();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = (int) saved;
            list.setLayoutParams(lp);
            ViewGroup.LayoutParams clp = container.getLayoutParams();
            clp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            container.setLayoutParams(clp);
            list.setTag(ORIGINAL_HEIGHT_TAG, null);
            scaledContainers.remove(container);
            return;
        }
        int height = saved instanceof Integer h ? h : list.getHeight();
        int width = container.getWidth();
        if (height <= 0 || width <= 0) return;
        float s = percent / 100f;
        int wantWidth = Math.round(width / s), wantHeight = Math.round(height * s);
        ViewGroup.LayoutParams lp = list.getLayoutParams();
        ViewGroup.LayoutParams clp = container.getLayoutParams();
        if (saved != null && list.getScaleX() == s && lp.width == wantWidth && clp.height == wantHeight) return;
        list.setTag(ORIGINAL_HEIGHT_TAG, height);
        list.setPivotX(0f);
        list.setPivotY(0f);
        list.setScaleX(s);
        list.setScaleY(s);
        lp.width = wantWidth;
        lp.height = height;
        list.setLayoutParams(lp);
        clp.height = wantHeight;
        container.setLayoutParams(clp);
        container.setClipChildren(true);
        scaledContainers.add(container);
        FeatureStatusTracker.setHooked("StoryTraySize");
    }
}

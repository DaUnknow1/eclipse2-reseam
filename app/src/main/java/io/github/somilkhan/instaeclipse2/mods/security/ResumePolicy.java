package io.github.somilkhan.instaeclipse2.mods.security;

import java.util.Collection;
import java.util.TreeSet;

/**
 * When to offer "Resume Eclipse 2" after crashes (pure, unit-tested in ResumePolicyTest). HookLoader
 * puts the module in safe mode after repeated early crashes and quarantines single hooks that
 * crash; this decides whether the user is asked, once per distinct state, to resume them.
 */
public final class ResumePolicy {
    private ResumePolicy() {}

    public enum Kind { NONE, SAFE_MODE, PAUSED_HOOKS }

    /** Stable text for the current guard state ("" when nothing is paused). */
    public static String signature(boolean safeMode, Collection<String> quarantined) {
        TreeSet<String> q = new TreeSet<>();
        if (quarantined != null) q.addAll(quarantined);
        if (!safeMode && q.isEmpty()) return "";
        return (safeMode ? "safe" : "hooks") + "|" + String.join(",", q);
    }

    /**
     * @param enabled the {@code myinsta_resume} switch
     * @param seen    the signature the user last answered "Keep paused" to
     */
    public static Kind decide(boolean enabled, boolean safeMode, Collection<String> quarantined, String seen) {
        if (!enabled) return Kind.NONE;
        String sig = signature(safeMode, quarantined);
        if (sig.isEmpty() || sig.equals(seen)) return Kind.NONE;
        return safeMode ? Kind.SAFE_MODE : Kind.PAUSED_HOOKS;
    }
}

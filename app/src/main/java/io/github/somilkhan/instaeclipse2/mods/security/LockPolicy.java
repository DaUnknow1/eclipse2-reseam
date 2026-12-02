package io.github.somilkhan.instaeclipse2.mods.security;

/**
 * Pure decisions of the Security batch locks (no Android types, unit-tested in LockPolicyTest):
 * the re-lock grace period, which authenticators the system prompt may use, and when a lock is
 * required at all.
 */
public final class LockPolicy {
    private LockPolicy() {}

    /** BiometricManager.Authenticators values (copied as constants so this class stays pure). */
    public static final int BIOMETRIC_STRONG = 0x000F;
    public static final int BIOMETRIC_WEAK = 0x00FF;
    public static final int DEVICE_CREDENTIAL = 0x8000;

    /** Grace values offered in the menu, in seconds. */
    public static final int GRACE_MIN = 15, GRACE_MAX = 900, GRACE_STEP = 15, GRACE_DEFAULT = 30;

    /**
     * True when the app came back soon enough that it stays unlocked: {@code backgroundAt} and
     * {@code now} are monotonic ms ({@code SystemClock.elapsedRealtime}), {@code graceSec} the
     * allowed time away. A clock that went backwards (reboot: elapsedRealtime restarts) re-locks.
     */
    public static boolean withinGrace(long backgroundAt, long now, int graceSec) {
        if (graceSec <= 0 || backgroundAt <= 0) return false;
        long away = now - backgroundAt;
        return away >= 0 && away <= graceSec * 1000L;
    }

    /** Effective grace seconds: 0 when the switch is off, else the value clamped to the menu range. */
    public static int graceSeconds(boolean enabled, int seconds) {
        if (!enabled) return 0;
        return Math.max(GRACE_MIN, Math.min(GRACE_MAX, seconds));
    }

    /**
     * Authenticators for BiometricPrompt on API 30+: biometrics (weak, so face unlock counts), plus
     * the device PIN / pattern / password when {@code allowDeviceCredential}.
     */
    public static int authenticators(boolean allowDeviceCredential) {
        return allowDeviceCredential ? BIOMETRIC_WEAK | DEVICE_CREDENTIAL : BIOMETRIC_WEAK;
    }

    /**
     * API 30+ forbids a negative button when DEVICE_CREDENTIAL is allowed (the system shows its own
     * "Use PIN" action), and API 29 only knows setDeviceCredentialAllowed.
     */
    public static boolean needsNegativeButton(int sdk, boolean allowDeviceCredential) {
        return !allowDeviceCredential || sdk < 29;
    }

    /** Device credential through BiometricPrompt exists from API 29 (Q). */
    public static boolean deviceCredentialSupported(int sdk) { return sdk >= 29; }

    /** What a gate must do before opening a protected area. */
    public enum Gate { OPEN, PASSCODE, SYSTEM_ONLY, NO_SECRET }

    /**
     * @param areaOn        the area's protection switch
     * @param unlocked      the area was already unlocked in this foreground session
     * @param hasPasscode   an Eclipse passcode is set
     * @param systemAuth    biometrics or device credential can be used now
     */
    public static Gate gate(boolean areaOn, boolean unlocked, boolean hasPasscode, boolean systemAuth) {
        if (!areaOn || unlocked) return Gate.OPEN;
        if (hasPasscode) return Gate.PASSCODE;
        return systemAuth ? Gate.SYSTEM_ONLY : Gate.NO_SECRET;
    }

    /**
     * The companion has no Eclipse passcode (the hash stays inside Instagram), so its lock must
     * fall back to the device screen lock whenever biometrics can't be used, or it could never be
     * opened again.
     */
    public static boolean companionAllowsCredential(boolean userAllowsCredential, boolean biometricAvailable) {
        return userAllowsCredential || !biometricAvailable;
    }
}

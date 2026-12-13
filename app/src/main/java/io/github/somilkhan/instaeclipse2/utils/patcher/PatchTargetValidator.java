package io.github.somilkhan.instaeclipse2.utils.patcher;

import java.util.List;
import java.util.Locale;

import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;

/**
 * Pure checks for the non-root patcher flow: which file may be patched and which
 * package it must declare. Kept free of Android APIs so the rules are unit-testable
 * without a device.
 */
public final class PatchTargetValidator {

    public enum Rejection {
        NONE,
        NOT_AN_APK,
        SPLIT_BUNDLE,
        UNSUPPORTED_PACKAGE,
        MISSING_PACKAGE
    }

    private PatchTargetValidator() { }

    /** Result of validating a candidate target before any patching starts. */
    public static final class Verdict {
        public final Rejection rejection;
        public final String packageName;

        private Verdict(Rejection rejection, String packageName) {
            this.rejection = rejection;
            this.packageName = packageName;
        }

        public boolean ok() {
            return rejection == Rejection.NONE;
        }

        static Verdict reject(Rejection rejection) {
            return new Verdict(rejection, null);
        }

        static Verdict accept(String packageName) {
            return new Verdict(Rejection.NONE, packageName);
        }
    }

    /**
     * Validates the picked file by name and the package parsed from its manifest.
     * Only a single base {@code .apk} for a supported Instagram package passes;
     * split bundles ({@code .apkm}, {@code .xapk}, {@code .zip}) are rejected so the
     * patcher never has to reason about multi-apk installs.
     */
    public static Verdict validate(String fileName, String packageName) {
        Rejection byName = rejectByName(fileName);
        if (byName != Rejection.NONE) return Verdict.reject(byName);
        if (packageName == null || packageName.isEmpty()) return Verdict.reject(Rejection.MISSING_PACKAGE);
        if (!isSupported(packageName, CommonUtils.SUPPORTED_PACKAGES)) {
            return Verdict.reject(Rejection.UNSUPPORTED_PACKAGE);
        }
        return Verdict.accept(packageName);
    }

    /** Extension/bundle check only; {@link Rejection#NONE} means the name looks like a base apk. */
    public static Rejection rejectByName(String fileName) {
        if (fileName == null) return Rejection.NOT_AN_APK;
        String name = fileName.trim().toLowerCase(Locale.ROOT);
        if (name.endsWith(".apkm") || name.endsWith(".xapk") || name.endsWith(".zip")
                || name.endsWith(".apks")) {
            return Rejection.SPLIT_BUNDLE;
        }
        if (!name.endsWith(".apk")) return Rejection.NOT_AN_APK;
        return Rejection.NONE;
    }

    public static boolean isSupported(String packageName, List<String> supported) {
        return packageName != null && supported != null && supported.contains(packageName);
    }

    /**
     * File name for the patched output in the user-chosen folder. Mirrors the patch
     * library's own {@code <base>-<lspatchVersionCode>-lspatched.apk} shape closely
     * enough that the two never collide in the same folder.
     */
    public static String patchedFileName(String sourceName, int patchVersionCode) {
        String base = sourceName == null ? "instagram" : sourceName.trim();
        String lower = base.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".apk")) base = base.substring(0, base.length() - 4);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < base.length(); i++) {
            char c = base.charAt(i);
            boolean keep = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-';
            sb.append(keep ? c : '_');
        }
        String clean = sb.toString();
        while (clean.startsWith(".")) clean = clean.substring(1);
        if (clean.isEmpty()) clean = "instagram";
        return clean + "-" + patchVersionCode + "-patched.apk";
    }
}

package io.github.somilkhan.instaeclipse2.utils.patcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class PatchTargetValidatorTest {

    @Test
    public void acceptsSingleBaseApkForSupportedPackages() {
        assertTrue(PatchTargetValidator.validate("instagram.apk", "com.instagram.android").ok());
        assertTrue(PatchTargetValidator.validate("clone.APK", "com.instafel.android").ok());
        assertEquals("com.instagram.android",
                PatchTargetValidator.validate("instagram.apk", "com.instagram.android").packageName);
    }

    @Test
    public void rejectsSplitBundlesByName() {
        assertEquals(PatchTargetValidator.Rejection.SPLIT_BUNDLE,
                PatchTargetValidator.validate("instagram.apkm", "com.instagram.android").rejection);
        assertEquals(PatchTargetValidator.Rejection.SPLIT_BUNDLE,
                PatchTargetValidator.validate("instagram.xapk", "com.instagram.android").rejection);
        assertEquals(PatchTargetValidator.Rejection.SPLIT_BUNDLE,
                PatchTargetValidator.validate("instagram.zip", "com.instagram.android").rejection);
        assertEquals(PatchTargetValidator.Rejection.SPLIT_BUNDLE,
                PatchTargetValidator.validate("instagram.apks", "com.instagram.android").rejection);
    }

    @Test
    public void rejectsNonApkAndUnknownPackages() {
        assertEquals(PatchTargetValidator.Rejection.NOT_AN_APK,
                PatchTargetValidator.validate("notes.txt", "com.instagram.android").rejection);
        assertEquals(PatchTargetValidator.Rejection.NOT_AN_APK,
                PatchTargetValidator.validate(null, "com.instagram.android").rejection);
        assertEquals(PatchTargetValidator.Rejection.UNSUPPORTED_PACKAGE,
                PatchTargetValidator.validate("other.apk", "com.example.other").rejection);
        assertEquals(PatchTargetValidator.Rejection.MISSING_PACKAGE,
                PatchTargetValidator.validate("instagram.apk", null).rejection);
        assertFalse(PatchTargetValidator.validate("other.apk", "com.example.other").ok());
    }

    @Test
    public void supportedCheckUsesGivenList() {
        assertTrue(PatchTargetValidator.isSupported("a.b", Arrays.asList("a.b", "c.d")));
        assertFalse(PatchTargetValidator.isSupported("a.b", Arrays.asList("c.d")));
        assertFalse(PatchTargetValidator.isSupported(null, Arrays.asList("a.b")));
    }

    @Test
    public void patchedFileNameIsSanitizedAndVersioned() {
        assertEquals("instagram-487-patched.apk",
                PatchTargetValidator.patchedFileName("instagram.apk", 487));
        assertEquals("my_ig__v1.2_-487-patched.apk",
                PatchTargetValidator.patchedFileName("my ig (v1.2).apk", 487));
        assertEquals("instagram-487-patched.apk",
                PatchTargetValidator.patchedFileName(null, 487));
        assertEquals("instagram-487-patched.apk",
                PatchTargetValidator.patchedFileName(".apk", 487));
    }
}

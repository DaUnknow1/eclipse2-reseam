package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CacheKeyTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test public void keyChangesWithEachInput() throws Exception {
        File apk = tmp.newFile("base.apk");
        Files.write(apk.toPath(), new byte[]{1, 2, 3});
        assertTrue(apk.setLastModified(1_000_000L));
        String base = CacheKey.of(386314284L, apk.getPath(), "9-100-1");
        assertEquals(base, CacheKey.of(386314284L, apk.getPath(), "9-100-1")); // stable
        assertNotEquals(base, CacheKey.of(386314291L, apk.getPath(), "9-100-1")); // Instagram versionCode
        assertNotEquals(base, CacheKey.of(386314284L, apk.getPath(), "9-100-2")); // module build
        File moved = tmp.newFile("other.apk");
        Files.write(moved.toPath(), new byte[]{1, 2, 3});
        assertTrue(moved.setLastModified(1_000_000L));
        assertNotEquals(base, CacheKey.of(386314284L, moved.getPath(), "9-100-1")); // path
        assertTrue(apk.setLastModified(2_000_000L));
        assertNotEquals(base, CacheKey.of(386314284L, apk.getPath(), "9-100-1")); // mtime
        Files.write(apk.toPath(), new byte[]{1, 2, 3, 4});
        assertTrue(apk.setLastModified(1_000_000L));
        assertNotEquals(base, CacheKey.of(386314284L, apk.getPath(), "9-100-1")); // size
    }

    @Test public void missingApkStillGivesAKey() {
        assertNotNull(CacheKey.of(1, null, "m"));
        assertNotNull(CacheKey.of(1, "/no/such/base.apk", "m"));
    }
}

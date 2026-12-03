package io.github.somilkhan.instaeclipse2.utils.dialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

public class MenuDescriptionsTest {
    @Test public void everyKeyHasItsOwnDescription() {
        Set<Integer> seen = new HashSet<>();
        for (String k : MenuDescriptions.KEYS) {
            int res = MenuDescriptions.of(k);
            assertNotEquals("no description for " + k, 0, res);
            assertTrue("description reused by " + k, seen.add(res));
        }
    }

    @Test public void catalogSectionsShownInTheMenuHaveDescriptions() {
        for (String s : new String[]{FeatureCatalog.S_FILTER, FeatureCatalog.S_LIKE_PROTECT, FeatureCatalog.S_HISTORY,
                FeatureCatalog.S_MEDIA_CENTER, FeatureCatalog.S_ANALYZER, FeatureCatalog.S_ALERTS, FeatureCatalog.S_INSTANTS,
                FeatureCatalog.S_FOLDABLE, FeatureCatalog.S_SECURITY, FeatureCatalog.S_STORY_ORGANIZER,
                FeatureCatalog.S_DISCOVER, FeatureCatalog.S_UNSENT}) {
            assertNotEquals("no description for catalog section " + s, 0, MenuDescriptions.of(s));
        }
    }

    @Test public void unknownKeysHaveNone() {
        assertEquals(0, MenuDescriptions.of(null));
        assertEquals(0, MenuDescriptions.of("nope"));
    }
}

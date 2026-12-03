package io.github.somilkhan.instaeclipse2.mods.media;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DataSaverTest {
    @Test public void offOrWifiKeepsTheUsersChoice() {
        assertEquals(1080, DataSaver.effectiveHeight(1080, false, true, 480));
        assertEquals(1080, DataSaver.effectiveHeight(1080, true, false, 480));
        assertEquals(0, DataSaver.effectiveHeight(0, true, false, 480));
    }

    @Test public void meteredForcesTheCapWhenAuto() {
        assertEquals(480, DataSaver.effectiveHeight(0, true, true, 480));
    }

    @Test public void meteredNeverRaisesAFixedQuality() {
        assertEquals(480, DataSaver.effectiveHeight(1080, true, true, 480));
        assertEquals(360, DataSaver.effectiveHeight(360, true, true, 480));
    }

    @Test public void zeroCapDoesNothing() {
        assertEquals(720, DataSaver.effectiveHeight(720, true, true, 0));
    }
}

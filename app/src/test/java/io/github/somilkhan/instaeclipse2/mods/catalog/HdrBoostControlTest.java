package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HdrBoostControlTest {
    @Test public void onCapsToSdrOffRestoresSystemDefault() {
        assertEquals(1.0f, HdrBoostControl.headroom(true), 0f);
        assertEquals(0.0f, HdrBoostControl.headroom(false), 0f);
    }
}

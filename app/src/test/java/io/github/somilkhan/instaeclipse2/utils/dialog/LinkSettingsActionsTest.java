package io.github.somilkhan.instaeclipse2.utils.dialog;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class LinkSettingsActionsTest {
    @Test public void openByDefaultFirstOnAndroid12() {
        assertArrayEquals(new String[]{"android.settings.APP_OPEN_BY_DEFAULT_SETTINGS",
                "android.settings.APPLICATION_DETAILS_SETTINGS"}, DialogUtils.linkSettingsActions(31));
    }

    @Test public void appInfoOnOlderAndroid() {
        assertArrayEquals(new String[]{"android.settings.APPLICATION_DETAILS_SETTINGS"}, DialogUtils.linkSettingsActions(30));
    }
}

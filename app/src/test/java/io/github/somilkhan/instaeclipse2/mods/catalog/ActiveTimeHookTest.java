package io.github.somilkhan.instaeclipse2.mods.catalog;

import static io.github.somilkhan.instaeclipse2.mods.catalog.ActiveTimeHook.*;
import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.TimeZone;

import org.junit.Test;

public class ActiveTimeHookTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private static long at(int day, int hour, int min) {
        Calendar c = Calendar.getInstance(TimeZone.getDefault());
        c.clear();
        c.set(2026, Calendar.MARCH, day, hour, min);
        return c.getTimeInMillis();
    }

    @Test public void onlineOrUnknownKeepsInstagramText() {
        long now = at(10, 15, 0);
        assertEquals(KEEP, mode(now - 60_000, true, now, true, true));
        assertEquals(KEEP, mode(0, false, now, true, true));
    }

    @Test public void accurateReplacesStaleActiveNow() {
        long now = at(10, 15, 0);
        assertEquals(KEEP, mode(now - 120_000, false, now, false, false));
        assertEquals(MINUTES, mode(now - 120_000, false, now, false, true));
        assertEquals(KEEP, mode(now - 3_600_000, false, now, false, true));
    }

    @Test public void exactShowsClockForTodayAndYesterday() {
        long now = at(10, 15, 0);
        assertEquals(AT_TODAY, mode(at(10, 9, 30), false, now, true, false));
        assertEquals(AT_YESTERDAY, mode(at(9, 22, 0), false, now, true, false));
        assertEquals(KEEP, mode(at(7, 22, 0), false, now, true, false));
        // inside Instagram's "Active now" window: unchanged unless accurate is on too
        assertEquals(KEEP, mode(now - 120_000, false, now, true, false));
        assertEquals(AT_TODAY, mode(now - 120_000, false, now, true, true));
    }

    @Test public void calendarDays() {
        assertEquals(0, day(at(10, 23, 0), at(10, 0, 1), TimeZone.getDefault()));
        assertEquals(1, day(at(10, 0, 5), at(9, 23, 55), TimeZone.getDefault()));
        assertEquals(-1, day(at(10, 0, 5), at(10, 0, 6), TimeZone.getDefault()));
        assertEquals(-1, day(1000, 2000, UTC));
    }
}

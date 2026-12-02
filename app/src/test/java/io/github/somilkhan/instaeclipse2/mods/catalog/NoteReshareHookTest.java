package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NoteReshareHookTest {
    @Test public void hashMatches457Literal() {
        assertEquals(-545107410, NoteReshareHook.FIELD_HASH); // const in Media.A3i on 457
    }

    @Test public void onlyTheNotesFieldWhileOn() {
        assertTrue(NoteReshareHook.forced(-545107410, true));
        assertFalse(NoteReshareHook.forced(-545107410, false));
        assertFalse(NoteReshareHook.forced(1636259750, true));
    }
}

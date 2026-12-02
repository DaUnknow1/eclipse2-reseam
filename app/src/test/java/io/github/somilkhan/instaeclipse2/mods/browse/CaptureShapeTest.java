package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

import java.io.File;

public class CaptureShapeTest {
    static class Ctx {} static class Bmp {} static class Model {}

    @Test public void matchesCaptureHandler() {
        assertTrue(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, Model.class, int.class}, Ctx.class, Bmp.class));
        assertTrue(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, Model.class, Object.class, boolean.class}, Ctx.class, Bmp.class));
    }

    @Test public void rejectsOtherShapes() {
        assertFalse(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, Model.class}, Ctx.class, Bmp.class));
        assertFalse(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, Bmp.class, int.class}, Ctx.class, Bmp.class));
        assertFalse(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, Model.class, File.class}, Ctx.class, Bmp.class));
        assertFalse(CaptureShape.matches(new Class<?>[]{Ctx.class, Bmp.class, String.class, int.class}, Ctx.class, Bmp.class));
        assertFalse(CaptureShape.matches(new Class<?>[]{Bmp.class, Ctx.class, Model.class, int.class}, Ctx.class, Bmp.class));
        assertFalse(CaptureShape.matches(null, Ctx.class, Bmp.class));
    }
}

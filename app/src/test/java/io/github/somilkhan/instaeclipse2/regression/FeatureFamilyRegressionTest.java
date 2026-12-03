package io.github.somilkhan.instaeclipse2.regression;

import static org.junit.Assert.*;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/**
 * One regression suite for the whole feature catalog, run per feature family (catalog section).
 * It proves registration, defaults, persistence round-trips, parent gating and that every hook
 * status id is reported somewhere in the code. It does NOT prove an Instagram hook works at
 * runtime; that is what the owner acceptance scenarios (docs/testing) are for.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FeatureFamilyRegressionTest {

    private final Context ctx = ApplicationProvider.getApplicationContext();

    @After public void reset() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            switch (e.type) {
                case BOOL: FeatureCatalog.set(e.key, e.def == 1); break;
                case TEXT: FeatureCatalog.set(e.key, ""); break;
                default: FeatureCatalog.set(e.key, e.def);
            }
        }
    }

    private static List<String> sections() {
        List<String> out = new ArrayList<>();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) if (!out.contains(e.section)) out.add(e.section);
        return out;
    }

    @Test public void everyFamilyIsRegisteredAndTitled() {
        assertTrue("catalog is empty", FeatureCatalog.ALL.length > 100);
        for (String s : sections()) {
            int t = FeatureCatalog.sectionTitle(s);
            assertNotEquals("section without title: " + s, 0, t);
            assertFalse("blank title for section " + s, ctx.getString(t).trim().isEmpty());
            assertFalse("section is empty: " + s, FeatureCatalog.section(s).isEmpty());
        }
    }

    @Test public void everyFeatureHasCompleteMetadata() {
        List<String> problems = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            if (!e.key.matches("[a-z0-9_]+")) problems.add(e.key + ": key must be lower_snake_case");
            if (!keys.add(e.key)) problems.add(e.key + ": duplicate key");
            if (text(e.label).isEmpty()) problems.add(e.key + ": missing title string");
            if (text(e.summary).isEmpty()) problems.add(e.key + ": missing summary string");
            if (e.icon == 0) problems.add(e.key + ": missing icon");
            else try { ctx.getResources().getResourceName(e.icon); } catch (Exception x) { problems.add(e.key + ": icon does not resolve"); }
            switch (e.type) {
                case BOOL:
                    if (e.def != 0 && e.def != 1) problems.add(e.key + ": bool default must be 0/1");
                    break;
                case CHOICE:
                    if (e.choices == null || e.choices.length < 2) problems.add(e.key + ": choice needs 2+ options");
                    else {
                        if (e.def < 0 || e.def >= e.choices.length) problems.add(e.key + ": choice default out of range");
                        for (int c : e.choices) if (text(c).isEmpty()) problems.add(e.key + ": blank choice label");
                    }
                    break;
                case NUMBER:
                    if (e.range == null || e.range.length < 3) problems.add(e.key + ": number needs min,max,step");
                    else {
                        if (e.range[0] > e.range[1]) problems.add(e.key + ": min > max");
                        if (e.def < e.range[0] || e.def > e.range[1]) problems.add(e.key + ": default outside range");
                        if (e.range[2] <= 0) problems.add(e.key + ": step must be positive");
                    }
                    break;
                default: break;
            }
            if (e.parent != null) {
                FeatureCatalog.Entry p = FeatureCatalog.entry(e.parent);
                if (p == null) problems.add(e.key + ": unknown parent " + e.parent);
                else if (p.type != FeatureCatalog.Type.BOOL) problems.add(e.key + ": parent " + e.parent + " is not a switch");
                else if (e.parent.equals(e.key)) problems.add(e.key + ": parent is itself");
            }
        }
        assertTrue("catalog problems:\n" + String.join("\n", problems), problems.isEmpty());
    }

    @Test public void valuesRoundTripAndClampPerFamily() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            switch (e.type) {
                case BOOL:
                    FeatureCatalog.set(e.key, true);
                    assertTrue(e.key, FeatureCatalog.raw(e.key));
                    FeatureCatalog.set(e.key, false);
                    assertFalse(e.key, FeatureCatalog.raw(e.key));
                    assertFalse(e.key + " reads on while off", FeatureCatalog.on(e.key));
                    break;
                case CHOICE:
                    for (int i = 0; i < e.choices.length; i++) {
                        FeatureCatalog.set(e.key, i);
                        assertEquals(e.key, i, FeatureCatalog.num(e.key));
                    }
                    assertEquals(e.key + ": bad stored index falls back to the default", e.def, FeatureCatalog.clamp(e, 999));
                    assertEquals(e.key, e.def, FeatureCatalog.clamp(e, -1));
                    break;
                case NUMBER:
                    assertEquals(e.key, e.range[1], FeatureCatalog.clamp(e, Integer.MAX_VALUE));
                    assertEquals(e.key, e.range[0], FeatureCatalog.clamp(e, Integer.MIN_VALUE));
                    FeatureCatalog.set(e.key, e.range[0]);
                    assertEquals(e.key, e.range[0], FeatureCatalog.num(e.key));
                    break;
                case TEXT:
                    FeatureCatalog.set(e.key, " a \n\n b ");
                    assertEquals(e.key, java.util.Arrays.asList("a", "b"), FeatureCatalog.lines(e.key));
                    break;
                default: break;
            }
        }
    }

    @Test public void childSwitchesFollowTheirParent() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            if (e.parent == null || e.type != FeatureCatalog.Type.BOOL) continue;
            FeatureCatalog.set(e.parent, false);
            FeatureCatalog.set(e.key, true);
            assertFalse(e.key + " must be off while " + e.parent + " is off", FeatureCatalog.on(e.key));
            FeatureCatalog.set(e.parent, true);
            assertTrue(e.key + " must be on once " + e.parent + " is on", FeatureCatalog.on(e.key));
        }
    }

    @Test public void everyHookStatusIsReportedByCode() throws IOException {
        Path root = Paths.get("src/main/java");
        if (!Files.isDirectory(root)) root = Paths.get("app/src/main/java");
        assertTrue("main sources not found from " + Paths.get("").toAbsolutePath(), Files.isDirectory(root));
        StringBuilder code = new StringBuilder();
        try (Stream<Path> s = Files.walk(root)) {
            for (Path p : (Iterable<Path>) s.filter(f -> f.toString().endsWith(".java")
                    && !f.getFileName().toString().endsWith("Entries.java"))::iterator) {
                code.append(new String(Files.readAllBytes(p), StandardCharsets.UTF_8)).append('\n');
            }
        }
        String all = code.toString();
        List<String> missing = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            if (e.status == null || !seen.add(e.status)) continue;
            if (e.status.trim().isEmpty()) missing.add(e.key + ": blank status id");
            else if (!all.contains("\"" + e.status + "\"")) missing.add(e.key + ": status \"" + e.status + "\" is never reported by any hook");
        }
        assertTrue("features whose hook never reports a status:\n" + String.join("\n", missing), missing.isEmpty());
    }

    private String text(int res) {
        if (res == 0) return "";
        try { return ctx.getString(res).trim(); } catch (Exception x) { return ""; }
    }
}

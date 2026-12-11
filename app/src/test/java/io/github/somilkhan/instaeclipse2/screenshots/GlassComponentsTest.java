package io.github.somilkhan.instaeclipse2.screenshots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import io.github.somilkhan.instaeclipse2.ui.glass.GlassKpiPanel;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassPress;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassSegmentedControl;

/**
 * Unit checks for the Glass UI translation components: segmented selection,
 * thumb-animator cancellation on detach, press-scale reset, and KPI delta
 * visibility. Theme-independent assertions only (colours come from the app
 * theme and are not asserted here); run with the repo's Robolectric harness.
 * Cannot be run in this environment (no JDK on the VM); see the task report.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w393dp-h852dp-xxhdpi")
public class GlassComponentsTest {

    private AppCompatActivity activity() {
        return Robolectric.buildActivity(AppCompatActivity.class).setup().get();
    }

    @Test
    public void segmentedSelectionUpdatesStateAndNotifiesListener() {
        AppCompatActivity activity = activity();
        GlassSegmentedControl control = new GlassSegmentedControl(activity,
                new String[]{"System", "Light", "Dark"});
        final int[] notified = {-1};
        control.setOnSelectedListener(index -> notified[0] = index);
        control.setSelected(2, false);
        assertEquals(2, control.getSelected());
        assertEquals(2, notified[0]);
        control.setSelected(0, false);
        assertEquals(0, control.getSelected());
        assertEquals(0, notified[0]);
        // The elevated thumb must stay below the labels or it hides the selected text.
        View thumb = ReflectionHelpers.getField(control, "thumb");
        View buttonRow = ReflectionHelpers.getField(control, "buttonRow");
        assertTrue("thumb z must not cover the labels", thumb.getZ() <= buttonRow.getZ());
    }

    @Test
    public void segmentedThumbAnimatorCancelledOnDetach() {
        AppCompatActivity activity = activity();
        FrameLayout parent = new FrameLayout(activity);
        activity.setContentView(parent);
        GlassSegmentedControl control = new GlassSegmentedControl(activity,
                new String[]{"List", "Grid"});
        parent.addView(control);
        control.measure(
                View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY));
        control.layout(0, 0, 600, 200);
        control.setSelected(1, true);
        parent.removeView(control);
        assertNull("detach must cancel the thumb animator",
                ReflectionHelpers.getField(control, "thumbAnimator"));
        View thumb = ReflectionHelpers.getField(control, "thumb");
        assertEquals("detach must reset the thumb to its rest position",
                0f, thumb.getTranslationX(), 0.001f);
    }

    @Test
    public void glassPressCancelResetsTransform() {
        AppCompatActivity activity = activity();
        View view = new View(activity);
        GlassPress.attach(view, GlassPress.SCALE);
        view.setScaleX(0.5f);
        view.setScaleY(0.5f);
        view.setAlpha(0.5f);
        view.setTranslationX(10f);
        view.setTranslationY(10f);
        GlassPress.cancel(view);
        assertEquals(1f, view.getScaleX(), 0.001f);
        assertEquals(1f, view.getScaleY(), 0.001f);
        assertEquals(1f, view.getAlpha(), 0.001f);
        assertEquals(0f, view.getTranslationX(), 0.001f);
        assertEquals(0f, view.getTranslationY(), 0.001f);
    }

    @Test
    public void kpiPanelDeltaHiddenWhenNone() {
        AppCompatActivity activity = activity();
        GlassKpiPanel panel = new GlassKpiPanel(activity);
        GlassKpiPanel.Tile other = new GlassKpiPanel.Tile("Instagram version", "451.0.0.20.80", true,
                null, GlassKpiPanel.DeltaKind.NONE, null, null);
        panel.bind(new GlassKpiPanel.Tile("Features enabled", "42", false,
                null, GlassKpiPanel.DeltaKind.NONE, null, null), other, false);
        Object leftTile = ReflectionHelpers.getField(panel, "leftTile");
        View delta = ReflectionHelpers.getField(leftTile, "deltaView");
        assertEquals(View.GONE, delta.getVisibility());
        panel.bind(new GlassKpiPanel.Tile("Features enabled", "42", false,
                "+3", GlassKpiPanel.DeltaKind.UP, null, null), other, false);
        assertEquals(View.VISIBLE, delta.getVisibility());
        assertTrue(delta instanceof android.widget.TextView);
        assertEquals("\u2191 +3", ((android.widget.TextView) delta).getText().toString());
    }
}

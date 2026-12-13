package io.github.somilkhan.instaeclipse2.screenshots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.graphics.Rect;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import io.github.somilkhan.instaeclipse2.MainActivity;
import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;
import io.github.somilkhan.instaeclipse2.utils.patcher.PatcherActivity;

/**
 * Layout guards for the no-root patch entry points: the patcher screen must add the
 * status-bar/cutout inset to its XML base clearance exactly once (back button below the
 * inset, title just below the back button), and the paired Glass home cards must measure
 * to exactly the same height.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w393dp-h852dp-xxhdpi")
public class HomePatcherLayoutTest {

    @Before
    public void setUp() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
        MainActivity.prewarmTabs = false;
        io.github.somilkhan.instaeclipse2.fragments.HomeFragment.autoScrollEnabled = false;
    }

    @Test public void patcherTopInsetCountedOnce() {
        ActivityController<PatcherActivity> c = Robolectric.buildActivity(PatcherActivity.class).setup();
        PatcherActivity a = c.get();
        idle();
        float d = a.getResources().getDisplayMetrics().density;
        int barsTop = Math.round(52 * d); // cutout deeper than the 32dp status bar wins
        WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, Math.round(32 * d), 0, 0))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, barsTop, 0, 0))
                .build();
        ViewGroup content = a.findViewById(android.R.id.content);
        ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), insets);
        idle();

        View back = a.findViewById(R.id.patcher_back);
        View patcherContent = a.findViewById(R.id.patcher_content);
        int gap8 = Math.round(8 * d);
        int base64 = Math.round(64 * d);
        System.out.println("PATCHER backTopPx=" + back.getTop() + " contentPadTopPx="
                + patcherContent.getPaddingTop() + " expectedBarsTopPx=" + barsTop);
        assertEquals("back button sits below the inset plus its 8dp gap",
                barsTop + gap8, back.getTop());
        assertEquals("content top is base clearance plus the inset, counted once",
                base64 + barsTop, patcherContent.getPaddingTop());

        Rect backRect = new Rect();
        Rect titleRect = new Rect();
        assertTrue(back.getGlobalVisibleRect(backRect));
        assertTrue(((ViewGroup) patcherContent).getChildAt(0).getGlobalVisibleRect(titleRect));
        System.out.println("PATCHER backBottomPx=" + backRect.bottom + " titleTopPx=" + titleRect.top);
        assertTrue("title starts below the floating back button",
                titleRect.top >= backRect.bottom);
        c.pause().stop().destroy();
    }

    @Test public void glassPairedCardsEqualHeight() {
        Appearance.setStyle(androidx.test.core.app.ApplicationProvider.getApplicationContext(),
                Appearance.Style.GLASS);
        ScreenshotSupport.installFakeInstagram();
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = c.get();
        idle();
        ScreenshotSupport.applyPhoneInsets(a);
        idle();
        View patch = a.findViewById(R.id.glass_v6_patch_card);
        View updates = a.findViewById(R.id.glass_v6_updates_card);
        assertTrue("glass patch card inflated", patch != null);
        assertTrue("glass updates card inflated", updates != null);
        // The paused choreographer can leave the last traversal pending, and
        // the cards' equalizer runs from layout-change listeners during a
        // traversal. Drive two synchronous measure/layout passes on the
        // decor (requestLayout first, so the subtree really re-measures
        // instead of reusing stale specs) so the equalizer runs and the
        // exact heights settle, exactly as on a device where frames keep
        // presenting.
        View decor = a.getWindow().getDecorView();
        for (int pass = 0; pass < 2; pass++) {
            patch.requestLayout();
            updates.requestLayout();
            decor.requestLayout();
            int widthPx = Math.max(decor.getWidth(),
                    a.getResources().getDisplayMetrics().widthPixels);
            int heightPx = Math.max(decor.getHeight(),
                    a.getResources().getDisplayMetrics().heightPixels);
            decor.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            idle();
        }
        float d = a.getResources().getDisplayMetrics().density;
        System.out.println("GLASS PAIR patchHeightPx=" + patch.getHeight()
                + " updatesHeightPx=" + updates.getHeight()
                + " patchHeightDp=" + Math.round(patch.getHeight() / d)
                + " updatesHeightDp=" + Math.round(updates.getHeight() / d));
        assertTrue("paired cards measured", patch.getHeight() > 0 && updates.getHeight() > 0);
        int pairMinPx = a.getResources().getDimensionPixelSize(R.dimen.glass_v6_pair_card_min_height);
        assertTrue("both cards at least the shared pair min-height (" + pairMinPx + "px)",
                patch.getHeight() >= pairMinPx && updates.getHeight() >= pairMinPx);
        assertEquals("paired Glass cards have exactly the same height"
                        + " patchLpPx=" + patch.getLayoutParams().height
                        + " updatesLpPx=" + updates.getLayoutParams().height
                        + " patchMinPx=" + patch.getMinimumHeight()
                        + " updatesMinPx=" + updates.getMinimumHeight()
                        + " patchMeasuredPx=" + patch.getMeasuredHeight()
                        + " updatesMeasuredPx=" + updates.getMeasuredHeight()
                        + " attached=" + patch.isAttachedToWindow() + "/" + updates.isAttachedToWindow(),
                patch.getHeight(), updates.getHeight());
        c.pause().stop().destroy();
    }

    private static void idle() {
        for (int i = 0; i < 6; i++) shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
    }
}

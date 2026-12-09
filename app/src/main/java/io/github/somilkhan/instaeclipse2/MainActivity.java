package io.github.somilkhan.instaeclipse2;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.RecyclerView;

import io.github.somilkhan.instaeclipse2.fragments.FeaturesFragment;
import io.github.somilkhan.instaeclipse2.fragments.HelpFragment;
import io.github.somilkhan.instaeclipse2.fragments.HomeFragment;
import io.github.somilkhan.instaeclipse2.fragments.LoggingFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassNavPill;
import io.github.somilkhan.instaeclipse2.ui.glass.Motion;
import io.github.somilkhan.instaeclipse2.utils.log.Logging;

/**
 * Shell: edge-to-edge window, fragments scroll underneath a frosted compact top bar and a floating
 * glass nav pill. Fragments opt into inset handling with view tags (no fragment code needed):
 * <ul>
 *   <li>{@code ie_scroll} – the main scroller: top padding = status bar, bottom = above the pill;
 *       drives the compact-title fade and pill hide-on-scroll.</li>
 *   <li>{@code ie_large_title} – the large title inside it (its text becomes the compact title).</li>
 *   <li>{@code ie_scroll_list} – a scroller below a fixed header: bottom padding + tab bar minimising.</li>
 *   <li>{@code ie_inset_top} / {@code ie_inset_bottom} – pad only that edge.</li>
 *   <li>{@code ie_inset_bottom_margin} – bottom margin so a fixed panel ends above the pill.</li>
 *   <li>{@code ie_float_above_nav} – bottom margin so a FAB floats above the pill.</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity {

    private GlassNavPill nav;
    private BottomNavigationView materialNav;
    private boolean materialStyle;
    private String appliedSignature;
    private boolean hostStarted;
    private View topBar;
    private io.github.somilkhan.instaeclipse2.ui.glass.ScrollEdgeEffect edge;
    private TextView topTitle;
    private Insets bars = Insets.NONE;
    private View currentRoot;
    private final io.github.somilkhan.instaeclipse2.ui.glass.TabReveal tabReveal =
            new io.github.somilkhan.instaeclipse2.ui.glass.TabReveal();
    private final io.github.somilkhan.instaeclipse2.ui.glass.CompanionEntrance entrance =
            new io.github.somilkhan.instaeclipse2.ui.glass.CompanionEntrance();
    private boolean coldStart;
    private boolean entranceStarted;

    @Override
    protected void attachBaseContext(Context base) {
        // Appearance: wallpaper scheme override + interface-size font scale.
        super.attachBaseContext(Appearance.wrapBase(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Appearance Light/Dark/System drives the real night configuration so
        // stock Material components pick their light/dark variants. Local mode
        // only: never changes the Instagram process's theme/night configuration.
        Appearance.applyNightMode(this);
        // Launch theme is the splash; switch to the real theme before inflating.
        setTheme(R.style.Theme_InstaEclipse);
        Appearance.applyTheme(this);
        super.onCreate(savedInstanceState);
        // Appearance overlays (palette / Material 3 / AMOLED) on top of the base theme.
        Appearance.apply(this);
        materialStyle = Appearance.isMaterial3(this);
        appliedSignature = appearanceSignature();
        coldStart = savedInstanceState == null;
        Logging.init(this, "instaeclipse_companion.log");
        // Frame-cache cleanup is disk IO: keep it off the startup frame path.
        new Thread(() -> io.github.somilkhan.instaeclipse2.mods.media.FrameSessionCache
                .cleanupOrphans(getCacheDir()), "ie-startup-cleanup").start();
        // Update checks run from onPostResume, after the window is ready. This avoids trying
        // to show a dialog before the Activity has entered the foreground.
        if (savedInstanceState == null) {
            findViewById(android.R.id.content).postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) warnIfLegacyModuleInstalled();
            }, 900);
        }

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        View splash = findViewById(R.id.splash_overlay);
        if (splash != null) {
            if (savedInstanceState != null || Motion.reduceMotion()
                    || !Appearance.screenAnimations(this)) {
                // Loading screen only on cold start: on recreate (returning
                // from Appearance, theme changes) it must never replay.
                splash.setVisibility(View.GONE);
            } else {
                // Loading screen: mark settles in, brief hold, then a relaxed
                // 450ms emphasized fade-out (pure fade: scaling a full-screen
                // overlay would show its edges against the window).
                View splashMark = splash.findViewById(R.id.splash_mark);
                View splashSpinner = splash.findViewById(R.id.splash_spinner);
                if (splashMark != null) {
                    splashMark.setAlpha(0f);
                    splashMark.setScaleX(0.92f);
                    splashMark.setScaleY(0.92f);
                    splashMark.animate().alpha(1f).scaleX(1f).scaleY(1f)
                            .setInterpolator(Motion.EMPHASIZED)
                            .setDuration(Motion.scaledDuration(450)).start();
                }
                if (splashSpinner != null) {
                    splashSpinner.setAlpha(0f);
                    splashSpinner.animate().alpha(1f)
                            .setStartDelay(Motion.scaledDuration(150))
                            .setInterpolator(Motion.EMPHASIZED)
                            .setDuration(Motion.scaledDuration(300)).start();
                }
                splash.postDelayed(() -> splash.animate().alpha(0f)
                                .setInterpolator(Motion.EMPHASIZED)
                                .setDuration(Motion.scaledDuration(450))
                        .withEndAction(() -> splash.setVisibility(View.GONE)).start(), 550);
            }
        }

        FrameLayout fragmentContainer = findViewById(R.id.fragment_container);
        nav = findViewById(R.id.bottom_navigation);
        materialNav = findViewById(R.id.material_navigation);
        topBar = findViewById(R.id.top_app_bar);
        topTitle = findViewById(R.id.toolbar_title_name);
        if (materialStyle) {
            nav.setVisibility(View.GONE);
            materialNav.setVisibility(View.VISIBLE);
            materialNav.setLabelVisibilityMode(Appearance.navLabels(this)
                    ? com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_LABELED
                    : com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_SELECTED);
            if (Appearance.filledIcons(this)) {
                materialNav.getMenu().clear();
                materialNav.inflateMenu(R.menu.bottom_navigation_menu_material);
            }
            materialNav.setOnItemSelectedListener(item -> {
                if (getSupportFragmentManager().isStateSaved()) {
                    materialNav.setSelectedItemId(currentTab);
                    return false;
                }
                showTab(item.getItemId(), true);
                bounceNavIcon(item.getItemId());
                return true;
            });
        } else {
            nav.setBlurSource(fragmentContainer);
        }
        boolean night = Appearance.isNight(this);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!night);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(!night);
        Appearance.applyStatusBarVisibility(this);
        edge = io.github.somilkhan.instaeclipse2.ui.glass.ScrollEdgeEffect.install(
                findViewById(R.id.content_stage), fragmentContainer);
        edge.setProgress(0f);

        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            applyChromeInsets();
            if (currentRoot != null) applyContentInsets(currentRoot);
            return insets;
        });
        nav.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot && currentRoot != null) applyContentInsets(currentRoot);
        });
        materialNav.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot && currentRoot != null) applyContentInsets(currentRoot);
        });

        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                                      @NonNull View view, Bundle s) {
                        // Only the visible tab owns the chrome. Pre-warmed / hidden tabs are wired
                        // when they are shown (showTab).
                        if (f.getId() == R.id.fragment_container && !f.isHidden()
                                && tagFor(currentTab).equals(f.getTag())) {
                            onContentView(view);
                        }
                    }
                }, false);

        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt(STATE_TAB, R.id.nav_home);
        }

        // Load the HomeFragment by default
        if (savedInstanceState == null) {
            showTab(R.id.nav_home, false);
            // Inflate the other tabs (hidden, paused) once the first frame is on screen, so the
            // first tap on a tab never pays for inflating a 2000-line screen mid-animation.
            if (prewarmTabs) nav.postDelayed(this::prewarmNextTab, PREWARM_DELAY_MS);
        }

        // Select Home only on a fresh launch. After recreation the pill restores its own
        // selection (saved state), matching the fragment the FragmentManager restored.
        // Re-tapping the current tab is a no-op inside the pill (keeps scroll/search state).
        if (savedInstanceState == null) {
            if (materialStyle) materialNav.setSelectedItemId(R.id.nav_home);
            else nav.setSelectedItemId(R.id.nav_home);
        } else if (materialStyle) {
            // Fresh menu (labels/icons prefs) loses the restored selection; re-apply.
            materialNav.setSelectedItemId(currentTab);
        }

        nav.setOnItemSelectedListener(id -> {
            if (getSupportFragmentManager().isStateSaved()) {
                nav.setSelectedItemId(currentTab);
                return;
            }
            showTab(id, true);
        });
    }

    // ------------------------------------------------------------------ legacy module

    /** Package of the original InstaEclipse; older forks of this project used it too. */
    static final String LEGACY_PACKAGE = "ps.reso.instaeclipse";

    /**
     * Both modules hook the same Instagram methods when both are enabled in LSPosed: features
     * run twice, cold start pays for two DexKit scans, and the old hooks' failures fill the log.
     */
    private void warnIfLegacyModuleInstalled() {
        try {
            getPackageManager().getPackageInfo(LEGACY_PACKAGE, 0);
        } catch (Throwable notInstalled) {
            return;
        }
        io.github.somilkhan.instaeclipse2.ui.glass.GlassDialogs.builder(this)
                .setTitle(R.string.legacy_module_title)
                .setMessage(R.string.legacy_module_message)
                .setPositiveButton(R.string.legacy_module_uninstall, (d, w) -> {
                    try {
                        startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + LEGACY_PACKAGE)));
                    } catch (Throwable ignored) {
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ tabs

    /** Tests switch this off so screenshots only contain the selected tab. */
    public static boolean prewarmTabs = true;
    /** Test seam for settled screenshot suites; production keeps the HyperSpring entrance enabled. */
    public static boolean startupEntranceEnabled = true;
    private static final long PREWARM_DELAY_MS = 700;
    private static final String STATE_TAB = "ie_current_tab";
    private static final int[] TABS = {R.id.nav_home, R.id.nav_features, R.id.nav_logs, R.id.nav_help};
    private int currentTab = R.id.nav_home;

    private static String tagFor(int navId) {
        return "ie_tab_" + navId;
    }

    @androidx.annotation.Nullable
    private static Fragment newTab(int navId) {
        if (navId == R.id.nav_home) return new HomeFragment();
        if (navId == R.id.nav_features) return new FeaturesFragment();
        if (navId == R.id.nav_logs) return new LoggingFragment();
        if (navId == R.id.nav_help) return new HelpFragment();
        return null;
    }

    /**
     * Tabs are created once and then shown / hidden (like a UITabBarController), instead of being
     * re-inflated on every tap. Hidden tabs are capped at STARTED, so their onPause stops polling,
     * auto-scroll and IPC, and onResume refreshes them when they come back.
     */
    private void showTab(int navId, boolean animate) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        tabReveal.finish();
        String tag = tagFor(navId);
        Fragment target = fm.findFragmentByTag(tag);
        boolean created = target == null;
        if (created) {
            target = newTab(navId);
            if (target == null) return;
        }
        boolean wave = animate && !materialStyle && Appearance.screenAnimations(this)
                && navId != currentTab && !Motion.reduceMotion()
                && currentRoot != null && currentRoot.getWidth() > 0;
        android.widget.ImageView snapshot = wave ? snapshotPage(currentRoot) : null;
        // Material crossfade: keep the outgoing page visible underneath while
        // the incoming page fades in (no blink to background).
        final Fragment outgoing = fm.findFragmentByTag(tagFor(currentTab));
        final int outgoingTab = currentTab;
        final boolean crossfade = animate && materialStyle && Appearance.screenAnimations(this)
                && !Motion.reduceMotion() && outgoing != null && outgoing != target
                && outgoing.getView() != null;
        if (crossfade) {
            View pv = outgoing.getView();
            pv.animate().cancel();
            pv.setAlpha(1f);
            pv.setScaleX(1f);
            pv.setScaleY(1f);
        }
        currentTab = navId;
        androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction().setReorderingAllowed(true);
        for (Fragment f : fm.getFragments()) {
            if (f == target || f.getId() != R.id.fragment_container) continue;
            if (!f.isHidden() && !(crossfade && f == outgoing)) tx.hide(f);
            tx.setMaxLifecycle(f, androidx.lifecycle.Lifecycle.State.STARTED);
        }
        if (created) tx.add(R.id.fragment_container, target, tag);
        else tx.show(target);
        tx.setMaxLifecycle(target, androidx.lifecycle.Lifecycle.State.RESUMED);
        tx.commitNow();
        View v = target.getView();
        if (v == null) return; // first launch: the lifecycle callback wires it once the view exists
        if (!created) onContentView(v);
        v.animate().cancel();
        if (materialStyle && animate && Appearance.screenAnimations(this) && !Motion.reduceMotion()) {
            // Material 3 Expressive tab change: 260ms emphasized crossfade
            // + settle scale (outgoing page stays underneath, see above).
            v.bringToFront();
            v.setAlpha(0f);
            v.setScaleX(0.985f);
            v.setScaleY(0.985f);
            v.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setInterpolator(Motion.EMPHASIZED)
                    .setDuration(Motion.scaledDuration(260)).start();
            if (crossfade) {
                View pv = outgoing.getView();
                pv.animate().alpha(0f)
                        .setInterpolator(Motion.EMPHASIZED)
                        .setDuration(Motion.scaledDuration(260))
                        .withEndAction(() -> {
                            pv.setAlpha(1f);
                            pv.setScaleX(1f);
                            pv.setScaleY(1f);
                            if (currentTab != outgoingTab && !fm.isStateSaved()) {
                                fm.beginTransaction().hide(outgoing).commitNow();
                            }
                        }).start();
            }
        } else {
            v.setAlpha(1f);
        }
        v.setTranslationY(0f);
        ViewGroup container = findViewById(R.id.fragment_container);
        if (snapshot != null && !v.isLaidOut() && container.getWidth() > 0 && container.getHeight() > 0) {
            // A first tap may beat prewarming. Lay out the new match-parent page before its first
            // frame so it enters through the same wave as an already retained page.
            v.measure(View.MeasureSpec.makeMeasureSpec(container.getWidth(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(container.getHeight(), View.MeasureSpec.EXACTLY));
            v.layout(0, 0, container.getWidth(), container.getHeight());
        }
        if (snapshot != null && v.isLaidOut()) {
            ViewGroup stage = findViewById(R.id.content_stage);
            container.addView(snapshot, new FrameLayout.LayoutParams(-1, -1));
            v.bringToFront();
            android.graphics.PointF center = nav.selectedCenterIn(stage);
            tabReveal.play(stage, container, java.util.Collections.singletonList(snapshot), v,
                    center.x, center.y, () -> {
                        container.removeView(snapshot);
                        snapshot.setImageDrawable(null);
                    });
        } else if (snapshot != null) {
            snapshot.setImageDrawable(null);
        }
    }

    /** Bounded bitmap: outgoing fragment is paused immediately rather than running behind the wave. */
    private android.widget.ImageView snapshotPage(View page) {
        if (page.getWidth() <= 0 || page.getHeight() <= 0) return null;
        try {
            float scale = Math.min(1f, 1600f / Math.max(page.getWidth(), page.getHeight()));
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(
                    Math.max(1, Math.round(page.getWidth() * scale)),
                    Math.max(1, Math.round(page.getHeight() * scale)), android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            canvas.scale(scale, scale);
            page.draw(canvas);
            android.widget.ImageView image = new android.widget.ImageView(this);
            image.setImageBitmap(bitmap);
            image.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            image.setClickable(false);
            return image;
        } catch (RuntimeException | OutOfMemoryError failure) {
            return null; // Animation is optional; switching tabs must always work.
        }
    }

    /** Everything applied at create time; a mismatch on return means re-theme. */
    private String appearanceSignature() {
        boolean grid = getSharedPreferences(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_UI_PREFS,
                        Context.MODE_PRIVATE)
                .getBoolean(io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_GRID, false);
        return Appearance.palette(this).name() + '|' + Appearance.style(this).name()
                + '|' + Appearance.amoled(this) + '|' + Appearance.interfaceSize(this)
                + '|' + Appearance.navLabels(this) + '|' + Appearance.filledIcons(this)
                + '|' + Appearance.glassClarity(this) + '|' + Appearance.glassOutlines(this)
                + '|' + Appearance.themeMode(this).name() + '|' + Appearance.screenAnimations(this)
                + '|' + Appearance.hideStatusBar(this)
                + '|' + Appearance.dynamicColor(this) + '|' + grid;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back from the Appearance page (or any settings change): if the
        // stored choices no longer match what this instance was themed with,
        // recreate so palette/style/nav re-apply everywhere at once.
        if (appliedSignature != null && !appliedSignature.equals(appearanceSignature())) {
            appliedSignature = appearanceSignature();
            recreate();
        }
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        // Re-check on every foreground return. The repository's six-hour ETag cache avoids
        // excess GitHub traffic; an expired cache refreshes quietly in the background.
        io.github.somilkhan.instaeclipse2.utils.update.UpdateChecker.onAppStart(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        hostStarted = true;
        if (nav != null && !materialStyle) nav.onHostStart();
    }

    @Override
    protected void onStop() {
        hostStarted = false;
        entrance.finish();
        finishMaterialEntrance();
        tabReveal.finish();
        if (nav != null && !materialStyle) nav.onHostStop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        entrance.finish();
        tabReveal.finish();
        if (nav != null && !materialStyle) nav.onHostStop();
        super.onDestroy();
    }

    private void prewarmNextTab() {
        if (isFinishing() || isDestroyed()) return;
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        for (int id : TABS) {
            if (id == currentTab || fm.findFragmentByTag(tagFor(id)) != null) continue;
            Fragment f = newTab(id);
            if (f == null) continue;
            fm.beginTransaction().setReorderingAllowed(true)
                    .add(R.id.fragment_container, f, tagFor(id))
                    .hide(f)
                    .setMaxLifecycle(f, androidx.lifecycle.Lifecycle.State.STARTED)
                    .commit();
            // One tab per pass keeps every single main-thread block short.
            nav.postDelayed(this::prewarmNextTab, 250);
            return;
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        tabReveal.finish();
        super.onSaveInstanceState(out);
        out.putInt(STATE_TAB, currentTab);
    }

    /** Material nav icon animation: quick dip + emphasized settle on selection. */
    private void bounceNavIcon(int navId) {
        if (!hostStarted || materialNav == null || !Appearance.screenAnimations(this)
                || Motion.reduceMotion()) return;
        int index = -1;
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i] == navId) { index = i; break; }
        }
        if (index < 0 || !(materialNav.getChildAt(0) instanceof ViewGroup)) return;
        ViewGroup menu = (ViewGroup) materialNav.getChildAt(0);
        if (index >= menu.getChildCount()) return;
        android.widget.ImageView icon = findIcon(menu.getChildAt(index));
        if (icon == null) return;
        if (icon.getWidth() > 0) {
            icon.setPivotX(icon.getWidth() / 2f);
            icon.setPivotY(icon.getHeight() / 2f);
        }
        icon.animate().cancel();
        icon.setScaleX(1f);
        icon.setScaleY(1f);
        icon.animate().scaleX(0.72f).scaleY(0.72f)
                .setInterpolator(Motion.EMPHASIZED)
                .setDuration(Motion.scaledDuration(90))
                .withEndAction(() -> icon.animate().scaleX(1f).scaleY(1f)
                        .setInterpolator(Motion.EMPHASIZED)
                        .setDuration(Motion.scaledDuration(220)).start())
                .start();
    }

    private static android.widget.ImageView findIcon(View v) {
        if (v instanceof android.widget.ImageView) return (android.widget.ImageView) v;
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) v;
            for (int i = 0; i < group.getChildCount(); i++) {
                android.widget.ImageView found = findIcon(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Selects a tab exactly like a user tap would (used by tests and deep links). */
    public void selectTab(int navId) {
        if (materialStyle) materialNav.setSelectedItemId(navId);
        else nav.setSelectedItemId(navId);
    }

    /** The visible bottom chrome: glass pill or stock Material navigation bar. */
    private View navHost() {
        return materialStyle ? materialNav : nav;
    }

    private void applyChromeInsets() {
        int gap = Math.round(Motion.dp(this, 12));
        View host = navHost();
        if (host == null) return;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) host.getLayoutParams();
        if (materialStyle) {
            // Full-width bar pinned to the bottom edge (system gesture inset only).
            lp.leftMargin = bars.left;
            lp.rightMargin = bars.right;
            lp.bottomMargin = bars.bottom;
        } else {
            int side = Math.round(Motion.dp(this, 22));
            // Keep the pill a comfortable thumb width on tablets / landscape.
            int maxW = Math.round(Motion.dp(this, 440));
            int w = getResources().getDisplayMetrics().widthPixels - bars.left - bars.right;
            int extra = Math.max(0, (w - 2 * side - maxW) / 2);
            lp.leftMargin = bars.left + side + extra;
            lp.rightMargin = bars.right + side + extra;
            lp.bottomMargin = bars.bottom + gap;
        }
        host.setLayoutParams(lp);
        topBar.setPadding(bars.left, bars.top, bars.right, 0);
        edge.setHeight(bars.top + Math.round(Motion.dp(this, 44 + 26)));
    }

    /** Space content must keep free at the bottom so its last row clears the bottom chrome. */
    private int bottomClearance() {
        return bars.bottom + Math.round(Motion.dp(this, 12)) + navHostHeight()
                + Math.round(Motion.dp(this, 16));
    }

    private int navHostHeight() {
        View host = navHost();
        if (host == null) return Math.round(Motion.dp(this, materialStyle ? 80 : 66));
        if (host.getHeight() > 0) return host.getHeight();
        // Not laid out yet (first frame): measure instead of trusting a fallback
        // height, so content never scrolls underneath the stock nav bar.
        int w = getResources().getDisplayMetrics().widthPixels;
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int measured = host.getMeasuredHeight();
        return measured > 0 ? measured : Math.round(Motion.dp(this, materialStyle ? 80 : 66));
    }

    /** Features sub-menus scroll their own list to the top; the pill/compact bar must follow
     *  immediately instead of waiting for a scroll callback that may never fire at offset 0. */
    public void resetChrome() {
        syncChromeTo(0);
    }

    /** Syncs pill/edge to a scroller offset without a scroll callback (Features menu changes;
     *  that tab has no large title, so the compact bar stays clear). */
    public void syncChromeTo(int y) {
        if (nav != null && !materialStyle) nav.setMinimized(y >= Motion.dp(this, 24));
        if (topBar != null) topBar.setAlpha(0f);
        if (edge != null) edge.setProgress(Math.min(1f, Math.max(0f, y / Motion.dp(this, 12))));
    }

    private void onContentView(View view) {
        currentRoot = view;
        // New screen: show the pill, reset the compact title.
        if (!materialStyle) nav.setMinimized(false);
        topBar.setAlpha(0f);
        edge.setProgress(0f);
        View title = view.findViewWithTag("ie_large_title");
        topTitle.setText(title instanceof TextView ? ((TextView) title).getText() : getString(R.string.app_name));
        applyContentInsets(view);
        View scroller = view.findViewWithTag("ie_scroll");
        View s = scroller != null ? scroller : view.findViewWithTag("ie_scroll_list");
        edge.bindScroller(s);
        if (s == null) return;
        // Tabs are kept alive, so a scroller is wired once; on re-show only the chrome is synced
        // to where that tab was left (RecyclerView listeners would otherwise stack up).
        ScrollSink sink = (ScrollSink) s.getTag(R.id.ie_scroll_sink);
        if (sink == null) {
            sink = wireScroll(s, scroller != null ? title : null);
            s.setTag(R.id.ie_scroll_sink, sink);
        }
        if (sink != null) sink.syncChrome(scrollY(s));
        if (startupEntranceEnabled && Appearance.screenAnimations(this)
                && coldStart && !entranceStarted && currentTab == R.id.nav_home
                && title != null && !Boolean.getBoolean("instaeclipse.screenshotDir")) {
            entranceStarted = true;
            if (materialStyle) {
                playMaterialEntrance(view);
            } else {
                entrance.play(findViewById(R.id.main), view, nav);
            }
        }
    }

    private final java.util.List<View> materialEntranceViews = new java.util.ArrayList<>();

    /**
     * Material cold-start entrance: sections rise + fade in with a gentle
     * stagger (450ms emphasized each, 50ms apart), then the nav bar follows.
     * Relaxed counterpart to the Glass wave entrance.
     */
    private void playMaterialEntrance(View page) {
        if (Motion.reduceMotion() || !(page instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) page;
        ViewGroup list = group.getChildAt(0) instanceof ViewGroup
                ? (ViewGroup) group.getChildAt(0) : group;
        list.post(() -> {
            if (!isAdded(list)) return;
            materialEntranceViews.clear();
            float dy = Motion.dp(this, 28);
            long delay = 0;
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE) continue;
                animateEntrance(child, dy, delay);
                delay += Motion.scaledDuration(50);
            }
            if (materialNav != null) {
                animateEntrance(materialNav, Motion.dp(this, 24), delay);
            }
        });
    }

    private static boolean isAdded(View v) {
        return v.isAttachedToWindow();
    }

    private void animateEntrance(View v, float dy, long delayMs) {
        materialEntranceViews.add(v);
        v.setAlpha(0f);
        v.setTranslationY(dy);
        v.animate().alpha(1f).translationY(0f)
                .setInterpolator(Motion.EMPHASIZED)
                .setDuration(Motion.scaledDuration(450))
                .setStartDelay(delayMs)
                .withEndAction(() -> {
                    materialEntranceViews.remove(v);
                    v.setAlpha(1f);
                    v.setTranslationY(0f);
                })
                .start();
    }

    private void finishMaterialEntrance() {
        for (View v : materialEntranceViews) {
            v.animate().cancel();
            v.setAlpha(1f);
            v.setTranslationY(0f);
        }
        materialEntranceViews.clear();
    }

    private static int scrollY(View s) {
        return s instanceof RecyclerView ? ((RecyclerView) s).computeVerticalScrollOffset() : s.getScrollY();
    }

    private static final String[] INSET_TAGS = {"ie_scroll", "ie_inset_top", "ie_inset_bottom",
            "ie_scroll_list", "ie_inset_bottom_margin", "ie_float_above_nav"};

    private void applyContentInsets(View root) {
        int bottom = bottomClearance();
        boolean tagged = false;
        for (String t : INSET_TAGS) if (root.findViewWithTag(t) != null) { tagged = true; break; }
        if (!tagged) {
            // Safety net: a screen without inset tags must still never draw under the status
            // bar / camera cutout or behind the floating pill.
            padTagged(root, root, bars.top, bottom);
            root.setPadding(bars.left, root.getPaddingTop(), bars.right, root.getPaddingBottom());
            return;
        }
        padTagged(root, "ie_scroll", bars.top, bottom);
        padTagged(root, "ie_inset_top", bars.top, -1);
        padTagged(root, "ie_inset_bottom", -1, bottom);
        padTagged(root, "ie_scroll_list", -1, bottom);
        View card = root.findViewWithTag("ie_inset_bottom_margin");
        if (card != null && card.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) card.getLayoutParams();
            lp.bottomMargin = bottom;
            card.setLayoutParams(lp);
        }
        View fab = root.findViewWithTag("ie_float_above_nav");
        if (fab != null && fab.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) fab.getLayoutParams();
            Object base = fab.getTag(R.id.ie_base_margin);
            if (base == null) { base = lp.bottomMargin; fab.setTag(R.id.ie_base_margin, base); }
            lp.bottomMargin = (int) base + bottom - Math.round(Motion.dp(this, 16));
            fab.setLayoutParams(lp);
        }
        // Horizontal cutouts / gesture insets in landscape.
        root.setPadding(bars.left, root.getPaddingTop(), bars.right, root.getPaddingBottom());
    }

    private static void padTagged(View root, String tag, int top, int bottom) {
        View v = root.findViewWithTag(tag);
        if (v == null) return;
        padTagged(root, v, top, bottom);
    }

    private static void padTagged(View root, View v, int top, int bottom) {
        int[] base = (int[]) v.getTag(R.id.ie_base_padding);
        if (base == null) {
            base = new int[]{v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), v.getPaddingBottom()};
            v.setTag(R.id.ie_base_padding, base);
        }
        v.setPadding(base[0], top >= 0 ? base[1] + top : v.getPaddingTop(),
                base[2], bottom >= 0 ? base[3] + bottom : v.getPaddingBottom());
        if (v instanceof ViewGroup) ((ViewGroup) v).setClipToPadding(false);
    }

    @androidx.annotation.Nullable
    private ScrollSink wireScroll(View scroller, View largeTitle) {
        if (scroller == null) return null;
        final float edgeRange = Motion.dp(this, 12);
        final float minimizeAt = Motion.dp(this, 24);
        final float restoreAt = Motion.dp(this, 12);
        ScrollSink sink = new ScrollSink() {
            private int last;
            private int travel;

            @Override
            public void syncChrome(int y) {
                // Compact bar frosts in as the large title passes under it.
                if (largeTitle != null) {
                    float start = largeTitle.getTop() + largeTitle.getHeight() * 0.35f;
                    float range = Math.max(1f, largeTitle.getHeight() * 0.65f);
                    float p = Math.max(0f, Math.min(1f, (y - start) / range));
                    if (topBar.getAlpha() != p) topBar.setAlpha(p);
                    edge.setProgress(Math.min(1f, Math.max(0f, y / edgeRange)));
                }
                last = y;
                travel = 0;
                // A retained tab may be restored at a non-zero scroll position. Sync the chrome
                // immediately instead of waiting for a later scroll callback.
                if (!materialStyle) nav.setMinimized(y >= minimizeAt);
            }

            @Override
            public void onScroll(int y) {
                if (!scroller.isShown()) return; // Hidden retained tabs cannot own the chrome.
                if (largeTitle != null) {
                    float start = largeTitle.getTop() + largeTitle.getHeight() * 0.35f;
                    float range = Math.max(1f, largeTitle.getHeight() * 0.65f);
                    float p = Math.max(0f, Math.min(1f, (y - start) / range));
                    if (topBar.getAlpha() != p) topBar.setAlpha(p);
                    edge.setProgress(Math.min(1f, Math.max(0f, y / edgeRange)));
                }
                int dy = y - last;
                last = y;
                if (dy == 0) return;
                if ((dy > 0 && travel < 0) || (dy < 0 && travel > 0)) travel = 0;
                travel += dy;
                // HyperSpring shrinks the whole bar after 24dp down, restores after 12dp up.
                // Direction accumulation also works with slow, sub-touch-slop scroll frames.
                if (y <= restoreAt || travel <= -restoreAt) {
                    if (!materialStyle) nav.setMinimized(false);
                    travel = 0;
                } else if (travel >= minimizeAt) {
                    if (!materialStyle) nav.setMinimized(true);
                    travel = 0;
                }
            }
        };
        if (scroller instanceof NestedScrollView) {
            ((NestedScrollView) scroller).setOnScrollChangeListener(
                    (NestedScrollView.OnScrollChangeListener) (v, x, y, ox, oy) -> sink.onScroll(y));
        } else if (scroller instanceof RecyclerView) {
            ((RecyclerView) scroller).addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                    sink.onScroll(rv.computeVerticalScrollOffset());
                }
            });
        }
        return sink;
    }

    private interface ScrollSink {
        void onScroll(int y);

        void syncChrome(int y);
    }

    @Override
    public void onBackPressed() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack();
        } else {
            super.onBackPressed();
        }
    }
}

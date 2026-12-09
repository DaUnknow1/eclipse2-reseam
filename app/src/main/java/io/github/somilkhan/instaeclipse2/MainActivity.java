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
    /** True while the initial programmatic nav selection is being applied (no listener work). */
    private boolean applyingInitialSelection;
    private View splashOverlay;
    private Runnable splashExit;
    private Runnable pendingEntrance;
    private View pendingEntrancePage;
    private boolean splashShowing;
    private boolean launchFlight;
    private androidx.core.splashscreen.SplashScreenViewProvider splashProvider;
    private float splashCaptureCx, splashCaptureCy, splashCaptureSize;
    private boolean splashCaptured;
    private boolean splashProviderRemoved;
    private android.animation.ValueAnimator launchAnimator;
    private View launchHeaderTile;
    private Runnable launchBegin;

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
        // LastWave launch architecture: install the compat splash screen while
        // the manifest splash theme is still active, capture its exit provider
        // (instead of running the default exit animation), and let the in-app
        // timeline take over from the exact system-splash glyph bounds.
        try {
                androidx.core.splashscreen.SplashScreen splashScreen =
                        androidx.core.splashscreen.SplashScreen.installSplashScreen(this);
                splashScreen.setOnExitAnimationListener(provider -> {
                    splashProvider = provider;
                    android.view.View icon = provider.getIconView();
                    if (icon != null && icon.getWidth() > 0) {
                        int[] loc = new int[2];
                        icon.getLocationInWindow(loc);
                        float vw = icon.getWidth() * icon.getScaleX();
                        float vh = icon.getHeight() * icon.getScaleY();
                        // ic_app_mark glyph fills ~60% of its viewport (path bbox).
                        splashCaptureSize = Math.min(vw, vh) * 0.6f;
                        splashCaptureCx = loc[0] + icon.getWidth() * icon.getScaleX() / 2f;
                        splashCaptureCy = loc[1] + icon.getHeight() * icon.getScaleY() / 2f;
                        splashCaptured = true;
                    }
                    // Provider removal is deferred to the morph crossfade in
                    // begin (below), so the system glyph fades into the
                    // in-app morph instead of cutting to a second screen.
                });
            } catch (Throwable ignored) { }
        // Launch theme is the splash; switch to the real theme before inflating.
        setTheme(R.style.Theme_InstaEclipse);
        Appearance.applyTheme(this);
        super.onCreate(savedInstanceState);
        // Appearance overlays (palette / Material 3 / AMOLED) on top of the base theme.
        Appearance.apply(this);
        materialStyle = Appearance.isMaterial3(this);
        appliedSignature = appearanceSignature();
        coldStart = savedInstanceState == null;
        // Log init reads the persisted history file and frame-cache cleanup is disk IO:
        // keep both off the startup frame path. Logging buffers lines logged before init
        // completes, so doing this on a background thread loses nothing.
        Context appContext = getApplicationContext();
        new Thread(() -> {
            io.github.somilkhan.instaeclipse2.utils.log.Logging.init(appContext,
                    "instaeclipse_companion.log");
            io.github.somilkhan.instaeclipse2.mods.media.FrameSessionCache
                    .cleanupOrphans(appContext.getCacheDir());
        }, "ie-startup-cleanup").start();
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
        splashOverlay = splash;
        if (splash != null) {
            // The overlay must cover the nav chrome too, otherwise the pill /
            // material bar sits visibly on top of the loading screen.
            splash.bringToFront();
            if (savedInstanceState != null) {
                // Loading screen only on cold start: on recreate (returning
                // from Appearance, theme changes) it must never replay.
                // Detach rather than hide so the wavy loader never starts,
                // and drop the system splash provider immediately so its
                // (dark) window cannot flash black over the restored UI.
                dismissSplashOverlay(splash);
                ensureSplashProviderRemoved(getWindow().getDecorView());
            } else if (!Appearance.screenAnimations(this) || Motion.reduceMotion()) {
                // Static loading screen: logo stays visible a real 750ms
                // even with system animations off (LastWave hold behavior).
                splashShowing = true;
                launchFlight = true;
                View staticBlob = splash.findViewById(R.id.splash_blob);
                if (staticBlob != null) {
                    staticBlob.setAlpha(1f);
                    staticBlob.setScaleX(1f);
                    staticBlob.setScaleY(1f);
                }
                View staticGlyph = splash.findViewById(R.id.splash_glyph);
                if (staticGlyph instanceof android.widget.ImageView) {
                    ((android.widget.ImageView) staticGlyph).setImageTintList(
                            android.content.res.ColorStateList.valueOf(Appearance.color(this,
                                    com.google.android.material.R.attr.colorOnPrimary)));
                }
                splashExit = () -> {
                    ensureSplashProviderRemoved(getWindow().getDecorView());
                    splash.postDelayed(() -> {
                        splashShowing = false;
                        dismissSplashOverlay(splash);
                    }, 750);
                };
                splash.post(splashExit);
            } else {
                splashShowing = true;
                launchFlight = true;
                // Combined loading screen: LastWave hold -> morph -> flight
                // timeline (logo morphs its tint, then flies into the Home
                // header tile) with the M3E wavy loader visible during the
                // hold+morph. splashExit is the measurement-gated starter;
                // cancelSplash() removes it like before.
                View splashBg = splash.findViewById(R.id.splash_bg);
                View splashBadge = splash.findViewById(R.id.splash_mark);
                View splashBlob = splash.findViewById(R.id.splash_blob);
                View splashGlyph = splash.findViewById(R.id.splash_glyph);
                View splashWavy = splash.findViewById(R.id.splash_spinner);
                if (splashBlob != null) {
                    splashBlob.setAlpha(0f);
                    splashBlob.setScaleX(0.8f);
                    splashBlob.setScaleY(0.8f);
                }
                if (splashWavy != null) splashWavy.setAlpha(0f);
                // Glyph starts as the white system-splash glyph, morphs to the
                // header glyph tint (LastWave iconForeground -> headerForeground).
                final int tintFrom = androidx.core.content.ContextCompat.getColor(this, R.color.white);
                if (splashBg != null) {
                    splashBg.setBackgroundColor(androidx.core.content.ContextCompat.getColor(
                            this, R.color.ie_background));
                }
                final int tintTo = Appearance.color(this,
                        com.google.android.material.R.attr.colorOnPrimary);
                splashExit = () -> startLaunchTimeline(splash, splashBg, splashBadge,
                        splashBlob, splashGlyph, splashWavy, tintFrom, tintTo);
                splash.post(splashExit);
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
                // Initial/restore programmatic selection (below): the fragment
                // is already shown directly, so just accept the selection
                // without re-running showTab's fade or the icon bounce.
                if (applyingInitialSelection) return true;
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
        applyingInitialSelection = true;
        try {
            if (savedInstanceState == null) {
                if (materialStyle) materialNav.setSelectedItemId(R.id.nav_home);
                else nav.setSelectedItemId(R.id.nav_home);
            } else if (materialStyle) {
                // Fresh menu (labels/icons prefs) loses the restored selection; re-apply.
                materialNav.setSelectedItemId(currentTab);
            }
        } finally {
            applyingInitialSelection = false;
        }

        nav.setOnItemSelectedListener(id -> {
            if (getSupportFragmentManager().isStateSaved()) {
                nav.setSelectedItemId(currentTab);
                return;
            }
            showTab(id, true);
        });

        if (savedInstanceState != null) {
            // The FragmentManager restored the visible tab's view during
            // super.onCreate, before the lifecycle callback above was
            // registered, so onContentView never ran for it: no inset
            // padding, no scroller binding, no chrome sync until the next
            // tab switch. Wire the restored page explicitly (the entrance
            // gate is cold-start only, so this is inert on recreate).
            Fragment restored = getSupportFragmentManager().findFragmentByTag(tagFor(currentTab));
            if (restored != null && restored.getView() != null) {
                onContentView(restored.getView());
            }
        }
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
        // Any deferred cold-start entrance belongs to the launch tab; a tab
        // switch before it fires must not let it play on a hidden page.
        cancelPendingEntrance();
        String tag = tagFor(navId);
        Fragment target = fm.findFragmentByTag(tag);
        boolean created = target == null;
        if (created) {
            target = newTab(navId);
            if (target == null) return;
        }
        if (!created && navId == currentTab && target.getView() != null && !target.isHidden()) {
            // Reselecting the visible tab: settle any in-flight fade in place
            // instead of blinking the page out and back in (Material path
            // would restart its alpha/scale animation from 0 / 0.985).
            View v = target.getView();
            v.animate().cancel();
            v.setAlpha(1f);
            v.setScaleX(1f);
            v.setScaleY(1f);
            v.setTranslationY(0f);
            return;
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
        if (v == null) {
            recycleSnapshot(snapshot);
            return; // first launch: the lifecycle callback wires it once the view exists
        }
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
            // A cancelled fade-in can leave the page mid-scale; never carry
            // that into a non-animated switch.
            v.setAlpha(1f);
            v.setScaleX(1f);
            v.setScaleY(1f);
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
                        recycleSnapshot(snapshot);
                    });
        } else if (snapshot != null) {
            recycleSnapshot(snapshot);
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

    /** Releases a snapshot bitmap promptly; rapid tab taps would otherwise pile up GC pressure. */
    private static void recycleSnapshot(android.widget.ImageView snapshot) {
        if (snapshot == null) return;
        android.graphics.drawable.Drawable drawable = snapshot.getDrawable();
        snapshot.setImageDrawable(null);
        if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
            android.graphics.Bitmap bitmap =
                    ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
    }

    private void cancelPendingEntrance() {
        if (pendingEntrance != null && pendingEntrancePage != null) {
            pendingEntrancePage.removeCallbacks(pendingEntrance);
        }
        pendingEntrance = null;
        pendingEntrancePage = null;
    }

    /** Stops the loading screen immediately (stop/destroy): never leave it half-faded. */
    private void cancelSplash() {
        if (splashExit != null && splashOverlay != null) {
            splashOverlay.removeCallbacks(splashExit);
        }
        splashExit = null;
        cancelPendingEntrance();
        if (launchAnimator != null) {
            launchAnimator.cancel();
            launchAnimator = null;
        }
        if (splashProvider != null) {
            try {
                splashProvider.remove();
            } catch (Throwable ignored) { }
            splashProvider = null;
        }
        splashProviderRemoved = true;
        splashCaptured = false;
        if (launchBegin != null && splashOverlay != null) {
            splashOverlay.removeCallbacks(launchBegin);
        }
        launchBegin = null;
        // The flight timeline hides the Home header tile until landing;
        // a stop before it begins must not leave the tile invisible.
        if (launchHeaderTile != null) {
            launchHeaderTile.setAlpha(1f);
            launchHeaderTile = null;
        }
        if (splashOverlay != null) {
            splashOverlay.animate().cancel();
            View mark = splashOverlay.findViewById(R.id.splash_mark);
            if (mark != null) mark.animate().cancel();
            View spinner = splashOverlay.findViewById(R.id.splash_spinner);
            if (spinner != null) spinner.animate().cancel();
            View content = splashOverlay.findViewById(R.id.splash_content);
            if (content != null) content.animate().cancel();
            dismissSplashOverlay(splashOverlay);
        }
        splashShowing = false;
    }

    /**
     * Removes the (cold-start-only) overlay from the hierarchy instead of
     * just hiding it: a GONE wavy loader would keep its animator ticking
     * for the life of the activity, and detach is what stops it.
     */
    private static void dismissSplashOverlay(View splash) {
        if (splash.getParent() instanceof ViewGroup) {
            ((ViewGroup) splash.getParent()).removeView(splash);
        } else {
            splash.setVisibility(View.GONE);
        }
    }

    /** Removes the captured system splash after two posted frames (LastWave handoff). */
    /**
     * Crossfade handoff (one continuous animation): the captured system
     * splash surface fades out over the first 300ms of the hold while the
     * identical-bounds in-app glyph underneath is revealed and the wavy
     * loader fades in below it — system splash, loading and morph/flight
     * read as a single sequence, not two screens. Absolute safety removal
     * covers stalls.
     */
    /**
     * Handoff removal: the captured system splash is removed two frames
     * after begin has applied the captured glyph transform, so the cut is
     * invisible. Decor-anchored safeties guarantee it can never stick
     * (a stuck system splash is a permanent black screen).
     */
    private void removeSplashProviderAtHandoff(View splash) {
        View decor = getWindow() != null ? getWindow().getDecorView() : splash;
        ensureSplashProviderRemoved(decor);
        if (decor != null) {
            decor.postDelayed(() -> ensureSplashProviderRemoved(decor), 2000);
        }
        if (splash != null && splash != decor) {
            splash.postDelayed(() -> ensureSplashProviderRemoved(decor), 2500);
        }
    }

    /** Idempotently removes the captured system splash provider after two frames. */
    private void ensureSplashProviderRemoved(View anchor) {
        androidx.core.splashscreen.SplashScreenViewProvider provider = splashProvider;
        if (provider == null || splashProviderRemoved) return;
        if (anchor == null || !anchor.isAttachedToWindow()) {
            View decor = getWindow() != null ? getWindow().getDecorView() : null;
            if (decor == null || decor == anchor) return;
            ensureSplashProviderRemoved(decor);
            return;
        }
        splashProviderRemoved = true;
        anchor.postOnAnimation(() -> anchor.postOnAnimation(() -> {
            try {
                provider.remove();
            } catch (Throwable ignored) { }
            if (splashProvider == provider) splashProvider = null;
        }));
    }

    /**
     * LastWave-style launch: waits for the Home header tile to be laid out
     * (hiding it meanwhile), then runs the combined timeline. Falls back to
     * a plain fade if the header never measures.
     */
    private void startLaunchTimeline(View splash, View splashBg, View badge, View blob,
                                     View glyph, View wavy, int tintFrom, int tintTo) {
        if (isFinishing() || isDestroyed()) return;
        View headerTile = findViewById(R.id.home_header_tile);
        boolean land = headerTile != null && currentTab == R.id.nav_home;
        if (headerTile != null) headerTile.setAlpha(0f);
        launchHeaderTile = headerTile;
        final boolean[] started = {false};
        Runnable begin = () -> {
            if (started[0] || !splashShowing || isFinishing() || isDestroyed()) return;
            started[0] = true;
            // Match the captured system-splash glyph bounds first (LastWave
            // handoff), remove the provider after two frames, then hold a
            // real-time 750ms (visible even with system animations off)
            // before the morph+flight animator runs.
            float startTx = 0f, startTy = 0f, startScale = 1f;
            float totalDx = 0f, totalDy = 0f, scaleTo = 1f;
            boolean canLand = land;
            if (badge != null && badge.getWidth() > 0) {
                int[] bLoc = new int[2];
                badge.getLocationInWindow(bLoc);
                float bcx = bLoc[0] + badge.getWidth() / 2f;
                float bcy = bLoc[1] + badge.getHeight() / 2f;
                if (!splashCaptured) {
                    try {
                        float iconPx = getResources().getDimension(
                                androidx.core.splashscreen.R.dimen.splashscreen_icon_size_no_background);
                        splashCaptureSize = iconPx * 0.6f;
                        splashCaptureCx = bcx;
                        splashCaptureCy = bcy;
                        splashCaptured = true;
                    } catch (Throwable ignored) { }
                }
                if (splashCaptured) {
                    startTx = splashCaptureCx - bcx;
                    startTy = splashCaptureCy - bcy;
                    float glyphPx = 96f * badge.getResources().getDisplayMetrics().density;
                    if (glyphPx > 0) {
                        startScale = Math.max(0.4f,
                                Math.min(4f, splashCaptureSize / glyphPx));
                    }
                }
                if (canLand && headerTile != null && headerTile.getWidth() > 0) {
                    int[] hLoc = new int[2];
                    headerTile.getLocationInWindow(hLoc);
                    totalDx = (hLoc[0] + headerTile.getWidth() / 2f) - bcx;
                    totalDy = (hLoc[1] + headerTile.getHeight() / 2f) - bcy;
                    scaleTo = headerTile.getWidth() / (float) badge.getWidth();
                } else {
                    canLand = false;
                    totalDx = startTx;
                    totalDy = startTy;
                    scaleTo = startScale;
                }
                badge.setTranslationX(startTx);
                badge.setTranslationY(startTy);
                badge.setScaleX(startScale);
                badge.setScaleY(startScale);
            }
            if (wavy != null) {
                wavy.animate().alpha(1f)
                        .setInterpolator(Motion.EMPHASIZED)
                        .setDuration(Motion.scaledDuration(300)).start();
            }
            removeSplashProviderAtHandoff(splash);
            final float fStartTx = startTx, fStartTy = startTy, fStartScale = startScale;
            final float fTotalDx = totalDx, fTotalDy = totalDy, fScaleTo = scaleTo;
            final boolean fCanLand = canLand;
            // Real-time brand hold (450ms): long enough to read as one
            // continuous splash with the system phase, short enough that a
            // ready app never feels gated by decoration.
            splash.postDelayed(() -> {
                if (!splashShowing || isFinishing() || isDestroyed()) return;
                runLaunchTimeline(splash, splashBg, badge, blob, glyph, wavy,
                        tintFrom, tintTo, headerTile, fCanLand,
                        fStartTx, fStartTy, fStartScale, fTotalDx, fTotalDy, fScaleTo);
            }, 450);
        };
        launchBegin = begin;
        View decor = getWindow() != null ? getWindow().getDecorView() : splash;
        if (decor != null) {
            decor.getViewTreeObserver().addOnPreDrawListener(
                    new android.view.ViewTreeObserver.OnPreDrawListener() {
                        @Override
                        public boolean onPreDraw() {
                            decor.getViewTreeObserver().removeOnPreDrawListener(this);
                            begin.run();
                            return true;
                        }
                    });
            splash.postDelayed(begin, 500);
        } else {
            begin.run();
        }
    }

    /**
     * Combined timeline (LastWave proportions): 750ms hold (wavy loader
     * runs) -> 300ms morph (blob scales/fades in, glyph tint morphs to the
     * header tint) -> 650ms flight (badge flies+shrinks onto the header
     * tile while the splash background fades; without a header target the
     * badge simply fades out). FastOutSlowIn per phase, linear master clock.
     */
    private void runLaunchTimeline(View splash, View splashBg, View badge, View blob,
                                   View glyph, View wavy, int tintFrom, int tintTo,
                                   View headerTile, boolean land,
                                   float startTx, float startTy, float startScale,
                                   float totalDx, float totalDy, float scaleTo) {
        final boolean canLand = land;
        final float fStartTx = startTx, fStartTy = startTy, fStartScale = startScale;
        final float fDx = totalDx, fDy = totalDy, fScaleTo = scaleTo;
        // Morph (300ms) then flight (650ms); the 750ms hold already elapsed
        // as a real-time delay before this animator started (LastWave).
        final float morphEnd = 300f / 950f;
        final int splashBlack = androidx.core.content.ContextCompat.getColor(
                this, R.color.ie_background);
        final int themeBgColor = Appearance.color(this, R.attr.ieBackground);
        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(Motion.scaledDuration(950));
        anim.setInterpolator(new android.view.animation.LinearInterpolator());
        anim.addUpdateListener(a -> {
            float p = (Float) a.getAnimatedValue();
            float morphRaw = clamp01(p / morphEnd);
            float morph = Motion.FAST_OUT_SLOW_IN.getInterpolation(morphRaw);
            float flight = Motion.FAST_OUT_SLOW_IN.getInterpolation(
                    clamp01((p - morphEnd) / (1f - morphEnd)));
            if (blob != null) {
                blob.setAlpha(morph);
                float bs = 0.8f + 0.2f * morph;
                blob.setScaleX(bs);
                blob.setScaleY(bs);
            }
            if (glyph instanceof android.widget.ImageView) {
                ((android.widget.ImageView) glyph).setImageTintList(
                        android.content.res.ColorStateList.valueOf(
                                (Integer) new android.animation.ArgbEvaluator().evaluate(
                                        morph, tintFrom, tintTo)));
            }
            if (wavy != null) {
                wavy.setAlpha(1f - morphRaw);
            }
            if (badge != null) {
                badge.setTranslationX(fStartTx + (fDx - fStartTx) * flight);
                badge.setTranslationY(fStartTy + (fDy - fStartTy) * flight);
                float s = fStartScale + (fScaleTo - fStartScale) * flight;
                badge.setScaleX(s);
                badge.setScaleY(s);
                if (!canLand) badge.setAlpha(1f - flight);
            }
            if (splashBg != null) {
                splashBg.setBackgroundColor((Integer) new android.animation.ArgbEvaluator().evaluate(
                        morph, splashBlack, themeBgColor));
                splashBg.setAlpha(1f - flight);
            }
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                launchAnimator = null;
                launchBegin = null;
                if (splashProvider != null) {
                    try {
                        splashProvider.remove();
                    } catch (Throwable ignored) { }
                    splashProvider = null;
                    splashProviderRemoved = true;
                }
                if (headerTile != null) headerTile.setAlpha(1f);
                launchHeaderTile = null;
                splashShowing = false;
                dismissSplashOverlay(splash);
            }
        });
        launchAnimator = anim;
        anim.start();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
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
            return;
        }
        enforceSingleShownTab();
    }

    /**
     * Self-heal for the one-shown / one-resumed invariant: a Material
     * crossfade whose end action fires while the fragment state is saved
     * skips its hide, which would otherwise leave the outgoing page shown
     * underneath the current one until the next tab switch.
     */
    private void enforceSingleShownTab() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        Fragment current = fm.findFragmentByTag(tagFor(currentTab));
        if (current == null) return;
        androidx.fragment.app.FragmentTransaction tx =
                fm.beginTransaction().setReorderingAllowed(true);
        boolean changed = false;
        for (Fragment f : fm.getFragments()) {
            if (f.getId() != R.id.fragment_container) continue;
            if (f == current) {
                if (f.isHidden()) {
                    tx.show(f);
                    changed = true;
                }
            } else if (!f.isHidden()) {
                tx.hide(f);
                changed = true;
            }
        }
        if (changed) tx.commitNow();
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
        cancelSplash();
        entrance.finish();
        finishMaterialEntrance();
        tabReveal.finish();
        if (nav != null && !materialStyle) nav.onHostStop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        cancelSplash();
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
        // Without a layout there is no center to bounce around; scaling
        // about the default top-left pivot looks like a glitch.
        if (icon.getWidth() <= 0 || icon.getHeight() <= 0) return;
        icon.setPivotX(icon.getWidth() / 2f);
        icon.setPivotY(icon.getHeight() / 2f);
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
        if (startupEntranceEnabled && !launchFlight && Appearance.screenAnimations(this)
                && coldStart && !entranceStarted && currentTab == R.id.nav_home
                && title != null && !Boolean.getBoolean("instaeclipse.screenshotDir")) {
            entranceStarted = true;
            Runnable startEntrance = () -> {
                pendingEntrance = null;
                pendingEntrancePage = null;
                // The user may have switched tabs or backgrounded the app
                // while this was queued; never play it on a hidden page or
                // replay it after a stop (finishMaterialEntrance / onStop
                // also remove the callback and bump the generation).
                if (isFinishing() || isDestroyed() || view != currentRoot
                        || currentTab != R.id.nav_home) return;
                if (materialStyle) {
                    playMaterialEntrance(view);
                } else {
                    entrance.play(findViewById(R.id.main), view, nav);
                }
            };
            // When the loading screen is showing, start the entrance as it
            // fades out (550ms hold) so the opening motion is actually seen
            // instead of playing invisibly underneath the overlay. Kept in
            // fields so a tab switch / onStop can cancel it.
            if (!Motion.reduceMotion()) {
                pendingEntrance = startEntrance;
                pendingEntrancePage = view;
                view.postDelayed(startEntrance, Motion.scaledDuration(550));
            } else {
                startEntrance.run();
            }
        }
    }

    private final java.util.List<View> materialEntranceViews = new java.util.ArrayList<>();
    /** Bumped by finishMaterialEntrance so a queued post cannot replay after a stop. */
    private int materialEntranceGeneration;

    /**
     * Material cold-start entrance: sections rise + fade in with a gentle
     * stagger (450ms emphasized each, 50ms apart), then the nav bar follows.
     * Relaxed counterpart to the Glass wave entrance.
     */
    private void playMaterialEntrance(View page) {
        if (Motion.reduceMotion() || !Appearance.screenAnimations(this)
                || !(page instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) page;
        ViewGroup list = group.getChildAt(0) instanceof ViewGroup
                ? (ViewGroup) group.getChildAt(0) : group;
        int generation = materialEntranceGeneration;
        list.post(() -> {
            if (generation != materialEntranceGeneration || !isAdded(list)) return;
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
        materialEntranceGeneration++;
        // Copy first: cancelling a ViewPropertyAnimator can run its end
        // action synchronously, which removes the view from the live list
        // mid-iteration.
        java.util.List<View> views = new java.util.ArrayList<>(materialEntranceViews);
        materialEntranceViews.clear();
        for (View v : views) {
            v.animate().cancel();
            v.setAlpha(1f);
            v.setTranslationY(0f);
        }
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

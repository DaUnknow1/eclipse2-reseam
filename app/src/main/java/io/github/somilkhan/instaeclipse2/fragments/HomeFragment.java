package io.github.somilkhan.instaeclipse2.fragments;

import io.github.somilkhan.instaeclipse2.ui.glass.GlassDialogs;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassKpiCard;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassPress;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassSegmentedControl;
import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.core.Contributor;

public class HomeFragment extends Fragment {

    // px/s scroll speed — feels like a gentle conveyor belt
    private static final float SCROLL_SPEED_DP_PER_SEC = 48f;
    /** Carousels rest on the content margin for a moment before drifting. */
    private static final long AUTO_SCROLL_DELAY_MS = 3000L;
    /** Screenshot tests turn the drift off so cards are captured at their resting position. */
    @androidx.annotation.VisibleForTesting
    public static boolean autoScrollEnabled = true;

    private static final String PREFS_NAME = "instaeclipse_cache";
    private static final String PREF_PINNED = "homePinnedShortcuts";
    private static final String DEFAULT_PINNED = "isGhostSeen,isGhostTyping,isGhostStory,isAdBlockEnabled";
    private static final int MAX_PINNED = 8;

    /**
     * Boolean pref keys that represent user-facing features (mirrors the switches in
     * FeaturesFragment). Quick-toggle menu config (quickToggle*), Extreme Mode and derived flags
     * are deliberately excluded so the hero count reflects actual enabled features.
     */
    private static final String[] FEATURE_KEYS = {
            // Ghost mode
            "isGhostSeen", "isGhostTyping", "isGhostStory", "isGhostLive", "allowScreenshots",
            "isGhostScreenshot", "isGhostViewOnce", "permanentViewMode", "keepEphemeralMessages",
            "keepUnsentMessages", "keepEditHistory", "jumpToFirstMessage", "translateMessages", "bulkUnsend", "chatExport",
            // Ads & analytics
            "isAdBlockEnabled", "isAnalyticsBlocked", "disableTrackingLinks", "openLinksExternally",
            // Clean feed
            "hideSuggestionsInFeed", "hideThreadsSuggestions", "hideLikedPosts", "hideCommunityNotes", "followingOnlyFeed",
            "hidePlusUpsells", "expandCaptions",
            // Distraction-free
            "disableStories", "disableFeed", "disableReels", "disableReelsExceptDM", "disableExplore",
            "disableComments", "hideNotesTray", "hideDmBlend", "hideThreadsButton", "readReceiptChats",
            // Navigation bar
            "hideTabHome", "hideTabReels", "hideTabCreate", "hideTabMessages", "hideTabActivity", "hideTabProfile",
            // Misc
            "disableStoryFlipping", "disableVideoAutoPlay", "spoofLastSeen", "disableRepost", "showFollowerToast",
            "showFeatureToasts", "enableStoryMentions", "disableDiscoverPeople", "enableCopyComment",
            "disableDoubleTapLike", "enableCaptionCopy", "enablePhotoZoom", "removeMetaAI",
            "hideShareCreateGroup", "removeEmptyBottomSpace", "confirmCalls", "confirmLikes", "confirmFollows", "confirmFeedRefresh", "backLeavesHome", "disableSearchHistory", "hideInstants", "hideDmSuggestions",
            "externalDownloader", "enableStickerDownload", "profileSpoofer", "profileMenuTools", "postCountSpoof", "profileAnalyzer",
            "exactTimestamps", "likeUndo", "profileFollowsYouLabel", "fancyBioFont", "savedOnProfile",
            "storyViewerSearch", "storyLinks", "storyInfo", "commentSearch", "followListExport", "followersHistory",
            // Lock / hide chats
            "lockDirectMessages", "lockWholeApp", "lockSavedCollections", "lockUseFingerprint",
            "hideSpecificChats",
            // Location / theme
            "spoofLocation", "customThemeEnabled", "customFontEnabled", "customEmojiEnabled",
            // Downloader
            "enablePostDownload", "enableStoryDownload", "enableReelDownload", "enableProfileDownload",
            "downloaderUsernameFolder", "downloaderAddTimestamp", "copyMediaLink", "offerAudioDownload",
            "enableVoiceDownload", "enableDmMediaDownload", "offerCopyImage", "offerMediaInfo", "offerPlaybackSpeed",
            "forceReelScrubber", "holdLeftSlowMotion", "maxUploadQuality", "saveInstants", "uploadInstants", "cacheStories",
            // Developer
            "isDevEnabled", "removeBuildExpiredPopup"
    };

    /** Keys of the Messages sub-menu (mirrors FeaturesFragment.buildMessagesDefs). */
    private static final String[] MESSAGE_KEYS = {
            "isGhostViewOnce", "permanentViewMode", "keepEphemeralMessages",
            "keepUnsentMessages", "keepUnsentInChat", "showDeletedMessagesButton",
            "keepEditHistory", "allowScreenshots", "jumpToFirstMessage",
            "confirmCalls", "translateMessages", "bulkUnsend", "chatExport",
            "hideNotesTray", "hideDmSuggestions", "hideDmBlend", "hideShareCreateGroup"
    };

    /** Distraction keys FeaturesFragment locks while Extreme Mode is on. */
    private static final List<String> EXTREME_LOCKED = Arrays.asList(
            "disableStories", "disableFeed", "disableReels", "disableReelsExceptDM",
            "disableExplore", "disableComments");

    /** A pinnable toggle on the Home dashboard. */
    private static final class Shortcut {
        final String key;
        final int labelRes;
        final int iconRes;
        final int accent;

        Shortcut(String key, int labelRes, int iconRes, int accent) {
            this.key = key;
            this.labelRes = labelRes;
            this.iconRes = iconRes;
            this.accent = accent;
        }
    }

    // Same icons / accent colours FeaturesFragment uses for these rows.
    private static final List<Shortcut> CATALOG = Arrays.asList(
            new Shortcut("isGhostSeen", R.string.ig_dialog_ghost_hide_dm_seen, R.drawable.ic_ui_eye_off, 0xFF5E5CE6),
            new Shortcut("isGhostTyping", R.string.ig_dialog_ghost_hide_typing, R.drawable.ic_ui_chat, 0xFF5E5CE6),
            new Shortcut("isGhostStory", R.string.ig_dialog_ghost_hide_story_views, R.drawable.ic_ui_story_ring, 0xFF5E5CE6),
            new Shortcut("isGhostViewOnce", R.string.ig_dialog_ghost_hide_view_once, R.drawable.ic_ui_eye_off, 0xFF5E5CE6),
            new Shortcut("isGhostScreenshot", R.string.ig_dialog_ghost_bypass_screenshot, R.drawable.ic_ui_camera, 0xFF5E5CE6),
            new Shortcut("enablePostDownload", R.string.ig_dialog_downloader_posts, R.drawable.ic_ui_download, 0xFFFF9F0A),
            new Shortcut("enableReelDownload", R.string.ig_dialog_downloader_reels, R.drawable.ic_ui_download, 0xFFFF9F0A),
            new Shortcut("enableStoryDownload", R.string.ig_dialog_downloader_stories, R.drawable.ic_ui_download, 0xFFFF9F0A),
            new Shortcut("isAdBlockEnabled", R.string.ig_dialog_ad_block_ads, R.drawable.ic_ui_shield, 0xFFFF453A),
            new Shortcut("customThemeEnabled", R.string.theme_enable, R.drawable.ic_ui_palette, 0xFFFF375F),
            new Shortcut("disableReels", R.string.ig_dialog_distraction_disable_reels, R.drawable.ic_ui_movie, 0xFF30D158),
            new Shortcut("disableStories", R.string.ig_dialog_distraction_disable_stories, R.drawable.ic_ui_story_ring, 0xFF30D158),
            new Shortcut("disableExplore", R.string.ig_dialog_distraction_disable_explore, R.drawable.ic_ui_search, 0xFF30D158),
            new Shortcut("maxUploadQuality", R.string.ig_dialog_max_upload_quality, R.drawable.ic_ui_upload, 0xFFFF9F0A),
            new Shortcut("confirmCalls", R.string.ig_call_confirm, R.drawable.ic_ui_phone_check, 0xFF5E5CE6),
            new Shortcut("enableStickerDownload", R.string.ig_feat_sticker_download, R.drawable.ic_ui_sticker_face, 0xFFFF9F0A),
            new Shortcut("profileAnalyzer", R.string.ig_profile_analyzer, R.drawable.ic_ui_chart_analyzer, 0xFFBF5AF2),
            new Shortcut("confirmFeedRefresh", R.string.ig_confirm_refresh, R.drawable.ic_ui_sparkle, 0xFF64D2FF)
    );

    private SharedPreferences localCache;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private View launchInstagramButton;
    private View restartInstagramButton;
    private android.animation.ObjectAnimator launchBlobAnimator;
    private MaterialCardView instagramStatusCard;
    private TextView instagramStatusText;
    private TextView versionText;
    private TextView instagramVariantText;
    private MaterialButton instagramMultiButton;
    private ImageView instagramLogo;
    private ImageButton instagramInfoIcon;
    private View logoContainer;
    private View statusPill;
    private ImageView statusDot;
    private TextView statusPillText;
    private TextView featuresCountText;
    private android.widget.GridLayout glassKpis;
    private final GlassKpiCard[] glassKpiCards = new GlassKpiCard[4];
    private GlassSegmentedControl glassKpiSegmentControl;
    private int glassKpiSegment;
    private static final String STATE_KPI_SEGMENT = "glassKpiSegment";
    private String installedInstagramVersion;
    private LinearLayout shortcutsContainer;
    private TextView shortcutsEmpty;
    private TextView shortcutsHint;

    private String activePackage;
    private List<String> installedPackages;
    private boolean moduleConfirmed;
    private boolean pingReceiverRegistered;

    private AutoScroller contributorsScroller;
    private View compatRow, compatDivider;
    private ImageView compatDot;
    private TextView compatText, compatValue;
    private AutoScroller specialThanksScroller;

    /**
     * Liveness ping: the module answers ACTION_REQUEST_PREFS with ACTION_SEND_PREFS from inside a
     * running Instagram process. A reply proves the module is loaded; no reply just means
     * Instagram isn't running, so we fall back to the plain install state. We only use the reply
     * as a signal — FeaturesFragment remains the one that syncs its contents into the cache.
     */
    private String pingNonce;
    private io.github.somilkhan.instaeclipse2.utils.ipc.ModuleReplies.Pending pingReply;

    private final BroadcastReceiver pingReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("io.github.somilkhan.instaeclipse2.ACTION_SEND_PREFS".equals(intent.getAction())
                    && io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity.nonceMatches(pingNonce, intent)) {
                moduleConfirmed = true;
                if (isAdded() && getView() != null) updateStatusPill();
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        if (savedInstanceState != null) {
            glassKpiSegment = Math.max(0, Math.min(2,
                    savedInstanceState.getInt(STATE_KPI_SEGMENT, 0)));
        }
        localCache = io.github.somilkhan.instaeclipse2.utils.core.CommonUtils.companionCache(requireContext());

        launchInstagramButton = view.findViewById(R.id.launch_instagram_button);
        restartInstagramButton = view.findViewById(R.id.restart_instagram_button);
        View downloadButton = view.findViewById(R.id.download_instagram_button);
        startLaunchBlobRotation(view);
        styleHomeActions(view);

        instagramStatusCard = view.findViewById(R.id.instagram_status_card);
        if (io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(requireContext())) {
            // Filled-card tone (repo filled variant) so the status card
            // separates from the page background in Material mode.
            instagramStatusCard.setCardBackgroundColor(
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(requireContext(),
                            com.google.android.material.R.attr.colorSurfaceContainerHighest));
        }
        instagramStatusText = view.findViewById(R.id.instagram_status_text);
        versionText = view.findViewById(R.id.home_version_text);
        instagramVariantText = view.findViewById(R.id.instagram_variant_text);
        instagramMultiButton = view.findViewById(R.id.instagram_multi_button);
        instagramLogo = view.findViewById(R.id.instagram_logo);
        instagramInfoIcon = view.findViewById(R.id.instagram_info_icon);
        logoContainer = view.findViewById(R.id.home_logo_container);
        statusPill = view.findViewById(R.id.home_status_pill);
        statusDot = view.findViewById(R.id.home_status_dot);
        statusPillText = view.findViewById(R.id.home_status_pill_text);
        compatRow = view.findViewById(R.id.home_compat_row);
        compatDivider = view.findViewById(R.id.home_compat_divider);
        compatDot = view.findViewById(R.id.home_compat_dot);
        compatText = view.findViewById(R.id.home_compat_text);
        compatValue = view.findViewById(R.id.home_compat_value);
        featuresCountText = view.findViewById(R.id.home_features_count);
        if (!io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(requireContext())) {
            // Glass: the KPI strip carries the enabled count and the installed
            // version, so the status card does not repeat them in another style.
            View featuresRow = view.findViewById(R.id.home_features_row);
            if (featuresRow != null) featuresRow.setVisibility(View.GONE);
            if (versionText != null) versionText.setVisibility(View.GONE);
        }
        shortcutsContainer = view.findViewById(R.id.home_shortcuts_container);
        shortcutsEmpty = view.findViewById(R.id.home_shortcuts_empty);
        shortcutsHint = view.findViewById(R.id.home_shortcuts_hint);
        bindGlassKpis(view);
        ((TextView) view.findViewById(R.id.home_app_version)).setText("v" + io.github.somilkhan.instaeclipse2.BuildConfig.VERSION_NAME.split(" ")[0]);

        int primary = primary();
        applyTonalSquare(view.findViewById(R.id.home_features_icon_container),
                view.findViewById(R.id.home_features_icon), primary);
        applyTonalSquare(view.findViewById(R.id.home_howto_icon_container),
                view.findViewById(R.id.search_icon), primary);

        View logsRow = view.findViewById(R.id.home_logs_row);
        if (logsRow != null) logsRow.setOnClickListener(v -> {
            if (getActivity() instanceof io.github.somilkhan.instaeclipse2.MainActivity) {
                ((io.github.somilkhan.instaeclipse2.MainActivity) getActivity()).selectTab(R.id.nav_logs);
            }
        });
        View updateRow = view.findViewById(R.id.home_update_row);
        if (updateRow != null) updateRow.setOnClickListener(v -> {
            try {
                startActivity(new Intent(requireContext(), io.github.somilkhan.instaeclipse2.utils.update.UpdateManagerActivity.class));
            } catch (Throwable ignored) {}
        });

        View backupRow = view.findViewById(R.id.home_backup_row);
        if (backupRow != null) backupRow.setOnClickListener(v -> {
            if (getActivity() instanceof io.github.somilkhan.instaeclipse2.MainActivity) {
                ((io.github.somilkhan.instaeclipse2.MainActivity) getActivity()).selectTab(R.id.nav_features);
            }
        });

        checkInstagramStatus();

        restartInstagramButton.setOnClickListener(v -> restartInstagram());
        downloadButton.setOnClickListener(v -> {
            String url = io.github.somilkhan.instaeclipse2.utils.core.ExportBrand.apkMirrorUrl(
                    io.github.somilkhan.instaeclipse2.utils.core.ExportBrand.STABLE_INSTAGRAM);
            safeStart(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        });
        view.findViewById(R.id.home_shortcuts_edit).setOnClickListener(v -> showEditShortcutsDialog());

        // Inflating ~70 contributor cards synchronously here stalls the
        // first frame; the strips are far below the fold, so fill them (and
        // the backdrop blobs) after the first layout instead.
        view.post(() -> {
            if (!isAdded() || getView() != view) return;
            setupContributorsAndSpecialThanks(view);
            addDashboardDecor(view);
        });

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_KPI_SEGMENT, Math.max(0, Math.min(2, glassKpiSegment)));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (contributorsScroller != null) contributorsScroller.start();
        if (specialThanksScroller != null) specialThanksScroller.start();
        // The launch blob only rotates while Home is actually resumed;
        // an infinite animator left running on a hidden tab just burns frames.
        if (launchBlobAnimator != null) {
            if (!launchBlobAnimator.isRunning()) launchBlobAnimator.start();
        } else if (getView() != null) {
            startLaunchBlobRotation(getView());
        }
        // Prefs may have changed in the Features tab or from inside Instagram.
        updateFeatureCount();
        renderShortcuts();
        pingModule();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (contributorsScroller != null) contributorsScroller.stop();
        if (specialThanksScroller != null) specialThanksScroller.stop();
        if (launchBlobAnimator != null) launchBlobAnimator.pause();
        if (pingReceiverRegistered) {
            if (pingReply != null) { pingReply.cancel(); pingReply = null; }
            pingReceiverRegistered = false;
        }
    }

    @Override
    public void onDestroyView() {
        // Glass KPI strip lives in the destroyed view; drop the references so
        // the next bind rebuilds it instead of updating the old cards.
        glassKpis = null;
        Arrays.fill(glassKpiCards, null);
        glassKpiSegmentControl = null;
        removeDashboardDecor();
        if (launchBlobAnimator != null) {
            launchBlobAnimator.cancel();
            launchBlobAnimator = null;
        }
        super.onDestroyView();
        if (contributorsScroller != null) contributorsScroller.stop();
        if (specialThanksScroller != null) specialThanksScroller.stop();
        mainHandler.removeCallbacksAndMessages(null);
    }

    // =========================================================
    // STATUS HERO
    // =========================================================

    private void checkInstagramStatus() {
        // ~20 PackageManager binder queries on the inflation path stall the
        // first frame. Query off the main thread (the layout already shows
        // "checking" placeholders) and bind the results back on main.
        // Robustness: any failure still binds partial results, and a 3s
        // main-thread fallback guarantees the card can never sit on
        // "Checking Instagram" forever (the old view-identity guard could
        // silently drop the bind after a view recreation).
        final Context appContext = requireContext().getApplicationContext();
        final java.util.concurrent.atomic.AtomicBoolean bound =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        final Runnable fallback = () -> {
            if (bound.get() || !isAdded() || getView() == null) return;
            PackageManager pm = appContext.getPackageManager();
            List<String> installed = queryInstalledPackages(pm);
            String active = pickActivePackage(installed);
            bound.set(true);
            bindInstagramStatus(pm, installed, active, queryVersionName(pm, active));
            if (isResumed()) pingModule();
        };
        mainHandler.postDelayed(fallback, 3000);
        new Thread(() -> {
            PackageManager pm = appContext.getPackageManager();
            List<String> installed = new ArrayList<>();
            String active = null;
            String versionName = null;
            try {
                installed = queryInstalledPackages(pm);
                active = pickActivePackage(installed);
                versionName = queryVersionName(pm, active);
            } catch (Throwable ignored) {
                // Bind whatever was collected (possibly nothing) below.
            }
            final List<String> installedFinal = installed;
            final String activeFinal = active;
            final String activeVersion = versionName;
            mainHandler.post(() -> {
                if (bound.getAndSet(true)) return;
                mainHandler.removeCallbacks(fallback);
                if (!isAdded() || getView() == null) return;
                bindInstagramStatus(pm, installedFinal, activeFinal, activeVersion);
                if (isResumed()) pingModule();
            });
        }, "ie-home-status").start();
    }

    private static List<String> queryInstalledPackages(PackageManager pm) {
        List<String> installed = new ArrayList<>();
        for (String pkg : CommonUtils.SUPPORTED_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                installed.add(pkg);
            } catch (Throwable ignored) {
            }
        }
        return installed;
    }

    private static String pickActivePackage(List<String> installed) {
        if (installed.isEmpty()) return null;
        return installed.contains(CommonUtils.IG_PACKAGE_NAME)
                ? CommonUtils.IG_PACKAGE_NAME : installed.get(0);
    }

    private static String queryVersionName(PackageManager pm, String active) {
        if (active == null) return null;
        try {
            return pm.getPackageInfo(active, 0).versionName;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void bindInstagramStatus(PackageManager pm, List<String> installed,
                                     @Nullable String active, @Nullable String versionName) {
        installedPackages = installed;
        if (installedPackages.isEmpty()) {
            activePackage = null;
            installedInstagramVersion = null;
            instagramStatusText.setText(getString(R.string.not_installed_instagram));
            versionText.setText(getString(R.string.home_status_no_version));
            instagramLogo.setImageResource(R.drawable.ic_ui_cancel);
            applyTonalSquare(logoContainer, instagramLogo, colorAttr(R.attr.ieError));
            instagramVariantText.setVisibility(View.GONE);
            instagramMultiButton.setVisibility(View.GONE);
            instagramInfoIcon.setVisibility(View.GONE);
            setActionEnabled(launchInstagramButton, false);
            setActionEnabled(restartInstagramButton, false);
            bindCompat(null, false);
            updateStatusPill();
            bindGlassKpis();
            return;
        }

        // Prefer the official package; fall back to first found mod (chosen off-thread).
        activePackage = active;

        // Hero identity is just the app name; the install/module state lives in the status row below.
        instagramStatusText.setText(getString(R.string.installed_instagram_version));
        instagramStatusText.setContentDescription(getString(R.string.installed_instagram_version));
        instagramLogo.setImageResource(R.drawable.ic_ui_instagram);
        applyTonalSquare(logoContainer, instagramLogo, primary());
        instagramVariantText.setVisibility(View.VISIBLE);
        instagramInfoIcon.setVisibility(View.VISIBLE);

        if (installedPackages.size() > 1) {
            instagramMultiButton.setVisibility(View.VISIBLE);
            instagramMultiButton.setOnClickListener(v -> showDetectedVersionsDialog(pm));
        } else {
            instagramMultiButton.setVisibility(View.GONE);
        }

        bindPackageActions(activePackage, versionName);
        updateStatusPill();
        bindGlassKpis();
    }

    private void bindPackageActions(String pkg, @Nullable String versionName) {
        activePackage = pkg;
        installedInstagramVersion = versionName;

        if (versionName != null) {
            versionText.setText(getString(R.string.home_status_version, versionName));
            bindCompat(versionName, true);
        } else {
            versionText.setText("");
            bindCompat(null, false);
        }
        setActionEnabled(launchInstagramButton, true);

        instagramVariantText.setText(CommonUtils.getVariantLabel(pkg));

        instagramInfoIcon.setOnClickListener(v -> {
            Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + pkg));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            safeStart(intent);
        });

        launchInstagramButton.setOnClickListener(v -> launchPackage(pkg));
        bindGlassKpis();
    }

    /** No browser / restricted Settings (work profile, kiosk ROMs) must not crash the app. */
    private void safeStart(Intent intent) {
        if (!isAdded()) return;
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(requireContext(),
                    getString(R.string.ig_toast_no_app_to_open), Toast.LENGTH_SHORT).show();
        }
    }

    private void launchPackage(String pkg) {
        if (!isAdded()) return;
        Intent launchIntent = requireContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (launchIntent != null) {
            safeStart(launchIntent);
        } else {
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(requireContext(), getString(R.string.not_installed_instagram), Toast.LENGTH_SHORT).show();
        }
    }

    /** Compatibility row: tested / untested / alpha / older, with a dialog that explains it. */
    private void bindCompat(@Nullable String versionName, boolean installed) {
        if (compatRow == null) return;
        compatRow.setVisibility(installed ? View.VISIBLE : View.GONE);
        compatDivider.setVisibility(installed ? View.VISIBLE : View.GONE);
        if (!installed) return;

        io.github.somilkhan.instaeclipse2.utils.core.IgCompat.Status st =
                io.github.somilkhan.instaeclipse2.utils.core.IgCompat.classify(versionName);
        // The checked build to offer: alpha users get the checked alpha, others the checked stable build.
        String tested = io.github.somilkhan.instaeclipse2.utils.core.IgCompat.recommendedFor(versionName);
        int label, msg, color;
        switch (st) {
            case TESTED:         label = R.string.home_compat_tested;         msg = R.string.home_compat_msg_tested;         color = colorAttr(R.attr.ieOk); break;
            case CHECKED_OFFLINE: label = R.string.home_compat_checked_offline; msg = R.string.home_compat_msg_checked_offline; color = colorAttr(R.attr.ieOk); break;
            case UNTESTED_BUILD: label = R.string.home_compat_untested_build; msg = R.string.home_compat_msg_untested_build; color = colorAttr(R.attr.ieWarn); break;
            case NEWER:          label = R.string.home_compat_newer;          msg = R.string.home_compat_msg_newer;          color = colorAttr(R.attr.ieWarn); break;
            case NEWER_ALPHA:    label = R.string.home_compat_newer_alpha;    msg = R.string.home_compat_msg_newer_alpha;    color = colorAttr(R.attr.ieWarn); break;
            case OLDER:          label = R.string.home_compat_older;          msg = R.string.home_compat_msg_older;          color = colorAttr(R.attr.ieWarn); break;
            default:             label = R.string.home_compat_unknown;        msg = R.string.home_compat_msg_unknown;        color = colorAttr(R.attr.ieWarn); break;
        }
        compatDot.setImageTintList(ColorStateList.valueOf(color));
        compatText.setText(label);
        boolean ok = io.github.somilkhan.instaeclipse2.utils.core.IgCompat.isVerified(st);
        // Tested: the version is already in the hero, so no trailing value. Otherwise show the target.
        compatValue.setText(ok ? "" : getString(R.string.home_compat_value_short, tested));
        compatValue.setVisibility(ok ? View.GONE : View.VISIBLE);
        String shown = versionName == null ? "?" : versionName;
        compatRow.setContentDescription(getString(label) + ". " + (ok ? "" : getString(R.string.home_compat_value, tested)));
        compatRow.setOnClickListener(v -> {
            if (!isAdded()) return;
            com.google.android.material.dialog.MaterialAlertDialogBuilder b =
                    GlassDialogs.builder(requireContext())
                            .setTitle(getString(R.string.home_compat_dialog_title, shown))
                            .setMessage(getString(msg, shown, tested, io.github.somilkhan.instaeclipse2.BuildConfig.VERSION_NAME))
                            .setPositiveButton(android.R.string.ok, null);
            if (!ok) b.setNeutralButton(getString(R.string.home_compat_get_tested, tested), (d, w) ->
                    safeStart(new Intent(Intent.ACTION_VIEW,
                            Uri.parse(io.github.somilkhan.instaeclipse2.utils.core.ExportBrand.apkMirrorUrl(tested)))));
            b.show();
        });
    }

    private void updateStatusPill() {
        int color;
        String label;
        boolean installed = installedPackages != null && !installedPackages.isEmpty();
        if (!installed) {
            color = colorAttr(R.attr.ieError);
            label = getString(R.string.home_status_not_installed_short);
        } else if (moduleConfirmed) {
            color = colorAttr(R.attr.ieOk);
            label = getString(R.string.home_status_module_active_short);
        } else {
            color = colorAttr(R.attr.ieWarn);
            label = getString(R.string.home_status_module_unconfirmed_short);
        }
        if (statusPill != null) {
            android.content.Context ctx = requireContext();
            if (io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(ctx)) {
                // Material: tonal container pill (semantic blend over surface).
                int container;
                if (!installed) {
                    container = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(
                            ctx, com.google.android.material.R.attr.colorErrorContainer);
                } else {
                    int surface = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(
                            ctx, com.google.android.material.R.attr.colorSurfaceContainer);
                    container = androidx.core.graphics.ColorUtils.blendARGB(surface, color, 0.30f);
                }
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(container);
                bg.setCornerRadius(dp(20));
                statusPill.setBackground(bg);
            } else {
                // Glass: translucent pill, semantic color only on the dot.
                statusPill.setBackgroundResource(R.drawable.bg_chip_glass);
            }
        }
        // Grouped-row style: semantic colour only on the status dot, label stays primary text.
        statusDot.setImageTintList(ColorStateList.valueOf(color));
        statusPillText.setTextColor(MaterialColors.getColor(statusPillText, com.google.android.material.R.attr.colorOnSurface));
        statusPillText.setText(label);
    }

    private void updateFeatureCount() {
        if (featuresCountText == null) return;
        int count = countEnabledFeatures();
        featuresCountText.setText(getResources().getQuantityString(R.plurals.home_features_enabled, count, count));
        bindGlassKpis();
    }

    /** Shared hero count (same defaults as the old inline loop): enabled FEATURE_KEYS
     * + ExtrasFeatures flags + top-level BOOL catalog entries. */
    private int countEnabledFeatures() {
        int count = 0;
        for (String key : FEATURE_KEYS) {
            // Unset keys are at their default, and a few default to on (e.g. lockUseFingerprint).
            if (localCache.getBoolean(key, io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags.defaultOn(key))) count++;
        }
        for (String key : io.github.somilkhan.instaeclipse2.utils.feature.ExtrasFeatures.flags()) {
            if (localCache.getBoolean(key, false)) count++;
        }
        for (io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.Entry e
                : io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.ALL) {
            if (e.type == io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.Type.BOOL && e.parent == null
                    && localCache.getBoolean(e.key, e.def == 1)) count++;
        }
        return count;
    }

    /** Enabled Ghost-mode keys (isGhost* + the ghost-adjacent privacy keys). */
    private int countGhostFeatures() {
        int count = 0;
        for (String key : FEATURE_KEYS) {
            boolean ghost = key.startsWith("isGhost") || "allowScreenshots".equals(key)
                    || "permanentViewMode".equals(key) || "keepEphemeralMessages".equals(key)
                    || "keepUnsentMessages".equals(key) || "keepEditHistory".equals(key)
                    || "jumpToFirstMessage".equals(key);
            if (ghost && isFeatureEnabled(key)) count++;
        }
        return count;
    }

    /** Enabled downloader keys (download/downloader keys + media-save helpers). */
    private int countDownloaderFeatures() {
        int count = 0;
        for (String key : FEATURE_KEYS) {
            boolean dl = key.contains("Download") || key.contains("downloader")
                    || "copyMediaLink".equals(key) || "offerCopyImage".equals(key)
                    || "offerMediaInfo".equals(key) || "offerPlaybackSpeed".equals(key)
                    || "forceReelScrubber".equals(key) || "holdLeftSlowMotion".equals(key)
                    || "maxUploadQuality".equals(key) || "saveInstants".equals(key)
                    || "uploadInstants".equals(key) || "cacheStories".equals(key);
            if (dl && isFeatureEnabled(key)) count++;
        }
        return count;
    }

    private boolean isFeatureEnabled(String key) {
        return localCache.getBoolean(key,
                io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags.defaultOn(key));
    }

    /** Enabled Messages-sub-menu keys (mirrors MESSAGE_KEYS). */
    private int countMessagesFeatures() {
        int count = 0;
        for (String key : MESSAGE_KEYS) if (isFeatureEnabled(key)) count++;
        return count;
    }

    // ---- Glass KPI strip -------------------------------------------------------
    // Glass only: Material mode keeps the segment + strip GONE, so the layout
    // is identical there. The segment switches the same four card slots between
    // Overview / Ghost / Media (prototype renderKpis).

    private void bindGlassKpis() {
        if (!isAdded() || getView() == null) return;
        bindGlassKpis(getView());
    }

    private void bindGlassKpis(View root) {
        // Re-find on every bind: the fragment view is recreated (rotation /
        // tab switch) while the fields survive, so a stale GridLayout would
        // leave the new strip empty.
        glassKpis = root.findViewById(R.id.home_glass_kpis);
        View segmentHost = root.findViewById(R.id.home_glass_kpis_segment);
        if (glassKpis == null || localCache == null) return;
        if (io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(requireContext())) {
            glassKpis.setVisibility(View.GONE);
            if (segmentHost != null) segmentHost.setVisibility(View.GONE);
            return;
        }
        glassKpis.setVisibility(View.VISIBLE);
        if (segmentHost != null) segmentHost.setVisibility(View.VISIBLE);
        boolean firstBuild = glassKpiCards[0] == null || glassKpis.getChildCount() == 0;
        if (firstBuild && glassKpis.getChildCount() > 0) glassKpis.removeAllViews();
        if (firstBuild) {
            glassKpiCards[0] = makeKpiCard(0, 0, GlassKpiCard.Variant.BLACK);
            glassKpiCards[1] = makeKpiCard(0, 1, GlassKpiCard.Variant.WHITE);
            glassKpiCards[2] = makeKpiCard(1, 0, GlassKpiCard.Variant.GREY);
            glassKpiCards[3] = makeKpiCard(1, 1, GlassKpiCard.Variant.GREY2);
        }
        bindGlassKpiSegment(segmentHost);
        bindGlassKpiCards(firstBuild);
    }

    private void bindGlassKpiSegment(View segmentHost) {
        if (!(segmentHost instanceof ViewGroup)) return;
        ViewGroup host = (ViewGroup) segmentHost;
        if (glassKpiSegmentControl == null || glassKpiSegmentControl.getParent() != host) {
            host.removeAllViews();
            glassKpiSegmentControl = new GlassSegmentedControl(requireContext(), new String[]{
                    getString(R.string.glass_kpi_segment_overview),
                    getString(R.string.glass_kpi_segment_ghost),
                    getString(R.string.glass_kpi_segment_media)});
            glassKpiSegmentControl.setSelected(glassKpiSegment, false);
            glassKpiSegmentControl.setOnSelectedListener(index -> {
                glassKpiSegment = index;
                bindGlassKpiCards(true);
            });
            host.addView(glassKpiSegmentControl, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private void bindGlassKpiCards(boolean animate) {
        if (localCache == null) return;
        View.OnClickListener openFeatures = v -> openFeaturesTab();
        if (glassKpiSegment == 1) {
            String ghostDelta = getString(R.string.glass_kpi_delta_ghost_mode);
            boolean seenOn = isFeatureEnabled("isGhostSeen");
            boolean typingOn = isFeatureEnabled("isGhostTyping");
            boolean storyOn = isFeatureEnabled("isGhostStory");
            bindKpi(0, R.string.ig_dialog_ghost_hide_dm_seen, onOff("isGhostSeen"),
                    seenOn ? ghostDelta : null,
                    seenOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_ghost, openFeatures);
            bindKpi(1, R.string.ig_dialog_ghost_hide_typing, onOff("isGhostTyping"),
                    typingOn ? ghostDelta : null,
                    typingOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_ghost, openFeatures);
            bindKpi(2, R.string.ig_dialog_ghost_hide_story_views, onOff("isGhostStory"),
                    storyOn ? ghostDelta : null,
                    storyOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_ghost, openFeatures);
            boolean adsOn = isFeatureEnabled("isAdBlockEnabled");
            bindKpi(3, R.string.ig_dialog_ad_block_ads, onOff("isAdBlockEnabled"),
                    getString(adsOn ? R.string.glass_kpi_delta_ads_on : R.string.glass_kpi_delta_ads_off),
                    adsOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.WARN,
                    R.string.glass_kpi_see_ads, openFeatures);
        } else if (glassKpiSegment == 2) {
            int downloaderCount = countDownloaderFeatures();
            int messagesCount = countMessagesFeatures();
            boolean postsOn = isFeatureEnabled("enablePostDownload");
            boolean reelsOn = isFeatureEnabled("enableReelDownload");
            String postsReels = downloaderCount > 0 ? getString(R.string.glass_kpi_delta_posts_reels) : null;
            String downloaderDelta = getString(R.string.glass_kpi_delta_downloader);
            bindKpi(0, R.string.ig_dialog_menu_downloader, String.valueOf(downloaderCount),
                    postsReels,
                    downloaderCount > 0 ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_downloader, openFeatures);
            bindKpi(1, R.string.ig_dialog_downloader_posts, onOff("enablePostDownload"),
                    postsOn ? downloaderDelta : null,
                    postsOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_downloader, openFeatures);
            bindKpi(2, R.string.ig_dialog_downloader_reels, onOff("enableReelDownload"),
                    reelsOn ? downloaderDelta : null,
                    reelsOn ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_downloader, openFeatures);
            bindKpi(3, R.string.menu_messages, String.valueOf(messagesCount),
                    messagesCount > 0 ? getString(R.string.glass_kpi_delta_hidden_requests) : null,
                    messagesCount > 0 ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_messages, openFeatures);
        } else {
            int downloaderCount = countDownloaderFeatures();
            int ghostCount = countGhostFeatures();
            bindKpi(0, R.string.glass_kpi_features, String.valueOf(countEnabledFeatures()),
                    downloaderCount > 0
                            ? getString(R.string.glass_kpi_delta_downloader_count, downloaderCount) : null,
                    downloaderCount > 0 ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_features, openFeatures);
            bindVersionKpi(openFeatures);
            bindKpi(2, R.string.glass_kpi_ghost, String.valueOf(ghostCount),
                    ghostCount > 0 ? getString(R.string.glass_kpi_delta_seen_typing) : null,
                    ghostCount > 0 ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_ghost, openFeatures);
            bindKpi(3, R.string.glass_kpi_downloader, String.valueOf(downloaderCount),
                    downloaderCount > 0 ? getString(R.string.glass_kpi_delta_posts_reels) : null,
                    downloaderCount > 0 ? GlassKpiCard.DeltaKind.UP : GlassKpiCard.DeltaKind.NONE,
                    R.string.glass_kpi_see_downloader, openFeatures);
        }
        if (animate) {
            for (int i = 0; i < glassKpiCards.length; i++) {
                if (glassKpiCards[i] != null) glassKpiCards[i].playSwapAnimation(i * 60L);
            }
        }
    }

    private void bindVersionKpi(View.OnClickListener openFeatures) {
        String version = installedInstagramVersion != null && !installedInstagramVersion.isEmpty()
                ? installedInstagramVersion : getString(R.string.glass_kpi_no_value);
        String delta = null;
        GlassKpiCard.DeltaKind kind = GlassKpiCard.DeltaKind.NONE;
        if (installedInstagramVersion != null) {
            io.github.somilkhan.instaeclipse2.utils.core.IgCompat.Status status =
                    io.github.somilkhan.instaeclipse2.utils.core.IgCompat.classify(installedInstagramVersion);
            int labelRes;
            switch (status) {
                case TESTED: labelRes = R.string.home_compat_tested; kind = GlassKpiCard.DeltaKind.UP; break;
                case CHECKED_OFFLINE: labelRes = R.string.home_compat_checked_offline; kind = GlassKpiCard.DeltaKind.UP; break;
                case OLDER: labelRes = R.string.home_compat_older; kind = GlassKpiCard.DeltaKind.WARN; break;
                case NEWER: labelRes = R.string.home_compat_newer; kind = GlassKpiCard.DeltaKind.WARN; break;
                case NEWER_ALPHA: labelRes = R.string.home_compat_newer_alpha; kind = GlassKpiCard.DeltaKind.WARN; break;
                case UNTESTED_BUILD: labelRes = R.string.home_compat_untested_build; kind = GlassKpiCard.DeltaKind.WARN; break;
                default: labelRes = R.string.home_compat_unknown; kind = GlassKpiCard.DeltaKind.WARN; break;
            }
            delta = getString(labelRes);
        }
        // Split "454.0.0.54.77" into a large main part + small unit suffix so
        // the full version fits the card (prototype .kpi-num small).
        int firstDot = version.indexOf('.');
        int secondDot = firstDot >= 0 ? version.indexOf('.', firstDot + 1) : -1;
        String versionMain = secondDot > 0 ? version.substring(0, secondDot) : version;
        String versionUnit = secondDot > 0 ? version.substring(secondDot) : null;
        bindKpi(1, R.string.glass_kpi_version, versionMain, delta, kind, R.string.glass_kpi_see_status,
                v -> {
                    if (activePackage != null) launchPackage(activePackage);
                    else openFeatures.onClick(v);
                });
        if (versionUnit != null && glassKpiCards[1] != null) {
            glassKpiCards[1].setValue(versionMain, versionUnit);
        }
    }

    private void bindKpi(int slot, @StringRes int labelRes, String value,
                         @Nullable String delta, @NonNull GlassKpiCard.DeltaKind kind,
                         @StringRes int linkRes, @Nullable View.OnClickListener linkClick) {
        GlassKpiCard card = slot >= 0 && slot < glassKpiCards.length ? glassKpiCards[slot] : null;
        if (card == null) return;
        card.setLabel(getString(labelRes));
        card.setValue(value);
        card.setDelta(delta, kind);
        card.setLink(getString(linkRes), linkClick);
    }

    private String onOff(String key) {
        return getString(isFeatureEnabled(key) ? R.string.feat_status_on : R.string.feat_status_off);
    }

    private void openFeaturesTab() {
        if (getActivity() instanceof io.github.somilkhan.instaeclipse2.MainActivity) {
            ((io.github.somilkhan.instaeclipse2.MainActivity) getActivity())
                    .selectTab(R.id.nav_features);
        }
    }

    private GlassKpiCard makeKpiCard(int row, int col, GlassKpiCard.Variant variant) {
        GlassKpiCard card = new GlassKpiCard(requireContext());
        card.setVariant(variant);
        android.widget.GridLayout.LayoutParams lp = new android.widget.GridLayout.LayoutParams(
                android.widget.GridLayout.spec(row, 1f),
                android.widget.GridLayout.spec(col, 1f));
        lp.width = 0;
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        int halfGap = getResources().getDimensionPixelSize(R.dimen.glass_kpi_gap) / 2;
        lp.setMargins(halfGap, halfGap, halfGap, halfGap);
        glassKpis.addView(card, lp);
        return card;
    }

    private void pingModule() {
        if (installedPackages == null || installedPackages.isEmpty() || pingReceiverRegistered) return;
        IntentFilter filter = new IntentFilter("io.github.somilkhan.instaeclipse2.ACTION_SEND_PREFS");
        try {
            // Same registration as FeaturesFragment: the reply comes from the Instagram process.
            if (pingReply != null) pingReply.cancel();
            pingNonce = io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity.newNonce();
            pingReply = io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity.requestReply(requireContext(),
                    new Intent("io.github.somilkhan.instaeclipse2.ACTION_REQUEST_PREFS").setPackage(activePackage)
                            .putExtra(io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity.EXTRA_NONCE, pingNonce),
                    "io.github.somilkhan.instaeclipse2.ACTION_SEND_PREFS", pingReceiver);
            pingReceiverRegistered = true;
        } catch (Throwable ignored) {
            // A failed registration must not latch the guard forever.
            pingReply = null;
            pingReceiverRegistered = false;
        }
    }

    // =========================================================
    // QUICK ACTIONS
    // =========================================================

    /**
     * Force stop + reopen with root when "Use root" is on and granted; otherwise Instagram's App
     * info page, where the Force stop button lives (RootUi). su is never started unless the user
     * opted in.
     */
    private void restartInstagram() {
        final String pkg = activePackage;
        if (pkg == null) {
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(requireContext(), getString(R.string.not_installed_instagram), Toast.LENGTH_SHORT).show();
            return;
        }
        setActionEnabled(restartInstagramButton, false);
        // The module is not confirmed in the new process until it answers the next ping.
        moduleConfirmed = false;
        updateStatusPill();
        io.github.somilkhan.instaeclipse2.utils.root.RootUi.restartInstagram(this, pkg, () -> {
            if (isAdded() && getView() != null) setActionEnabled(restartInstagramButton, true);
        });
    }

    // =========================================================
    // QUICK SHORTCUTS
    // =========================================================

    private List<String> getPinnedKeys() {
        String raw = localCache.getString(PREF_PINNED, null);
        if (raw == null) raw = DEFAULT_PINNED;
        List<String> out = new ArrayList<>();
        for (String k : raw.split(",")) {
            String key = k.trim();
            if (!key.isEmpty() && findShortcut(key) != null && !out.contains(key)) out.add(key);
            if (out.size() >= MAX_PINNED) break;
        }
        return out;
    }

    @Nullable
    private static Shortcut findShortcut(String key) {
        for (Shortcut s : CATALOG) if (s.key.equals(key)) return s;
        return null;
    }

    private void renderShortcuts() {
        if (shortcutsContainer == null) return;
        shortcutsContainer.removeAllViews();
        List<String> pinned = getPinnedKeys();
        // Same rule as restore and the Features tab: a Focus Lock whose time is up no longer locks.
        boolean extreme = io.github.somilkhan.instaeclipse2.utils.backup.SettingsRestore.isLocked(
                localCache.getBoolean("isExtremeMode", false),
                localCache.getString("focusLockUntil", ""), System.currentTimeMillis());
        for (String key : pinned) {
            Shortcut s = findShortcut(key);
            if (s == null) continue;
            if (shortcutsContainer.getChildCount() > 0) {
                // Inset hairline aligned with the row titles (grouped-list rhythm).
                View sep = new View(requireContext());
                sep.setBackgroundColor(colorAttr(R.attr.ieSeparator));
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(dp(1) / 2f)));
                slp.setMarginStart(dp(60));
                shortcutsContainer.addView(sep, slp);
            }
            shortcutsContainer.addView(buildShortcutRow(s, extreme && EXTREME_LOCKED.contains(s.key)));
        }
        boolean empty = shortcutsContainer.getChildCount() == 0;
        shortcutsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        shortcutsHint.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private View buildShortcutRow(Shortcut s, boolean locked) {
        Context ctx = requireContext();

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(16), dp(6), dp(16), dp(6));
        TypedValue ripple = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);

        boolean glassRow = !io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(ctx);
        FrameLayout iconBox = new FrameLayout(ctx);
        ImageView icon = new ImageView(ctx);
        icon.setImageResource(s.iconRes);
        icon.setContentDescription(null);
        int glyphSize = glassRow
                ? ctx.getResources().getDimensionPixelSize(R.dimen.glass_row_icon_glyph_size)
                : dp(18);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(glyphSize, glyphSize, Gravity.CENTER);
        iconBox.addView(icon, iconLp);
        applyTonalSquare(iconBox, icon, s.accent);
        int boxSize = glassRow
                ? ctx.getResources().getDimensionPixelSize(R.dimen.glass_row_icon_size)
                : dp(30);
        row.addView(iconBox, new LinearLayout.LayoutParams(boxSize, boxSize));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(ctx);
        title.setText(s.labelRes);
        title.setTextAppearance(R.style.TextAppearance_IE_Body);
        title.setTextColor(MaterialColors.getColor(row, com.google.android.material.R.attr.colorOnSurface));
        texts.addView(title);
        if (locked) {
            TextView sub = new TextView(ctx);
            sub.setText(R.string.home_shortcuts_locked_extreme);
            sub.setTextAppearance(R.style.TextAppearance_IE_Footnote);
            sub.setTextColor(MaterialColors.getColor(row, com.google.android.material.R.attr.colorOnSurfaceVariant));
            texts.addView(sub);
        }
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textLp.setMarginStart(dp(14));
        row.setMinimumHeight(dp(52));
        textLp.setMarginEnd(dp(12));
        row.addView(texts, textLp);

        MaterialSwitch sw = new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(ctx);
        sw.setChecked(localCache.getBoolean(s.key, false));
        sw.setContentDescription(getString(s.labelRes));
        row.addView(sw, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (locked) {
            sw.setEnabled(false);
            row.setEnabled(false);
            row.setAlpha(0.4f);
        } else {
            sw.setOnCheckedChangeListener((btn, checked) -> {
                setFeature(s.key, checked);
                updateFeatureCount();
            });
            row.setOnClickListener(v -> sw.toggle());
        }
        // A10: the whole >=52dp row is the touch target; the 31dp switch is visual only, and
        // the row is announced as a switch with its checked state (one accessibility node).
        sw.setClickable(false);
        sw.setFocusable(false);
        sw.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Switch.class.getName());
                info.setCheckable(true);
                info.setChecked(sw.isChecked());
            }
        });
        return row;
    }

    /**
     * Writes a boolean feature pref exactly like FeaturesFragment does: commit() to the
     * companion's cache, make the file world-readable for XSharedPreferences on a cold IG start,
     * and broadcast ACTION_UPDATE_PREF so a running Instagram applies it live.
     */
    private void setFeature(String key, boolean value) {
        SharedPreferences.Editor editor = localCache.edit();
        editor.putBoolean(key, value);
        // Mirror FeaturesFragment's cascade: turning Reels back on also clears "except in DMs".
        boolean cascade = !value && "disableReels".equals(key)
                && localCache.getBoolean("disableReelsExceptDM", false);
        if (cascade) editor.putBoolean("disableReelsExceptDM", false);
        editor.commit();
        makeLocalCacheWorldReadable();

        sendPrefBroadcast(key, value);
        if (cascade) sendPrefBroadcast("disableReelsExceptDM", false);
    }

    private void sendPrefBroadcast(String key, boolean value) {
        Intent intent = new Intent("io.github.somilkhan.instaeclipse2.ACTION_UPDATE_PREF");
        intent.putExtra("key", key);
        intent.putExtra("value", value);
        io.github.somilkhan.instaeclipse2.utils.core.CommonUtils.broadcastToInstagram(requireContext(), intent);
    }

    private void makeLocalCacheWorldReadable() {
        try {
            java.io.File prefsFile = new java.io.File(
                    requireContext().getApplicationInfo().dataDir + "/shared_prefs/" + PREFS_NAME + ".xml");
            prefsFile.setReadable(true, false);
        } catch (Throwable ignored) { }
    }

    private void showEditShortcutsDialog() {
        final List<String> current = getPinnedKeys();
        final boolean[] checked = new boolean[CATALOG.size()];
        for (int i = 0; i < CATALOG.size(); i++) checked[i] = current.contains(CATALOG.get(i).key);

        final android.content.Context ctx = requireContext();
        final io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch[] switches =
                new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch[CATALOG.size()];
        LinearLayout rows = new LinearLayout(ctx);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < CATALOG.size(); i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(52));
            row.setPadding(dp(20), 0, dp(20), 0);

            TextView label = new TextView(ctx);
            label.setText(CATALOG.get(i).labelRes);
            label.setTextAppearance(R.style.TextAppearance_IE_Body);
            label.setTextColor(MaterialColors.getColor(row, com.google.android.material.R.attr.colorOnSurface));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(dp(12));
            label.setLayoutParams(lp);

            final io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch sw =
                    new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(ctx);
            sw.setChecked(checked[i]);
            sw.setOnCheckedChangeListener((btn, on) -> {
                int count = 0;
                for (boolean b : checked) if (b) count++;
                if (on && count >= MAX_PINNED) {
                    sw.setChecked(false);
                    io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(ctx,
                            ctx.getString(R.string.home_shortcuts_limit, MAX_PINNED), Toast.LENGTH_SHORT).show();
                    return;
                }
                checked[idx] = on;
            });
            switches[i] = sw;

            row.addView(label);
            row.addView(sw);
            rows.addView(row);
        }

        androidx.core.widget.NestedScrollView scroll = new androidx.core.widget.NestedScrollView(ctx);
        scroll.addView(rows);
        // Fixed-height holder: the dialog keeps its title, buttons and footer on screen and
        // only the row list scrolls.
        int maxList = (int) Math.min(dp(360), getResources().getDisplayMetrics().heightPixels * 0.45f);
        android.widget.FrameLayout holder = new android.widget.FrameLayout(ctx);
        holder.addView(scroll, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, maxList));

        GlassDialogs.builder(ctx)
                .setTitle(R.string.home_shortcuts_dialog_title)
                .setMessage(getString(R.string.home_shortcuts_limit, MAX_PINNED))
                .setView(holder)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    // Keep the existing order for shortcuts that stay pinned, append new ones.
                    List<String> result = new ArrayList<>();
                    for (String key : current) {
                        int idx = indexOfShortcut(key);
                        if (idx >= 0 && checked[idx]) result.add(key);
                    }
                    for (int i = 0; i < CATALOG.size(); i++) {
                        String key = CATALOG.get(i).key;
                        if (checked[i] && !result.contains(key) && result.size() < MAX_PINNED) result.add(key);
                    }
                    localCache.edit().putString(PREF_PINNED, String.join(",", result)).commit();
                    makeLocalCacheWorldReadable();
                    renderShortcuts();
                })
                .setNegativeButton(R.string.ig_dialog_cancel, null)
                .show();
    }

    private static int indexOfShortcut(String key) {
        for (int i = 0; i < CATALOG.size(); i++) if (CATALOG.get(i).key.equals(key)) return i;
        return -1;
    }

    // =========================================================
    // STYLE HELPERS
    // =========================================================

    /** Pill action rows are plain layouts: dim visually when disabled. */
    private static void setActionEnabled(View row, boolean enabled) {
        if (row == null) return;
        row.setEnabled(enabled);
        row.setAlpha(enabled ? 1f : 0.38f);
    }

    /** Running icon animation: the Launch badge blob slowly rotates (M3E shape motion). */
    private void startLaunchBlobRotation(View root) {
        View blob = root.findViewById(R.id.home_launch_blob);
        if (blob == null || launchBlobAnimator != null) return;
        // Glass action pills are plain (prototype .action): no badge blob to rotate.
        if (!io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(requireContext())) return;
        if (!io.github.somilkhan.instaeclipse2.ui.glass.Appearance.screenAnimations(requireContext())
                || io.github.somilkhan.instaeclipse2.ui.glass.Motion.reduceMotion()) return;
        if (blob.getWidth() > 0) {
            blob.setPivotX(blob.getWidth() / 2f);
            blob.setPivotY(blob.getHeight() / 2f);
        } else {
            blob.post(() -> {
                blob.setPivotX(blob.getWidth() / 2f);
                blob.setPivotY(blob.getHeight() / 2f);
            });
        }
        launchBlobAnimator = android.animation.ObjectAnimator.ofFloat(blob, View.ROTATION, 0f, 360f);
        launchBlobAnimator.setDuration(14000);
        launchBlobAnimator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        launchBlobAnimator.setRepeatMode(android.animation.ValueAnimator.RESTART);
        launchBlobAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
        launchBlobAnimator.start();
    }

    /**
     * Dashboard background decor: two soft expressive blobs fixed behind the
     * scrolling content (repo preview backdrop pattern), palette-tinted.
     */
    private final java.util.List<View> dashboardBlobs = new java.util.ArrayList<>();

    private void removeDashboardDecor() {
        for (View blob : dashboardBlobs) {
            if (blob.getParent() instanceof ViewGroup) {
                ((ViewGroup) blob.getParent()).removeView(blob);
            }
        }
        dashboardBlobs.clear();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        // Decor lives on the shared content stage: hide (not remove) it with
        // Home so other tabs never see it and stage child counts stay stable.
        if (hidden) {
            for (View blob : dashboardBlobs) blob.setVisibility(View.INVISIBLE);
        } else if (!dashboardBlobs.isEmpty()) {
            for (View blob : dashboardBlobs) blob.setVisibility(View.VISIBLE);
        } else if (getView() != null) {
            addDashboardDecor(getView());
        }
    }

    private void addDashboardDecor(View root) {
        if (!isAdded() || getView() != root) return;
        if (io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(requireContext())) return;
        // Decor lives on the content stage behind the (transparent) fragment
        // container, so fragment-container child invariants stay intact.
        if (!(root.getParent() instanceof ViewGroup)
                || !(root.getParent().getParent() instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) root.getParent().getParent();
        if (parent.findViewWithTag("dashboard_blob") != null) return;
        android.content.Context ctx = requireContext();
        boolean night = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isNight(ctx);
        View blob1 = dashboardBlob(ctx, dp(260),
                        io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx,
                                com.google.android.material.R.attr.colorPrimaryContainer),
                        night ? 0.55f : 0.8f,
                        android.view.Gravity.TOP | android.view.Gravity.END,
                        -dp(70), -dp(90), 0, 0);
        View blob2 = dashboardBlob(ctx, dp(200),
                        io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx,
                                com.google.android.material.R.attr.colorSecondaryContainer),
                        night ? 0.4f : 0.65f,
                        android.view.Gravity.BOTTOM | android.view.Gravity.START,
                        0, 0, -dp(40), -dp(60));
        dashboardBlobs.add(blob1);
        dashboardBlobs.add(blob2);
        parent.addView(blob1, 0);
        parent.addView(blob2, 0);
    }

    private View dashboardBlob(android.content.Context ctx, int size, int color, float alpha,
                               int gravity, int topMargin, int rightMargin,
                               int bottomMargin, int leftMargin) {
        ImageView blob = new ImageView(ctx);
        blob.setImageResource(R.drawable.ic_blob);
        blob.setImageTintList(ColorStateList.valueOf(color));
        blob.setAlpha(alpha);
        blob.setTag("dashboard_blob");
        blob.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        blob.setClickable(false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size, gravity);
        lp.topMargin = topMargin;
        lp.rightMargin = rightMargin;
        lp.bottomMargin = bottomMargin;
        lp.leftMargin = leftMargin;
        blob.setLayoutParams(lp);
        return blob;
    }

    /**
     * Quick-action pills differ by interface style (shared layout): Glass gets
     * translucent glass pills with saturated badges (layout defaults),
     * Material keeps tonal pills with container-tone badges.
     */
    private void styleHomeActions(View root) {
        android.content.Context ctx = requireContext();
        boolean material = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(ctx);
        int[] rowIds = {R.id.launch_instagram_button, R.id.restart_instagram_button,
                R.id.download_instagram_button};
        if (!material) {
            for (int id : rowIds) {
                View row = root.findViewById(id);
                if (row != null) {
                    row.setBackgroundResource(R.drawable.bg_pill_glass);
                    GlassPress.attach(row, GlassPress.SCALE);
                }
            }
            // Prototype .action pills: plain glyph + label, centered; Get APK solid.
            styleGlassActionPill(root, R.id.home_launch_blob, R.id.home_launch_glyph,
                    R.id.home_launch_eyebrow, R.id.home_launch_chevron, R.id.home_launch_label,
                    R.id.home_launch_text_container, false);
            styleGlassActionPill(root, R.id.home_restart_blob, R.id.home_restart_glyph,
                    R.id.home_restart_eyebrow, 0, R.id.home_restart_label,
                    R.id.home_restart_text_container, false);
            styleGlassActionPill(root, R.id.home_download_blob, R.id.home_download_glyph,
                    R.id.home_download_eyebrow, 0, R.id.home_download_label,
                    R.id.home_download_text_container, true);
        } else {
            tintActionBadge(root, R.id.home_launch_blob, R.id.home_launch_glyph,
                    com.google.android.material.R.attr.colorPrimaryContainer,
                    com.google.android.material.R.attr.colorOnPrimaryContainer);
            tintActionBadge(root, R.id.home_restart_blob, R.id.home_restart_glyph,
                    com.google.android.material.R.attr.colorSecondaryContainer,
                    com.google.android.material.R.attr.colorOnSecondaryContainer);
            tintActionBadge(root, R.id.home_download_blob, R.id.home_download_glyph,
                    com.google.android.material.R.attr.colorTertiaryContainer,
                    com.google.android.material.R.attr.colorOnTertiaryContainer);
        }
    }

    /** Glass-only plain action pill: hide badge blob / eyebrow / chevron, center glyph + label. */
    private void styleGlassActionPill(View root, int blobId, int glyphId, int eyebrowId,
                                      int chevronId, int labelId, int textContainerId, boolean solid) {
        android.content.Context ctx = requireContext();
        int fgAttr = solid ? R.attr.ieSurface : R.attr.ieOnSurface;
        View blob = root.findViewById(blobId);
        if (blob != null) blob.setVisibility(View.GONE);
        View glyph = root.findViewById(glyphId);
        if (glyph instanceof ImageView) {
            ((ImageView) glyph).setImageTintList(ColorStateList.valueOf(
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, fgAttr)));
            // Collapse the (now blob-less) badge wrapper to the glyph size so
            // the glyph-to-label gap matches the other pills.
            ViewGroup.LayoutParams glyphLp = glyph.getLayoutParams();
            if (glyphLp != null && glyph.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) glyph.getParent();
                ViewGroup.LayoutParams wrapperLp = parent.getLayoutParams();
                if (wrapperLp != null) {
                    wrapperLp.width = glyphLp.width;
                    wrapperLp.height = glyphLp.height;
                    parent.setLayoutParams(wrapperLp);
                }
            }
        }
        View eyebrow = root.findViewById(eyebrowId);
        if (eyebrow != null) eyebrow.setVisibility(View.GONE);
        if (chevronId != 0) {
            View chevron = root.findViewById(chevronId);
            if (chevron != null) chevron.setVisibility(View.GONE);
        }
        View label = root.findViewById(labelId);
        if (label instanceof TextView) {
            ((TextView) label).setTextColor(
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, fgAttr));
        }
        View textBox = root.findViewById(textContainerId);
        if (textBox instanceof LinearLayout) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) textBox.getLayoutParams();
            if (lp != null) {
                lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                lp.weight = 0f;
                lp.setMarginStart(getResources().getDimensionPixelSize(R.dimen.glass_kpi_gap));
                textBox.setLayoutParams(lp);
            }
        }
        LinearLayout row = textBox != null && textBox.getParent() instanceof LinearLayout
                ? (LinearLayout) textBox.getParent() : null;
        if (row != null) {
            row.setGravity(Gravity.CENTER);
            row.setBackground(glassPillBackground(ctx, solid));
        }
    }

    /** Pill fill built from code-resolved palette colors, so fill and glyph/label
     *  foreground always come from the same resolver (dynamic color included). */
    private android.graphics.drawable.Drawable glassPillBackground(android.content.Context ctx, boolean solid) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(getResources().getDimension(R.dimen.glass_card_radius));
        if (solid) {
            shape.setColor(io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, R.attr.ieOnSurface));
        } else {
            shape.setColor(io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, R.attr.ieGlassFillRaised));
            float d = getResources().getDisplayMetrics().density;
            shape.setStroke(Math.max(1, Math.round(0.75f * d)),
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, R.attr.ieGlassOutline));
        }
        TypedValue ripple = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.colorControlHighlight, ripple, true);
        int rippleColor = ripple.resourceId != 0
                ? ContextCompat.getColor(ctx, ripple.resourceId)
                : io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, R.attr.ieOnSurface);
        return new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(rippleColor), shape, null);
    }

    private void tintActionBadge(View root, int blobId, int glyphId, int badgeAttr, int glyphAttr) {
        android.content.Context ctx = requireContext();
        View blob = root.findViewById(blobId);
        if (blob instanceof ImageView) {
            ((ImageView) blob).setImageTintList(ColorStateList.valueOf(
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, badgeAttr)));
        }
        View glyph = root.findViewById(glyphId);
        if (glyph instanceof ImageView) {
            ((ImageView) glyph).setImageTintList(ColorStateList.valueOf(
                    io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(ctx, glyphAttr)));
        }
    }

    /** Settings-style icon tile: soft tint of one accent (or a semantic colour) with a glyph in that colour. */
    private void applyTonalSquare(View container, ImageView icon, int accent) {
        if (container == null) return;
        GradientDrawable bg = new GradientDrawable();
        android.content.Context ctx = container.getContext();
        if (io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isMaterial3(ctx)) {
            // Material 3 media tile: saturated blob badge. Primary accent gets
            // primary fill + onPrimary glyph; semantics keep a tonal blend.
            android.graphics.drawable.Drawable blob =
                    androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.ic_blob);
            if (blob != null) {
                blob = blob.mutate();
                if (accent == primary()) {
                    blob.setTint(io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(
                            ctx, com.google.android.material.R.attr.colorPrimary));
                    accent = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(
                            ctx, com.google.android.material.R.attr.colorOnPrimary);
                } else {
                    int surface = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(
                            ctx, com.google.android.material.R.attr.colorSurfaceContainer);
                    blob.setTint(androidx.core.graphics.ColorUtils.blendARGB(surface, accent, 0.18f));
                }
                container.setBackground(blob);
                if (icon != null) icon.setImageTintList(ColorStateList.valueOf(accent));
                return;
            }
        } else {
            boolean night = io.github.somilkhan.instaeclipse2.ui.glass.Appearance.isNight(ctx);
            bg.setColor((accent & 0x00FFFFFF) | (night ? 0x29000000 : 0x1A000000));
        }
        int w = container.getLayoutParams() != null ? container.getLayoutParams().width : dp(30);
        bg.setCornerRadius(w > 0 ? w * 0.27f : dp(10));
        container.setBackground(bg);
        if (icon != null) icon.setImageTintList(ColorStateList.valueOf(accent));
    }

    private int primary() {
        return MaterialColors.getColor(requireContext(), androidx.appcompat.R.attr.colorPrimary, 0xFF5856D6);
    }

    private int colorAttr(int attr) {
        return io.github.somilkhan.instaeclipse2.ui.glass.Appearance.color(requireContext(), attr);
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    // =========================================================
    // CONTRIBUTORS
    // =========================================================

    private void setupContributorsAndSpecialThanks(View rootView) {
        HorizontalScrollView contributorsScroll = rootView.findViewById(R.id.contributors_scroll);
        HorizontalScrollView specialThanksScroll = rootView.findViewById(R.id.special_thanks_scroll);
        LinearLayout contributorsContainer = rootView.findViewById(R.id.contributors_container);
        LinearLayout specialThanksContainer = rootView.findViewById(R.id.special_thanks_container);

        List<Contributor> contributors = Arrays.asList(
                // Eclipse 2 maintainer, then the original InstaEclipse author.
                new Contributor("somilkhan", "https://github.com/somilkhan", null, null),
                new Contributor("ReSo7200", "https://github.com/ReSo7200", "https://linkedin.com/in/abdalhaleem-altamimi", null),
                new Contributor("swakwork", "https://github.com/swakwork", null, null),
                new Contributor("isma3iloiso", "https://github.com/isma3iloiso", null, null),
                new Contributor("Placeholder6", "https://github.com/Placeholder6", null, null),
                new Contributor("frknkrc44", "https://github.com/frknkrc44", null, null),
                new Contributor("BrianML", "https://github.com/brianml31", null, "https://t.me/instamoon_channel"),
                new Contributor("silvzr", "https://github.com/silvzr", null, null),
                new Contributor("oct", "https://github.com/oct888", null, null),
                new Contributor("HalfManBear", "https://github.com/halfmanbear", null, null),
                new Contributor("ar5to", "https://github.com/ar5to", null, "https://t.me/ar5to"),
                new Contributor("particle-box", "https://github.com/particle-box", null, null),
                new Contributor("rsr", null, null, "https://t.me/rsr1337"),
                // Merged-PR authors that were missing from this list.
                new Contributor("akifakif32", "https://github.com/akifakif32", null, null),
                new Contributor("HackZy01", "https://github.com/HackZy01", null, null),
                new Contributor("Xiddoc", "https://github.com/Xiddoc", null, null),
                new Contributor("GlitchDaBest", "https://github.com/GlitchDaBest", null, null),
                new Contributor("NicKz101", "https://github.com/NicKz101", null, null),
                new Contributor("HcNguyen111", "https://github.com/HcNguyen111", null, null),
                new Contributor("Lxchoooo", "https://github.com/Lxchoooo", null, null),
                new Contributor("EscapeA", "https://github.com/EscapeA", null, null),
                new Contributor("Figim", "https://github.com/Figim", null, null),
                new Contributor("oka1da", "https://github.com/oka1da", null, null),
                new Contributor("uurcan7", "https://github.com/uurcan7", null, null),
                new Contributor("zarzet", "https://github.com/zarzet", null, null),
                new Contributor("xxOrdulu52xx", "https://github.com/xxOrdulu52xx", null, null),
                new Contributor("dpwbusr", "https://github.com/dpwbusr", null, null),
                new Contributor("d9k6s", "https://github.com/d9k6s", null, null),
                new Contributor("izadiegizabal", "https://github.com/izadiegizabal", null, null),
                new Contributor("b4lol", "https://github.com/b4lol", null, null)
        );

        List<Contributor> specialThanks = Arrays.asList(
                new Contributor("xHookman", "https://github.com/xHookman", null, null),
                new Contributor("Bluepapilte", null, null, "https://t.me/instasmashrepo"),
                new Contributor("BdrcnAYYDIN", null, null, "https://t.me/BdrcnAYYDIN"),
                new Contributor("Amàzing World", null, null, null)
        );

        // Inflate each list twice so the loop restarts seamlessly
        inflateCards(contributors, contributorsContainer);
        inflateCards(contributors, contributorsContainer);
        inflateCards(specialThanks, specialThanksContainer);
        inflateCards(specialThanks, specialThanksContainer);

        // Start infinite scroll once layout is complete
        contributorsContainer.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        contributorsContainer.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        int halfWidth = contributorsContainer.getWidth() / 2;
                        contributorsScroller = new AutoScroller(contributorsScroll, halfWidth);
                        contributorsScroller.attachTouchPause();
                        if (isResumed()) contributorsScroller.start();
                    }
                });

        specialThanksContainer.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        specialThanksContainer.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        int halfWidth = specialThanksContainer.getWidth() / 2;
                        specialThanksScroller = new AutoScroller(specialThanksScroll, halfWidth);
                        specialThanksScroller.attachTouchPause();
                        if (isResumed()) specialThanksScroller.start();
                    }
                });
    }

    /**
     * Continuous, seamless loop scroller for a duplicated-content HorizontalScrollView. It advances
     * the scroll by a fixed speed every animation frame, reading the LIVE scroll position and
     * wrapping it modulo one copy's width — so after a user drag it simply continues from wherever
     * the finger left off (the content is duplicated, so the wrap is invisible). Momentum fling is
     * disabled on the view (LoopScrollView), which is what removes the old snap-back / random jump.
     */
    private final class AutoScroller implements android.view.Choreographer.FrameCallback {
        /** Off-screen (scrolled away, other tab, screen off): check again at this low rate. */
        private static final long OFFSCREEN_POLL_MS = 300L;
        private final HorizontalScrollView sv;
        private final int halfWidth;
        private final float stepPxPerNs;
        private final android.graphics.Rect visible = new android.graphics.Rect();
        private boolean running;
        private boolean paused;
        private long lastFrameNs;
        /** Exact (sub-pixel) loop position; scrollX is its integer part. */
        private float pos = -1f;

        AutoScroller(HorizontalScrollView sv, int halfWidth) {
            this.sv = sv;
            this.halfWidth = halfWidth;
            this.stepPxPerNs = SCROLL_SPEED_DP_PER_SEC * getResources().getDisplayMetrics().density / 1e9f;
        }

        void start() {
            if (running || halfWidth <= 0 || !autoScrollEnabled) return;
            // Reduce motion / TalkBack: the strip stays still and scrolls only by hand.
            if (io.github.somilkhan.instaeclipse2.ui.glass.Motion.reduceMotion() || touchExploring()) return;
            running = true;
            lastFrameNs = 0;
            pos = -1f;
            android.view.Choreographer.getInstance().postFrameCallbackDelayed(this,
                    sv.getScrollX() == 0 ? AUTO_SCROLL_DELAY_MS : 0L);
        }

        private boolean touchExploring() {
            android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager)
                    sv.getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
            return am != null && am.isTouchExplorationEnabled();
        }

        void stop() {
            running = false;
            android.view.Choreographer.getInstance().removeFrameCallback(this);
            setFraction(0f);
        }

        private void setFraction(float f) {
            View child = sv.getChildCount() > 0 ? sv.getChildAt(0) : null;
            if (child != null && child.getTranslationX() != -f) child.setTranslationX(-f);
        }

        @Override
        public void doFrame(long now) {
            if (!running) return;
            android.view.Choreographer ch = android.view.Choreographer.getInstance();
            // Nothing to animate while the strip is off screen: don't keep the app drawing at the
            // display's full refresh rate (120 Hz on most phones) for an invisible carousel.
            if (!sv.isShown() || !sv.getGlobalVisibleRect(visible)) {
                lastFrameNs = 0;
                ch.postFrameCallbackDelayed(this, OFFSCREEN_POLL_MS);
                return;
            }
            if (lastFrameNs == 0) lastFrameNs = now;
            // Clamp so a long pause (GC, background) doesn't make the strip jump.
            long dt = Math.min(now - lastFrameNs, 50_000_000L);
            lastFrameNs = now;
            if (!paused && halfWidth > 0) {
                if (pos < 0f || Math.abs(pos - sv.getScrollX()) >= 1f) pos = sv.getScrollX();
                pos = (pos + stepPxPerNs * dt) % halfWidth;
                int x = (int) pos;
                if (sv.getScrollX() != x) sv.scrollTo(x, 0);
                // Sub-pixel remainder as a translation: a constant-speed glide instead of the
                // 0/1/2 px steps integer scrolling produces at high refresh rates.
                setFraction(pos - x);
            }
            ch.postFrameCallback(this);
        }

        @SuppressLint("ClickableViewAccessibility")
        void attachTouchPause() {
            sv.setOnTouchListener((v, event) -> {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_MOVE:
                        paused = true;      // let the user drag freely
                        setFraction(0f);
                        pos = -1f;
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        paused = false;     // resume from the live position (no fling to fight)
                        lastFrameNs = 0;
                        pos = -1f;
                        break;
                }
                return false; // keep normal drag handling
            });
        }
    }

    private void inflateCards(List<Contributor> list, LinearLayout container) {
        for (Contributor c : list) {
            View v = LayoutInflater.from(getContext()).inflate(R.layout.contributor_card, container, false);
            setupContributorCard(v, c);
            container.addView(v);
        }
    }

    private void setupContributorCard(View view, Contributor contributor) {
        TextView nameTextView = view.findViewById(R.id.contributor_name);
        nameTextView.setText(contributor.name());

        // Monogram avatar: first letter on a per-name coloured circle.
        TextView avatar = view.findViewById(R.id.contributor_avatar);
        if (avatar != null) {
            String name = contributor.name() == null ? "" : contributor.name().trim();
            String initial = "?";
            for (int i = 0; i < name.length(); i++) {
                char ch = name.charAt(i);
                if (Character.isLetterOrDigit(ch)) { initial = String.valueOf(Character.toUpperCase(ch)); break; }
            }
            // Neutral monogram (one-accent palette): tertiary fill + secondary-label initial.
            int color = colorAttr(R.attr.ieFillTertiary);
            avatar.setTextColor(colorAttr(R.attr.ieOnSurfaceVariant));
            android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
            circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            circle.setColor(color);
            avatar.setText(initial);
            avatar.setBackground(circle);
        }

        // Overlay the GitHub profile photo when the contributor has a GitHub link — github.com/<user>.png
        // resolves to their avatar. On no-link/failure the monogram above stays visible.
        ImageView avatarImg = view.findViewById(R.id.contributor_avatar_img);
        if (avatarImg != null) {
            avatarImg.setVisibility(View.GONE); // reset (fresh inflate, but be safe)
            String gh = contributor.githubUrl();
            if (gh != null && !gh.trim().isEmpty()) {
                String u = gh.trim();
                if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
                io.github.somilkhan.instaeclipse2.utils.ui.AvatarLoader.loadCircular(u + ".png?size=144", avatarImg);
            }
        }

        ImageButton githubButton = view.findViewById(R.id.github_button);
        if (contributor.githubUrl() != null) {
            githubButton.setVisibility(View.VISIBLE);
            githubButton.setOnClickListener(v -> openLink(contributor.githubUrl()));
        } else {
            githubButton.setVisibility(View.GONE);
        }

        ImageButton linkedinButton = view.findViewById(R.id.linkedin_button);
        if (contributor.linkedinUrl() != null) {
            linkedinButton.setVisibility(View.VISIBLE);
            linkedinButton.setOnClickListener(v -> openLink(contributor.linkedinUrl()));
        } else {
            linkedinButton.setVisibility(View.GONE);
        }

        ImageButton telegramButton = view.findViewById(R.id.telegram_button);
        if (contributor.telegramUrl() != null) {
            telegramButton.setVisibility(View.VISIBLE);
            telegramButton.setOnClickListener(v -> openLink(contributor.telegramUrl()));
        } else {
            telegramButton.setVisibility(View.GONE);
        }
    }

    private void showDetectedVersionsDialog(PackageManager pm) {
        String[] labels = new String[installedPackages.size()];
        for (int i = 0; i < installedPackages.size(); i++) {
            String pkg = installedPackages.get(i);
            String version = "?";
            try { version = pm.getPackageInfo(pkg, 0).versionName; }
            catch (PackageManager.NameNotFoundException ignored) { }
            labels[i] = CommonUtils.getVariantLabel(pkg) + "  —  v" + version;
        }

        int currentIndex = installedPackages.indexOf(activePackage);
        final int[] selectedIndex = {currentIndex};

        GlassDialogs.builder(requireContext())
                .setTitle("Detected versions")
                .setSingleChoiceItems(labels, currentIndex, (dialog, which) -> selectedIndex[0] = which)
                .setPositiveButton("Use this", (dialog, which) -> {
                    String chosen = installedPackages.get(selectedIndex[0]);
                    if (!chosen.equals(activePackage)) {
                        String chosenVersion = null;
                        try { chosenVersion = pm.getPackageInfo(chosen, 0).versionName; }
                        catch (PackageManager.NameNotFoundException ignored) { }
                        bindPackageActions(chosen, chosenVersion);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openLink(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }
}

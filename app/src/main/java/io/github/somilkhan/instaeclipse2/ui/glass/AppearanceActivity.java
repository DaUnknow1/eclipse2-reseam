package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.slider.Slider;

import java.util.Locale;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Appearance studio page (opened from the Help tab entry row), structured like
 * Mornye's appearance settings: App Style choices, a live preview card, then
 * style-specific color options, Theme (System/Light/Dark + AMOLED), motion and
 * layout. Companion-only: choices live in {@link Appearance} prefs and are
 * never synced to Instagram. Changes refresh this page in place (no window
 * recreation flash) and report RESULT_OK so MainActivity re-themes on return.
 */
public class AppearanceActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Appearance.wrapBase(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            restoredScrollY = savedInstanceState.getInt("appearance_scroll_y", 0);
        }
        Appearance.applyNightMode(this);
        Appearance.applyTheme(this);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        inflateContent();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        // Night-mode delegate changes and interface-size changes recreate this
        // activity; keep the reader's place instead of jumping back to the top.
        View scroll = findViewById(R.id.appearance_scroll);
        if (scroll != null) outState.putInt("appearance_scroll_y", scroll.getScrollY());
    }

    private boolean inflatedOnce;
    private boolean previewLayoutPending;
    private int restoredScrollY;

    /** (Re)builds the page under the current Appearance choices, in place. */
    private void inflateContent() {
        // Preserve scroll position across in-place refreshes so toggles do
        // not jump the page back to the top (Mornye-style live apply).
        View oldScroll = inflatedOnce ? findViewById(R.id.appearance_scroll) : null;
        final int savedScrollY = oldScroll != null ? oldScroll.getScrollY() : restoredScrollY;
        restoredScrollY = 0;
        setTheme(R.style.Theme_InstaEclipse);
        Appearance.apply(this);
        setContentView(R.layout.activity_appearance);
        Appearance.applySystemBars(this);

        findViewById(R.id.appearance_back).setOnClickListener(v -> finish());
        View root = findViewById(R.id.appearance_root);
        View header = findViewById(R.id.appearance_header);
        View scroll = findViewById(R.id.appearance_scroll);
        int headerBaseTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            header.setPadding(0, headerBaseTop + top, 0, 0);
            scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(),
                    scroll.getPaddingRight(), bottom);
            return insets;
        });

        buildAppearance(findViewById(R.id.appearance_container));
        Appearance.applyStatusBarVisibility(this);

        boolean animatePreview = inflatedOnce && Appearance.screenAnimations(this)
                && !Motion.reduceMotion();
        inflatedOnce = true;
        if ((savedScrollY > 0 || animatePreview) && !previewLayoutPending) {
            previewLayoutPending = true;
            View newScroll = findViewById(R.id.appearance_scroll);
            View preview = root.findViewWithTag("appearance_preview");
            View toAnimate = animatePreview ? preview : null;
            newScroll.getViewTreeObserver().addOnGlobalLayoutListener(
                    new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            newScroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            previewLayoutPending = false;
                            if (savedScrollY > 0) newScroll.scrollTo(0, savedScrollY);
                            if (toAnimate != null) {
                                toAnimate.setAlpha(0f);
                                toAnimate.setScaleX(0.97f);
                                toAnimate.setScaleY(0.97f);
                                toAnimate.animate().alpha(1f).scaleX(1f).scaleY(1f)
                                        .setInterpolator(Motion.EMPHASIZED)
                                        .setDuration(Motion.scaledDuration(340)).start();
                                // Icon animation: selected check circles pop in,
                                // and the just-picked swatch pulses at the tap point.
                                java.util.List<View> swatches = new java.util.ArrayList<>();
                                collectByTag(root, "appearance_selected_swatch", swatches);
                                for (View swatch : swatches) {
                                    swatch.setScaleX(0.85f);
                                    swatch.setScaleY(0.85f);
                                    swatch.animate().scaleX(1f).scaleY(1f)
                                            .setInterpolator(Motion.EMPHASIZED)
                                            .setDuration(Motion.scaledDuration(220)).start();
                                }
                                java.util.List<View> checks = new java.util.ArrayList<>();
                                collectByTag(root, "appearance_check", checks);
                                for (View check : checks) {
                                    if (check.getVisibility() != View.VISIBLE) continue;
                                    check.setScaleX(0.4f);
                                    check.setScaleY(0.4f);
                                    check.animate().scaleX(1f).scaleY(1f)
                                            .setInterpolator(Motion.EMPHASIZED)
                                            .setDuration(Motion.scaledDuration(200)).start();
                                }
                            }
                        }
                    });
        }
    }

    /** Stores a choice and refreshes the page in place (Mornye-style live apply). */
    private void applyAppearance(Runnable change) {
        change.run();
        setResult(RESULT_OK);
        inflateContent();
    }

    /** Stores a choice that needs a fresh base context (interface size). */
    private void recreateWithResult(Runnable change) {
        change.run();
        setResult(RESULT_OK);
        recreate();
    }

    // ---- page ----------------------------------------------------------------

    private void buildAppearance(LinearLayout container) {
        Context ctx = container.getContext();
        Appearance.Palette palette = Appearance.palette(ctx);
        Appearance.Style style = Appearance.style(ctx);
        boolean material = style == Appearance.Style.MATERIAL3;
        boolean night = Appearance.isNight(ctx);

        // App Style ------------------------------------------------------------
        container.addView(sectionLabel(ctx, getString(R.string.appearance_style)));
        LinearLayout styleCard = addSectionCard(container);
        addRow(styleCard, radioRow(ctx, R.drawable.ic_ui_palette,
                getString(R.string.appearance_style_material),
                getString(R.string.appearance_style_material_sub), material,
                () -> applyAppearance(() -> Appearance.setStyle(ctx, Appearance.Style.MATERIAL3)),
                0));
        addRow(styleCard, radioRow(ctx, R.drawable.ic_ui_sparkle,
                getString(R.string.appearance_style_glass),
                getString(R.string.appearance_style_glass_sub), !material,
                () -> applyAppearance(() -> Appearance.setStyle(ctx, Appearance.Style.GLASS)),
                1));
        markRadioGroup(styleCard, 2);

        // Live preview ----------------------------------------------------------
        View preview = material ? previewMaterial(ctx) : previewGlass(ctx);
        preview.setTag("appearance_preview");
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewLp.topMargin = dp(8);
        previewLp.bottomMargin = dp(8);
        preview.setLayoutParams(previewLp);
        container.addView(preview);

        // Color (style-specific, like Mornye) -----------------------------------
        container.addView(sectionLabel(ctx, getString(R.string.appearance_color)));
        if (!material) {
            // Glass: palettes + clarity + outlines.
            LinearLayout colorCard = addSectionCard(container);
            addRow(colorCard, palettePicker(ctx, palette));
            addRow(colorCard, clarityBlock(ctx));
            addRow(colorCard, toggleRow(ctx, R.drawable.ic_ui_layers_tray,
                    getString(R.string.appearance_glass_outlines),
                    getString(R.string.appearance_glass_outlines_sub),
                    Appearance.glassOutlines(ctx), true,
                    on -> applyAppearance(() -> Appearance.setGlassOutlines(ctx, on))));
        } else {
            // Material: dynamic-color switch; palettes only while it is off.
            LinearLayout colorCard = addSectionCard(container);
            addRow(colorCard, toggleRow(ctx, R.drawable.ic_ui_sparkle,
                    getString(R.string.appearance_dynamic_color),
                    getString(R.string.appearance_dynamic_color_sub),
                    Appearance.dynamicColor(ctx), true,
                    on -> applyAppearance(() -> Appearance.setDynamicColor(ctx, on))));
            if (!Appearance.dynamicColor(ctx)) {
                View picker = palettePicker(ctx, palette);
                LinearLayout.LayoutParams pickerLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                pickerLp.topMargin = dp(12);
                picker.setLayoutParams(pickerLp);
                container.addView(picker);
            }
        }

        // Theme -----------------------------------------------------------------
        container.addView(sectionLabel(ctx, getString(R.string.appearance_theme_section)));
        LinearLayout themeCard = addSectionCard(container);
        addRow(themeCard, themeModeSegmented(ctx));
        if (material && night) {
            addRow(themeCard, toggleRow(ctx, R.drawable.ic_ui_moon,
                    getString(R.string.appearance_amoled),
                    getString(R.string.appearance_amoled_sub),
                    Appearance.amoled(ctx), true,
                    on -> applyAppearance(() -> Appearance.setAmoled(ctx, on))));
        }

        // Motion (connected group, no section title like Mornye) ----------------
        LinearLayout motionCard = addSectionCard(container);
        View motionCardView = (View) motionCard.getParent();
        LinearLayout.LayoutParams motionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        motionLp.topMargin = dp(16);
        motionCardView.setLayoutParams(motionLp);
        addRow(motionCard, toggleRow(ctx, R.drawable.ic_ui_star,
                getString(R.string.appearance_hero_animations),
                getString(R.string.appearance_hero_animations_sub),
                Appearance.screenAnimations(ctx), true,
                on -> {
                    Appearance.setScreenAnimations(ctx, on);
                    setResult(RESULT_OK);
                }));
        addRow(motionCard, sliderRow(ctx, getString(R.string.appearance_animation_speed),
                50f, 150f, 10f, Appearance.animationSpeed(ctx),
                R.string.appearance_animation_slower, R.string.appearance_animation_faster,
                R.string.appearance_animation_speed_sub,
                percent -> {
                    Appearance.setAnimationSpeed(ctx, percent);
                    setResult(RESULT_OK);
                }));

        // Layout ------------------------------------------------------------------
        container.addView(sectionLabel(ctx, getString(R.string.appearance_layout_section)));
        LinearLayout layoutCard = addSectionCard(container);
        addRow(layoutCard, sliderRow(ctx, getString(R.string.appearance_interface_size),
                85f, 115f, 5f, Appearance.interfaceSize(ctx),
                R.string.appearance_interface_smaller, R.string.appearance_interface_larger,
                R.string.appearance_interface_size_sub,
                percent -> recreateWithResult(() -> Appearance.setInterfaceSize(ctx, percent))));
        addRow(layoutCard, toggleRow(ctx, R.drawable.ic_ui_eye_off,
                getString(R.string.appearance_hide_status_bar),
                getString(R.string.appearance_hide_status_bar_sub),
                Appearance.hideStatusBar(ctx), true,
                on -> {
                    // Applies live to this window; no page rebuild, no flicker.
                    Appearance.setHideStatusBar(ctx, on);
                    Appearance.applyStatusBarVisibility(this);
                    setResult(RESULT_OK);
                }));
        if (material) {
            addRow(layoutCard, toggleRow(ctx, R.drawable.ic_ui_home,
                    getString(R.string.appearance_nav_labels),
                    getString(R.string.appearance_nav_labels_sub),
                    Appearance.navLabels(ctx), true,
                    on -> applyAppearance(() -> Appearance.setNavLabels(ctx, on))));
        }
        addRow(layoutCard, featuresViewSegmented(ctx));
    }

    // ---- section/card helpers --------------------------------------------------

    private LinearLayout addSectionCard(LinearLayout parent) {
        Context ctx = parent.getContext();
        GlassCardView card = new GlassCardView(ctx);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(0, dp(4), 0, dp(4));
        card.addView(inner, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(card);
        return inner;
    }

    private void addRow(LinearLayout cardRows, View row) {
        if (cardRows.getChildCount() > 0) cardRows.addView(hairline(cardRows.getContext()));
        cardRows.addView(row);
    }

    private TextView sectionLabel(Context ctx, String text) {
        TextView label = new TextView(ctx);
        label.setTextAppearance(R.style.TextAppearance_IE_Footnote);
        // Monochrome Glass: section labels are ink; Material keeps the accent label.
        label.setTextColor(Appearance.color(ctx, Appearance.isMaterial3(ctx)
                ? R.attr.iePrimary : R.attr.ieOnSurface));
        label.setText(text.toUpperCase(Locale.ROOT));
        label.setPadding(dp(8), dp(14), dp(8), dp(6));
        return label;
    }

    /** Repo-style icon badge: tinted circle container with centered glyph. */
    private View iconBadge(Context ctx, @DrawableRes int iconRes, int badgeColor, int glyphColor) {
        FrameLayout badge = new FrameLayout(ctx);
        // Scalloped blob badge (repo expressive icon-background design).
        android.graphics.drawable.Drawable blob =
                androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.ic_blob);
        if (blob != null) {
            blob = blob.mutate();
            blob.setTint(badgeColor);
            badge.setBackground(blob);
        }
        ImageView icon = new ImageView(ctx);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(glyphColor));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        badge.addView(icon, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return badge;
    }

    /** Parent side of a radio group: announces "1 of N" for its items. */
    private static void markRadioGroup(View group, int count) {
        group.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                // CollectionInfo constructor needs API 30; older versions keep default node info.
                if (Build.VERSION.SDK_INT >= 30) {
                    info.setCollectionInfo(new AccessibilityNodeInfo.CollectionInfo(count, 1, false));
                }
            }
        });
    }

    private View radioRow(Context ctx, @DrawableRes int iconRes, String title, String sub,
                          boolean selected, Runnable onClick, int groupIndex) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        row.setBackgroundResource(resolveResId(ctx, android.R.attr.selectableItemBackground));
        row.setClickable(true);
        row.setFocusable(true);

        // Monochrome Glass: the selected row's badge is a solid ink chip
        // with an inverse glyph; Material keeps the accent badge.
        boolean glass = !Appearance.isMaterial3(ctx);
        View badge = iconBadge(ctx, iconRes,
                Appearance.color(ctx, selected
                        ? (glass ? R.attr.ieOnSurface : R.attr.iePrimary)
                        : R.attr.ieSurfaceVariant),
                Appearance.color(ctx, selected
                        ? (glass ? R.attr.ieSurface : R.attr.ieOnPrimary)
                        : com.google.android.material.R.attr.colorOnSurfaceVariant));
        row.addView(badge, new LinearLayout.LayoutParams(dp(36), dp(36)));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setTextAppearance(R.style.TextAppearance_IE_Headline);
        t.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        t.setText(title);
        TextView s = new TextView(ctx);
        s.setTextAppearance(R.style.TextAppearance_IE_Subhead);
        s.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        s.setText(sub);
        texts.addView(t);
        texts.addView(s);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(dp(16));
        row.addView(texts, textsLp);

        // Filled check circle (Mornye SettingsChoiceMark): ink in Glass, accent in Material.
        FrameLayout checkWrap = new FrameLayout(ctx);
        GradientDrawable checkBg = new GradientDrawable();
        checkBg.setShape(GradientDrawable.OVAL);
        checkBg.setColor(Appearance.color(ctx, glass ? R.attr.ieOnSurface : R.attr.iePrimary));
        checkWrap.setBackground(checkBg);
        checkWrap.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        ImageView check = new ImageView(ctx);
        check.setImageResource(R.drawable.ic_ui_check);
        check.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, glass ? R.attr.ieSurface : R.attr.ieOnPrimary)));
        checkWrap.addView(check, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        checkWrap.setTag("appearance_check");
        checkWrap.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(checkWrap, new LinearLayout.LayoutParams(dp(24), dp(24)));

        row.setContentDescription(title);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.RadioButton.class.getName());
                info.setCheckable(true);
                info.setChecked(selected);
                // CollectionItemInfo constructor needs API 30; older versions keep default node info.
                if (Build.VERSION.SDK_INT >= 30) {
                    info.setCollectionItemInfo(new AccessibilityNodeInfo.CollectionItemInfo(
                            groupIndex, 0, 1, 1, false));
                }
            }
        });
        row.setOnClickListener(v -> {
            if (!selected) onClick.run();
        });
        return row;
    }

    private interface BoolChange { void onChange(boolean on); }
    private interface IntChange { void onChange(int percent); }

    private View toggleRow(Context ctx, @DrawableRes int iconRes, String title, String sub,
                           boolean checked, boolean enabled, BoolChange onChange) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(16), dp(8), dp(16), dp(8));

        View badge = iconBadge(ctx, iconRes,
                Appearance.color(ctx, R.attr.ieSurfaceVariant),
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        row.addView(badge, new LinearLayout.LayoutParams(dp(36), dp(36)));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setTextAppearance(R.style.TextAppearance_IE_Headline);
        t.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        t.setText(title);
        TextView s = new TextView(ctx);
        s.setTextAppearance(R.style.TextAppearance_IE_Subhead);
        s.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        s.setText(sub);
        texts.addView(t);
        texts.addView(s);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(dp(16));
        // Single TalkBack node per row: the named switch below. The badge is
        // already hidden (iconBadge); hide the texts and the clickable row too.
        texts.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(texts, textsLp);

        IosSwitch toggle = new IosSwitch(ctx);
        toggle.setChecked(checked);
        toggle.setEnabled(enabled);
        toggle.setAlpha(enabled ? 1f : 0.38f);
        // The switch is the row's only focusable node: name it after the row.
        toggle.setContentDescription(title);
        toggle.setOnCheckedChangeListener((button, isChecked) -> onChange.onChange(isChecked));
        row.addView(toggle);
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // The whole row stays a touch target, like the radio rows; it is
        // hidden from accessibility so TalkBack stops once, on the switch.
        if (enabled) {
            row.setClickable(true);
            if (row.getBackground() == null) {
                android.util.TypedValue ripple = new android.util.TypedValue();
                if (ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
                    row.setBackgroundResource(ripple.resourceId);
                }
            }
            row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        }
        return row;
    }

    private View sliderRow(Context ctx, String title, float from, float to, float step,
                           int initial, int lowLabelRes, int highLabelRes, int descRes,
                           IntChange onStop) {
        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(16), dp(8), dp(16), dp(10));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView t = new TextView(ctx);
        t.setTextAppearance(R.style.TextAppearance_IE_Headline);
        t.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        t.setText(title);
        header.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView value = new TextView(ctx);
        value.setTextAppearance(R.style.TextAppearance_IE_Subhead);
        value.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        value.setText(initial + "%");
        header.addView(value);
        column.addView(header);

        Slider slider = new Slider(ctx);
        if (Appearance.glassEffects(ctx)) {
            // Monochrome Glass: slider track + thumb are ink, not the accent.
            slider.setTrackTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieOnSurface)));
            slider.setTrackInactiveTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieGlassFillRaised)));
            slider.setThumbTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieOnSurface)));
            slider.setTickTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieGlassFillRaised)));
        }
        slider.setValueFrom(from);
        slider.setValueTo(to);
        slider.setStepSize(step);
        slider.setValue(initial);
        slider.setLabelFormatter(v -> Math.round(v) + "%");
        slider.addOnChangeListener((s, v, fromUser) -> {
            if (fromUser) value.setText(Math.round(v) + "%");
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override public void onStartTrackingTouch(Slider s) { }
            @Override public void onStopTrackingTouch(Slider s) {
                onStop.onChange(Math.round(s.getValue()));
            }
        });
        column.addView(slider);

        if (lowLabelRes != 0 || highLabelRes != 0) {
            LinearLayout captions = new LinearLayout(ctx);
            captions.setOrientation(LinearLayout.HORIZONTAL);
            TextView low = caption(ctx, lowLabelRes);
            captions.addView(low, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView high = caption(ctx, highLabelRes);
            high.setGravity(Gravity.END);
            captions.addView(high, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            column.addView(captions);
        }
        if (descRes != 0) {
            TextView desc = caption(ctx, descRes);
            desc.setPadding(0, dp(2), 0, 0);
            column.addView(desc);
        }
        return column;
    }

    private TextView caption(Context ctx, int stringRes) {
        TextView t = new TextView(ctx);
        t.setTextAppearance(R.style.TextAppearance_IE_Footnote);
        t.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        if (stringRes != 0) t.setText(stringRes);
        return t;
    }

    // ---- segmented controls ------------------------------------------------------

    private View themeModeSegmented(Context ctx) {
        if (!Appearance.isMaterial3(ctx)) {
            // Glass: sliding-thumb segmented control; same labels, same pref
            // writes (theme_mode) and callback as the Material toggle group.
            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(12), dp(12), dp(12), dp(12));
            Appearance.ThemeMode[] modes = Appearance.ThemeMode.values();
            int[] labelRes = {R.string.appearance_theme_system, R.string.appearance_theme_light,
                    R.string.appearance_theme_dark};
            String[] labels = new String[modes.length];
            for (int i = 0; i < modes.length; i++) labels[i] = getString(labelRes[i]);
            GlassSegmentedControl seg = new GlassSegmentedControl(ctx, labels);
            seg.setSelected(indexOfMode(modes, Appearance.themeMode(ctx)), false);
            seg.setOnSelectedListener(index -> {
                Appearance.ThemeMode chosen = modes[index];
                if (chosen != Appearance.themeMode(ctx)) {
                    // Overlay-driven theming: refresh in place, no delegate
                    // night-configuration change (that relaunched the app).
                    applyAppearance(() -> Appearance.setThemeMode(ctx, chosen));
                }
            });
            box.addView(seg);
            return box;
        }
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));

        MaterialButtonToggleGroup group = new MaterialButtonToggleGroup(ctx);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        Appearance.ThemeMode[] modes = Appearance.ThemeMode.values();
        int[] labels = {R.string.appearance_theme_system, R.string.appearance_theme_light,
                R.string.appearance_theme_dark};
        int[] ids = new int[modes.length];
        for (int i = 0; i < modes.length; i++) {
            MaterialButton button = segmentedButton(ctx, getString(labels[i]));
            button.setId(View.generateViewId());
            ids[i] = button.getId();
            group.addView(button, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        int current = indexOfMode(modes, Appearance.themeMode(ctx));
        group.check(ids[current]);
        group.addOnButtonCheckedListener((g, checkedId, isChecked) -> {
            if (!isChecked) return;
            for (int i = 0; i < ids.length; i++) {
                if (ids[i] == checkedId && modes[i] != Appearance.themeMode(ctx)) {
                    // Overlay-driven theming: refresh in place, no delegate
                    // night-configuration change (that relaunched the app).
                    Appearance.ThemeMode chosen = modes[i];
                    applyAppearance(() -> Appearance.setThemeMode(ctx, chosen));
                    break;
                }
            }
        });
        box.addView(group);
        return box;
    }

    /**
     * Segmented button with unmissable selection state: outlined style plus
     * explicit checked tint (primary container + primary label). Stock
     * filled buttons look identical checked/unchecked in a toggle group.
     */
    private MaterialButton segmentedButton(Context ctx, String text) {
        MaterialButton button = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        button.setText(text);
        // Long locales / large font scales must wrap or ellipsize, never clip mid-glyph.
        button.setMaxLines(2);
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        int checkedBg = Appearance.color(ctx, R.attr.iePrimaryContainer);
        int checkedFg = Appearance.color(ctx, R.attr.iePrimary);
        int uncheckedFg = Appearance.color(ctx,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
        button.setBackgroundTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{checkedBg, android.graphics.Color.TRANSPARENT}));
        button.setTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{checkedFg, uncheckedFg}));
        button.setIconTint(ColorStateList.valueOf(uncheckedFg));
        if (!Appearance.isMaterial3(ctx)) {
            // Glass segmented: translucent track, solid ink selection with
            // inverse label (prototype .chip[aria-pressed="true"]).
            button.setBackgroundTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{Appearance.color(ctx, R.attr.ieOnSurface),
                            Appearance.color(ctx, R.attr.ieGlassFillRaised)}));
            button.setTextColor(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{Appearance.color(ctx, R.attr.ieSurface), uncheckedFg}));
            button.setStrokeColor(ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
            button.setStrokeWidth(0);
        }
        return button;
    }

    private static int indexOfMode(Appearance.ThemeMode[] modes, Appearance.ThemeMode mode) {
        for (int i = 0; i < modes.length; i++) if (modes[i] == mode) return i;
        return 0;
    }

    private View featuresViewSegmented(Context ctx) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(12));

        TextView label = new TextView(ctx);
        label.setTextAppearance(R.style.TextAppearance_IE_Subhead);
        label.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        label.setText(getString(R.string.appearance_features_view));
        label.setPadding(dp(4), 0, 0, dp(8));
        box.addView(label);

        boolean grid = ctx.getSharedPreferences(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_UI_PREFS,
                        Context.MODE_PRIVATE)
                .getBoolean(io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_GRID, false);
        if (!Appearance.isMaterial3(ctx)) {
            // Glass: sliding-thumb segmented control; same labels, same pref
            // writes (MENU_GRID) and callback as the Material toggle group.
            GlassSegmentedControl seg = new GlassSegmentedControl(ctx, new String[]{
                    getString(R.string.appearance_view_list),
                    getString(R.string.appearance_view_grid)});
            seg.setSelected(grid ? 1 : 0, false);
            seg.setOnSelectedListener(index -> {
                setFeaturesGrid(ctx, index == 1);
                setResult(RESULT_OK);
            });
            box.addView(seg);
            return box;
        }
        MaterialButtonToggleGroup group = new MaterialButtonToggleGroup(ctx);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        int listId = View.generateViewId();
        int gridId = View.generateViewId();
        MaterialButton listButton = segmentedButton(ctx, getString(R.string.appearance_view_list));
        listButton.setId(listId);
        MaterialButton gridButton = segmentedButton(ctx, getString(R.string.appearance_view_grid));
        gridButton.setId(gridId);
        group.addView(listButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        group.addView(gridButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        group.check(grid ? gridId : listId);
        group.addOnButtonCheckedListener((g, checkedId, isChecked) -> {
            if (!isChecked) return;
            setFeaturesGrid(ctx, checkedId == gridId);
            setResult(RESULT_OK);
        });
        box.addView(group);
        return box;
    }

    private static void setFeaturesGrid(Context ctx, boolean grid) {
        ctx.getSharedPreferences(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_UI_PREFS,
                        Context.MODE_PRIVATE)
                .edit().putBoolean(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_GRID, grid)
                .apply();
    }

    // ---- palette picker (Mornye _ColorPalettePicker) ------------------------------

    private static int paletteColorRes(Context ctx, Appearance.Palette palette, String slot, boolean night) {
        String name;
        if (palette == Appearance.Palette.ECLIPSE && night) {
            name = "ie_" + slot;
        } else {
            name = "ie_" + palette.name().toLowerCase(Locale.ROOT)
                    + (night ? "_" : "_light_") + slot;
        }
        return ctx.getResources().getIdentifier(name, "color", ctx.getPackageName());
    }

    private int paletteColor(Context ctx, Appearance.Palette palette, String slot, boolean night) {
        int res = paletteColorRes(ctx, palette, slot, night);
        return res != 0 ? ContextCompat.getColor(ctx, res) : 0xFF8E8E96;
    }

    private View palettePicker(Context ctx, Appearance.Palette selected) {
        boolean night = Appearance.isNight(ctx);
        HorizontalScrollView scroller = new HorizontalScrollView(ctx);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(12), 0, dp(12));
        boolean dynamicOn = Appearance.dynamicColor(ctx);
        markRadioGroup(row, Appearance.Palette.values().length);

        for (int paletteIndex = 0; paletteIndex < Appearance.Palette.values().length; paletteIndex++) {
            Appearance.Palette palette = Appearance.Palette.values()[paletteIndex];
            boolean isSelected = palette == selected && !dynamicOn;
            FrameLayout item = new FrameLayout(ctx);
            int size = dp(64);
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(size, size);
            itemLp.setMarginEnd(dp(12));
            item.setLayoutParams(itemLp);
            item.setClickable(true);
            item.setFocusable(true);

            GradientDrawable clipBg = new GradientDrawable();
            clipBg.setShape(GradientDrawable.RECTANGLE);
            clipBg.setCornerRadius(dp(20));
            clipBg.setColor(ContextCompat.getColor(ctx, R.color.ie_surface_variant));
            item.setBackground(clipBg);
            item.setClipToOutline(true);
            item.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(20));
                }
            });

            LinearLayout mosaic = new LinearLayout(ctx);
            mosaic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            mosaic.setOrientation(LinearLayout.VERTICAL);
            String[] slots = {"primary_container", "secondary_container",
                    "surface_container", "surface_variant"};
            for (int r = 0; r < 2; r++) {
                LinearLayout half = new LinearLayout(ctx);
                half.setOrientation(LinearLayout.HORIZONTAL);
                half.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                for (int c = 0; c < 2; c++) {
                    View cell = new View(ctx);
                    cell.setBackgroundColor(paletteColor(ctx, palette, slots[r * 2 + c], night));
                    half.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                mosaic.addView(half);
            }
            item.addView(mosaic, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            if (isSelected) {
                // Primary circle + its on-primary glyph: both are palette-designed
                // contrasts, so the check stays visible on light and dark mosaics
                // (a white circle alone vanished on light palette cells).
                int primary = paletteColor(ctx, palette, "primary", night);
                int onPrimary = paletteColor(ctx, palette, "on_primary", night);
                if (paletteColorRes(ctx, palette, "on_primary", night) == 0) {
                    onPrimary = io.github.somilkhan.instaeclipse2.utils.ui.Contrast.ratio(
                                    android.graphics.Color.WHITE, primary)
                            >= io.github.somilkhan.instaeclipse2.utils.ui.Contrast.ratio(
                                    android.graphics.Color.BLACK, primary)
                            ? android.graphics.Color.WHITE : android.graphics.Color.BLACK;
                }
                // The ring rides on an overlay added last: the item background's
                // own stroke sits under the opaque mosaic and never shows.
                FrameLayout checkWrap = new FrameLayout(ctx);
                GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(primary);
                checkWrap.setBackground(circle);
                ImageView check = new ImageView(ctx);
                check.setImageResource(R.drawable.ic_ui_check);
                check.setImageTintList(ColorStateList.valueOf(onPrimary));
                checkWrap.addView(check, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
                checkWrap.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                item.addView(checkWrap, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
                // Selection ring as the last child, above the mosaic.
                View ring = new View(ctx);
                GradientDrawable ringBg = new GradientDrawable();
                ringBg.setShape(GradientDrawable.RECTANGLE);
                ringBg.setCornerRadius(dp(20));
                ringBg.setColor(android.graphics.Color.TRANSPARENT);
                ringBg.setStroke(Math.max(1, dp(2)), primary);
                ring.setBackground(ringBg);
                ring.setClickable(false);
                ring.setFocusable(false);
                ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                item.addView(ring, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }

            if (isSelected) item.setTag("appearance_selected_swatch");
            item.setContentDescription(getString(palette.label));
            final boolean swatchSelected = isSelected;
            final int swatchIndex = paletteIndex;
            item.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(android.widget.RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(swatchSelected);
                    // CollectionItemInfo constructor needs API 30; older versions keep default node info.
                    if (Build.VERSION.SDK_INT >= 30) {
                        info.setCollectionItemInfo(new AccessibilityNodeInfo.CollectionItemInfo(
                                swatchIndex, 0, 1, 1, false));
                    }
                }
            });
            item.setOnClickListener(v -> {
                if (!isSelected) {
                    // Picking a static palette means dynamic color is off; otherwise
                    // in Glass mode (where there is no dynamic switch) the tap would
                    // store the palette but the generated wallpaper colors would stay.
                    applyAppearance(() -> {
                        Appearance.setPalette(ctx, palette);
                        Appearance.setDynamicColor(ctx, false);
                    });
                }
            });
            row.addView(item);
        }
        scroller.addView(row);
        return scroller;
    }

    // ---- glass clarity (Mornye _MornyeGlassClaritySlider) --------------------------

    private View clarityBlock(Context ctx) {
        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(16), dp(8), dp(16), dp(16));

        TextView title = new TextView(ctx);
        title.setTextAppearance(R.style.TextAppearance_IE_Headline);
        title.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        title.setText(getString(R.string.appearance_glass_clarity));
        column.addView(title);

        TextView sub = caption(ctx, R.string.appearance_glass_clarity_sub);
        sub.setPadding(0, dp(4), 0, 0);
        column.addView(sub);

        boolean night = Appearance.isNight(ctx);
        // Monochrome Glass: the clarity demo backdrop is a greyscale gradient
        // (ink → grey → surface) instead of the accent/teal/tan one — it
        // still demonstrates translucency, with no colour in Glass mode.
        int[] gradientColors = {
                Appearance.color(ctx, R.attr.ieOnSurface),
                Appearance.color(ctx, R.attr.ieOnSurfaceVariant),
                Appearance.color(ctx, R.attr.ieSurface)};
        if (!night) {
            for (int i = 0; i < gradientColors.length; i++) {
                gradientColors[i] = mixWhite(gradientColors[i], 0.4f);
            }
        }
        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, gradientColors);
        gradient.setCornerRadius(dp(20));

        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setCornerRadius(dp(22));
        updateClarityPanel(ctx, panelBg, Appearance.glassClarity(ctx));
        panel.setBackground(panelBg);

        ImageView icon = new ImageView(ctx);
        icon.setImageResource(R.drawable.ic_ui_home_fill);
        icon.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface)));
        panel.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView name = new TextView(ctx);
        name.setTextAppearance(R.style.TextAppearance_IE_Headline);
        name.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        name.setText(getString(R.string.app_name));
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nameLp.setMarginStart(dp(12));
        name.setLayoutParams(nameLp);
        panel.addView(name);
        ImageView tail = new ImageView(ctx);
        tail.setImageResource(R.drawable.ic_ui_chevron_right);
        tail.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface)));
        panel.addView(tail, new LinearLayout.LayoutParams(dp(24), dp(24)));

        LinearLayout gradientBox = new LinearLayout(ctx);
        gradientBox.setOrientation(LinearLayout.VERTICAL);
        gradientBox.setPadding(dp(18), dp(18), dp(18), dp(18));
        gradientBox.setBackground(gradient);
        gradientBox.addView(panel);
        LinearLayout.LayoutParams gradientLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gradientLp.topMargin = dp(16);
        gradientBox.setLayoutParams(gradientLp);
        column.addView(gradientBox);

        Slider slider = new Slider(ctx);
        if (Appearance.glassEffects(ctx)) {
            // Monochrome Glass: clarity slider track + thumb are ink.
            slider.setTrackTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieOnSurface)));
            slider.setTrackInactiveTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieGlassFillRaised)));
            slider.setThumbTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieOnSurface)));
            slider.setTickTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieGlassFillRaised)));
        }
        slider.setValueFrom(0f);
        slider.setValueTo(100f);
        slider.setStepSize(5f);
        slider.setValue(Appearance.glassClarity(ctx));
        slider.setLabelFormatter(v -> Math.round(v) + "%");
        slider.addOnChangeListener((s, v, fromUser) -> {
            if (fromUser) {
                Appearance.setGlassClarity(ctx, Math.round(v));
                updateClarityPanel(ctx, panelBg, Math.round(v));
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override public void onStartTrackingTouch(Slider s) { }
            @Override public void onStopTrackingTouch(Slider s) {
                Appearance.setGlassClarity(ctx, Math.round(s.getValue()));
                setResult(RESULT_OK);
            }
        });
        column.addView(slider);

        LinearLayout captions = new LinearLayout(ctx);
        captions.setOrientation(LinearLayout.HORIZONTAL);
        TextView tinted = caption(ctx, R.string.appearance_glass_tinted);
        captions.addView(tinted, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView clear = caption(ctx, R.string.appearance_glass_clear);
        clear.setGravity(Gravity.END);
        captions.addView(clear, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        column.addView(captions);
        return column;
    }

    private void updateClarityPanel(Context ctx, GradientDrawable panelBg, int clarity) {
        int base = Appearance.color(ctx, R.attr.ieDialogGlass);
        int alpha = Math.round(235f + (95f - 235f) * (clarity / 100f));
        panelBg.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(base, alpha));
        if (Appearance.glassOutlinesVisible(ctx)) {
            panelBg.setStroke(Math.max(1, dp(1) / 2),
                    Appearance.color(ctx, R.attr.ieSeparator));
        } else {
            panelBg.setStroke(0, 0);
        }
    }

    private static int mixWhite(int color, float t) {
        int r = Math.round(Color.red(color) + (255 - Color.red(color)) * t);
        int g = Math.round(Color.green(color) + (255 - Color.green(color)) * t);
        int b = Math.round(Color.blue(color) + (255 - Color.blue(color)) * t);
        return Color.rgb(r, g, b);
    }

    // ---- previews ------------------------------------------------------------------

    /** Mornye Material preview: blob backdrop + inner card + Dark/Light badge. */
    private View previewMaterial(Context ctx) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setClipChildren(true);
        outer.setClipToPadding(true);
        int height = dp(190);
        outer.setMinimumHeight(height);
        outer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        GradientDrawable outerBg = new GradientDrawable();
        outerBg.setShape(GradientDrawable.RECTANGLE);
        outerBg.setCornerRadius(dp(28));
        outerBg.setColor(Appearance.color(ctx, com.google.android.material.R.attr.colorSurfaceContainerHighest));
        outer.setBackground(outerBg);
        outer.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(28));
            }
        });
        outer.setClipToOutline(true);

        View blobTr = circleBlob(ctx,
                androidx.core.graphics.ColorUtils.setAlphaComponent(
                        Appearance.color(ctx, com.google.android.material.R.attr.colorPrimaryContainer), 128));
        FrameLayout.LayoutParams blobTrLp = new FrameLayout.LayoutParams(height, height, Gravity.TOP | Gravity.END);
        blobTrLp.topMargin = -height / 4;
        blobTrLp.setMarginEnd(-height / 4);
        blobTr.setLayoutParams(blobTrLp);
        outer.addView(blobTr);

        View blobBl = circleBlob(ctx,
                androidx.core.graphics.ColorUtils.setAlphaComponent(
                        Appearance.color(ctx, com.google.android.material.R.attr.colorSecondaryContainer), 128));
        int blobSize = height * 3 / 4;
        FrameLayout.LayoutParams blobBlLp = new FrameLayout.LayoutParams(blobSize, blobSize, Gravity.BOTTOM | Gravity.START);
        blobBlLp.bottomMargin = -height * 15 / 100;
        blobBlLp.setMarginStart(-height * 15 / 100);
        blobBl.setLayoutParams(blobBlLp);
        outer.addView(blobBl);

        // Inner card (elevated in Material style via GlassCardView's stock branch).
        GlassCardView inner = new GlassCardView(ctx);
        inner.setLayoutParams(new FrameLayout.LayoutParams(dp(280), dp(140), Gravity.CENTER));
        LinearLayout innerRow = new LinearLayout(ctx);
        innerRow.setOrientation(LinearLayout.HORIZONTAL);
        innerRow.setGravity(Gravity.CENTER_VERTICAL);
        innerRow.setPadding(dp(14), dp(14), dp(14), dp(14));

        FrameLayout artwork = new FrameLayout(ctx);
        GradientDrawable artworkBg = new GradientDrawable();
        artworkBg.setShape(GradientDrawable.RECTANGLE);
        artworkBg.setCornerRadius(dp(16));
        artworkBg.setColor(Appearance.color(ctx, com.google.android.material.R.attr.colorPrimary));
        artwork.setBackground(artworkBg);
        ImageView glyph = new ImageView(ctx);
        glyph.setImageResource(R.drawable.ic_ui_home_fill);
        glyph.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnPrimary)));
        artwork.addView(glyph, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
        innerRow.addView(artwork, new LinearLayout.LayoutParams(dp(92), dp(92)));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        View bar1 = skeletonBar(ctx,
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface), dp(14));
        texts.addView(bar1);
        View bar2 = skeletonBar(ctx,
                Appearance.color(ctx, com.google.android.material.R.attr.colorPrimary), dp(10));
        LinearLayout.LayoutParams bar2Lp = new LinearLayout.LayoutParams(dp(80), dp(10));
        bar2Lp.topMargin = dp(8);
        bar2.setLayoutParams(bar2Lp);
        texts.addView(bar2);
        LinearLayout controls = new LinearLayout(ctx);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        View c1 = skeletonBar(ctx,
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant), dp(10));
        c1.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(10)));
        View c2 = skeletonBar(ctx,
                Appearance.color(ctx, com.google.android.material.R.attr.colorPrimary), dp(14));
        LinearLayout.LayoutParams c2Lp = new LinearLayout.LayoutParams(dp(36), dp(14));
        c2Lp.setMarginStart(dp(12));
        c2.setLayoutParams(c2Lp);
        View c3 = skeletonBar(ctx,
                Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant), dp(10));
        LinearLayout.LayoutParams c3Lp = new LinearLayout.LayoutParams(dp(28), dp(10));
        c3Lp.setMarginStart(dp(12));
        c3.setLayoutParams(c3Lp);
        controls.addView(c1);
        controls.addView(c2);
        controls.addView(c3);
        LinearLayout.LayoutParams controlsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        controlsLp.topMargin = dp(24);
        controls.setLayoutParams(controlsLp);
        texts.addView(controls);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(dp(16));
        texts.setLayoutParams(textsLp);
        innerRow.addView(texts);
        inner.addView(innerRow, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        outer.addView(inner);

        TextView badge = new TextView(ctx);
        badge.setText(Appearance.isNight(ctx)
                ? getString(R.string.appearance_theme_dark)
                : getString(R.string.appearance_theme_light));
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(12f);
        badge.getPaint().setFakeBoldText(true);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.RECTANGLE);
        badgeBg.setCornerRadius(dp(20));
        badgeBg.setColor(0x99000000);
        badge.setBackground(badgeBg);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        badgeLp.bottomMargin = dp(12);
        badgeLp.setMarginEnd(dp(12));
        badge.setLayoutParams(badgeLp);
        outer.addView(badge);
        outer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return outer;
    }

    /** Mornye glass preview: large title + destination row + glass tab strip. */
    private View previewGlass(Context ctx) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(20));
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(20));
        bg.setColor(Appearance.color(ctx, com.google.android.material.R.attr.colorSurfaceContainer));
        box.setBackground(bg);

        TextView title = new TextView(ctx);
        title.setTextAppearance(R.style.TextAppearance_IE_LargeTitle);
        title.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        title.setText(getString(R.string.app_name));
        box.addView(title);

        LinearLayout dest = new LinearLayout(ctx);
        dest.setOrientation(LinearLayout.HORIZONTAL);
        dest.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams destLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        destLp.topMargin = dp(16);
        dest.setLayoutParams(destLp);
        ImageView destIcon = new ImageView(ctx);
        destIcon.setImageResource(R.drawable.ic_ui_home);
        destIcon.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, R.attr.ieOnSurface)));
        dest.addView(destIcon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView destText = new TextView(ctx);
        destText.setTextAppearance(R.style.TextAppearance_IE_Body);
        destText.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        destText.setText(getString(R.string.home));
        LinearLayout.LayoutParams destTextLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        destTextLp.setMarginStart(dp(16));
        destText.setLayoutParams(destTextLp);
        dest.addView(destText);
        box.addView(dest);

        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(dp(6), dp(6), dp(6), dp(6));
        GradientDrawable stripBg = new GradientDrawable();
        stripBg.setShape(GradientDrawable.RECTANGLE);
        stripBg.setCornerRadius(dp(28));
        stripBg.setColor(Appearance.color(ctx, R.attr.ieSurfaceVariant));
        strip.setBackground(stripBg);
        LinearLayout.LayoutParams stripLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stripLp.topMargin = dp(20);
        strip.setLayoutParams(stripLp);

        int[] icons = {R.drawable.ic_ui_home, R.drawable.ic_ui_features,
                R.drawable.ic_ui_logs, R.drawable.ic_ui_help};
        int[] labels = {R.string.home, R.string.features, R.string.logging, R.string.help};
        int selectedIndex = 1;
        for (int i = 0; i < icons.length; i++) {
            boolean selected = i == selectedIndex;
            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(0, dp(6), 0, dp(6));
            if (selected) {
                // Monochrome Glass: the selected nav item sits on a raised
                // glass pill with an ink glyph/label (mirrors GlassNavPill,
                // whose selected item is ieOnSurface).
                GradientDrawable pill = new GradientDrawable();
                pill.setShape(GradientDrawable.RECTANGLE);
                pill.setCornerRadius(dp(20));
                pill.setColor(Appearance.color(ctx, R.attr.ieGlassFillRaised));
                item.setBackground(pill);
            }
            int tint = selected
                    ? Appearance.color(ctx, R.attr.ieOnSurface)
                    : Appearance.color(ctx, R.attr.ieOnSurfaceVariant);
            ImageView icon = new ImageView(ctx);
            icon.setImageResource(icons[i]);
            icon.setImageTintList(ColorStateList.valueOf(tint));
            item.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = new TextView(ctx);
            label.setTextSize(12f);
            label.setTextColor(tint);
            label.setText(getString(labels[i]));
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = dp(2);
            label.setLayoutParams(labelLp);
            item.addView(label);
            strip.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        box.addView(strip);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return box;
    }

    private View circleBlob(Context ctx, int color) {
        View blob = new View(ctx);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);
        blob.setBackground(bg);
        blob.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return blob;
    }

    private View skeletonBar(Context ctx, int color, int heightPx) {
        View bar = new View(ctx);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(Math.max(2, heightPx / 2));
        bg.setColor(color);
        bar.setBackground(bg);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, heightPx));
        return bar;
    }

    // ---- shared helpers -------------------------------------------------------------

    private View hairline(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(Appearance.color(ctx, R.attr.ieSeparator));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(dp(1) / 2f)));
        lp.setMarginStart(dp(20));
        v.setLayoutParams(lp);
        return v;
    }

    private static void collectByTag(View v, Object tag, java.util.List<View> out) {
        if (tag.equals(v.getTag())) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) v;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectByTag(group.getChildAt(i), tag, out);
            }
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static int resolveResId(Context ctx, @AttrRes int attr) {
        TypedValue tv = new TypedValue();
        ctx.getTheme().resolveAttribute(attr, tv, true);
        return tv.resourceId;
    }
}

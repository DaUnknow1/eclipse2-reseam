package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Appearance studio page (opened from the Help tab entry row). Companion-only:
 * choices live in {@link Appearance} prefs and are never synced to Instagram.
 * Palette/style/AMOLED/size/view changes recreate this activity and report
 * RESULT_OK so MainActivity underneath re-themes itself on return.
 */
public class AppearanceActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Appearance.wrapBase(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Appearance.apply(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(false);
        setContentView(R.layout.activity_appearance);

        MaterialToolbar toolbar = findViewById(R.id.appearance_toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        View root = findViewById(R.id.appearance_root);
        View scroll = findViewById(R.id.appearance_scroll);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            toolbar.setPadding(0, top, 0, 0);
            scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(),
                    scroll.getPaddingRight(), bottom);
            return insets;
        });

        buildAppearance(findViewById(R.id.appearance_container));
    }

    // ---- Appearance studio ---------------------------------------------------------------
    // Companion-only choices (Appearance prefs). Palette/style/AMOLED/size/view changes
    // recreate the activity so every surface re-themes at once; the motion slider is
    // live. Defaults reproduce the original look, so nothing changes until opted in.

    private void buildAppearance(LinearLayout container) {
        Context ctx = container.getContext();
        Appearance.Palette palette = Appearance.palette(ctx);
        Appearance.Style style = Appearance.style(ctx);
        boolean material = style == Appearance.Style.MATERIAL3;

        container.addView(preview(ctx, palette, style));
        container.addView(hairline(ctx));

        container.addView(sectionLabel(ctx, getString(R.string.appearance_style)));
        container.addView(radioRow(ctx, getString(R.string.appearance_style_glass),
                getString(R.string.appearance_style_glass_sub), !material,
                () -> applyAppearance(() -> Appearance.setStyle(ctx, Appearance.Style.GLASS))));
        container.addView(radioRow(ctx, getString(R.string.appearance_style_material),
                getString(R.string.appearance_style_material_sub), material,
                () -> applyAppearance(() -> Appearance.setStyle(ctx, Appearance.Style.MATERIAL3))));

        // Style-specific options: Glass gets glass controls, Material 3 gets
        // Material controls. Selecting a style recreates this page, so the
        // relevant section (and only that one) is shown.
        container.addView(hairline(ctx));
        if (!material) {
            container.addView(sectionLabel(ctx, getString(R.string.appearance_style_glass)));
            container.addView(toggleRow(ctx, getString(R.string.appearance_glass_outlines),
                    getString(R.string.appearance_glass_outlines_sub),
                    Appearance.glassOutlines(ctx), true,
                    on -> applyAppearance(() -> Appearance.setGlassOutlines(ctx, on))));
            container.addView(sliderRow(ctx, getString(R.string.appearance_glass_blur),
                    50f, 150f, 10f, Appearance.glassBlur(ctx), percent ->
                            Appearance.setGlassBlur(ctx, percent)));
        } else {
            container.addView(sectionLabel(ctx, getString(R.string.appearance_style_material)));
            container.addView(toggleRow(ctx, getString(R.string.appearance_nav_labels),
                    getString(R.string.appearance_nav_labels_sub),
                    Appearance.navLabels(ctx), true,
                    on -> applyAppearance(() -> Appearance.setNavLabels(ctx, on))));
            container.addView(toggleRow(ctx, getString(R.string.appearance_filled_icons),
                    getString(R.string.appearance_filled_icons_sub),
                    Appearance.filledIcons(ctx), true,
                    on -> applyAppearance(() -> Appearance.setFilledIcons(ctx, on))));
        }

        container.addView(hairline(ctx));
        container.addView(sectionLabel(ctx, getString(R.string.appearance_color)));
        container.addView(swatchRow(ctx, palette));
        // Wallpaper dynamic color is a separate on/off switch, not a palette:
        // when on it overrides the swatches above.
        container.addView(toggleRow(ctx, getString(R.string.appearance_dynamic_color),
                getString(R.string.appearance_dynamic_color_sub),
                Appearance.dynamicColor(ctx), true,
                on -> applyAppearance(() -> {
                    Appearance.setDynamicColor(ctx, on);
                    if (on && Appearance.palette(ctx) == Appearance.Palette.WALLPAPER) {
                        Appearance.setPalette(ctx, Appearance.Palette.ECLIPSE);
                    }
                })));

        container.addView(hairline(ctx));
        container.addView(toggleRow(ctx, getString(R.string.appearance_amoled),
                getString(R.string.appearance_amoled_sub),
                Appearance.amoled(ctx), true,
                on -> applyAppearance(() -> Appearance.setAmoled(ctx, on))));

        container.addView(hairline(ctx));
        container.addView(sectionLabel(ctx, getString(R.string.appearance_interface)));
        container.addView(sliderRow(ctx, getString(R.string.appearance_animation_speed),
                50f, 150f, 10f, Appearance.animationSpeed(ctx), percent ->
                        Appearance.setAnimationSpeed(ctx, percent)));
        container.addView(sliderRow(ctx, getString(R.string.appearance_interface_size),
                85f, 115f, 5f, Appearance.interfaceSize(ctx), percent ->
                        applyAppearance(() -> Appearance.setInterfaceSize(ctx, percent))));

        container.addView(hairline(ctx));
        container.addView(sectionLabel(ctx, getString(R.string.appearance_features_view)));
        boolean grid = ctx.getSharedPreferences(
                io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_UI_PREFS,
                Context.MODE_PRIVATE)
                .getBoolean(io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_GRID, false);
        container.addView(radioRow(ctx, getString(R.string.appearance_view_list),
                getString(R.string.appearance_view_list_sub), !grid,
                () -> applyAppearance(() -> setFeaturesGrid(ctx, false))));
        container.addView(radioRow(ctx, getString(R.string.appearance_view_grid),
                getString(R.string.appearance_view_grid_sub), grid,
                () -> applyAppearance(() -> setFeaturesGrid(ctx, true))));
    }

    private void applyAppearance(Runnable change) {
        change.run();
        // MainActivity (underneath) re-themes itself when it sees RESULT_OK.
        setResult(RESULT_OK);
        recreate();
    }

    private static void setFeaturesGrid(Context ctx, boolean grid) {
        ctx.getSharedPreferences(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_UI_PREFS,
                        Context.MODE_PRIVATE)
                .edit().putBoolean(
                        io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.MENU_GRID, grid)
                .apply();
    }

    /** Miniature of the companion shell, themed with the active palette/style. */
    private View preview(Context ctx, Appearance.Palette palette, Appearance.Style style) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(16));
        bg.setColor(Appearance.color(ctx, R.attr.ieSurfaceHigh));
        if (Appearance.glassOutlinesVisible(ctx)) {
            bg.setStroke(Math.max(1, dp(1) / 2),
                    Appearance.color(ctx, R.attr.ieSeparator));
        }
        box.setBackground(bg);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxLp.setMargins(dp(16), dp(12), dp(16), dp(14));
        box.setLayoutParams(boxLp);

        LinearLayout header = new LinearLayout(ctx);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        View dot = new View(ctx);
        android.graphics.drawable.GradientDrawable dotBg = new android.graphics.drawable.GradientDrawable();
        dotBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dotBg.setColor(Appearance.color(ctx, R.attr.iePrimary));
        dot.setBackground(dotBg);
        header.addView(dot, new LinearLayout.LayoutParams(dp(28), dp(28)));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(ctx);
        name.setTextAppearance(R.style.TextAppearance_IE_Headline);
        name.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurface));
        name.setText(getString(R.string.app_name));
        TextView sub = new TextView(ctx);
        sub.setTextAppearance(R.style.TextAppearance_IE_Footnote);
        sub.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        sub.setText(getString(Appearance.dynamicColor(ctx)
                        ? R.string.appearance_palette_wallpaper : palette.label) + " \u00B7 "
                + getString(style == Appearance.Style.MATERIAL3
                        ? R.string.appearance_style_material : R.string.appearance_style_glass));
        texts.addView(name);
        texts.addView(sub);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(dp(10));
        header.addView(texts, textsLp);

        io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch miniSwitch =
                new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(ctx);
        miniSwitch.setChecked(true);
        // Non-interactive but enabled-looking: disabled Material switches
        // render with washed-out colors that read as broken.
        miniSwitch.setClickable(false);
        miniSwitch.setFocusable(false);
        header.addView(miniSwitch);
        box.addView(header);

        // Mini navigation preview: the four tab icons, first one active.
        LinearLayout navDots = new LinearLayout(ctx);
        navDots.setGravity(Gravity.CENTER);
        navDots.setOrientation(LinearLayout.HORIZONTAL);
        int[] navIcons = {R.drawable.ic_ui_home_fill, R.drawable.ic_ui_features_fill,
                R.drawable.ic_ui_logs_fill, R.drawable.ic_ui_help_fill};
        boolean filled = style == Appearance.Style.MATERIAL3 && Appearance.filledIcons(ctx);
        int[] navIconsOutline = {R.drawable.ic_ui_home, R.drawable.ic_ui_features,
                R.drawable.ic_ui_logs, R.drawable.ic_ui_help};
        for (int i = 0; i < 4; i++) {
            ImageView d = new ImageView(ctx);
            d.setImageResource(filled ? navIcons[i] : navIconsOutline[i]);
            d.setImageTintList(android.content.res.ColorStateList.valueOf(i == 0
                    ? Appearance.color(ctx, R.attr.iePrimary)
                    : Appearance.color(ctx, R.attr.ieOnSurfaceVariant)));
            d.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(20), dp(20));
            if (i > 0) dlp.setMarginStart(dp(28));
            navDots.addView(d, dlp);
        }
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.topMargin = dp(14);
        navDots.setLayoutParams(navLp);
        box.addView(navDots);
        return box;
    }

    private TextView sectionLabel(Context ctx, String text) {
        TextView label = new TextView(ctx);
        label.setTextAppearance(R.style.TextAppearance_IE_Footnote);
        label.setTextColor(Appearance.color(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant));
        label.setText(text.toUpperCase(java.util.Locale.ROOT));
        label.setPadding(dp(20), dp(14), dp(20), dp(4));
        return label;
    }

    private interface BoolChange { void onChange(boolean on); }
    private interface IntChange { void onChange(int percent); }

    private View radioRow(Context ctx, String title, String sub, boolean selected, Runnable onClick) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(20), dp(8), dp(16), dp(8));
        row.setBackgroundResource(resolveResId(ctx, android.R.attr.selectableItemBackground));
        row.setClickable(true);
        row.setFocusable(true);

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
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (Appearance.isMaterial3(ctx)) {
            // Proper Material 3 component: stock radio button, tinted by the theme.
            com.google.android.material.radiobutton.MaterialRadioButton radio =
                    new com.google.android.material.radiobutton.MaterialRadioButton(ctx);
            radio.setChecked(selected);
            radio.setClickable(false);
            radio.setFocusable(false);
            radio.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(radio);
        } else {
            ImageView check = new ImageView(ctx);
            check.setImageResource(R.drawable.ic_ui_check);
            check.setImageTintList(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.iePrimary)));
            check.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
            check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(check, new LinearLayout.LayoutParams(dp(24), dp(24)));
        }
        row.setContentDescription(title + (selected
                ? ", " + getString(R.string.appearance_selected) : ""));
        row.setOnClickListener(v -> {
            if (!selected) onClick.run();
        });
        return row;
    }

    private View swatchRow(Context ctx, Appearance.Palette selected) {
        android.widget.HorizontalScrollView scroller = new android.widget.HorizontalScrollView(ctx);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(12), dp(8), dp(12), dp(10));
        boolean dynamicOn = Appearance.dynamicColor(ctx);
        for (Appearance.Palette palette : Appearance.Palette.values()) {
            // Wallpaper is the separate dynamic-color switch, not a swatch.
            if (palette == Appearance.Palette.WALLPAPER) continue;
            boolean isSelected = palette == selected && !dynamicOn;
            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(4), dp(4), dp(4), dp(4));
            item.setMinimumWidth(dp(64));
            item.setClickable(!dynamicOn);
            item.setFocusable(!dynamicOn);
            item.setAlpha(dynamicOn ? 0.38f : 1f);

            View circle = new View(ctx);
            android.graphics.drawable.GradientDrawable fill = new android.graphics.drawable.GradientDrawable();
            fill.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            fill.setColor(androidx.core.content.ContextCompat.getColor(ctx, palette.swatch));
            fill.setStroke(dp(2), isSelected
                    ? Appearance.color(ctx, R.attr.ieOnSurface)
                    : android.graphics.Color.TRANSPARENT);
            circle.setBackground(fill);
            item.addView(circle, new LinearLayout.LayoutParams(dp(40), dp(40)));

            TextView name = new TextView(ctx);
            name.setTextAppearance(R.style.TextAppearance_IE_Caption2);
            name.setTextColor(Appearance.color(ctx, isSelected
                    ? com.google.android.material.R.attr.colorOnSurface
                    : com.google.android.material.R.attr.colorOnSurfaceVariant));
            name.setText(getString(palette.label));
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nameLp.topMargin = dp(6);
            name.setLayoutParams(nameLp);
            item.addView(name);

            item.setContentDescription(getString(palette.label) + (isSelected
                    ? ", " + getString(R.string.appearance_selected) : ""));
            item.setOnClickListener(v -> {
                if (!dynamicOn && !isSelected) {
                    applyAppearance(() -> Appearance.setPalette(ctx, palette));
                }
            });
            row.addView(item);
        }
        scroller.addView(row);
        return scroller;
    }

    private View toggleRow(Context ctx, String title, String sub, boolean checked,
                           boolean enabled, BoolChange onChange) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(20), dp(8), dp(16), dp(8));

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
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch toggle =
                new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(ctx);
        toggle.setChecked(checked);
        toggle.setEnabled(enabled);
        toggle.setAlpha(enabled ? 1f : 0.38f);
        toggle.setOnCheckedChangeListener((button, isChecked) -> onChange.onChange(isChecked));
        row.addView(toggle);
        return row;
    }

    private View sliderRow(Context ctx, String title, float from, float to, float step,
                           int initial, IntChange onStop) {
        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(20), dp(8), dp(20), dp(10));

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

        com.google.android.material.slider.Slider slider =
                new com.google.android.material.slider.Slider(ctx);
        slider.setValueFrom(from);
        slider.setValueTo(to);
        slider.setStepSize(step);
        slider.setValue(initial);
        slider.setLabelFormatter(v -> Math.round(v) + "%");
        slider.addOnChangeListener((s, v, fromUser) -> {
            if (fromUser) value.setText(Math.round(v) + "%");
        });
        slider.addOnSliderTouchListener(new com.google.android.material.slider.Slider.OnSliderTouchListener() {
            @Override public void onStartTrackingTouch(com.google.android.material.slider.Slider s) { }
            @Override public void onStopTrackingTouch(com.google.android.material.slider.Slider s) {
                onStop.onChange(Math.round(s.getValue()));
            }
        });
        column.addView(slider);
        return column;
    }

    private View hairline(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(Appearance.color(ctx, R.attr.ieSeparator));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(dp(1) / 2f)));
        lp.setMarginStart(dp(20));
        v.setLayoutParams(lp);
        return v;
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

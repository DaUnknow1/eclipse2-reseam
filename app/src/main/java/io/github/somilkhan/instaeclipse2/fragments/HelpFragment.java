package io.github.somilkhan.instaeclipse2.fragments;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.google.android.material.color.MaterialColors;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;
import io.github.somilkhan.instaeclipse2.ui.glass.Motion;
import io.github.somilkhan.instaeclipse2.utils.core.ExportBrand;
import io.github.somilkhan.instaeclipse2.utils.core.RepoLinks;

public class HelpFragment extends Fragment {

    private static final String LSPOSED_URL = "https://github.com/JingMatrix/LSPosed/releases/latest";
    private static final String LSPATCH_URL = "https://github.com/JingMatrix/LSPatch/releases/latest";
    private static final String LSPATCH_GUIDE_URL = "https://t.me/Eclipse2discussion";

    private static final int[] FAQ_STRINGS = {
            R.string.faq_1, R.string.faq_2, R.string.faq_3,
            R.string.faq_4, R.string.faq_5, R.string.faq_6,
            R.string.faq_7, R.string.faq_8, R.string.faq_9
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_help, container, false);

        buildAppearance(view.findViewById(R.id.appearance_container));
        buildFaq(view.findViewById(R.id.faq_container));

        // Troubleshooting: JingMatrix's LSPosed (rooted) / LSPatch (not rooted) + the LSPatch guide.
        view.findViewById(R.id.lsposed_row).setOnClickListener(v -> openUrl(LSPOSED_URL));
        view.findViewById(R.id.lspatch_row).setOnClickListener(v -> openUrl(LSPATCH_URL));
        view.findViewById(R.id.lspatch_guide_button).setOnClickListener(v -> openUrl(LSPATCH_GUIDE_URL));
        for (int id : new int[]{R.id.lsposed_logo, R.id.lspatch_logo}) {
            View logo = view.findViewById(id);
            logo.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(12));
                }
            });
            logo.setClipToOutline(true);
        }

        view.findViewById(R.id.github_button).setOnClickListener(v -> openUrl(RepoLinks.ISSUES_URL));
        view.findViewById(R.id.telegram_button).setOnClickListener(v -> openUrl(RepoLinks.TELEGRAM_URL));
        view.findViewById(R.id.star_button).setOnClickListener(v -> openUrl(RepoLinks.REPO_URL));
        view.findViewById(R.id.update_button).setOnClickListener(v -> startActivity(
                new Intent(requireContext(), io.github.somilkhan.instaeclipse2.utils.update.UpdateManagerActivity.class)));
        view.findViewById(R.id.source_button).setOnClickListener(v -> openUrl(ExportBrand.GITHUB));

        TextView version = view.findViewById(R.id.about_version);
        version.setText(getString(R.string.help_version, readVersionName(requireContext())));

        return view;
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

        container.addView(hairline(ctx));
        container.addView(sectionLabel(ctx, getString(R.string.appearance_color)));
        container.addView(swatchRow(ctx, palette));

        container.addView(hairline(ctx));
        container.addView(toggleRow(ctx, getString(R.string.appearance_glass_outlines),
                getString(R.string.appearance_glass_outlines_sub),
                Appearance.glassOutlines(ctx), !material,
                on -> applyAppearance(() -> Appearance.setGlassOutlines(ctx, on))));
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
        requireActivity().recreate();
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
        sub.setText(getString(palette.label) + " \u00B7 "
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
        miniSwitch.setEnabled(false);
        header.addView(miniSwitch);
        box.addView(header);

        LinearLayout navDots = new LinearLayout(ctx);
        navDots.setGravity(Gravity.CENTER);
        navDots.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            View d = new View(ctx);
            android.graphics.drawable.GradientDrawable db = new android.graphics.drawable.GradientDrawable();
            db.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            db.setColor(i == 0
                    ? Appearance.color(ctx, R.attr.iePrimary)
                    : Appearance.color(ctx, R.attr.ieOnSurfaceVariant));
            d.setBackground(db);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
            if (i > 0) dlp.setMarginStart(dp(22));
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

        ImageView check = new ImageView(ctx);
        check.setImageResource(R.drawable.ic_ui_check);
        check.setImageTintList(ColorStateList.valueOf(
                Appearance.color(ctx, R.attr.iePrimary)));
        check.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(check, new LinearLayout.LayoutParams(dp(24), dp(24)));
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
        for (Appearance.Palette palette : Appearance.Palette.values()) {
            boolean isSelected = palette == selected;
            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(4), dp(4), dp(4), dp(4));
            item.setMinimumWidth(dp(64));
            item.setClickable(true);
            item.setFocusable(true);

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
                if (!isSelected) {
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

    // ---- FAQ ------------------------------------------------------------------------------

    private void buildFaq(LinearLayout container) {
        Context ctx = container.getContext();
        for (int i = 0; i < FAQ_STRINGS.length; i++) {
            if (i > 0) container.addView(hairline(ctx));
            CharSequence[] qa = splitFaq(getText(FAQ_STRINGS[i]));
            container.addView(faqRow(container, qa[0], qa[1]));
        }
    }

    private View faqRow(LinearLayout parentCard, CharSequence question, CharSequence answer) {
        Context ctx = parentCard.getContext();
        int pad = dp(16);
        int gutter = dp(20);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(52));
        header.setPadding(gutter, pad, dp(12), pad);
        header.setBackgroundResource(resolveResId(ctx, android.R.attr.selectableItemBackground));
        header.setClickable(true);
        header.setFocusable(true);

        TextView q = new TextView(ctx);
        q.setTextAppearance(R.style.TextAppearance_IE_Headline);
        q.setTextColor(MaterialColors.getColor(parentCard, com.google.android.material.R.attr.colorOnSurface));
        q.setText(question.toString());
        header.addView(q, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView chevron = new ImageView(ctx);
        chevron.setImageResource(R.drawable.ic_ui_expand_more);
        chevron.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(parentCard,
                com.google.android.material.R.attr.colorOnSurfaceVariant)));
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(dp(24), dp(24));
        chevronLp.setMarginStart(dp(12));
        header.addView(chevron, chevronLp);

        TextView a = new TextView(ctx);
        a.setTextAppearance(R.style.TextAppearance_IE_Subhead);
        a.setTextColor(MaterialColors.getColor(parentCard, com.google.android.material.R.attr.colorOnSurfaceVariant));
        a.setLineSpacing(0f, 1.15f);
        a.setText(answer);
        a.setPadding(gutter, 0, gutter, pad);
        a.setVisibility(View.GONE);

        row.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(a, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        boolean hasAnswer = answer.length() > 0;
        if (!hasAnswer) chevron.setVisibility(View.INVISIBLE);
        header.setContentDescription(question + ". " + getString(R.string.help_faq_expand));

        header.setOnClickListener(v -> {
            if (!hasAnswer) return;
            boolean expand = a.getVisibility() != View.VISIBLE;
            // Animate the whole card so rows below slide smoothly.
            ViewGroup root = (ViewGroup) parentCard.getParent().getParent();
            TransitionManager.beginDelayedTransition(root != null ? root : parentCard,
                    new AutoTransition().setDuration(Motion.scaledDuration(220)));
            a.setVisibility(expand ? View.VISIBLE : View.GONE);
            chevron.animate().rotation(expand ? 180f : 0f)
                    .setDuration(Motion.scaledDuration(220)).start();
            header.setContentDescription(question + ". " + getString(
                    expand ? R.string.help_faq_collapse : R.string.help_faq_expand));
        });
        return row;
    }

    /**
     * FAQ strings bundle question + answer ("<b>1. Q?</b>\n- A"). Locales vary: some use
     * &lt;br/&gt; in CDATA, some have no separator at all. Split robustly; fall back to the
     * whole text as the question.
     */
    static CharSequence[] splitFaq(CharSequence raw) {
        String text = raw.toString();
        if (text.contains("<")) {
            text = Html.fromHtml(text.replace("\n", "<br/>"), Html.FROM_HTML_MODE_LEGACY).toString();
        }
        text = text.trim();
        int cut = text.indexOf('\n');
        int answerStart = cut + 1;
        if (cut < 0) {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '?' || c == '؟' || c == '？') {
                    cut = i + 1;
                    answerStart = cut;
                    break;
                }
            }
        }
        if (cut <= 0 || cut >= text.length()) return new CharSequence[]{text, ""};
        String q = text.substring(0, cut).trim();
        String a = text.substring(answerStart).trim();
        if (a.startsWith("-")) a = a.substring(1).trim();
        return new CharSequence[]{q, a};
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

    // ---- helpers --------------------------------------------------------------------------

    /** Opens in the user's browser/app; with no handler, copies the link and says so. */
    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException e) {
            Context ctx = requireContext();
            android.content.ClipboardManager cm = (android.content.ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("Eclipse 2", url));
            android.widget.Toast.makeText(ctx, getString(R.string.community_no_browser), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private static String readVersionName(Context ctx) {
        try {
            PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return info.versionName != null ? info.versionName : "?";
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    private static int resolveResId(Context ctx, @AttrRes int attr) {
        TypedValue tv = new TypedValue();
        ctx.getTheme().resolveAttribute(attr, tv, true);
        return tv.resourceId;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

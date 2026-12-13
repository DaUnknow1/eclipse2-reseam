package io.github.somilkhan.instaeclipse2.fragments;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;
import io.github.somilkhan.instaeclipse2.ui.glass.Motion;
import io.github.somilkhan.instaeclipse2.utils.core.ExportBrand;
import io.github.somilkhan.instaeclipse2.utils.core.RepoLinks;

public class HelpFragment extends Fragment {

    private ObjectAnimator aboutBlobAnimator;
    private View aboutBlobView;

    private static final String LSPOSED_URL = "https://github.com/JingMatrix/LSPosed/releases/latest";
    private static final String LSPATCH_GUIDE_URL = "https://t.me/Eclipse2discussion";

    // Appearance is its own page; returning with a change re-themes MainActivity.
    private final androidx.activity.result.ActivityResultLauncher<Intent> appearanceLauncher =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == android.app.Activity.RESULT_OK && isAdded()) {
                            requireActivity().recreate();
                        }
                    });

    private static final int[] FAQ_STRINGS = {
            R.string.faq_1, R.string.faq_2, R.string.faq_3,
            R.string.faq_4, R.string.faq_5, R.string.faq_6,
            R.string.faq_7, R.string.faq_8, R.string.faq_9, R.string.faq_10
    };

    private static final String STATE_FAQ_EXPANDED = "faq_expanded";
    /** Which FAQ answers are open; saved across rotation like FeaturesFragment's staged toggles. */
    private boolean[] expandedFaq = new boolean[FAQ_STRINGS.length];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_help, container, false);

        if (savedInstanceState != null) {
            boolean[] restored = savedInstanceState.getBooleanArray(STATE_FAQ_EXPANDED);
            if (restored != null) {
                expandedFaq = new boolean[FAQ_STRINGS.length];
                System.arraycopy(restored, 0, expandedFaq, 0,
                        Math.min(restored.length, expandedFaq.length));
            }
        }
        buildFaq(view.findViewById(R.id.faq_container));

        view.findViewById(R.id.appearance_row).setOnClickListener(v ->
                appearanceLauncher.launch(new Intent(requireContext(),
                        io.github.somilkhan.instaeclipse2.ui.glass.AppearanceActivity.class)));
        // Monochrome Glass: the Appearance-row palette glyph is ink, not the
        // coral XML tint; Material keeps the XML tint.
        if (!Appearance.isMaterial3(requireContext())) {
            View appearanceIcon = view.findViewById(R.id.appearance_row_icon);
            if (appearanceIcon instanceof ImageView) {
                ((ImageView) appearanceIcon).setImageTintList(ColorStateList.valueOf(
                        Appearance.color(requireContext(), R.attr.ieOnSurface)));
            }
        }
        TextView appearanceEntrySub = view.findViewById(R.id.appearance_entry_sub);
        appearanceEntrySub.setText(getString(Appearance.dynamicColor(requireContext())
                        ? R.string.appearance_palette_wallpaper
                        : Appearance.palette(requireContext()).label)
                + " \u00B7 " + getString(
                        Appearance.style(requireContext()) == Appearance.Style.MATERIAL3
                                ? R.string.appearance_style_material
                                : R.string.appearance_style_glass));

        // Troubleshooting: JingMatrix's LSPosed (rooted) / the in-app non-root patcher.
        view.findViewById(R.id.lsposed_row).setOnClickListener(v -> openUrl(LSPOSED_URL));
        view.findViewById(R.id.lspatch_row).setOnClickListener(v ->
                startActivity(new Intent(requireContext(),
                        io.github.somilkhan.instaeclipse2.utils.patcher.PatcherActivity.class)));
        view.findViewById(R.id.lspatch_guide_button).setOnClickListener(v -> openUrl(LSPATCH_GUIDE_URL));

        // Community buttons keep their text; only the icon becomes a blob badge.
        applyBlobBadgeIcon((MaterialButton) view.findViewById(R.id.github_button), R.drawable.ic_github_logo);
        applyBlobBadgeIcon((MaterialButton) view.findViewById(R.id.star_button), R.drawable.ic_ui_star);
        applyBlobBadgeIcon((MaterialButton) view.findViewById(R.id.telegram_button), R.drawable.ic_telegram_logo);
        styleHelpTiles(view);
        if (!Appearance.isMaterial3(requireContext())) {
            // Glass group cards: 26dp radius (prototype .group).
            float radius = getResources().getDimension(R.dimen.glass_group_radius);
            for (int id : new int[]{R.id.faq_card, R.id.module_not_working_card,
                    R.id.get_help_card, R.id.community_card, R.id.about_card}) {
                View card = view.findViewById(id);
                if (card instanceof com.google.android.material.card.MaterialCardView) {
                    ((com.google.android.material.card.MaterialCardView) card).setRadius(radius);
                }
            }
        }
        startAboutBlobRotation(view);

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

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBooleanArray(STATE_FAQ_EXPANDED, expandedFaq);
    }

    @Override
    public void onDestroyView() {
        stopAboutBlobRotation();
        aboutBlobView = null;
        super.onDestroyView();
    }

    /** Tabs stay STARTED while hidden (no onPause): stop/restart the blob rotation here. */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) {
            stopAboutBlobRotation();
        } else if (aboutBlobView != null) {
            startAboutBlobRotation(aboutBlobView);
        }
    }

    private void stopAboutBlobRotation() {
        if (aboutBlobAnimator != null) {
            aboutBlobAnimator.cancel();
            aboutBlobAnimator = null;
        }
        if (aboutBlobView != null) aboutBlobView.setRotation(0f);
    }

    @Override
    public void onPause() {
        super.onPause();
        // No point rotating behind the app switcher or another screen.
        stopAboutBlobRotation();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden() && aboutBlobView != null) startAboutBlobRotation(aboutBlobView);
    }

    // ---- Blob badges / rotation -----------------------------------------------------------

    /**
     * Community buttons keep their glyph icons at the larger repo size.
     * (A layered blob+glyph drawable here would be multiplied by the button
     * style's icon tint, which has no programmatic clear in Material 1.12,
     * so the blob badge look is reserved for layout tiles who don't fight it.)
     */
    private void applyBlobBadgeIcon(MaterialButton button, @DrawableRes int glyphRes) {
        if (button == null) return;
        button.setIconResource(glyphRes);
        button.setIconSize(dp(22));
        if (!Appearance.isMaterial3(requireContext())) {
            // Glass community buttons: translucent fill + hairline rim.
            button.setBackgroundTintList(ColorStateList.valueOf(
                    Appearance.color(requireContext(), R.attr.ieGlassFillRaised)));
            button.setStrokeColor(ColorStateList.valueOf(
                    Appearance.color(requireContext(), R.attr.ieSeparator)));
            button.setTextColor(Appearance.color(requireContext(),
                    com.google.android.material.R.attr.colorOnSurface));
        }
    }

    /** LSPosed/LSPatch blob tiles differ by style: glass fill vs tonal container. */
    private void styleHelpTiles(View root) {
        android.content.Context ctx = requireContext();
        int tint = Appearance.color(ctx, Appearance.isMaterial3(ctx)
                ? com.google.android.material.R.attr.colorPrimaryContainer
                : R.attr.ieGlassFillRaised);
        for (int rowId : new int[]{R.id.lsposed_row, R.id.lspatch_row}) {
            View row = root.findViewById(rowId);
            if (row instanceof android.view.ViewGroup) {
                View tile = ((android.view.ViewGroup) row).getChildAt(0);
                if (tile != null) {
                    tile.setBackgroundTintList(ColorStateList.valueOf(tint));
                }
            }
        }
    }

    /** About-card blob slowly rotates behind the (still) app icon, like Home's launch blob. */
    private void startAboutBlobRotation(View root) {
        View blob = root.findViewById(R.id.about_blob);
        if (blob == null || aboutBlobAnimator != null || isHidden()) return;
        aboutBlobView = blob;
        if (!Appearance.screenAnimations(requireContext()) || Motion.reduceMotion()) return;
        blob.setRotation(0f);
        aboutBlobAnimator = ObjectAnimator.ofFloat(blob, View.ROTATION, 0f, 360f);
        aboutBlobAnimator.setDuration(Motion.scaledDuration(14000));
        aboutBlobAnimator.setRepeatCount(ValueAnimator.INFINITE);
        aboutBlobAnimator.setRepeatMode(ValueAnimator.RESTART);
        aboutBlobAnimator.setInterpolator(new LinearInterpolator());
        aboutBlobAnimator.start();
    }

    // ---- FAQ ------------------------------------------------------------------------------

    private void buildFaq(LinearLayout container) {
        Context ctx = container.getContext();
        for (int i = 0; i < FAQ_STRINGS.length; i++) {
            if (i > 0) container.addView(hairline(ctx));
            CharSequence[] qa = splitFaq(getText(FAQ_STRINGS[i]));
            container.addView(faqRow(container, qa[0], qa[1], i));
        }
    }

    private View faqRow(LinearLayout parentCard, CharSequence question, CharSequence answer, int index) {
        Context ctx = parentCard.getContext();
        boolean glassFaq = !Appearance.isMaterial3(ctx);
        // Prototype .faq-q: 17px 18px padding; .faq-a p: 0 18px 18px.
        int pad = glassFaq ? dp(17) : dp(16);
        int gutter = glassFaq ? dp(18) : dp(20);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(52));
        header.setPaddingRelative(gutter, pad, glassFaq ? dp(18) : dp(12), pad);
        header.setBackgroundResource(resolveResId(ctx, android.R.attr.selectableItemBackground));
        header.setClickable(true);
        header.setFocusable(true);

        TextView q = new TextView(ctx);
        q.setTextAppearance(R.style.TextAppearance_IE_Headline);
        if (glassFaq) {
            // Prototype .faq-q: 16px/600/-.01em (Headline is 15.5sp/500).
            q.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.glass_faq_question_text_size));
            q.setTypeface(io.github.somilkhan.instaeclipse2.ui.glass.Fonts.inter(ctx, 600));
            q.setLetterSpacing(-0.01f);
        }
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
        if (glassFaq) {
            // Prototype .faq-a p: 15px, 1.55 line height (Subhead is 12.5sp/1.15).
            a.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.glass_faq_answer_text_size));
            a.setLineSpacing(0f, 1.55f);
        } else {
            a.setLineSpacing(0f, 1.15f);
        }
        a.setTextColor(MaterialColors.getColor(parentCard, com.google.android.material.R.attr.colorOnSurfaceVariant));
        a.setText(answer);
        a.setPaddingRelative(gutter, 0, gutter, pad);
        a.setVisibility(View.GONE);

        row.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(a, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        boolean hasAnswer = answer.length() > 0;
        if (!hasAnswer) {
            // Nothing to expand: the row must not act or announce like a control.
            chevron.setVisibility(View.INVISIBLE);
            header.setContentDescription(question);
        } else {
            header.setContentDescription(question + ". " + getString(
                    expandedFaq[index] ? R.string.help_faq_collapse : R.string.help_faq_expand));
            if (expandedFaq[index]) {
                a.setVisibility(View.VISIBLE);
                chevron.setRotation(glassFaq ? 90f : 180f);
            }
        }

        header.setOnClickListener(v -> {
            if (!hasAnswer) return;
            boolean expand = a.getVisibility() != View.VISIBLE;
            expandedFaq[index] = expand;
            boolean animated = Appearance.screenAnimations(requireContext()) && !Motion.reduceMotion();
            if (animated) {
                // Animate the whole card so rows below slide smoothly.
                // Prototype .faq-a: grid-template-rows .45s var(--spring) in
                // Glass; Material keeps its 200ms EMPHASIZED.
                ViewGroup root = (ViewGroup) parentCard.getParent().getParent();
                TransitionManager.beginDelayedTransition(root != null ? root : parentCard,
                        new AutoTransition().setDuration(Motion.scaledDuration(glassFaq ? 450 : 200))
                                .setInterpolator(glassFaq ? Motion.POWER3_OUT : Motion.EMPHASIZED));
            }
            a.setVisibility(expand ? View.VISIBLE : View.GONE);
            // Glass chevron: 90deg (not 180deg), 400ms; prototype .faq-q .chev
            // is transform .4s var(--spring), so POWER3_OUT per the token map.
            // Material keeps 180deg / 200ms EMPHASIZED. Any prior chevron
            // animation is cancelled first and the rotation is reset to the
            // exact target on end/cancel.
            float targetRotation = expand ? (glassFaq ? 90f : 180f) : 0f;
            chevron.animate().cancel();
            if (animated) {
                chevron.animate().rotation(targetRotation)
                        .setInterpolator(glassFaq ? Motion.POWER3_OUT : Motion.EMPHASIZED)
                        .setDuration(Motion.scaledDuration(glassFaq ? 400 : 200))
                        .withEndAction(() -> chevron.setRotation(targetRotation)).start();
            } else {
                chevron.setRotation(targetRotation);
            }
            header.setContentDescription(question + ". " + getString(
                    expand ? R.string.help_faq_collapse : R.string.help_faq_expand));
        });
        if (!hasAnswer) {
            // After setOnClickListener (which forces clickable on): a row with
            // no answer is plain text, not a control.
            header.setClickable(false);
            header.setFocusable(false);
        }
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

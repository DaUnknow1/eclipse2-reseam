package io.github.somilkhan.instaeclipse2.ui.glass;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.UnderlineSpan;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Glass-only KPI panel (v4): ONE wide rectangle, FULL width, two tiles in
 * ONE row, split by a vertical hairline. Replaces the four square
 * GlassKpiCard plates — the user crossed out the Ghost Mode and Downloader
 * quadrants, so the panel holds only the first two items of each segment's
 * binding (Overview: Features enabled | Instagram version; Ghost: Hide DM
 * seen | Hide typing; Media: Downloader | Posts).
 *
 * <p>Height is WRAP_CONTENT only — label + number + (delta chip) + link
 * line and nothing more, so the box fits its texts. The two tiles stretch
 * to the taller tile (tile height MATCH_PARENT inside the WRAP_CONTENT
 * panel). Flat: a single diagonal gradient across the WHOLE panel, black
 * top-left ({@code ieOnSurface}) to greyish bottom-right
 * ({@code ieSurfaceContainer}), no specular / sheen / blur.
 *
 * <p>Contrast-aware text: the left tile sits on the {@code ieOnSurface}
 * end, so its value/link are {@code ieSurface} and its label is
 * {@code ieSurface} at 70% alpha; the right tile sits on the
 * {@code ieSurfaceContainer} end, so its value is {@code ieOnSurface} and
 * its label/link are {@code ieOnSurfaceVariant}. Both gradient endpoints
 * are palette slots that flip per theme, so this holds in light and dark.
 * Delta chips are monochrome grey with a 1px {@code ieSeparator} stroke so
 * they read on either end.
 *
 * <p>Styling follows GlassKpiCard (label 13.5sp/500 with the info glyph,
 * number 28sp/700 with -0.03 letter spacing and tabular figures, delta pill
 * 12sp capsule with a direction marker, underlined link 14.5sp with a
 * hairline above it); the value auto-fit for the Instagram version is kept
 * here too. Compact: 12dp top / 10dp bottom padding, tight gaps, so the
 * WRAP_CONTENT panel hugs its texts with no empty space below.
 */
public class GlassKpiPanel extends LinearLayout {

    public enum DeltaKind { UP, DOWN, WARN, NONE }

    /** One tile's content. {@code autoFitValue} shrinks the value down to
     * {@code glass_kpi_version_min_text_size} so a full Instagram version
     * fits on one line; plain values use the fixed 32sp size. */
    public static final class Tile {
        public final CharSequence label;
        public final CharSequence value;
        public final boolean autoFitValue;
        public final CharSequence delta;
        public final DeltaKind deltaKind;
        public final CharSequence link;
        public final OnClickListener linkClick;

        public Tile(@Nullable CharSequence label, @Nullable CharSequence value,
                    boolean autoFitValue, @Nullable CharSequence delta,
                    @NonNull DeltaKind deltaKind, @Nullable CharSequence link,
                    @Nullable OnClickListener linkClick) {
            this.label = label;
            this.value = value;
            this.autoFitValue = autoFitValue;
            this.delta = delta;
            this.deltaKind = deltaKind;
            this.link = link;
            this.linkClick = linkClick;
        }
    }

    private final TileView leftTile;
    private final TileView rightTile;
    private AnimatorSet swapAnimator;

    public GlassKpiPanel(@NonNull Context context) {
        this(context, null);
    }

    public GlassKpiPanel(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        // Diagonal gradient across the whole panel (flat — no sheen/blur).
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Appearance.color(context, R.attr.ieOnSurface),
                        Appearance.color(context, R.attr.ieSurfaceContainer)});
        bg.setCornerRadius(getResources().getDimension(R.dimen.glass_card_radius));
        bg.setStroke(Math.max(1, Math.round(getResources().getDisplayMetrics().density / 2f)),
                Appearance.color(context, R.attr.ieSeparator));
        setBackground(bg);
        setClipToOutline(true);

        leftTile = new TileView(context, true);
        rightTile = new TileView(context, false);
        LayoutParams tileLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        addView(leftTile.root, tileLp);
        View divider = new View(context);
        divider.setBackgroundColor(Appearance.color(context, R.attr.ieSeparator));
        LayoutParams dividerLp = new LayoutParams(
                Math.max(1, Math.round(getResources().getDisplayMetrics().density / 2f)),
                ViewGroup.LayoutParams.MATCH_PARENT);
        addView(divider, dividerLp);
        addView(rightTile.root, tileLp);
    }

    /** Rebinds both tiles; plays the segment-switch entrance when asked. */
    public void bind(@Nullable Tile left, @Nullable Tile right, boolean animate) {
        leftTile.bind(left);
        rightTile.bind(right);
        if (animate) playSwapAnimation();
    }

    /**
     * Segment-switch entrance (prototype {@code kpiIn}): alpha 0->1,
     * translationY 14dp->0, scale .98->1, 500ms EMPHASIZED, on the whole
     * panel at once (no stagger for two tiles). No-op when screen animations
     * are off / reduced motion. Cancels any prior swap animation and resets
     * the final state.
     */
    public void playSwapAnimation() {
        if (swapAnimator != null) {
            swapAnimator.cancel();
            swapAnimator = null;
        }
        if (!Appearance.screenAnimations(getContext()) || Motion.reduceMotion()) {
            setAlpha(1f);
            setTranslationY(0f);
            setScaleX(1f);
            setScaleY(1f);
            return;
        }
        float dy = getResources().getDimension(R.dimen.glass_kpi_entrance_offset);
        setAlpha(0f);
        setTranslationY(dy);
        setScaleX(0.98f);
        setScaleY(0.98f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(this, View.ALPHA, 0f, 1f);
        ObjectAnimator ty = ObjectAnimator.ofFloat(this, View.TRANSLATION_Y, dy, 0f);
        ObjectAnimator sx = ObjectAnimator.ofFloat(this, View.SCALE_X, 0.98f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(this, View.SCALE_Y, 0.98f, 1f);
        swapAnimator = new AnimatorSet();
        swapAnimator.playTogether(alpha, ty, sx, sy);
        swapAnimator.setInterpolator(Motion.EMPHASIZED);
        swapAnimator.setDuration(Motion.scaledDuration(500));
        swapAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                setAlpha(1f);
                setTranslationY(0f);
                setScaleX(1f);
                setScaleY(1f);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                setAlpha(1f);
                setTranslationY(0f);
                setScaleX(1f);
                setScaleY(1f);
            }
        });
        swapAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (swapAnimator != null) {
            swapAnimator.cancel();
            swapAnimator = null;
        }
        setAlpha(1f);
        setTranslationY(0f);
        setScaleX(1f);
        setScaleY(1f);
        super.onDetachedFromWindow();
    }

    /** One tile: label + value + delta chip + link, with the colours for its
     * end of the gradient (left = dark end, right = light end). */
    private static final class TileView {
        private final LinearLayout root;
        private final TextView labelView;
        private final TextView numView;
        private final TextView deltaView;
        private final TextView linkView;
        private final View hairline;
        private final GradientDrawable deltaBg = new GradientDrawable();
        private final int numTextSizePx;
        private final int mutedColor;
        private final int textColor;

        private TileView(@NonNull Context context, boolean leftSide) {
            root = new LinearLayout(context);
            labelView = new TextView(context);
            numView = new TextView(context);
            deltaView = new TextView(context);
            linkView = new TextView(context);
            hairline = new View(context);
            root.setOrientation(LinearLayout.VERTICAL);
            int padH = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_gap) * 2;
            int padTop = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_padding_top);
            int padBottom = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_padding_bottom);
            root.setPadding(padH, padTop, padH, padBottom);
            numTextSizePx = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_num_text_size);

            // Contrast-aware colours for this end of the gradient.
            int separator = Appearance.color(context, R.attr.ieSeparator);
            int chipFill;
            int chipFg;
            if (leftSide) {
                textColor = Appearance.color(context, R.attr.ieSurface);
                mutedColor = ColorUtils.setAlphaComponent(textColor, Math.round(255 * 0.7f));
                chipFill = Appearance.color(context, R.attr.ieSurfaceContainer);
                chipFg = Appearance.color(context, R.attr.ieSurface);
            } else {
                textColor = Appearance.color(context, R.attr.ieOnSurface);
                mutedColor = Appearance.color(context, R.attr.ieOnSurfaceVariant);
                chipFill = Appearance.color(context, R.attr.ieSurface);
                chipFg = Appearance.color(context, R.attr.ieOnSurface);
            }
            deltaBg.setColor(chipFill);
            deltaBg.setStroke(Math.max(1, Math.round(context.getResources().getDisplayMetrics().density / 2f)),
                    separator);
            deltaBg.setCornerRadius(Float.MAX_VALUE);

            labelView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.glass_kpi_panel_label_text_size));
            labelView.setTypeface(Fonts.inter(context, 500));
            labelView.setSingleLine(true);
            labelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            labelView.setTextColor(mutedColor);
            android.graphics.drawable.Drawable info =
                    ContextCompat.getDrawable(context, R.drawable.ic_ui_info_outline);
            if (info != null) {
                info = info.mutate();
                int iconSize = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_label_icon_size);
                info.setBounds(0, 0, iconSize, iconSize);
                DrawableCompat.setTint(info, mutedColor);
                info.setAlpha(Math.round(255 * 0.75f));
                labelView.setCompoundDrawables(null, null, info, null);
                labelView.setCompoundDrawablePadding(
                        context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_label_icon_gap));
            }
            root.addView(labelView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            numView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.glass_kpi_panel_num_text_size));
            numView.setTypeface(Fonts.inter(context, 700));
            numView.setLetterSpacing(-0.03f);
            numView.setFontFeatureSettings("tnum");
            numView.setSingleLine(true);
            numView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            numView.setTextColor(textColor);
            LinearLayout.LayoutParams numLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            numLp.topMargin = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_num_margin_top);
            root.addView(numView, numLp);

            deltaView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.glass_kpi_panel_delta_text_size));
            deltaView.setTypeface(Fonts.inter(context, 600));
            deltaView.setFontFeatureSettings("tnum");
            deltaView.setSingleLine(true);
            deltaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            deltaView.setBackground(deltaBg);
            deltaView.setTextColor(chipFg);
            int deltaPadH = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_delta_padding_horizontal);
            int deltaPadV = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_delta_padding_vertical);
            deltaView.setPadding(deltaPadH, deltaPadV, deltaPadH, deltaPadV);
            deltaView.setVisibility(View.GONE);
            LinearLayout.LayoutParams deltaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            deltaLp.topMargin = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_delta_margin_top);
            root.addView(deltaView, deltaLp);

            hairline.setVisibility(View.GONE);
            hairline.setBackgroundColor(separator);
            LinearLayout.LayoutParams hairLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.max(1, Math.round(context.getResources().getDisplayMetrics().density / 2f)));
            hairLp.topMargin = 0;
            root.addView(hairline, hairLp);

            linkView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    context.getResources().getDimension(R.dimen.glass_kpi_panel_link_text_size));
            linkView.setTypeface(Fonts.inter(context, 500));
            linkView.setSingleLine(true);
            linkView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            linkView.setTextColor(mutedColor);
            linkView.setVisibility(View.GONE);
            LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            linkLp.topMargin = context.getResources().getDimensionPixelSize(R.dimen.glass_kpi_panel_link_margin_top);
            root.addView(linkView, linkLp);

            GlassPress.attach(root, GlassPress.SCALE_KPI);
        }

        private void bind(@Nullable Tile tile) {
            if (tile == null) {
                root.setVisibility(View.INVISIBLE);
                return;
            }
            root.setVisibility(View.VISIBLE);
            labelView.setText(tile.label);
            if (tile.autoFitValue) {
                int minPx = root.getResources().getDimensionPixelSize(R.dimen.glass_kpi_version_min_text_size);
                numView.setAutoSizeTextTypeUniformWithConfiguration(
                        minPx, numTextSizePx, 1, TypedValue.COMPLEX_UNIT_PX);
            } else {
                numView.setAutoSizeTextTypeWithDefaults(
                        android.widget.TextView.AUTO_SIZE_TEXT_TYPE_NONE);
                numView.setTextSize(TypedValue.COMPLEX_UNIT_PX, numTextSizePx);
            }
            numView.setText(tile.value);
            if (tile.delta == null || tile.delta.length() == 0 || tile.deltaKind == DeltaKind.NONE) {
                deltaView.setVisibility(View.GONE);
            } else {
                String marker;
                switch (tile.deltaKind) {
                    case DOWN: marker = "\u2193 "; break;
                    case WARN: marker = "\u25CF "; break;
                    case UP:
                    default: marker = "\u2191 "; break;
                }
                deltaView.setText(marker + tile.delta);
                // Semantic delta tint (ok/warn/error) on the monochrome chip.
                int semanticAttr;
                switch (tile.deltaKind) {
                    case DOWN: semanticAttr = R.attr.ieError; break;
                    case WARN: semanticAttr = R.attr.ieWarn; break;
                    case UP:
                    default: semanticAttr = R.attr.ieOk; break;
                }
                deltaView.setTextColor(Appearance.color(root.getContext(), semanticAttr));
                deltaView.setVisibility(View.VISIBLE);
            }
            if (tile.link == null || tile.link.length() == 0 || tile.linkClick == null) {
                linkView.setVisibility(View.GONE);
                hairline.setVisibility(View.GONE);
                linkView.setOnClickListener(null);
                root.setOnClickListener(null);
                root.setClickable(false);
            } else {
                SpannableString span = new SpannableString(tile.link);
                span.setSpan(new UnderlineSpan(), 0, span.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                linkView.setText(span);
                linkView.setVisibility(View.VISIBLE);
                hairline.setVisibility(View.VISIBLE);
                root.setOnClickListener(tile.linkClick);
                linkView.setOnClickListener(tile.linkClick);
                root.setClickable(true);
            }
            CharSequence label = tile.label == null ? "" : tile.label;
            CharSequence value = tile.value == null ? "" : tile.value;
            root.setContentDescription(label + " " + value);
        }
    }
}

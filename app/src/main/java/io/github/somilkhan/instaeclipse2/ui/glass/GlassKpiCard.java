package io.github.somilkhan.instaeclipse2.ui.glass;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.UnderlineSpan;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Glass-only KPI card (prototype {@code .kpi}): 28dp radius, 196dp min height,
 * label 14.5sp/500, number 40sp/700 with -0.03 letter spacing, delta pill
 * 13sp capsule, dashed link 15.5sp underlined. Variants map the prototype's
 * card fills to palette slots: BLACK {@code ieOnSurface}, WHITE
 * {@code ieSurface}, GREY {@code ieSurfaceContainer}, GREY2
 * {@code ieSurfaceLow} (the prototype inverts black/white between light and
 * dark; here the palette slots already flip, so no new attr is needed).
 *
 * <p>The dashed rule under the link is rendered as a solid 1px hairline plus
 * an underline span (platform deviation: a dashed {@link GradientDrawable}
 * cannot resolve a theme attr, and a custom dashed Paint view adds a view
 * per card for a 1px rule).</p>
 */
public class GlassKpiCard extends GlassCardView {

    public enum Variant { BLACK, WHITE, GREY, GREY2 }
    public enum DeltaKind { UP, DOWN, WARN, NONE }

    private final TextView labelView = new TextView(getContext());
    private final TextView numView = new TextView(getContext());
    private final TextView deltaView = new TextView(getContext());
    private final TextView linkView = new TextView(getContext());
    private final View hairline = new View(getContext());
    private final GradientDrawable deltaBg = new GradientDrawable();

    private Variant variant = Variant.WHITE;
    private int mutedColor;
    private AnimatorSet swapAnimator;

    public GlassKpiCard(@NonNull Context context) {
        this(context, null);
    }

    public GlassKpiCard(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Context ctx = context;
        setRadius(getResources().getDimension(R.dimen.glass_card_radius));
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.glass_kpi_min_height));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        int padH = getResources().getDimensionPixelSize(R.dimen.glass_kpi_gap) * 2;
        int padTop = getResources().getDimensionPixelSize(R.dimen.glass_kpi_padding_top);
        int padBottom = getResources().getDimensionPixelSize(R.dimen.glass_kpi_padding_bottom);
        col.setPadding(padH, padTop, padH, padBottom);
        addView(col, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        labelView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.glass_kpi_label_text_size));
        labelView.setTypeface(Fonts.inter(ctx, 500));
        labelView.setSingleLine(true);
        labelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(labelView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        numView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.glass_kpi_num_text_size));
        numView.setTypeface(Fonts.inter(ctx, 700));
        numView.setLetterSpacing(-0.03f);
        numView.setSingleLine(true);
        numView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams numLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        numLp.topMargin = getResources().getDimensionPixelSize(R.dimen.glass_kpi_num_margin_top);
        col.addView(numView, numLp);

        deltaView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.glass_kpi_delta_text_size));
        deltaView.setTypeface(Fonts.inter(ctx, 600));
        deltaView.setSingleLine(true);
        deltaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        deltaView.setBackground(deltaBg);
        deltaBg.setCornerRadius(Float.MAX_VALUE);
        int deltaPadH = getResources().getDimensionPixelSize(R.dimen.glass_kpi_delta_padding_horizontal);
        int deltaPadV = getResources().getDimensionPixelSize(R.dimen.glass_kpi_delta_padding_vertical);
        deltaView.setPadding(deltaPadH, deltaPadV, deltaPadH, deltaPadV);
        deltaView.setVisibility(View.GONE);
        LinearLayout.LayoutParams deltaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        deltaLp.topMargin = getResources().getDimensionPixelSize(R.dimen.glass_kpi_delta_margin_top);
        col.addView(deltaView, deltaLp);

        // Link sits at the bottom; a spacer pushes it down when the card is tall.
        View spacer = new View(ctx);
        LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        col.addView(spacer, spacerLp);

        hairline.setVisibility(View.GONE);
        LinearLayout.LayoutParams hairLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(1, Math.round(getResources().getDisplayMetrics().density / 2f)));
        hairLp.topMargin = getResources().getDimensionPixelSize(R.dimen.glass_kpi_link_margin_top);
        col.addView(hairline, hairLp);

        linkView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.glass_kpi_link_text_size));
        linkView.setTypeface(Fonts.inter(ctx, 500));
        linkView.setSingleLine(true);
        linkView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        linkView.setVisibility(View.GONE);
        LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        linkLp.topMargin = getResources().getDimensionPixelSize(R.dimen.glass_kpi_link_margin_top);
        col.addView(linkView, linkLp);

        setVariant(Variant.WHITE);
        GlassPress.attach(this, GlassPress.SCALE_KPI);
    }

    public void setVariant(@NonNull Variant variant) {
        this.variant = variant;
        Context ctx = getContext();
        int fill;
        int text;
        int muted;
        switch (variant) {
            case BLACK:
                // Prototype --card-black is inverted per theme; the palette's
                // ieOnSurface already is (dark in light, light in dark).
                fill = Appearance.color(ctx, R.attr.ieOnSurface);
                text = Appearance.color(ctx, R.attr.ieSurface);
                muted = ColorUtils.setAlphaComponent(text, Math.round(255 * 0.7f));
                break;
            case GREY:
                fill = Appearance.color(ctx, R.attr.ieSurfaceContainer);
                text = Appearance.color(ctx, R.attr.ieOnSurface);
                muted = Appearance.color(ctx, R.attr.ieOnSurfaceVariant);
                break;
            case GREY2:
                fill = Appearance.color(ctx, R.attr.ieSurfaceLow);
                text = Appearance.color(ctx, R.attr.ieOnSurface);
                muted = Appearance.color(ctx, R.attr.ieOnSurfaceVariant);
                break;
            case WHITE:
            default:
                fill = Appearance.color(ctx, R.attr.ieSurface);
                text = Appearance.color(ctx, R.attr.ieOnSurface);
                muted = Appearance.color(ctx, R.attr.ieOnSurfaceVariant);
                break;
        }
        mutedColor = muted;
        setCardBackgroundColor(ColorUtils.setAlphaComponent(
                fill, Appearance.clarityAlpha(ctx, 255, 150)));
        labelView.setTextColor(muted);
        numView.setTextColor(text);
        linkView.setTextColor(muted);
        hairline.setBackgroundColor(Appearance.color(ctx, R.attr.ieSeparator));
    }

    public void setLabel(@Nullable CharSequence label) {
        labelView.setText(label);
    }

    public void setValue(@Nullable CharSequence value) {
        numView.setText(value);
    }

    /** Value with a smaller muted unit suffix (prototype {@code .kpi-num small}),
     *  so long values like an Instagram version never truncate. */
    public void setValue(@Nullable CharSequence value, @Nullable CharSequence unit) {
        if (value == null || unit == null || unit.length() == 0) {
            setValue(value);
            return;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(value);
        sb.append(' ');
        int start = sb.length();
        sb.append(unit);
        sb.setSpan(new RelativeSizeSpan(0.36f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(mutedColor), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        numView.setText(sb);
    }

    /** Shows the delta pill, or hides it when {@code kind} is NONE / text is empty. */
    public void setDelta(@Nullable CharSequence text, @NonNull DeltaKind kind) {
        if (text == null || text.length() == 0 || kind == DeltaKind.NONE) {
            deltaView.setVisibility(View.GONE);
            return;
        }
        Context ctx = getContext();
        int semantic;
        switch (kind) {
            case DOWN: semantic = Appearance.color(ctx, R.attr.ieError); break;
            case WARN: semantic = Appearance.color(ctx, R.attr.ieWarn); break;
            case UP:
            default: semantic = Appearance.color(ctx, R.attr.ieOk); break;
        }
        int container = Appearance.color(ctx, R.attr.ieSurfaceContainer);
        deltaBg.setColor(ColorUtils.blendARGB(container, semantic, 0.35f));
        // On a BLACK card the semantic colour alone is too dark to read on the
        // pill; blend it toward the card's text colour.
        int fg = variant == Variant.BLACK
                ? ColorUtils.blendARGB(semantic,
                        Appearance.color(ctx, R.attr.ieSurface), 0.5f)
                : semantic;
        deltaView.setTextColor(fg);
        deltaView.setText(text);
        deltaView.setVisibility(View.VISIBLE);
    }

    /** Underlined link with a hairline above it; hidden when no listener is set. */
    public void setLink(@Nullable CharSequence text, @Nullable OnClickListener listener) {
        if (text == null || text.length() == 0 || listener == null) {
            linkView.setVisibility(View.GONE);
            hairline.setVisibility(View.GONE);
            linkView.setOnClickListener(null);
            setOnClickListener(null);
            return;
        }
        SpannableString span = new SpannableString(text);
        span.setSpan(new UnderlineSpan(), 0, span.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        linkView.setText(span);
        linkView.setVisibility(View.VISIBLE);
        hairline.setVisibility(View.VISIBLE);
        setOnClickListener(listener);
        linkView.setOnClickListener(listener);
    }

    /**
     * KPI entrance (prototype {@code kpiIn}): alpha 0->1, translationY 14dp->0,
     * scale .98->1, 500ms EMPHASIZED. {@code delayMs} staggers cards; pass 0
     * for no stagger. No-op when screen animations are off / reduced motion.
     * Cancels any prior swap animation and resets the final state.
     */
    public void playSwapAnimation(long delayMs) {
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
        // Prototype kpiIn translateY: 14dp entrance offset (motion distance, not a layout size).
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
        swapAnimator.setStartDelay(delayMs);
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
}

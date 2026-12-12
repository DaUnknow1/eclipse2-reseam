package io.github.somilkhan.instaeclipse2.ui.glass;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;

import java.util.List;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Glass-only bottom sheet (prototype {@code .sheet} + {@code .scrim}).
 * Deliberately NOT wired to any existing dialog call and NOT touching
 * {@link GlassDialogs} or the stock M3 dialog path: it is provided for future
 * Glass-only callers. Content: {@code ieDialogGlass} background with a 32dp
 * radius on all corners and 12dp side/bottom insets, 40x5dp grab handle
 * ({@code ieOnSurfaceVariant} at 0.55 alpha), 23sp/700 title, muted sub,
 * 15.5sp rows with hairline dividers, and a capsule Done button
 * ({@code ieOnSurface} fill, {@code ieSurface} text, 17sp/600, 58dp min
 * height). Slide-up is translateY 115%->0 over 550ms {@link Motion#POWER3_OUT}
 * (prototype {@code --spring} maps to POWER3_OUT per the token map); the
 * window dim is 0.32 light / 0.55 night (prototype {@code --scrim}).
 * Dismiss animates down first. Animators cancel on dismiss/destroy and the
 * sheet resets to its rest state; with screen animations off or reduced
 * motion the sheet appears/disappears instantly.
 */
public final class GlassSheet {
    private GlassSheet() { }

    /** Shows the sheet and returns the Dialog (dismiss via {@link Dialog#dismiss()}). */
    public static Dialog show(@NonNull Context ctx, @Nullable CharSequence title,
                              @Nullable CharSequence sub,
                              @Nullable List<Pair<String, String>> rows,
                              @Nullable CharSequence doneLabel) {
        SheetDialog dialog = new SheetDialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setDimAmount(Appearance.isNight(ctx) ? 0.55f : 0.32f);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Appearance.color(ctx, R.attr.ieDialogGlass));
        float r = ctx.getResources().getDimension(R.dimen.glass_sheet_radius);
        // Prototype .sheet is inset 12px on the sides and bottom, so all four
        // corners are rounded (not just the top two).
        bg.setCornerRadii(new float[]{r, r, r, r, r, r, r, r});
        content.setBackground(bg);
        // Prototype sheet padding: 12px 22px 26px (top / sides / bottom).
        int padTop = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_padding_top);
        int padSide = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_padding_side);
        int padBottom = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_padding_bottom);
        content.setPadding(padSide, padTop, padSide, padBottom);
        content.setClickable(true);

        View grab = new View(ctx);
        GradientDrawable grabBg = new GradientDrawable();
        grabBg.setCornerRadius(Float.MAX_VALUE);
        // Prototype .sheet .grab: --faint at 0.55 opacity (ieOnSurfaceVariant
        // is the closest token; ieOutlineVariant is nearly invisible).
        grabBg.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(
                Appearance.color(ctx, R.attr.ieOnSurfaceVariant), Math.round(255 * 0.55f)));
        grab.setBackground(grabBg);
        LinearLayout.LayoutParams grabLp = new LinearLayout.LayoutParams(
                ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_grab_width),
                ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_grab_height));
        grabLp.gravity = Gravity.CENTER_HORIZONTAL;
        grabLp.bottomMargin = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_grab_margin_bottom);
        content.addView(grab, grabLp);

        if (title != null && title.length() > 0) {
            TextView titleView = new TextView(ctx);
            titleView.setText(title);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    ctx.getResources().getDimension(R.dimen.glass_sheet_title_text_size));
            titleView.setTypeface(Fonts.inter(ctx, 700));
            titleView.setLetterSpacing(-0.025f);
            titleView.setTextColor(Appearance.color(ctx, R.attr.ieOnSurface));
            content.addView(titleView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (sub != null && sub.length() > 0) {
            TextView subView = new TextView(ctx);
            subView.setText(sub);
            subView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    ctx.getResources().getDimension(R.dimen.glass_sheet_sub_text_size));
            subView.setTextColor(Appearance.color(ctx, R.attr.ieOnSurfaceVariant));
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_sub_margin_top);
            subLp.bottomMargin = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_sub_margin_bottom);
            content.addView(subView, subLp);
        }
        if (rows != null) {
            int separator = Appearance.color(ctx, R.attr.ieSeparator);
            for (int i = 0; i < rows.size(); i++) {
                Pair<String, String> row = rows.get(i);
                if (i > 0) {
                    View divider = new View(ctx);
                    divider.setBackgroundColor(separator);
                    content.addView(divider, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            Math.max(1, Math.round(ctx.getResources().getDisplayMetrics().density / 2f))));
                }
                LinearLayout rowLayout = new LinearLayout(ctx);
                rowLayout.setOrientation(LinearLayout.HORIZONTAL);
                int rowPad = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_row_padding_vertical);
                rowLayout.setPadding(0, rowPad, 0, rowPad);
                TextView key = new TextView(ctx);
                key.setText(row.first);
                key.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                        ctx.getResources().getDimension(R.dimen.glass_sheet_row_text_size));
                key.setTextColor(Appearance.color(ctx, R.attr.ieOnSurfaceVariant));
                rowLayout.addView(key, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView value = new TextView(ctx);
                value.setText(row.second);
                value.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                        ctx.getResources().getDimension(R.dimen.glass_sheet_row_text_size));
                value.setTypeface(Fonts.inter(ctx, 600));
                value.setTextColor(Appearance.color(ctx, R.attr.ieOnSurface));
                value.setGravity(Gravity.END);
                rowLayout.addView(value, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                content.addView(rowLayout, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        MaterialButton done = new MaterialButton(ctx);
        done.setText(doneLabel != null && doneLabel.length() > 0
                ? doneLabel : ctx.getString(android.R.string.ok));
        // Prototype .sheet .action: 17px/600, ~58px tall.
        done.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                ctx.getResources().getDimension(R.dimen.glass_sheet_done_text_size));
        done.setTypeface(Fonts.inter(ctx, 600));
        done.setMinHeight(ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_done_min_height));
        done.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                Appearance.color(ctx, R.attr.ieOnSurface)));
        done.setTextColor(Appearance.color(ctx, R.attr.ieSurface));
        // Prototype .sheet .action is a capsule (border-radius:999px); the
        // radius is half the button's own min height, not the 48dp segmented
        // height (which leaves a flat on the top/bottom edges at 58dp tall).
        done.setCornerRadius(Math.round(ctx.getResources().getDimension(
                R.dimen.glass_sheet_done_min_height) / 2f));
        LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        doneLp.topMargin = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_done_margin_top);
        content.addView(done, doneLp);
        done.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(content);
        dialog.setSheetContent(content);
        // Prototype .sheet: left/right/bottom 12px insets.
        ViewGroup.LayoutParams contentLp = content.getLayoutParams();
        if (contentLp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) contentLp;
            int sheetMargin = ctx.getResources().getDimensionPixelSize(R.dimen.glass_sheet_margin);
            mlp.setMargins(sheetMargin, 0, sheetMargin, sheetMargin);
            content.setLayoutParams(mlp);
        }
        dialog.show();
        dialog.playEnter();
        return dialog;
    }

    /** Dialog whose dismiss() plays the slide-down exit first. */
    private static final class SheetDialog extends Dialog {
        private View sheetContent;
        private ObjectAnimator exitAnimator;
        private boolean dismissing;
        private ObjectAnimator enterAnimator;

        SheetDialog(@NonNull Context context) {
            super(context);
        }

        void setSheetContent(View content) {
            sheetContent = content;
        }

        void playEnter() {
            if (sheetContent == null) return;
            if (!Appearance.screenAnimations(getContext()) || Motion.reduceMotion()) {
                sheetContent.setTranslationY(0f);
                return;
            }
            sheetContent.post(() -> {
                if (sheetContent == null || !isShowing()) return;
                float h = sheetContent.getHeight();
                if (h <= 0) return;
                sheetContent.setTranslationY(h * 1.15f);
                enterAnimator = ObjectAnimator.ofFloat(
                        sheetContent, View.TRANSLATION_Y, h * 1.15f, 0f);
                enterAnimator.setInterpolator(Motion.POWER3_OUT);
                enterAnimator.setDuration(Motion.scaledDuration(550));
                enterAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        // A dismiss may have taken over the translation.
                        if (!dismissing && sheetContent != null) sheetContent.setTranslationY(0f);
                        enterAnimator = null;
                    }
                });
                enterAnimator.start();
            });
        }

        @Override
        public void dismiss() {
            if (dismissing || sheetContent == null || !isShowing()) {
                super.dismiss();
                return;
            }
            if (!Appearance.screenAnimations(getContext()) || Motion.reduceMotion()
                    || sheetContent.getHeight() <= 0) {
                sheetContent.setTranslationY(0f);
                super.dismiss();
                return;
            }
            dismissing = true;
            // Stop the enter animation without its end/cancel reset fighting the exit.
            if (enterAnimator != null) {
                enterAnimator.removeAllListeners();
                enterAnimator.cancel();
                enterAnimator = null;
            }
            if (exitAnimator != null) exitAnimator.cancel();
            exitAnimator = ObjectAnimator.ofFloat(sheetContent, View.TRANSLATION_Y,
                    sheetContent.getTranslationY(), sheetContent.getHeight() * 1.15f);
            exitAnimator.setInterpolator(Motion.POWER3_OUT);
            exitAnimator.setDuration(Motion.scaledDuration(550));
            exitAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    sheetContent.setTranslationY(0f);
                    SheetDialog.super.dismiss();
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    sheetContent.setTranslationY(0f);
                    SheetDialog.super.dismiss();
                }
            });
            exitAnimator.start();
        }

        @Override
        protected void onStop() {
            if (enterAnimator != null) {
                enterAnimator.removeAllListeners();
                enterAnimator.cancel();
                enterAnimator = null;
            }
            if (exitAnimator != null) {
                exitAnimator.cancel();
                exitAnimator = null;
            }
            if (sheetContent != null) sheetContent.setTranslationY(0f);
            dismissing = false;
            super.onStop();
        }
    }
}

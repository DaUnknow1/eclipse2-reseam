package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.TypedValue;

import androidx.annotation.NonNull;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Glass-only chip styling (prototype {@code .chip}): unselected
 * {@code ieGlassFillRaised} fill with {@code ieOnSurfaceVariant} text; selected
 * {@code ieOnSurface} fill with {@code ieSurface} text and no stroke. Capsule
 * radius, 48dp min height, 14.5sp, Inter 550. Callers must gate on Glass mode
 * and re-apply after a checked change (the checked-change listener's logic is
 * untouched; styling is purely visual).
 */
public final class GlassChips {
    private GlassChips() { }

    public static void styleChip(@NonNull Context ctx, @NonNull Chip chip, boolean selected) {
        if (selected) {
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieOnSurface)));
            chip.setTextColor(Appearance.color(ctx, R.attr.ieSurface));
            chip.setChipStrokeWidth(0);
            chip.setChipStrokeColor(null);
        } else {
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    Appearance.color(ctx, R.attr.ieGlassFillRaised)));
            chip.setTextColor(Appearance.color(ctx, R.attr.ieOnSurfaceVariant));
            chip.setChipStrokeWidth(0);
            chip.setChipStrokeColor(null);
        }
        chip.setChipCornerRadius(ctx.getResources().getDimension(R.dimen.glass_chip_corner_radius));
        chip.setMinHeight(ctx.getResources().getDimensionPixelSize(R.dimen.glass_chip_min_height));
        chip.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                ctx.getResources().getDimension(R.dimen.glass_chip_text_size));
        chip.setTypeface(Fonts.inter(ctx, 550));
        int padH = ctx.getResources().getDimensionPixelSize(R.dimen.glass_chip_padding_horizontal);
        int padV = ctx.getResources().getDimensionPixelSize(R.dimen.glass_chip_padding_vertical);
        chip.setChipStartPadding(padH);
        chip.setChipEndPadding(padH);
        chip.setPadding(padH, padV, padH, padV);
    }

    /** Styles every Chip child of the group from its current checked state. */
    public static void styleChipGroup(@NonNull ChipGroup group) {
        Context ctx = group.getContext();
        for (int i = 0; i < group.getChildCount(); i++) {
            if (group.getChildAt(i) instanceof Chip) {
                Chip chip = (Chip) group.getChildAt(i);
                styleChip(ctx, chip, chip.isChecked());
            }
        }
    }
}

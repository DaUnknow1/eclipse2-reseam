package io.github.somilkhan.instaeclipse2.mods.browse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Highlight cover viewer: long-press a story highlight on a profile to see its cover large, with its
 * title, and save it. The highlight row is the profile header part with id {@code highlights_tray}
 * (the id DisableHighlights already uses on 457); the cover is the item's image view.
 */
final class HighlightCover {
    private HighlightCover() {}

    private static int trayId = -1;

    @SuppressLint("DiscouragedApi")
    static boolean open(Activity a, int x, int y) {
        if (trayId == -1) trayId = a.getResources().getIdentifier("highlights_tray", "id", a.getPackageName());
        View tray = trayId != 0 ? a.findViewById(trayId) : null;
        if (tray == null || !TouchRouter.hit(tray, x, y)) return false;
        View item = itemAt(tray, TouchRouter.deepest(tray, x, y));
        if (item == null) return false;
        ImageView img = largestImage(item);
        if (img == null || img.getDrawable() == null) return false;
        Bitmap bmp = toBitmap(img.getDrawable());
        if (bmp == null) return false;
        String title = firstText(item);
        show(a, bmp, title);
        return true;
    }

    /** The tray cell containing {@code v}: the ancestor whose parent is a RecyclerView-like list. */
    private static View itemAt(View tray, View v) {
        View cur = v;
        while (cur != null && cur != tray) {
            if (cur.getParent() instanceof ViewGroup p && p.getClass().getName().contains("RecyclerView")) return cur;
            cur = cur.getParent() instanceof View pv ? pv : null;
        }
        return null;
    }

    private static ImageView largestImage(View v) {
        ImageView best = null;
        if (v instanceof ImageView iv && iv.getDrawable() != null) best = iv;
        if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView c = largestImage(g.getChildAt(i));
                if (c != null && (best == null || c.getWidth() * c.getHeight() > best.getWidth() * best.getHeight())) best = c;
            }
        }
        return best;
    }

    private static String firstText(View v) {
        if (v instanceof TextView tv && tv.getText() != null && tv.getText().length() > 0) return tv.getText().toString();
        if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) {
                String s = firstText(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    static Bitmap toBitmap(Drawable d) {
        try {
            if (d instanceof BitmapDrawable bd && bd.getBitmap() != null) return bd.getBitmap();
            int w = Math.max(1, d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : d.getBounds().width());
            int h = Math.max(1, d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : d.getBounds().height());
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            android.graphics.Rect old = new android.graphics.Rect(d.getBounds());
            d.setBounds(0, 0, w, h);
            d.draw(c);
            d.setBounds(old);
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void show(Activity a, Bitmap bmp, String title) {
        IeDialog dlg = new IeDialog(a).title(title != null ? title : I18n.t(a, R.string.browse_highlight_cover));
        ImageView big = new ImageView(a);
        big.setImageBitmap(bmp);
        big.setAdjustViewBounds(true);
        big.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int side = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.7f);
        big.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, side));
        dlg.view(big);
        dlg.primary(I18n.t(a, R.string.browse_save_cover), () -> save(a, bmp, title));
        dlg.secondary(I18n.t(a, R.string.browse_close), () -> { });
        dlg.show();
    }

    static void save(Activity a, Bitmap bmp, String title) {
        try {
            ContentResolver cr = a.getContentResolver();
            ContentValues v = new ContentValues();
            String name = CoverNames.fileName(title, System.currentTimeMillis());
            v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Eclipse");
            Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IllegalStateException("insert failed");
            try (OutputStream os = cr.openOutputStream(uri)) {
                if (os == null || !bmp.compress(Bitmap.CompressFormat.PNG, 100, os)) throw new IllegalStateException("write failed");
            }
            Toast.makeText(a, I18n.t(a, R.string.browse_saved), Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            ModuleLog.line("(InstaEclipse | Browse.HighlightCover): ⚠️ save " + t);
            Toast.makeText(a, I18n.t(a, R.string.browse_save_failed), Toast.LENGTH_SHORT).show();
        }
    }
}

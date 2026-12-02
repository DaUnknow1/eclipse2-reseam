package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/** Open / share / delete / open-original for Media Center items, and the companion import. */
final class MediaActions {
    private MediaActions() {}

    /** content:// URI another app can read, or null (raw file not in MediaStore yet). */
    @SuppressWarnings("deprecation")
    static Uri contentUri(Context ctx, MediaIndex.Item i) {
        if (i.uri != null && i.uri.startsWith("content://")) return Uri.parse(i.uri);
        if (i.location.startsWith("content://")) return Uri.parse(i.location);
        if (i.location.startsWith("/")) {
            // Raw save whose scan callback did not land yet: look the path up in MediaStore.
            try (Cursor c = ctx.getContentResolver().query(MediaStore.Files.getContentUri("external"),
                    new String[]{MediaStore.MediaColumns._ID}, MediaStore.MediaColumns.DATA + "=?",
                    new String[]{i.location}, null)) {
                if (c != null && c.moveToFirst()) {
                    Uri u = android.content.ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), c.getLong(0));
                    MediaIndex.get(ctx).setUri(i.location, u.toString());
                    return u;
                }
            } catch (Throwable ignored) { }
            android.media.MediaScannerConnection.scanFile(ctx, new String[]{i.location}, new String[]{i.mime},
                    (p, u) -> MediaCenterSink.scanned(ctx, p, u));
        }
        return null;
    }

    static boolean open(Context ctx, MediaIndex.Item i) {
        Uri u = contentUri(ctx, i);
        if (u == null) return false;
        Intent view = new Intent(Intent.ACTION_VIEW).setDataAndType(u, i.mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        view.setClipData(ClipData.newRawUri(i.filename, u));
        try { ctx.startActivity(Intent.createChooser(view, i.filename).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; }
        catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "open: " + t); return false; }
    }

    static boolean share(Context ctx, List<MediaIndex.Item> items) {
        ArrayList<Uri> uris = new ArrayList<>();
        Set<String> mimes = new HashSet<>();
        for (MediaIndex.Item i : items) {
            Uri u = contentUri(ctx, i);
            if (u == null) continue;
            uris.add(u);
            mimes.add(i.mime == null ? "*/*" : i.mime);
        }
        if (uris.isEmpty()) return false;
        String mime = mimes.size() == 1 ? mimes.iterator().next() : "*/*";
        Intent send;
        if (uris.size() == 1) {
            send = new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uris.get(0));
        } else {
            send = new Intent(Intent.ACTION_SEND_MULTIPLE).setType(mime).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        ClipData clip = ClipData.newRawUri("", uris.get(0));
        for (int k = 1; k < uris.size(); k++) clip.addItem(new ClipData.Item(uris.get(k)));
        send.setClipData(clip);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            return true;
        } catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "share: " + t); return false; }
    }

    /** Opens the original post/reel/story/profile inside Instagram itself. */
    static boolean openOriginal(Context ctx, MediaIndex.Item i) {
        String url = i.originalUrl();
        if (url == null) return false;
        Intent in = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(ctx.getPackageName())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { ctx.startActivity(in); return true; }
        catch (Throwable t) {
            try { ctx.startActivity(in.setPackage(null)); return true; } catch (Throwable ignored) { return false; }
        }
    }

    /** Deletes the file (any origin) and its row. */
    static boolean delete(Context ctx, MediaIndex.Item i) {
        if (MediaIndex.ORIGIN_COMPANION.equals(i.origin) && i.location.startsWith("companion:")) {
            try {
                Bundle extras = new Bundle();
                extras.putLong("id", i.remoteId);
                Bundle r = ctx.getContentResolver().call(MediaCenterProvider.URI, MediaCenterProvider.M_DELETE, null, extras);
                boolean ok = r != null && r.getBoolean("ok");
                if (ok) MediaIndex.get(ctx).delete(i.id);
                return ok;
            } catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "remote delete: " + t); return false; }
        }
        return deleteLocal(ctx, i);
    }

    /** Deletes a file this process saved. */
    static boolean deleteLocal(Context ctx, MediaIndex.Item i) {
        boolean gone;
        try {
            ContentResolver cr = ctx.getContentResolver();
            String loc = i.location;
            if (loc.startsWith("/")) {
                File f = new File(loc);
                gone = f.delete() || !f.exists();
                if (gone && i.uri != null) { try { cr.delete(Uri.parse(i.uri), null, null); } catch (Throwable ignored) { } }
            } else {
                Uri u = Uri.parse(i.uri != null ? i.uri : loc);
                if (DocumentsContract.isDocumentUri(ctx, u)) gone = DocumentsContract.deleteDocument(cr, u);
                else gone = cr.delete(u, null, null) > 0 || !MediaBackfill.exists(ctx, i);
            }
        } catch (Throwable t) {
            ModuleLog.line(MediaCenterSink.TAG + "delete: " + t);
            gone = false;
        }
        if (gone) MediaIndex.get(ctx).delete(i.id);
        return gone;
    }

    /**
     * Imports the companion's rows (it saves when a SAF folder is chosen there). Asks it to
     * backfill first when {@code backfill}. Returns ids of rows that are new in this index.
     */
    static List<Long> syncCompanion(Context ctx, boolean backfill) {
        List<Long> added = new ArrayList<>();
        if (MediaCenterSink.isCompanion(ctx)) return added;
        MediaIndex index = MediaIndex.get(ctx);
        try {
            ContentResolver cr = ctx.getContentResolver();
            if (backfill) cr.call(MediaCenterProvider.URI, MediaCenterProvider.M_BACKFILL, null, null);
            Set<String> seen = new HashSet<>();
            int offset = 0;
            while (true) {
                Bundle extras = new Bundle();
                extras.putInt("offset", offset);
                Bundle r = cr.call(MediaCenterProvider.URI, MediaCenterProvider.M_LIST, null, extras);
                if (r == null) return added;
                ArrayList<Bundle> rows = r.getParcelableArrayList("rows");
                if (rows == null || rows.isEmpty()) break;
                for (Bundle b : rows) {
                    MediaIndex.Item i = MediaCenterProvider.fromBundle(b);
                    seen.add(i.location);
                    boolean isNew = index.idOf(i.location) <= 0;
                    long id = index.record(i);
                    if (isNew) added.add(id);
                }
                offset += rows.size();
                if (offset >= r.getInt("total")) break;
            }
            for (Map.Entry<String, Long> e : index.locations(MediaIndex.ORIGIN_COMPANION).entrySet()) {
                if (!seen.contains(e.getKey())) index.delete(e.getValue());
            }
        } catch (Throwable t) {
            ModuleLog.line(MediaCenterSink.TAG + "companion sync: " + t);
        }
        return added;
    }
}

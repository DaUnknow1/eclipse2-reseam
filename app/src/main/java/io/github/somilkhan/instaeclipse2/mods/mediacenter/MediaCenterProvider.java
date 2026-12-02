package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity;

/**
 * Lives in the companion app. Lets Instagram's Media Center list, open, share and delete the
 * downloads the companion saved (SAF folder / its own MediaStore rows), which Instagram cannot
 * read directly.
 *
 * <p>{@code call()} methods are restricted to trusted Instagram packages (binder uid + signing
 * pin). File reads use capability URIs {@code content://…mediacenter/item/<id>/<token>} with a
 * random per-file token that only trusted callers receive, so Instagram can hand them to a viewer
 * or share target for that one file. Read-only; nothing else is exposed.
 */
public class MediaCenterProvider extends ContentProvider {

    public static final String AUTHORITY = CommonUtils.MY_PACKAGE_NAME + ".mediacenter";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    static final String M_LIST = "list", M_DELETE = "delete", M_BACKFILL = "backfill";
    static final int PAGE = 400;

    @Override
    public boolean onCreate() { return true; }

    private void requireTrusted() {
        if (IpcSecurity.supportedCallerPackage(getContext(), Binder.getCallingUid()) == null)
            throw new SecurityException("caller is not a supported Instagram package");
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        requireTrusted();
        Context ctx = getContext();
        long token = Binder.clearCallingIdentity();
        try {
            MediaIndex index = MediaIndex.get(ctx);
            Bundle out = new Bundle();
            switch (method) {
                case M_LIST: {
                    int offset = extras == null ? 0 : Math.max(0, extras.getInt("offset", 0));
                    List<MediaIndex.Item> all = index.items(null);
                    ArrayList<Bundle> rows = new ArrayList<>();
                    for (int i = offset; i < all.size() && rows.size() < PAGE; i++) rows.add(toBundle(all.get(i)));
                    out.putParcelableArrayList("rows", rows);
                    out.putInt("total", all.size());
                    return out;
                }
                case M_DELETE: {
                    long id = extras == null ? 0 : extras.getLong("id", 0);
                    MediaIndex.Item item = index.item(id);
                    out.putBoolean("ok", item != null && MediaActions.deleteLocal(ctx, item));
                    return out;
                }
                case M_BACKFILL:
                    out.putInt("added", MediaBackfill.run(ctx));
                    return out;
                default:
                    return null;
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    static Bundle toBundle(MediaIndex.Item i) {
        Bundle b = new Bundle();
        b.putLong("id", i.id);
        b.putString("filename", i.filename);
        b.putString("mime", i.mime);
        b.putString("kind", i.kind);
        b.putString("owner", i.owner);
        b.putString("type", i.sourceType);
        b.putString("mediaId", i.mediaId);
        b.putString("code", i.code);
        b.putInt("slide", i.slide);
        b.putLong("size", i.size);
        b.putLong("savedAt", i.savedAt);
        b.putLong("takenAt", i.takenAt);
        b.putString("token", i.token);
        return b;
    }

    static MediaIndex.Item fromBundle(Bundle b) {
        MediaIndex.Item i = new MediaIndex.Item();
        i.remoteId = b.getLong("id");
        i.location = "companion:" + i.remoteId;
        i.origin = MediaIndex.ORIGIN_COMPANION;
        i.filename = b.getString("filename");
        i.mime = b.getString("mime");
        i.kind = b.getString("kind");
        i.owner = b.getString("owner");
        i.sourceType = b.getString("type");
        i.mediaId = b.getString("mediaId");
        i.code = b.getString("code");
        i.slide = b.getInt("slide");
        i.size = b.getLong("size");
        i.savedAt = b.getLong("savedAt");
        i.takenAt = b.getLong("takenAt");
        i.token = b.getString("token");
        i.uri = itemUri(i.remoteId, i.token).toString();
        return i;
    }

    static Uri itemUri(long id, String token) {
        return URI.buildUpon().appendPath("item").appendPath(String.valueOf(id)).appendPath(token == null ? "" : token).build();
    }

    /** The row behind a capability URI, or null when the id/token pair does not match. */
    private MediaIndex.Item resolve(Uri uri) {
        List<String> seg = uri.getPathSegments();
        if (seg.size() != 3 || !"item".equals(seg.get(0))) return null;
        long id;
        try { id = Long.parseLong(seg.get(1)); } catch (NumberFormatException e) { return null; }
        MediaIndex.Item item = MediaIndex.get(getContext()).item(id);
        if (item == null || item.token == null) return null;
        boolean ok = MessageDigest.isEqual(item.token.getBytes(StandardCharsets.UTF_8),
                seg.get(2).getBytes(StandardCharsets.UTF_8));
        return ok ? item : null;
    }

    @Nullable
    @Override
    public ParcelFileDescriptor openFile(@NonNull Uri uri, @NonNull String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("read-only");
        MediaIndex.Item item = resolve(uri);
        if (item == null) throw new FileNotFoundException("unknown item");
        long t = Binder.clearCallingIdentity();
        try {
            String loc = item.location;
            if (loc.startsWith("content://") || loc.startsWith(MediaBackfill.MEDIASTORE_PREFIX)) {
                ParcelFileDescriptor pfd = getContext().getContentResolver()
                        .openFileDescriptor(Uri.parse(item.uri != null ? item.uri : loc), "r");
                if (pfd == null) throw new FileNotFoundException("not readable");
                return pfd;
            }
            return ParcelFileDescriptor.open(new File(loc), ParcelFileDescriptor.MODE_READ_ONLY);
        } finally {
            Binder.restoreCallingIdentity(t);
        }
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        MediaIndex.Item item = resolve(uri);
        return item == null ? null : item.mime;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        MediaIndex.Item item = resolve(uri);
        if (item == null) return null;
        String[] cols = projection != null ? projection : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor c = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = item.filename;
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = item.size;
            else if (DocumentsContract.Document.COLUMN_MIME_TYPE.equals(cols[i])) row[i] = item.mime;
        }
        c.addRow(row);
        return c;
    }

    @Nullable @Override public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) { return null; }
    @Override public int delete(@NonNull Uri uri, @Nullable String s, @Nullable String[] a) { return 0; }
    @Override public int update(@NonNull Uri uri, @Nullable ContentValues v, @Nullable String s, @Nullable String[] a) { return 0; }
}

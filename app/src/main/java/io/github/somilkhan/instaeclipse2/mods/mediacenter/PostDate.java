package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * "Keep post date": stamps a downloaded file with the time the post was taken instead of the
 * download time. JPEG/PNG/WebP get EXIF DateTime/DateTimeOriginal/DateTimeDigitized (+ offset),
 * MP4/M4A get the creation/modification times of their mvhd, tkhd and mdhd boxes, and plain files
 * get their modified time. Gallery apps and MediaStore read these fields for "date taken".
 *
 * <p>The MP4 box walker works on any RandomAccessFile and is unit-tested.
 */
public final class PostDate {
    private PostDate() {}

    /** Seconds between 1904-01-01 (QuickTime epoch) and 1970-01-01. */
    static final long MAC_EPOCH_OFFSET = 2082844800L;

    /** EXIF "yyyy:MM:dd HH:mm:ss" in the device's zone. */
    public static String exifDate(long ms, TimeZone zone) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US);
        f.setTimeZone(zone);
        return f.format(new Date(ms));
    }

    /** EXIF OffsetTime value ("+05:30") for {@code ms} in {@code zone}. */
    public static String exifOffset(long ms, TimeZone zone) {
        int off = zone.getOffset(ms) / 60000;
        char sign = off < 0 ? '-' : '+';
        off = Math.abs(off);
        return String.format(Locale.US, "%c%02d:%02d", sign, off / 60, off % 60);
    }

    /** Applies the date to {@code file} according to its MIME type. Returns true if anything was written. */
    public static boolean apply(File file, String mime, long ms) {
        if (file == null || ms <= 0 || !file.isFile()) return false;
        boolean wrote = false;
        String kind = MediaNames.kind(mime, file.getName());
        try {
            if (MediaNames.KIND_PHOTO.equals(kind)) wrote = writeExif(file, ms);
            else if (MediaNames.KIND_VIDEO.equals(kind) || MediaNames.KIND_AUDIO.equals(kind)) wrote = patchMp4(file, ms) > 0;
        } catch (Throwable ignored) { }
        try { wrote |= file.setLastModified(ms); } catch (Throwable ignored) { }
        return wrote;
    }

    private static boolean writeExif(File file, long ms) throws IOException {
        android.media.ExifInterface exif = new android.media.ExifInterface(file.getAbsolutePath());
        TimeZone zone = TimeZone.getDefault();
        String date = exifDate(ms, zone);
        exif.setAttribute(android.media.ExifInterface.TAG_DATETIME, date);
        exif.setAttribute(android.media.ExifInterface.TAG_DATETIME_ORIGINAL, date);
        exif.setAttribute(android.media.ExifInterface.TAG_DATETIME_DIGITIZED, date);
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            String off = exifOffset(ms, zone);
            exif.setAttribute("OffsetTime", off);
            exif.setAttribute("OffsetTimeOriginal", off);
            exif.setAttribute("OffsetTimeDigitized", off);
        }
        exif.saveAttributes();
        return true;
    }

    /** Patches every mvhd/tkhd/mdhd box of an ISO-BMFF file. Returns the number of boxes written. */
    public static int patchMp4(File file, long ms) throws IOException {
        long secs = ms / 1000L + MAC_EPOCH_OFFSET;
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            return walk(raf, 0, raf.length(), secs, 0);
        }
    }

    private static final java.util.Set<String> CONTAINERS = new java.util.HashSet<>(
            java.util.Arrays.asList("moov", "trak", "mdia"));

    private static int walk(RandomAccessFile raf, long start, long end, long secs, int depth) throws IOException {
        if (depth > 6) return 0;
        int patched = 0;
        long pos = start;
        while (pos + 8 <= end) {
            raf.seek(pos);
            long size = raf.readInt() & 0xFFFFFFFFL;
            byte[] t = new byte[4];
            raf.readFully(t);
            String type = new String(t, java.nio.charset.StandardCharsets.US_ASCII);
            long header = 8;
            if (size == 1) {
                if (pos + 16 > end) break;
                size = raf.readLong();
                header = 16;
            } else if (size == 0) {
                size = end - pos;
            }
            if (size < header || pos + size > end) break;
            if (CONTAINERS.contains(type)) {
                patched += walk(raf, pos + header, pos + size, secs, depth + 1);
            } else if (type.equals("mvhd") || type.equals("tkhd") || type.equals("mdhd")) {
                long body = pos + header;
                if (body + 4 + 8 <= pos + size) {
                    raf.seek(body);
                    int version = raf.read();
                    raf.seek(body + 4);
                    if (version == 1) {
                        if (body + 4 + 16 <= pos + size) {
                            raf.writeLong(secs);
                            raf.writeLong(secs);
                            patched++;
                        }
                    } else {
                        int v = (int) Math.min(secs, 0xFFFFFFFFL);
                        raf.writeInt(v);
                        raf.writeInt(v);
                        patched++;
                    }
                }
            }
            pos += size;
        }
        return patched;
    }

    /** Reads the creation time (ms since 1970) of the first mvhd box, or 0. For tests and backfill. */
    public static long readMp4Created(File file) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            return readMvhd(raf, 0, raf.length(), 0);
        }
    }

    private static long readMvhd(RandomAccessFile raf, long start, long end, int depth) throws IOException {
        long pos = start;
        while (pos + 8 <= end && depth <= 6) {
            raf.seek(pos);
            long size = raf.readInt() & 0xFFFFFFFFL;
            byte[] t = new byte[4];
            raf.readFully(t);
            String type = new String(t, java.nio.charset.StandardCharsets.US_ASCII);
            long header = 8;
            if (size == 1) { size = raf.readLong(); header = 16; }
            else if (size == 0) size = end - pos;
            if (size < header || pos + size > end) return 0;
            if (type.equals("moov")) {
                long r = readMvhd(raf, pos + header, pos + size, depth + 1);
                if (r != 0) return r;
            } else if (type.equals("mvhd")) {
                raf.seek(pos + header);
                int version = raf.read();
                raf.seek(pos + header + 4);
                long secs = version == 1 ? raf.readLong() : (raf.readInt() & 0xFFFFFFFFL);
                return secs == 0 ? 0 : (secs - MAC_EPOCH_OFFSET) * 1000L;
            }
            pos += size;
        }
        return 0;
    }
}

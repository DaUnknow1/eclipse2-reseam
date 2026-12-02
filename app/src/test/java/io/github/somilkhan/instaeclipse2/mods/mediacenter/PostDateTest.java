package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import static org.junit.Assert.assertEquals;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.TimeZone;

public class PostDateTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] box(String type, byte[] body) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(b);
        d.writeInt(8 + body.length);
        d.writeBytes(type);
        d.write(body);
        return b.toByteArray();
    }

    private static byte[] fullBox(int version, int timesBytes, int extra) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(b);
        d.writeInt(version << 24);
        for (int i = 0; i < timesBytes; i++) d.write(0);
        for (int i = 0; i < extra; i++) d.write(7);
        return b.toByteArray();
    }

    private static byte[] cat(byte[]... parts) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (byte[] p : parts) b.write(p);
        return b.toByteArray();
    }

    @Test public void patchesMvhdTkhdMdhdAfterMdat() throws IOException {
        byte[] mvhd = box("mvhd", fullBox(0, 8, 88));
        byte[] tkhd = box("tkhd", fullBox(1, 16, 20));
        byte[] mdhd = box("mdhd", fullBox(0, 8, 12));
        byte[] trak = box("trak", cat(tkhd, box("mdia", cat(mdhd, box("hdlr", new byte[12])))));
        byte[] moov = box("moov", cat(mvhd, trak));
        byte[] file = cat(box("ftyp", "isom0000".getBytes()), box("mdat", new byte[100]), moov);
        File f = tmp.newFile("a.mp4");
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(file); }

        long ms = 1700000000000L;
        assertEquals(3, PostDate.patchMp4(f, ms));
        assertEquals(ms, PostDate.readMp4Created(f));
        assertEquals(file.length, f.length());
    }

    @Test public void stopsOnTruncatedBoxes() throws IOException {
        File f = tmp.newFile("b.mp4");
        try (FileOutputStream o = new FileOutputStream(f)) {
            DataOutputStream d = new DataOutputStream(o);
            d.writeInt(5000); d.writeBytes("moov"); d.write(new byte[20]);
        }
        assertEquals(0, PostDate.patchMp4(f, 1700000000000L));
        assertEquals(0, PostDate.readMp4Created(f));
    }

    @Test public void exifFormatting() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        assertEquals("2023:11:14 22:13:20", PostDate.exifDate(1700000000000L, utc));
        assertEquals("+00:00", PostDate.exifOffset(1700000000000L, utc));
        assertEquals("+05:30", PostDate.exifOffset(1700000000000L, TimeZone.getTimeZone("Asia/Kolkata")));
        assertEquals("-05:00", PostDate.exifOffset(1700000000000L, TimeZone.getTimeZone("America/New_York")));
    }
}

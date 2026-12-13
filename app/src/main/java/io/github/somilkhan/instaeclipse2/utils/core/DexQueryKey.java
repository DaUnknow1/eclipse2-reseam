package io.github.somilkhan.instaeclipse2.utils.core;

import com.google.flatbuffers.FlatBufferBuilder;

import org.luckypray.dexkit.query.base.BaseQuery;

import java.lang.reflect.Method;
import java.security.MessageDigest;

/*
 * Derives the cache key for a DexKit query from the query itself.
 */
final class DexQueryKey {

    /** Length of the hex suffix; 64 bits is far beyond the collision budget of a few hundred queries. */
    private static final int SUFFIX_HEX = 16;

    private DexQueryKey() {}

    /**
     * @return {@code baseKey + "#" + fingerprint}, or {@code null} when the query cannot be
     *         fingerprinted and therefore must not be cached.
     */
    static String of(String baseKey, Object query) {
        String fingerprint = fingerprint(query);
        return fingerprint == null ? null : baseKey + "#" + fingerprint;
    }

    static String fingerprint(Object query) {
        if (!(query instanceof BaseQuery)) return null;
        try {
            FlatBufferBuilder builder = new FlatBufferBuilder();
            int root = (Integer) innerBuild().invoke(query, builder);
            builder.finish(root);
            return digest(builder.sizedByteArray());
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Cached reflective handle; {@code BaseQuery.innerBuild} is protected in DexKit. */
    private static volatile Method innerBuild;

    private static Method innerBuild() throws NoSuchMethodException {
        Method method = innerBuild;
        if (method == null) {
            method = BaseQuery.class.getDeclaredMethod("innerBuild", FlatBufferBuilder.class);
            method.setAccessible(true);
            innerBuild = method;
        }
        return method;
    }

    private static String digest(byte[] data) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder out = new StringBuilder(SUFFIX_HEX);
        for (int i = 0; i < SUFFIX_HEX / 2; i++) {
            int value = hash[i] & 0xff;
            if (value < 0x10) out.append('0');
            out.append(Integer.toHexString(value));
        }
        return out.toString();
    }
}

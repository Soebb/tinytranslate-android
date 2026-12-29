package org.soebb.tinytranslate;

import java.nio.charset.StandardCharsets;
import java.io.Closeable;

/** Offline translator. Load on a worker thread; close when finished. */
public final class TinyTranslate implements Closeable {
    static { System.loadLibrary("tinytranslate_jni"); }
    private long handle;
    private static native long openNative(String core, String src, String srcIn, String dst, String dstOut);
    private static native byte[] translateNative(long handle, byte[] text, int beam, int controls);
    private static native void closeNative(long handle);
    public TinyTranslate(String core, String src, String srcIn, String dst, String dstOut) {
        handle = openNative(core, src, srcIn, dst, dstOut);
        if (handle == 0) throw new IllegalStateException("Could not load translator");
    }
    public synchronized String translate(String text, int beam, int controls) {
        if (handle == 0) throw new IllegalStateException("Translator is closed");
        if (text == null) throw new NullPointerException("text");
        if (beam < 0 || beam > 8) throw new IllegalArgumentException("beam must be 0..8");
        byte[] result = translateNative(handle, text.getBytes(StandardCharsets.UTF_8), beam, controls);
        if (result == null) throw new IllegalStateException("Translation failed");
        return new String(result, StandardCharsets.UTF_8);
    }
    public synchronized void close() {
        if (handle != 0) { closeNative(handle); handle = 0; }
    }
}

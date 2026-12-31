package org.soebb.tinytranslate;

import java.nio.charset.StandardCharsets;
import java.io.Closeable;

/** Offline translator. Load and translate on a worker thread. */
public final class TinyTranslate implements Closeable {
    static { System.loadLibrary("tinytranslate_jni"); }
    private long handle;
    private Stream active;
    private static native long openNative(String core, String src, String srcIn, String dst, String dstOut);
    private static native long openSharedNative(long core, String src, String srcIn, String dst, String dstOut);
    private static native long coreNative(String path);
    private static native void freeCoreNative(long core);
    private static native byte[] translateNative(long handle, byte[] text, int beam, int controls, boolean html, float penalty, int maxTokens);
    private static native void closeNative(long handle);
    private static native int[] idsNative(long handle, int[] ids, int beam, int maxTokens, int controls);
    private static native String langNative(long handle, boolean target);
    public synchronized String sourceLanguage() { ready(); return langNative(handle, false); }
    public synchronized String targetLanguage() { ready(); return langNative(handle, true); }
    /** Low-level API: source tokenizer IDs including required special tokens; returns target IDs.
     * Input must fit the model and contain valid IDs. maxTokens is the output limit. */
    public synchronized int[] translateIds(int[] ids, int beam, int maxTokens, int controls) {
        if (ids == null) throw new NullPointerException("ids");
        if (ids.length == 0 || maxTokens < 1 || maxTokens > 512) throw new IllegalArgumentException("invalid token input or output limit");
        TranslationOptions opts = new TranslationOptions.Builder().beamSize(beam).controls(controls).build();
        ready();
        int[] result = idsNative(handle, ids, opts.beam, maxTokens, opts.controls);
        if (result == null) throw new IllegalArgumentException("invalid source token IDs or model length");
        return result;
    }
    private static native void parallelNative(long handle, int threads);
    /** Select the host-native synchronous parallel-for scheduler (1..16 workers). */
    public synchronized void useNativeParallelFor(int threads) {
        if (threads < 1 || threads > 16) throw new IllegalArgumentException("threads must be 1..16");
        ready(); parallelNative(handle, threads);
    }
    private static native void threadsNative(long handle, int threads);
    private static native long streamNative(long handle, byte[] text, int beam, int controls, boolean html, float penalty, int maxTokens);
    private static native long tokenCountNative(long stream);
    private static native int versionNative();
    public static int nativeVersion() { return versionNative(); }
    private static native byte[] nextNative(long stream);
    private static native void freeStreamNative(long stream);

    /** Explicitly shared core. Translators retain their own native reference. */
    public static final class Core implements Closeable {
        private long handle;
        public Core(String path) {
            if (path == null) throw new NullPointerException("path");
            handle = coreNative(path);
            if (handle == 0) throw new IllegalStateException("Could not load core");
        }
        private synchronized long open(String src, String srcIn, String dst, String dstOut) {
            if (handle == 0) throw new IllegalStateException("Core is closed");
            return openSharedNative(handle, src, srcIn, dst, dstOut);
        }
        public synchronized void close() {
            if (handle != 0) { freeCoreNative(handle); handle = 0; }
        }
    }
    public TinyTranslate(String core, String src, String srcIn, String dst, String dstOut) {
        handle = openNative(core, src, srcIn, dst, dstOut);
        if (handle == 0) throw new IllegalStateException("Could not load translator");
    }
    public TinyTranslate(Core core, String src, String srcIn, String dst, String dstOut) {
        if (core == null) throw new NullPointerException("core");
        handle = core.open(src, srcIn, dst, dstOut);
        if (handle == 0) throw new IllegalStateException("Could not load translator");
    }
    private void ready() {
        if (handle == 0) throw new IllegalStateException("Translator is closed");
        if (active != null) throw new IllegalStateException("Close active stream first");
    }
    public synchronized void setThreads(int threads) {
        if (threads < 0) throw new IllegalArgumentException("negative thread count");
        ready(); threadsNative(handle, threads);
    }
    public synchronized String translate(String text, int beam, int controls) {
        return translate(text, new TranslationOptions.Builder().beamSize(beam).controls(controls).build());
    }
    public String translate(String text) { return translate(text, TranslationOptions.DEFAULT); }
    public synchronized String translate(String text, TranslationOptions options) {
        if (options == null || text == null) throw new NullPointerException();
        ready();
        byte[] result = translateNative(handle, text.getBytes(StandardCharsets.UTF_8), options.beam, options.controls, options.html, options.lengthPenalty, options.maxTokensPerChunk);
        if (result == null) throw new IllegalStateException("Translation failed");
        return new String(result, StandardCharsets.UTF_8);
    }
    /**
     * Create an experimental latest-input-wins session. Do not use this translator for
     * another request while the session is translating; close the session before reuse.
     */
    public IncrementalTranslationSession incremental(TranslationOptions options,
            IncrementalTranslationSession.Listener listener) {
        if (options == null || listener == null) throw new NullPointerException();
        synchronized (this) {
            if (handle == 0) throw new IllegalStateException("Translator is closed");
            if (active != null) throw new IllegalStateException("Close active stream first");
        }
        return new IncrementalTranslationSession(this, options, listener);
    }

    public Stream stream(String text, int beam, int controls, boolean html) {
        return stream(text, new TranslationOptions.Builder().beamSize(beam).controls(controls).html(html).build());
    }
    /** Stream with the same options as translate. */
    public synchronized Stream stream(String text, TranslationOptions opts) {
        if (text == null || opts == null) throw new NullPointerException();
        ready();
        long s = streamNative(handle, text.getBytes(StandardCharsets.UTF_8), opts.beam, opts.controls, opts.html, opts.lengthPenalty, opts.maxTokensPerChunk);
        if (s == 0) throw new IllegalStateException("Could not start stream");
        active = new Stream(s);
        return active;
    }
    /** Cumulative text, not deltas. Null indicates completion. Close even on early exit. */
    public final class Stream implements Closeable {
        private long stream;
        private Stream(long s) { stream = s; }
        /** Number of generated tokens so far. */
        public long tokenCount() {
            synchronized (TinyTranslate.this) { return stream == 0 ? 0 : tokenCountNative(stream); }
        }
        public String next() {
            synchronized (TinyTranslate.this) {
                if (stream == 0) return null;
                byte[] result = nextNative(stream);
                if (result == null) { close(); return null; }
                return new String(result, StandardCharsets.UTF_8);
            }
        }
        public void close() {
            synchronized (TinyTranslate.this) {
                if (stream != 0) { freeStreamNative(stream); stream = 0; }
                if (active == this) active = null;
            }
        }
    }
    public synchronized void close() {
        if (active != null) active.close();
        if (handle != 0) { closeNative(handle); handle = 0; }
    }
}

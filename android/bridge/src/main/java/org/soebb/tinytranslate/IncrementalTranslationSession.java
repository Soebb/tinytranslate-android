package org.soebb.tinytranslate;

import java.io.Closeable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Experimental latest-input-wins translation session.
 *
 * Each update replaces the complete source snapshot. A newer revision makes the current
 * stream obsolete; cancellation is cooperative between native decode steps. The model
 * architecture is unchanged and each revision starts a fresh native stream.
 *
 * Listener callbacks run on this session's worker thread. Text is cumulative and must
 * replace the previously displayed text, not be appended.
 */
public final class IncrementalTranslationSession implements Closeable {
    public interface Listener {
        void onUpdate(Result result);
        default void onError(long revision, Throwable error) {}
    }

    public static final class Result {
        public final long revision;
        public final String text;
        /** Best-effort common prefix shared by successive snapshots in this revision. */
        public final String stablePrefix;
        public final boolean finalResult;

        private Result(long revision, String text, String stablePrefix, boolean finalResult) {
            this.revision = revision;
            this.text = text;
            this.stablePrefix = stablePrefix;
            this.finalResult = finalResult;
        }
    }

    private final TinyTranslate translator;
    private final TranslationOptions options;
    private final Listener listener;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "TinyTranslate-Incremental");
        t.setDaemon(true);
        return t;
    });
    private final Object lock = new Object();

    private String latestInput = "";
    private long revision;
    private boolean pending;
    private boolean finalInput;
    private boolean running;
    private boolean closed;

    public IncrementalTranslationSession(TinyTranslate translator,
                                         TranslationOptions options,
                                         Listener listener) {
        if (translator == null || options == null || listener == null) {
            throw new NullPointerException();
        }
        this.translator = translator;
        this.options = options;
        this.listener = listener;
    }

    /** Replace the current input snapshot and start a new translation revision. */
    public long update(String completeInput) {
        return submit(completeInput, false);
    }

    /** Replace the input snapshot and mark it complete; the resulting stream emits a final event. */
    public long finish(String completeInput) {
        return submit(completeInput, true);
    }

    private long submit(String input, boolean isFinal) {
        if (input == null) throw new NullPointerException("input");
        synchronized (lock) {
            ensureOpen();
            latestInput = input;
            finalInput = isFinal;
            revision++;
            pending = true;
            if (!running) {
                running = true;
                worker.execute(this::pump);
            }
            return revision;
        }
    }

    /** Cancel the current revision without closing this session. */
    public void cancel() {
        synchronized (lock) {
            ensureOpen();
            revision++;
            pending = false;
        }
    }

    public long revision() {
        synchronized (lock) { return revision; }
    }

    private void pump() {
        for (;;) {
            final String input;
            final long jobRevision;
            final boolean isFinal;
            synchronized (lock) {
                if (closed || !pending) {
                    running = false;
                    return;
                }
                input = latestInput;
                jobRevision = revision;
                isFinal = finalInput;
                pending = false;
            }

            TinyTranslate.Stream stream = null;
            try {
                stream = translator.stream(input, options);
                String previousSnapshot = null;
                String commonSoFar = null;
                String stablePrefix = "";
                for (;;) {
                    synchronized (lock) {
                        if (closed || revision != jobRevision) break;
                    }

                    String snapshot = stream.next();
                    if (snapshot == null) {
                        if (isCurrent(jobRevision)) {
                            notifyUpdate(new Result(jobRevision,
                                previousSnapshot == null ? "" : previousSnapshot,
                                stablePrefix, isFinal));
                        }
                        break;
                    }

                    if (commonSoFar == null) {
                        commonSoFar = snapshot;
                    } else {
                        commonSoFar = commonPrefix(commonSoFar, snapshot);
                        stablePrefix = commonSoFar;
                    }
                    previousSnapshot = snapshot;
                    if (isCurrent(jobRevision)) {
                        notifyUpdate(new Result(jobRevision, snapshot, stablePrefix, false));
                    }
                }
            } catch (Throwable error) {
                if (isCurrent(jobRevision)) {
                    try { listener.onError(jobRevision, error); } catch (Throwable ignored) {}
                }
            } finally {
                if (stream != null) stream.close();
            }
        }
    }

    private boolean isCurrent(long jobRevision) {
        synchronized (lock) { return !closed && revision == jobRevision; }
    }

    private void notifyUpdate(Result result) {
        try { listener.onUpdate(result); } catch (Throwable ignored) {}
    }

    private static String commonPrefix(String a, String b) {
        int limit = Math.min(a.length(), b.length());
        int i = 0;
        while (i < limit && a.charAt(i) == b.charAt(i)) i++;
        // Avoid returning half of a UTF-16 surrogate pair.
        if (i > 0 && i < a.length() && Character.isHighSurrogate(a.charAt(i - 1))) i--;
        return a.substring(0, i);
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("Incremental session is closed");
    }

    /** Stop accepting updates. An in-flight native decode is allowed to return before cleanup. */
    @Override public void close() {
        synchronized (lock) {
            if (closed) return;
            closed = true;
            revision++;
            pending = false;
        }
        worker.shutdown();
    }
}

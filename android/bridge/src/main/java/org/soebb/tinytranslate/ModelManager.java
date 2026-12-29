package org.soebb.tinytranslate;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.util.zip.GZIPInputStream;

/** Model storage and synchronous downloads. Call download and open on a worker thread. */
public final class ModelManager {
    public interface ProgressListener {
        /** percent is -1 when the server does not provide a length. Called on the worker thread. */
        void onProgress(String file, int percent);
    }
    private static final String BASE = "https://raw.githubusercontent.com/Soebb/tinytranslate-android/android-library/models/";
    private final File directory;

    public ModelManager(Context context) {
        this(new File(context.getApplicationContext().getFilesDir(), "tinytranslate/models"));
    }
    public ModelManager(File directory) {
        if (directory == null) throw new NullPointerException("directory");
        this.directory = directory;
    }
    public File getDirectory() { return directory; }
    /** Supported language tags, including aliases. */
    public static java.util.Set<String> supportedLanguages() { return LanguageCatalog.codes(); }
    private String[] files(String source, String target) {
        String src = LanguageCatalog.resolve(source), dst = LanguageCatalog.resolve(target);
        return new String[]{"core.ttpack", src+".ttpack", src+"_in.ttpack", dst+".ttpack", dst+"_out.ttpack"};
    }
    public boolean isInstalled(String source, String target) {
        for (String name : files(source, target)) {
            File f = new File(directory, name);
            if (!f.isFile() || f.length() == 0) return false;
        }
        return true;
    }
    /** Downloads only missing packs for the requested direction. Worker thread only. */
    public synchronized void download(String source, String target, ProgressListener listener) throws IOException {
        String[] names = files(source, target);
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create " + directory);
        for (String name : names) {
            File dest = new File(directory, name);
            if (dest.isFile() && dest.length() > 0) continue;
            download(name, dest, listener);
        }
    }
    public TinyTranslate open(String source, String target) {
        String[] names = files(source, target);
        if (!isInstalled(source, target)) throw new IllegalStateException("Models are not installed");
        return new TinyTranslate(path(names[0]), path(names[1]), path(names[2]), path(names[3]), path(names[4]));
    }
    public boolean isEnglishPersianInstalled() { return isInstalled("en", "fa"); }
    public void downloadEnglishPersian(ProgressListener listener) throws IOException { download("en", "fa", listener); }
    public TinyTranslate openEnglishPersian() { return open("en", "fa"); }
    private String path(String name) { return new File(directory, name).getAbsolutePath(); }
    private void download(String name, File dest, ProgressListener listener) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(BASE + name + ".gz").openConnection();
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        File tmp = File.createTempFile(name, ".part", directory);
        try {
            int code = conn.getResponseCode();
            if (code != 200) throw new IOException("Download " + name + ": HTTP " + code);
            long total = conn.getContentLengthLong();
            try (InputStream raw = conn.getInputStream();
                 InputStream counted = new FilterInputStream(raw) {
                     long n; int last = -2;
                     void progress(int k) {
                         if (k <= 0) return;
                         n += k;
                         int pct = total > 0 ? (int)Math.min(100, 100*n/total) : -1;
                         if (pct != last) { last = pct; if (listener != null) listener.onProgress(name, pct); }
                     }
                     public int read() throws IOException { int v=in.read(); if(v>=0) progress(1); return v; }
                     public int read(byte[] b,int off,int len) throws IOException { int v=in.read(b,off,len); progress(v); return v; }
                 };
                 GZIPInputStream gz = new GZIPInputStream(counted);
                 OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = gz.read(buf)) != -1) out.write(buf, 0, n);
            }
            if (tmp.length() == 0 || !tmp.renameTo(dest)) throw new IOException("Cannot save " + name);
        } finally { tmp.delete(); conn.disconnect(); }
    }

}

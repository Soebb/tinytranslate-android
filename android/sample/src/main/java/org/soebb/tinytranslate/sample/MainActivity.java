package org.soebb.tinytranslate.sample;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import org.soebb.tinytranslate.TinyTranslate;
import java.io.*;
import java.net.*;
import java.util.zip.GZIPInputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TinyTranslate translator;
    private EditText dir, input;
    private TextView output;
    private Button load, translate;
    public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(24,24,24,24);
        setContentView(layout);
        dir = new EditText(this);
        dir.setSingleLine(true);
        dir.setText(new File(getExternalFilesDir(null),"models").getAbsolutePath());
        layout.addView(dir);
        load = new Button(this); load.setText("Download / load English → Persian"); layout.addView(load);
        input = new EditText(this); input.setHint("English text"); input.setText("Hello world"); layout.addView(input);
        translate = new Button(this); translate.setText("Translate"); translate.setEnabled(false); layout.addView(translate);
        output = new TextView(this); layout.addView(output);
        load.setOnClickListener(v -> {
            String p=dir.getText().toString();
            load.setEnabled(false); translate.setEnabled(false);
            worker.execute(() -> {
                try {
                    if(translator!=null) { translator.close(); translator=null; }
                    downloadModels(new File(p));
                    translator=new TinyTranslate(p+"/core.ttpack",p+"/en.ttpack",p+"/en_in.ttpack",p+"/fa.ttpack",p+"/fa_out.ttpack");
                    runOnUiThread(() -> { output.setText("Loaded"); translate.setEnabled(true); load.setEnabled(true); });
                } catch(Exception e) { runOnUiThread(() -> { output.setText(e.toString()); load.setEnabled(true); }); }
            });
        });
        translate.setOnClickListener(v -> {
            String s=input.getText().toString(); translate.setEnabled(false);
            worker.execute(() -> {
                try { String result=translator.translate(s,2,0); runOnUiThread(() -> { output.setText(result); translate.setEnabled(true); }); }
                catch(Exception e) { runOnUiThread(() -> { output.setText(e.toString()); translate.setEnabled(true); }); }
            });
        });
    }

    private void downloadModels(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir);
        String[] names={"core.ttpack","en.ttpack","en_in.ttpack","fa.ttpack","fa_out.ttpack"};
        String base="https://raw.githubusercontent.com/Soebb/tinytranslate-android/android-library/models/";
        for (int i=0;i<names.length;i++) {
            File dest=new File(dir,names[i]);
            if (dest.isFile() && dest.length()>0) continue;
            final String name=names[i];
            HttpURLConnection conn=(HttpURLConnection)new URL(base+name+".gz").openConnection();
            conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
            File tmp=new File(dir,name+".part");
            try {
                int code=conn.getResponseCode();
                if(code!=200) throw new IOException("Download "+name+": HTTP "+code);
                long total=conn.getContentLengthLong(), count=0;
                try (InputStream raw=conn.getInputStream();
                     InputStream counted=new FilterInputStream(raw) {
                         long n=0; int last=-1;
                         private void progress(int k) {
                             if(k<=0) return;
                             n+=k;
                             int pct=total>0?(int)(100*n/total):-1;
                             if(pct!=last) { last=pct; final int v=pct; runOnUiThread(() -> output.setText("Downloading "+name+" "+(v<0?"":v+"%"))); }
                         }
                         public int read() throws IOException { int v=in.read(); if(v>=0) progress(1); return v; }
                         public int read(byte[] b,int off,int len) throws IOException { int v=in.read(b,off,len); progress(v); return v; }
                     };
                     GZIPInputStream gz=new GZIPInputStream(counted);
                     OutputStream out=new FileOutputStream(tmp)) {
                    byte[] buf=new byte[65536]; int n;
                    while((n=gz.read(buf))!=-1) out.write(buf,0,n);
                }
                if(tmp.length()==0 || !tmp.renameTo(dest)) throw new IOException("Cannot save "+name);
            } catch(IOException e) { tmp.delete(); throw e; }
            finally { conn.disconnect(); }
        }
    }

    protected void onDestroy() {
        worker.execute(() -> { if(translator!=null) translator.close(); });
        worker.shutdown(); super.onDestroy();
    }
}

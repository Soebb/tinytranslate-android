package org.soebb.tinytranslate.sample;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import org.soebb.tinytranslate.TinyTranslate;
import org.soebb.tinytranslate.ModelManager;
import java.io.*;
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
                    ModelManager models = new ModelManager(new File(p));
                    models.downloadEnglishPersian((name, percent) -> runOnUiThread(() -> output.setText("Downloading " + name + (percent < 0 ? "" : " " + percent + "%"))));
                    translator = models.openEnglishPersian();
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

    protected void onDestroy() {
        worker.execute(() -> { if(translator!=null) translator.close(); });
        worker.shutdown(); super.onDestroy();
    }
}

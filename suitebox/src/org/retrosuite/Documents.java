package org.retrosuite;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.Locale;

/** Documents: les carpetes i les notes pròpies de Suitebox, dins una finestra. Els fitxers de text s'obren a Notes. */
public class Documents extends Activity {
    private String language;
    private LinearLayout body;
    private Carpetes folders;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) { recreate(); return; }
        if (body != null) build();                                  // la llista pot haver canviat
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Mac.dp(this, 8), Mac.dp(this, 8), Mac.dp(this, 8), Mac.dp(this, 8));
        LinearLayout window = Mac.window(this, "Documents", () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(Mac.dp(this, 18), Mac.dp(this, 18), Mac.dp(this, 12), Mac.dp(this, 12));
        desk.addView(window, wp);
        setContentView(desk);
        build();
    }

    private void build() {
        if (folders == null) {
            Suite.notes();
            body.removeAllViews();
            folders = new Carpetes(this, this::open, () -> Mac.home(this));
            body.addView(folders, new LinearLayout.LayoutParams(-1, -1));
        }
        folders.show();
    }

    private static final String[] TEXT = {"txt", "md", "csv", "json", "log", "xml", "html", "htm", "ini", "conf", "cfg", "yml", "yaml",
            "org", "tex", "py", "sh", "java", "c", "h", "js", "css", "gmi", "toml", "rst"};

    private void open(File f) {
        String n = f.getName().toLowerCase(Locale.ROOT);
        int dot = n.lastIndexOf('.');
        String ext = dot < 0 ? "" : n.substring(dot + 1);
        boolean text = ext.isEmpty();
        for (String t : TEXT) if (t.equals(ext)) text = true;
        if (ext.equals("png")) {
            startActivity(new Intent(Mac.SUITE).setClassName(getPackageName(), getPackageName() + ".Pinta")
                    .putExtra("fitxer", f.getPath()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            return;
        }
        if (ext.equals("mp4")) {                                   // el reprodueix el visor del telèfon
            Mac.start(this, new Intent(Intent.ACTION_VIEW).setDataAndType(Envia.of(f), "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            return;
        }
        if (!text) { Mac.toast(this, getString(R.string.no_app)); return; }
        startActivity(new Intent(Mac.SUITE).setClassName(getPackageName(), getPackageName() + ".Editor")
                .putExtra("fitxer", f.getPath()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    @Override public void onBackPressed() {
        if (folders != null) folders.up(); else Mac.home(this);
    }
}

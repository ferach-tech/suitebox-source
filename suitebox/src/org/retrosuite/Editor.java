package org.retrosuite;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Editor de text simple per a les notes de Suitebox;
    el que s'està escrivint queda guardat com a esborrany encara que no s'hagi desat. */
public class Editor extends Activity {
    private static final int MAX = 512 * 1024;
    private EditText text;
    private TextView title;
    private SharedPreferences prefs;
    private boolean dirty, loading;
    private Dialog open;
    private LinearLayout body, page, files;
    private Carpetes folders;
    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) { recreate(); return; }
        if (files.getVisibility() == View.VISIBLE) browse();          // la llista pot haver canviat
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        prefs = getSharedPreferences("editor", MODE_PRIVATE);
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(10), dp(8), dp(10), dp(8));
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        files = new LinearLayout(this);
        files.setOrientation(LinearLayout.VERTICAL);
        files.setVisibility(View.GONE);
        body.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(files, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout buttons = new LinearLayout(this);
        button(buttons, R.string.ed_new, () -> unlessUnsaved(this::blank));
        button(buttons, R.string.ed_open, () -> unlessUnsaved(this::pick));
        button(buttons, R.string.ed_save, this::save);
        page.addView(buttons);
        title = Mac.text(this, "", 13, true);
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        title.setPadding(dp(4), dp(8), dp(4), dp(6));
        page.addView(title);
        text = new EditText(this);
        text.setTypeface(Mac.mono);
        text.setTextSize(15);
        text.setTextColor(Color.BLACK);
        text.setGravity(Gravity.TOP | Gravity.START);
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        text.setBackground(Mac.box(this, Color.WHITE));
        text.setPadding(dp(10), dp(10), dp(10), dp(10));
        text.setSaveEnabled(false);
        text.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { if (!loading && !dirty) { dirty = true; name(); } }
        });
        page.addView(text, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout window = Mac.window(this, getString(R.string.ed_title), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        setContentView(desk);
        if (!prefs.getBoolean("dirty", false)) prefs.edit().remove("uri").remove("name").apply();
        load(prefs.getBoolean("dirty", false) ? read(draft()) : "");
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
        fromDocuments(getIntent());
        dirty = prefs.getBoolean("dirty", false);
        name();
    }

    @Override protected void onPause() { keep(); super.onPause(); }

    /** Privadesa: en sortir, el text es desa sol i Notes torna a sortir en blanc. */
    @Override protected void onStop() {
        super.onStop();
        if (isChangingConfigurations()) return;
        if (open != null) open.dismiss();
        close();
        if (dirty && !text.getText().toString().trim().isEmpty() && !autosave()) return;     // si no es pot desar, no es perd
        blank();
    }

    private boolean autosave() {
        String uri = prefs.getString("uri", "");
        // si a Documents li han canviat el nom o l'han tret, no es torna a crear amb el nom vell
        if (!uri.isEmpty() && new File(Uri.parse(uri).getPath()).isFile() && write(Uri.parse(uri))) return true;
        File dir = home();
        File f = free(dir, clean(text.getText().toString().trim().split("\n", 2)[0]));
        prefs.edit().putString("uri", Uri.fromFile(f).toString()).putString("name", f.getName()).apply();
        return write(Uri.fromFile(f));
    }

    /** Un nom que no trepitgi cap altra nota. */
    private static File free(File dir, String n) {
        if (n.isEmpty()) n = "nota";
        File f = new File(dir, n + ".txt");
        for (int i = 2; f.exists(); i++) f = new File(dir, n + " " + i + ".txt");
        return f;
    }

    @Override public void onBackPressed() {
        if (files.getVisibility() != View.VISIBLE) Mac.home(this);
        else if (folders != null) folders.up();
        else close();
    }

    private int dp(float v) { return Mac.dp(this, v); }
    private void toast(int s) { Mac.toast(this, getString(s)); }

    private void button(LinearLayout row, int label, Runnable r) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        row.addView(Mac.button(this, getString(label), r), p);
    }

    private File draft() { return new File(getFilesDir(), "esborrany.txt"); }

    private static String read(File f) {
        try (InputStream in = new FileInputStream(f)) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        catch (IOException e) { return ""; }
    }

    private void keep() {
        File tmp = new File(getFilesDir(), "esborrany.tmp");
        try (OutputStream o = new FileOutputStream(tmp)) { o.write(text.getText().toString().getBytes(StandardCharsets.UTF_8)); }
        catch (IOException e) { toast(R.string.ed_cannot_save); return; }
        if (tmp.renameTo(draft())) prefs.edit().putBoolean("dirty", dirty).apply();
    }

    private void load(String s) {
        loading = true;
        text.setText(s);
        loading = false;
    }

    private void name() {
        String n = prefs.getString("name", "");
        title.setText((n.isEmpty() ? getString(R.string.ed_untitled) : n) + (dirty ? " *" : ""));
    }

    private void unlessUnsaved(Runnable r) {
        if (!dirty || text.length() == 0 && prefs.getString("uri", "").isEmpty()) { r.run(); return; }
        dialog(Mac.text(this, getString(R.string.ed_unsaved), 15, false), getString(R.string.ed_discard), r);
    }

    private void blank() {
        prefs.edit().remove("uri").remove("name").apply();
        load(""); dirty = false; name(); keep();
    }

    private void pick() {
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(text.getWindowToken(), 0);
        page.setVisibility(View.GONE);
        files.setVisibility(View.VISIBLE);
        browse();
    }

    private void browse() {
        if (folders == null) {
            Suite.notes();
            folders = new Carpetes(this, this::openFile, this::close);
            files.addView(folders, new LinearLayout.LayoutParams(-1, -1));
        }
        folders.show();
    }

    private void close() {
        files.setVisibility(View.GONE);
        page.setVisibility(View.VISIBLE);
    }

    private void openFile(File f) {
        if (take(Uri.fromFile(f), f.getName())) close();
    }

    /** Desa sempre demana el nom. */
    private void save() { askName(home()); }

    /** La carpeta de les notes, dins Suitebox. */
    private File home() { return Suite.notes(); }

    private void askName(File dir) {
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setTypeface(Mac.mono);
        e.setTextSize(15);
        e.setTextColor(Color.BLACK);
        e.setBackground(Mac.box(this, Color.WHITE));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        String uri = prefs.getString("uri", ""), old = uri.isEmpty() ? "" : prefs.getString("name", "");
        String first = clean(text.getText().toString().trim().split("\n", 2)[0]);
        String offered = !old.isEmpty() ? (old.endsWith(".txt") ? old.substring(0, old.length() - 4) : old) : first.isEmpty() ? "nota" : first;
        e.setText(offered);
        e.selectAll();
        dialog(e, getString(R.string.ed_save), () -> {
            String typed = e.getText().toString().trim();
            // el mateix nom: es desa al fitxer que ja era obert, sigui on sigui
            if (!old.isEmpty() && typed.equals(offered) && write(Uri.parse(uri))) return;
            String n = clean(typed);
            if (n.toLowerCase().endsWith(".txt")) n = n.substring(0, n.length() - 4);
            File f = free(dir, n);
            String before = prefs.getString("name", "");
            prefs.edit().putString("uri", Uri.fromFile(f).toString()).putString("name", f.getName()).apply();
            if (!write(Uri.fromFile(f))) { prefs.edit().putString("uri", uri).putString("name", before).apply(); name(); toast(R.string.ed_cannot_save); }
        });
        e.requestFocus();
    }

    private static String clean(String s) {
        s = s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("^[. ]+", "").trim();
        return s.length() > 40 ? s.substring(0, 40).trim() : s;
    }

    private void dialog(View content, String ok, Runnable r) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(14), dp(14), dp(14), dp(14));
        v.addView(content);
        LinearLayout h = new LinearLayout(this);
        h.setPadding(0, dp(14), 0, 0);
        h.setGravity(Gravity.END);
        h.addView(Mac.button(this, ok, () -> { d.dismiss(); r.run(); }));
        v.addView(h);
        d.setContentView(Mac.window(this, getString(R.string.ed_title), d::dismiss, v));
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        open = d;
        d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(48), -2);
        Dedins.dialog(d);
    }

    private boolean write(Uri u) {
        try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
            o.write(text.getText().toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { return false; }
        dirty = false; name(); keep(); toast(R.string.ed_saved);
        return true;
    }

    private void remember(Uri u) {
        prefs.edit().putString("uri", u.toString()).putString("name", new File(u.getPath()).getName()).apply();
    }

    /** Documents hi envia un fitxer de text per obrir-lo. */
    private void fromDocuments(Intent i) {
        String path = i == null ? null : i.getStringExtra("fitxer");
        if (path == null) return;
        i.removeExtra("fitxer");
        File f = new File(path);
        take(Uri.fromFile(f), f.getName());
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        fromDocuments(i);
    }

    private boolean take(Uri u, String name) {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            byte[] all = in.readNBytes(MAX + 1);
            // mai un fitxer a mitges o que no sigui text: en desar-lo es faria malbé
            if (all.length > MAX) { toast(R.string.ed_cannot_open); return false; }
            String s = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(all)).toString();
            if (s.indexOf('\0') >= 0) { toast(R.string.ed_cannot_open); return false; }
            remember(u);
            if (name != null) prefs.edit().putString("name", name).apply();
            load(s); dirty = false; name(); keep();
            return true;
        } catch (Exception e) { toast(R.string.ed_cannot_open); return false; }
    }
}

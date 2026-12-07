package org.retrosuite;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Les carpetes de Suitebox com a icones, dins la mateixa finestra. Tap sostingut: triar, per enviar o esborrar. */
final class Carpetes extends LinearLayout {
    private final Activity a;
    private final File root = Suite.docs();
    private final Consumer<File> chosen;
    private final Runnable done;
    private File here = root;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile int asked;                 // la cerca vigent; les anteriors s'abandonen
    private boolean searching;
    private String wanted = "";
    private final Set<File> picked = new LinkedHashSet<>();           // el que hi ha triat
    private LinearLayout bar;
    private static final int MOST = 200, ICON = 56;

    Carpetes(Activity a, Consumer<File> chosen, Runnable done) {
        super(a);
        this.a = a; this.chosen = chosen; this.done = done;
        setOrientation(VERTICAL);
    }

    /** Puja una carpeta; des de dalt de tot, torna al text. */
    void up() {
        if (!picked.isEmpty()) { picked.clear(); show(); return; }
        if (searching) { searching = false; asked++; show(); return; }
        if (here.equals(root)) { done.run(); return; }
        here = here.getParentFile();
        show();
    }

    /** Obre directament una carpeta. */
    void into(File dir) { here = dir; show(); }

    void show() {
        removeAllViews();
        // els tres botons van a les mateixes columnes que les carpetes, i tan amples com elles
        LinearLayout top = new LinearLayout(a);
        TextView back = Mac.button(a, "‹", this::up);
        TextView glass = Mac.button(a, "\u2007", () -> { searching = !searching; asked++; show(); });
        glass.setForeground(new Lupa(glass));
        glass.setContentDescription("Lupa");
        TextView close = Mac.button(a, "\u00d7", done);
        int n = columns();
        for (int i = 0; i < n; i++) {
            FrameLayout cell = new FrameLayout(a);
            TextView t = i == 0 ? back : i == n - 1 ? close : i == (n - 1) / 2 ? glass : null;
            if (t != null) {
                bare(t);
                if (t == close) t.setTextSize(36);          // el signe × és més petit que la fletxa a la mateixa mida
                cell.addView(t, new FrameLayout.LayoutParams(dp(ICON * 25.6f / 32), dp(46), Gravity.CENTER_HORIZONTAL));
            }
            top.addView(cell, new LayoutParams(0, dp(46), 1));
        }
        addView(top, new LayoutParams(-1, -2));
        if (searching) { search(); return; }
        if (!here.equals(root)) {                 // a dalt de tot no cal dir on som
            TextView path = Mac.text(a, here.getPath().substring(root.getPath().length() + 1).replace("/", " \u203a "), 13, true);
            path.setSingleLine();
            path.setEllipsize(TextUtils.TruncateAt.START);
            path.setPadding(dp(4), dp(8), dp(4), 0);
            addView(path);
        }
        File[] all = here.listFiles(f -> !f.isHidden());
        List<File> list = new ArrayList<>(all == null ? Collections.emptyList() : Arrays.asList(all));
        sort(list);
        addView(grid(list), new LayoutParams(-1, 0, 1));
        bar = new LinearLayout(a);
        addView(bar, new LayoutParams(-1, -2));
        buttons();
    }

    /** Sense requadre: només el signe, que s'apaga mentre es prem. */
    private void bare(TextView t) {
        t.setBackground(null);
        t.setPadding(0, 0, 0, 0);
        t.setTextSize(28);
        t.setOnTouchListener((v, e) -> {
            boolean down = e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE;
            v.setAlpha(down ? 0.35f : 1);
            return false;
        });
    }

    private static void sort(List<File> l) {
        l.sort((x, y) -> x.isDirectory() != y.isDirectory() ? (x.isDirectory() ? -1 : 1) : x.getName().compareToIgnoreCase(y.getName()));
    }

    private void search() {
        EditText e = new EditText(a);
        e.setSingleLine();
        e.setTypeface(Mac.mono);
        e.setTextSize(15);
        e.setTextColor(Color.BLACK);
        e.setBackground(Mac.box(a, Color.WHITE));
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        e.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        LayoutParams p = new LayoutParams(-1, -2);
        p.topMargin = dp(8);
        addView(e, p);
        FrameLayout found = new FrameLayout(a);
        addView(found, new LayoutParams(-1, 0, 1));
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(Editable s) { wanted = s.toString(); look(wanted, found); }
        });
        e.setText(wanted);
        e.setSelection(e.length());
        e.requestFocus();
        e.postDelayed(() -> a.getSystemService(InputMethodManager.class).showSoftInput(e, 0), 200);
    }

    /** Sense majúscules ni accents. */
    private static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{Mn}", "").toLowerCase(Locale.ROOT);
    }

    /** Busca per nom als documents de Suitebox, a poc a poc cap endins. */
    private void look(String text, FrameLayout found) {
        int mine = ++asked;
        String q = plain(text.trim());
        found.removeAllViews();
        if (q.isEmpty()) return;
        ui.postDelayed(() -> {
            if (mine != asked) return;
            worker.execute(() -> {
                List<File> hits = new ArrayList<>();
                ArrayDeque<File> queue = new ArrayDeque<>();
                queue.add(root);
                while (!queue.isEmpty() && hits.size() < MOST && mine == asked) {
                    File[] all = queue.poll().listFiles(f -> !f.isHidden());
                    if (all == null) continue;
                    for (File f : all) {
                        if (hits.size() < MOST && plain(f.getName()).contains(q)) hits.add(f);
                        if (f.isDirectory() && !Files.isSymbolicLink(f.toPath())) queue.add(f);
                    }
                }
                sort(hits);
                ui.post(() -> {
                    if (mine != asked) return;
                    found.removeAllViews();
                    found.addView(hits.isEmpty() ? Mac.text(a, "\u2014", 18, true) : grid(hits));
                });
            });
        }, 300);
    }

    private GridView grid(List<File> list) {
        GridView grid = new GridView(a);
        grid.setNumColumns(columns());
        grid.setVerticalSpacing(dp(10));
        grid.setPadding(0, dp(10), 0, 0);
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                File f = list.get(i);
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                // els documents porten la mateixa icona que Notes a la llista
                cell.addView(f.isDirectory() ? new Icona(a) : image(f) ? thumb(f) : new Dibuix(a, "org.retrosuite.Editor", false), new LayoutParams(dp(ICON), dp(ICON)));
                TextView t = Mac.text(a, f.getName(), 11, false);
                t.setGravity(Gravity.CENTER_HORIZONTAL);
                t.setLines(2);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(dp(3), dp(3), dp(3), 0);
                cell.addView(t, new LayoutParams(-1, -2));
                if (picked.contains(f)) {                              // triat: fons negre i nom en blanc
                    cell.setBackgroundColor(Color.BLACK);
                    t.setTextColor(Color.WHITE);
                }
                return cell;
            }
        });
        grid.setOnItemClickListener((p, v, i, id) -> {
            File f = list.get(i);
            if (!picked.isEmpty()) { toggle(f, grid); return; }
            a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(), 0);
            searching = false; asked++;
            if (f.isDirectory()) { here = f; show(); } else { show(); chosen.accept(f); }
        });
        grid.setOnItemLongClickListener((p, v, i, id) -> {
            File f = list.get(i);
            if (searching) { searching = false; asked++; show(); choose(f, null); }
            else if (!picked.isEmpty()) toggle(f, grid);
            else choose(f, grid);
            return true;
        });
        return grid;
    }

    private void create() {
        EditText e = new EditText(a);
        e.setSingleLine();
        e.setTypeface(Mac.mono);
        e.setTextSize(15);
        e.setTextColor(Color.BLACK);
        e.setBackground(Mac.box(a, Color.WHITE));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        dialog(e, a.getString(R.string.ed_save), () -> {
            String n = e.getText().toString().replaceAll("[\\\\/\\p{Cntrl}]", " ").replaceAll("^[. ]+", "").trim();
            if (!n.isEmpty() && !new File(here, n).mkdir()) Mac.toast(a, a.getString(R.string.ed_cannot_save));
            show();
        });
        e.requestFocus();
    }

    static boolean video(File f) { return f.getName().endsWith(".mp4"); }

    static boolean image(File f) { return f.getName().toLowerCase(Locale.ROOT).endsWith(".png"); }

    /** El dibuix mateix, en petit i emmarcat. */
    private View thumb(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 8;
        ImageView v = new ImageView(a);
        v.setImageBitmap(BitmapFactory.decodeFile(f.getPath(), o));
        v.setBackground(Mac.box(a, Color.WHITE));
        v.setPadding(dp(3), dp(3), dp(3), dp(3));
        return v;
    }

    /** Les carpetes que hi són sempre: ni es trien ni canvien de nom. */
    private boolean fixed(File f) {
        for (String n : new String[]{"notes", "dibuixos", "fotos", "videos"}) if (f.equals(new File(root, n))) return true;
        return false;
    }

    /** Tap sostingut: seleccionar o canviar el nom. */
    private void choose(File f, GridView grid) {
        Dialog[] d = new Dialog[1];
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(VERTICAL);
        v.setPadding(dp(14), dp(14), dp(14), dp(14));
        if (fixed(f)) {                                  // les carpetes de les apps: ni nom nou ni esborrar, només l'avís
            v.addView(Mac.button(a, a.getString(R.string.ed_rename), () -> { d[0].dismiss(); Mac.toast(a, a.getString(R.string.ed_norename)); }), new LayoutParams(-1, -2));
            LayoutParams below = new LayoutParams(-1, -2);
            below.topMargin = dp(10);
            v.addView(Mac.button(a, a.getString(R.string.remove), () -> { d[0].dismiss(); Mac.toast(a, a.getString(R.string.ed_keep)); }), below);
            d[0] = Mac.dialog(a, f.getName(), v);
            return;
        }
        v.addView(Mac.button(a, a.getString(R.string.ed_select), () -> {
            d[0].dismiss();
            if (grid != null) toggle(f, grid); else { picked.add(f); show(); }
        }), new LayoutParams(-1, -2));
        LayoutParams p = new LayoutParams(-1, -2);
        p.topMargin = dp(10);
        v.addView(Mac.button(a, a.getString(R.string.ed_rename), () -> { d[0].dismiss(); rename(f); }), p);
        LayoutParams q = new LayoutParams(-1, -2);
        q.topMargin = dp(10);
        v.addView(Mac.button(a, a.getString(R.string.remove), () -> { d[0].dismiss(); picked.add(f); confirm(); }), q);
        d[0] = Mac.dialog(a, f.getName(), v);
    }

    private void rename(File f) {
        String old = f.getName();
        int dot = f.isFile() ? old.lastIndexOf('.') : -1;
        String end = dot > 0 ? old.substring(dot) : "";             // l'extensió es conserva
        EditText e = new EditText(a);
        e.setSingleLine();
        e.setTypeface(Mac.mono);
        e.setTextSize(15);
        e.setTextColor(Color.BLACK);
        e.setBackground(Mac.box(a, Color.WHITE));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        e.setText(old.substring(0, old.length() - end.length()));
        e.setSelection(e.length());
        dialog(e, a.getString(R.string.ed_save), () -> {
            String n = e.getText().toString().replaceAll("[\\\\/\\p{Cntrl}]", " ").replaceAll("^[. ]+", "").trim();
            if (n.isEmpty() || (n + end).equals(old)) return;
            File to = new File(f.getParentFile(), n + end);
            if (to.exists() || !f.renameTo(to)) Mac.toast(a, a.getString(R.string.ed_cannot_save));       // mai no se'n trepitja un altre
            show();
        });
        e.requestFocus();
    }

    private void toggle(File f, GridView grid) {
        if (fixed(f)) return;
        if (!picked.remove(f)) picked.add(f);
        ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
        buttons();
    }

    /** A baix: carpeta nova, o enviar i treure el que s'ha triat. */
    private void buttons() {
        if (bar == null) return;
        bar.removeAllViews();
        if (picked.isEmpty()) { bar.addView(Mac.button(a, "+", this::create), new LayoutParams(-1, -2)); return; }
        for (File f : picked) if (f.isFile()) {
            LayoutParams p = new LayoutParams(0, -2, 1);
            p.rightMargin = dp(8);
            bar.addView(Mac.button(a, a.getString(R.string.ed_send), this::send), p);
            LayoutParams q = new LayoutParams(0, -2, 1);
            q.rightMargin = dp(8);
            bar.addView(Mac.button(a, a.getString(R.string.ed_pin), this::pin), q);
            break;
        }
        bar.addView(Mac.button(a, a.getString(R.string.remove), this::confirm), new LayoutParams(0, -2, 1));
        for (int i = 0; i < bar.getChildCount(); i++) {                  // cada rètol en una línia, tinguin l'idioma que tinguin
            TextView t = (TextView) bar.getChildAt(i);
            t.setSingleLine();
            t.setPadding(dp(4), t.getPaddingTop(), dp(4), t.getPaddingBottom());
            t.setAutoSizeTextTypeUniformWithConfiguration(10, 18, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            t.getLayoutParams().height = dp(46);
            t.setGravity(Gravity.CENTER);
        }
    }

    /** Una nota va com a text (així arriba com un missatge); més d'una, com a fitxers. */
    private void send() {
        ArrayList<Uri> all = new ArrayList<>();
        List<File> files = new ArrayList<>();
        for (File f : picked) if (f.isFile()) { files.add(f); all.add(Envia.of(f)); }
        if (files.isEmpty()) return;
        Intent i = new Intent(all.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE).setType(files.stream().noneMatch(f -> image(f) || video(f)) ? "text/plain" : files.stream().allMatch(Carpetes::image) ? "image/png" : files.stream().allMatch(Carpetes::video) ? "video/mp4" : "*/*");
        try {
            if (all.size() == 1 && !image(files.get(0)) && !video(files.get(0)) && files.get(0).length() < 100_000)
                i.putExtra(Intent.EXTRA_TEXT, new String(Files.readAllBytes(files.get(0).toPath()), StandardCharsets.UTF_8));
            else {
                ClipData clip = ClipData.newRawUri("", all.get(0));
                for (int n = 1; n < all.size(); n++) clip.addItem(new ClipData.Item(all.get(n)));
                i.setClipData(clip);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                if (all.size() == 1) i.putExtra(Intent.EXTRA_STREAM, all.get(0));
                else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, all);
            }
        } catch (java.io.IOException e) { Mac.toast(a, a.getString(R.string.ed_cannot_open)); return; }
        picked.clear();
        show();
        a.startActivity(Intent.createChooser(i, null));
    }

    /** Les notes triades, en una sola finestra a la pantalla d'inici. */
    private void pin() {
        for (File f : picked) if (image(f)) {                          // un dibuix va sol a la seva finestra
            picked.clear();
            show();
            Paper.pin(a, f.getName().replaceFirst("\\.png$", ""), "", f.getPath());
            return;
        }
        StringBuilder text = new StringBuilder();
        String title = "";
        int n = 0;
        try {
            for (File f : picked) if (f.isFile()) {
                if (n++ == 0) title = f.getName().replaceFirst("\\.txt$", ""); else text.append("\n\n");
                text.append(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim());
            }
        } catch (java.io.IOException e) { Mac.toast(a, a.getString(R.string.ed_cannot_open)); return; }
        if (n == 0) return;
        String file = n == 1 ? picked.stream().filter(File::isFile).findFirst().get().getPath() : "";      // d'una sola nota: els canvis hi tornen
        picked.clear();
        show();
        Paper.pin(a, n > 1 ? a.getString(R.string.ed_title) : title, text.toString(), file);
    }

    private void confirm() {
        show();                                  // el que s'ha de treure es veu marcat
        File first = picked.iterator().next();
        File[] inside = first.listFiles();
        String what = picked.size() > 1 ? String.valueOf(picked.size())
                : first.getName() + (inside != null && inside.length > 0 ? " (" + inside.length + ")" : "");     // quantes coses hi ha a dins
        dialog(Mac.text(a, what, 15, true), a.getString(R.string.remove), () -> {
            for (File f : picked) Paperera.take(a, f);
            picked.clear();
            show();
        });
    }


    private void dialog(View content, String ok, Runnable r) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(VERTICAL);
        v.setPadding(dp(14), dp(14), dp(14), dp(14));
        v.addView(content);
        LinearLayout h = new LinearLayout(a);
        h.setPadding(0, dp(14), 0, 0);
        h.setGravity(Gravity.END);
        h.addView(Mac.button(a, ok, () -> { d.dismiss(); r.run(); }));
        v.addView(h);
        d.setContentView(Mac.window(a, "Documents", d::dismiss, v));
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels - dp(48), -2);
        Dedins.dialog(d);
    }

    private int columns() { return a.getResources().getConfiguration().screenWidthDp > 600 ? 6 : 3; }

    private int dp(float v) { return Mac.dp(a, v); }
}

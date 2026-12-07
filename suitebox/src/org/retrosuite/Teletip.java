package org.retrosuite;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Teletip: lector de feeds a l'estil del newsboat. Feeds, articles i lectura, amb els no llegits marcats. */
public class Teletip extends Activity {
    private static final int FEEDS = 0, LIST = 1, ARTICLE = 2;
    private final ExecutorService pool = Executors.newFixedThreadPool(4);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<JSONObject> feeds = new ArrayList<>();
    private final Set<String> read = new HashSet<>();
    private SharedPreferences prefs;
    private LinearLayout body;
    private int view = FEEDS, pending, listAt, feedsAt;
    private JSONObject feed, article;           // feed == null a la llista: «Tot»
    private ListView list;
    private TextView status;

    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) recreate();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        prefs = getSharedPreferences("teletip", MODE_PRIVATE);
        read.addAll(prefs.getStringSet("read", Collections.emptySet()));
        load();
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
        LinearLayout window = Mac.window(this, "Teletip", () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(32), dp(110), dp(26), dp(104));      // més curta: Suitebox es veu al voltant
        desk.addView(window, wp);
        setContentView(desk);
        show();
        if (System.currentTimeMillis() - prefs.getLong("when", 0) > 900000) refresh();
    }

    private int dp(float v) { return Mac.dp(this, v); }

    // --- dades

    private File file() { return new File(getFilesDir(), "feeds.json"); }

    private static String text(InputStream in) throws IOException {
        try (in) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    }

    private void load() {
        try {
            JSONArray a = new JSONArray(text(file().exists() ? new FileInputStream(file()) : getAssets().open("feeds.json")));
            for (int i = 0; i < a.length(); i++) feeds.add(a.getJSONObject(i));
        } catch (Exception e) { toast(getString(R.string.load_error)); }
    }

    private void save() {
        try {
            File tmp = new File(getFilesDir(), "feeds.tmp");
            try (OutputStream o = new FileOutputStream(tmp)) { o.write(new JSONArray(feeds).toString().getBytes(StandardCharsets.UTF_8)); }
            if (!tmp.renameTo(file())) throw new IOException();
        } catch (Exception e) { toast(getString(R.string.save_error)); }
    }

    private static List<JSONObject> items(JSONObject f) {
        List<JSONObject> l = new ArrayList<>();
        JSONArray a = f.optJSONArray("items");
        for (int i = 0; a != null && i < a.length(); i++) l.add(a.optJSONObject(i));
        return l;
    }

    private static String name(JSONObject f) {
        for (String k : new String[]{"title", "name", "url"}) if (!f.optString(k).isEmpty()) return f.optString(k);
        return "";
    }

    private int unread(JSONObject f) {
        int n = 0;
        for (JSONObject i : items(f)) if (!read.contains(i.optString("id"))) n++;
        return n;
    }

    private void mark(Collection<JSONObject> l) {
        for (JSONObject i : l) read.add(i.optString("id"));
        prefs.edit().putStringSet("read", new HashSet<>(read)).apply();
    }

    private void refresh() {
        if (pending > 0) return;
        List<JSONObject> all = new ArrayList<>(feeds);
        pending = all.size();
        final int[] failed = {0};
        progress();
        for (JSONObject f : all) pool.execute(() -> {
            JSONObject got = null;
            try { got = Rss.fetch(f.optString("url")); } catch (Exception e) { }
            JSONObject r = got;
            ui.post(() -> {
                try {
                    if (r == null) failed[0]++;
                    f.put("error", r == null);
                    if (r != null) { f.put("name", r.getString("name")); f.put("items", r.getJSONArray("items")); }
                } catch (JSONException e) { }
                if (--pending == 0) {
                    save();
                    prefs.edit().putLong("when", System.currentTimeMillis()).apply();
                    if (failed[0] > 0) toast(getString(R.string.failed, failed[0]));
                    if (view == FEEDS) show();
                }
                progress();
            });
        });
    }

    private void progress() {
        if (status == null) return;
        status.setText(pending > 0 ? getString(R.string.loading, pending) : "");
        status.setVisibility(pending > 0 ? View.VISIBLE : View.GONE);      // sense buit entre el filet i la primera fila
    }

    // --- pantalles

    private void toast(String s) { Mac.toast(this, s); }

    private View rule() {
        View v = new View(this);
        v.setBackgroundColor(Color.BLACK);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(2)));
        return v;
    }

    private void bar(String title, Object... buttons) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, 0, 0, dp(8));
        TextView t = Mac.text(this, title, 16, true);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        for (int i = 0; i < buttons.length; i += 2) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.leftMargin = dp(6);
            h.addView(Mac.button(this, (String) buttons[i], (Runnable) buttons[i + 1]), p);
        }
        body.addView(h);
        body.addView(rule());
    }

    private interface Rows { View make(int i); }

    private void rows(int n, int at, Rows r, java.util.function.IntConsumer tap, java.util.function.IntConsumer hold) {
        list = new ListView(this);
        list.setSelector(new android.graphics.drawable.ColorDrawable(0));
        list.setDivider(new android.graphics.drawable.ColorDrawable(Color.BLACK));      // filets, com a les FAQ
        list.setDividerHeight(dp(2));
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(new BaseAdapter() {
            public int getCount() { return n; }
            public Object getItem(int i) { return i; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) { return r.make(i); }
        });
        list.setOnItemClickListener((p, v, i, id) -> tap.accept(i));
        if (hold != null) list.setOnItemLongClickListener((p, v, i, id) -> { hold.accept(i); return true; });
        list.setSelection(at);
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private View row(String mark, String title, String sub, String right, boolean strong) {
        LinearLayout h = new LinearLayout(this);
        h.setPadding(dp(2), dp(11), dp(2), dp(11));
        h.addView(Mac.text(this, mark, 15, true), new LinearLayout.LayoutParams(dp(22), -2));
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView t = Mac.text(this, title, 15, strong);
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        v.addView(t);
        if (!sub.isEmpty()) { TextView s = Mac.text(this, sub, 12, false); s.setPadding(0, dp(4), 0, 0); v.addView(s); }
        h.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        TextView n = Mac.text(this, right, 13, strong);
        n.setPadding(dp(8), 0, 0, 0);
        h.addView(n);
        inverse(h);
        return h;
    }

    /** La fila premuda: lletra blanca sobre negre, com els botons. */
    private static void inverse(View v) {
        if (v instanceof TextView) {
            ((TextView) v).setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_pressed}, {}}, new int[]{Color.WHITE, Color.BLACK}));
        } else {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) inverse(g.getChildAt(i));
        }
        if (v.getParent() != null) v.setDuplicateParentStateEnabled(true);
        else {
            android.graphics.drawable.StateListDrawable bg = new android.graphics.drawable.StateListDrawable();
            bg.addState(new int[]{android.R.attr.state_pressed}, new android.graphics.drawable.ColorDrawable(Color.BLACK));
            v.setBackground(bg);
        }
    }

    private void show() {
        body.removeAllViews();
        status = null;
        if (view == FEEDS) showFeeds(); else if (view == LIST) showList(); else showArticle();
    }

    private void showFeeds() {
        bar(getString(R.string.feeds), "+", (Runnable) this::add, "↻", (Runnable) this::refresh);
        status = Mac.text(this, "", 12, false);
        body.addView(status);
        progress();
        int total = 0;
        for (JSONObject f : feeds) total += unread(f);
        final int sum = total;
        rows(feeds.size() + 1, feedsAt, i -> {
            if (i == 0) return row(sum > 0 ? "N" : " ", getString(R.string.all), "", sum > 0 ? "" + sum : "", sum > 0);
            JSONObject f = feeds.get(i - 1);
            int u = unread(f);
            return row(u > 0 ? "N" : " ", name(f), f.optBoolean("error") ? getString(R.string.no_response) : "", u > 0 ? u + "/" + items(f).size() : "" + items(f).size(), u > 0);
        }, i -> {
            feedsAt = list.getFirstVisiblePosition();
            feed = i == 0 ? null : feeds.get(i - 1);
            view = LIST; listAt = 0; show();
        }, i -> { if (i > 0) remove(feeds.get(i - 1)); });
    }

    private List<JSONObject> current() {
        if (feed != null) return items(feed);
        List<JSONObject> l = new ArrayList<>();
        for (JSONObject f : feeds) for (JSONObject i : items(f)) {
            try { i.put("from", name(f)); } catch (JSONException e) { }
            l.add(i);
        }
        l.sort((a, b) -> Long.compare(b.optLong("w"), a.optLong("w")));
        return l;
    }

    private static String date(JSONObject i) {
        return i.optLong("w") == 0 ? "" : new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(new Date(i.optLong("w")));
    }

    private void showList() {
        List<JSONObject> l = current();
        bar(feed == null ? getString(R.string.all) : name(feed), "‹", (Runnable) this::back, "✓", (Runnable) () -> { mark(l); show(); });
        if (l.isEmpty()) { TextView t = Mac.text(this, getString(R.string.no_articles), 15, false); t.setPadding(0, dp(16), 0, 0); body.addView(t); return; }
        rows(l.size(), listAt, n -> {
            JSONObject i = l.get(n);
            boolean fresh = !read.contains(i.optString("id"));
            String sub = date(i) + (feed == null ? "  " + i.optString("from") : "");
            return row(fresh ? "N" : " ", i.optString("t"), sub.trim(), "", fresh);
        }, n -> {
            listAt = list.getFirstVisiblePosition();
            article = l.get(n);
            mark(Collections.singletonList(article));
            view = ARTICLE; show();
        }, null);
    }

    private void open(String u) {
        if (!u.startsWith("https://") && !u.startsWith("http://")) return;
        try { Mac.start(this, new Intent(Intent.ACTION_VIEW, Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE)); }
        catch (ActivityNotFoundException e) { toast(getString(R.string.no_app)); }
    }

    private void showArticle() {
        JSONObject a = article;
        List<Object> b = new ArrayList<>(Arrays.asList("‹", (Runnable) this::back));
        if (a.has("audio")) b.addAll(Arrays.asList("▶", (Runnable) () -> open(a.optString("audio"))));
        b.addAll(Arrays.asList("web", (Runnable) () -> open(a.optString("link"))));
        bar(date(a), b.toArray());
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(0, dp(12), 0, dp(20));
        v.addView(Mac.text(this, a.optString("t"), 18, true));
        String html = a.optString("body").replaceAll("(?is)<(script|style|iframe)[^>]*>.*?</\\1>", "").replaceAll("(?is)<img[^>]*>", "")
                // «Tiempo de lectura: 5 minutos» arriba enganxat al text
                .replaceFirst("(?is)(Tiempo de lectura.{0,200}?minutos?(?:\\s*</(?:span|div)>)*)", "$1<br><br>");
        TextView t = Mac.text(this, "", 15, false);
        CharSequence s = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT);
        t.setText(s.toString().trim().isEmpty() ? getString(R.string.no_text) : s);
        t.setLineSpacing(dp(4), 1);
        t.setPadding(0, dp(14), 0, 0);
        t.setLinkTextColor(Color.BLACK);
        t.setMovementMethod(LinkMovementMethod.getInstance());
        v.addView(t);
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(v);
        body.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void back() {
        if (view == FEEDS) { Mac.home(this); return; }
        view--;
        show();
    }

    @Override public void onBackPressed() { back(); }

    // --- afegir i treure

    private Dialog dialog(String title, View content, String ok, Runnable r) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(14), dp(14), dp(14), dp(14));
        v.addView(content);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.END);
        h.setPadding(0, dp(14), 0, 0);
        h.addView(Mac.button(this, ok, () -> { d.dismiss(); r.run(); }));
        v.addView(h);
        d.setContentView(Mac.window(this, title, d::dismiss, v));
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(48), -2);
        Dedins.dialog(d);
        return d;
    }

    private void add() {
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setHint("https://…");
        e.setTypeface(Mac.mono);
        e.setTextSize(15);
        e.setTextColor(Color.BLACK);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        e.setBackground(Mac.box(this, Color.WHITE));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout both = new LinearLayout(this);
        both.setOrientation(LinearLayout.VERTICAL);
        both.addView(e);
        dialog(getString(R.string.add_feed), both, getString(R.string.add), () -> {
            String u = e.getText().toString().trim();
            if (!u.startsWith("https://")) { toast(getString(R.string.https_only)); return; }
            for (JSONObject f : feeds) if (f.optString("url").equals(u)) { toast(getString(R.string.already)); return; }
            toast(getString(R.string.testing));
            pool.execute(() -> {
                try {
                    JSONObject r = Rss.fetch(u).put("url", u);
                    ui.post(() -> { feeds.add(r); save(); if (view == FEEDS) show(); });
                } catch (Exception x) { ui.post(() -> toast(getString(R.string.cannot_read, x.getMessage()))); }
            });
        });
    }

    private void remove(JSONObject f) {
        dialog(getString(R.string.remove_feed), Mac.text(this, name(f), 15, false), getString(R.string.remove), () -> { feeds.remove(f); save(); show(); });
    }

    @Override protected void onDestroy() { super.onDestroy(); pool.shutdown(); }
}

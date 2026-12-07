package eu.ferach.gramola;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final class Row { final String title, sub; final Runnable open, hold; Row(String t, String s, Runnable o, Runnable h) { title = t; sub = s; open = o; hold = h; } }

    private Store store;
    private final List<Row> rows = new ArrayList<>();
    private BaseAdapter adapter;
    private SpectrumView spectrum;
    private View progress, play;
    private TextView elapsed, total, title, date, header, message, back, add;
    private ListView list;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private Runnable up;          // on porta «enrere»
    private int visit;            // les respostes d'una pantalla antiga es descarten
    private Boolean listMusic;    // quina llista es mira
    private TextView lists;
    private TextView action;                      // el botó de sota la llista, quan hi ha res triat
    private final Map<Integer, Item> picked = new LinkedHashMap<>();      // fila -> àudio triat

    private final Runnable tick = new Runnable() {
        public void run() { update(); handler.postDelayed(this, 200); }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        store = new Store(this);
        build();
        home();
        List<String> ask = new ArrayList<>();
        if (listens() && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) ask.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ask.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!ask.isEmpty()) requestPermissions(ask.toArray(new String[0]), 1);
        view(getIntent());
        if (ask.isEmpty()) Square.offer(this);
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); view(i); }

    private void view(Intent i) {
        if (Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) PlayerService.play(this, file(i.getData()), new ArrayList<>());
    }

    private int dp(float v) { return Mac.dp(this, v); }

    /** L'espectre necessita el permís d'àudio: si l'app no el declara, no es demana ni es mostra. */
    private boolean listens() {
        try {
            String[] all = getPackageManager().getPackageInfo(getPackageName(), PackageManager.GET_PERMISSIONS).requestedPermissions;
            return all != null && Arrays.asList(all).contains(Manifest.permission.RECORD_AUDIO);
        } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    private void build() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(8));

        spectrum = new SpectrumView(this);
        body.addView(spectrum, lp(-1, dp(72), 0));
        if (!listens()) spectrum.setVisibility(View.GONE);

        progress = new View(this) {
            final Paint p = new Paint();
            @Override protected void onDraw(Canvas g) {
                PlayerService s = PlayerService.running;
                float u = dp(2), top = getHeight() / 2f - dp(7), b = getHeight() / 2f + dp(7), w = getWidth();
                p.setColor(Color.BLACK);
                g.drawRect(0, top, w, b, p);
                p.setColor(Color.WHITE);
                g.drawRect(u, top + u, w - u, b - u, p);
                p.setColor(Color.BLACK);
                if (s != null && s.duration() > 0) g.drawRect(0, top, w * s.position() / s.duration(), b, p);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                getParent().requestDisallowInterceptTouchEvent(true);
                PlayerService s = PlayerService.running;
                if (s != null && e.getAction() != MotionEvent.ACTION_CANCEL) s.seek((int) (Math.max(0, Math.min(1, e.getX() / getWidth())) * s.duration()));
                invalidate();
                return true;
            }
        };
        body.addView(progress, lp(-1, dp(36), 4));

        LinearLayout times = new LinearLayout(this);
        elapsed = Mac.text(this, "0:00", 12, false);
        total = Mac.text(this, "0:00", 12, false);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1));
        times.addView(total);
        body.addView(times);

        LinearLayout playing = new LinearLayout(this);
        // el mateix botó fa play i pausa
        play = new View(this) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas g) {
                float x = dp(4), y = dp(2), s = dp(20);
                p.setColor(Color.BLACK);
                if (PlayerService.running != null && PlayerService.running.playing()) {
                    g.drawRect(x + s * .08f, y, x + s * .38f, y + s, p);
                    g.drawRect(x + s * .62f, y, x + s * .92f, y + s, p);
                } else {
                    Path t = new Path();
                    t.moveTo(x + s * .08f, y); t.lineTo(x + s, y + s / 2); t.lineTo(x + s * .08f, y + s); t.close();
                    g.drawPath(t, p);
                }
            }
        };
        play.setContentDescription("Play / Pause");
        play.setOnClickListener(v -> { if (PlayerService.running != null) PlayerService.running.toggle(); });
        playing.addView(play, new LinearLayout.LayoutParams(dp(40), dp(48)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        title = Mac.text(this, "", 15, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        date = Mac.text(this, "", 13, false);
        info.addView(title);
        info.addView(date, lp(-1, -2, 3));
        playing.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(playing, lp(-1, -2, 10));

        View line = new View(this);
        line.setBackgroundColor(Color.BLACK);
        body.addView(line, lp(-1, dp(2), 6));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        back = Mac.button(this, "‹", () -> { if (up != null) up.run(); });
        header = Mac.text(this, "", 16, true);
        header.setSingleLine();
        header.setEllipsize(TextUtils.TruncateAt.END);
        header.setPadding(dp(8), 0, dp(8), 0);
        add = Mac.button(this, "RSS", this::askFeed);
        bar.addView(back);
        bar.addView(header, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams side = new LinearLayout.LayoutParams(-2, -2);
        side.rightMargin = dp(6);
        lists = Mac.button(this, "Playlist", this::playlists);
        bar.addView(lists, side);
        bar.addView(add);
        body.addView(bar, lp(-1, -2, 8));

        message = Mac.text(this, "", 13, false);
        body.addView(message, lp(-1, -2, 6));

        list = new ListView(this);
        list.setDivider(new ColorDrawable(Color.BLACK));            // el mateix filet de 2 que vores i botons
        list.setDividerHeight(dp(2));
        list.setSelector(new ColorDrawable(0));
        adapter = new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Object getItem(int i) { return rows.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                Row r = rows.get(i);
                LinearLayout l = new LinearLayout(MainActivity.this);
                boolean under = r.sub.contains("/");      // les dates van a sota, els comptadors al costat
                l.setOrientation(under ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
                if (!under) l.setGravity(Gravity.CENTER_VERTICAL);
                l.setMinimumHeight(dp(48));
                l.setPadding(dp(6), dp(8), dp(6), dp(8));
                TextView t = Mac.text(MainActivity.this, r.title, 16, true), s = Mac.text(MainActivity.this, r.sub, under ? 12 : 16, !under);
                t.setMaxLines(2);
                t.setEllipsize(TextUtils.TruncateAt.END);
                s.setPadding(under ? 0 : dp(8), under ? dp(4) : 0, 0, 0);
                l.addView(t, under ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1));
                l.addView(s);
                android.graphics.drawable.StateListDrawable bg = new android.graphics.drawable.StateListDrawable();
                bg.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(Color.BLACK));
                bg.addState(new int[]{}, new ColorDrawable(Color.WHITE));
                l.setBackground(bg);
                // premuda: lletra blanca sobre negre, com els botons
                android.content.res.ColorStateList ink = new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_pressed}, {}}, new int[]{Color.WHITE, Color.BLACK});
                for (TextView x : new TextView[]{t, s}) { x.setTextColor(ink); x.setDuplicateParentStateEnabled(true); }
                return l;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((a, v, i, id) -> rows.get(i).open.run());
        list.setOnItemLongClickListener((a, v, i, id) -> { if (rows.get(i).hold == null) return false; rows.get(i).hold.run(); return true; });
        View first = new View(this);                       // filet també damunt de la primera fila
        first.setBackgroundColor(Color.BLACK);
        body.addView(first, lp(-1, dp(2), 8));                  // el mateix espai que damunt dels botons
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        action = Mac.button(this, "", () -> { });
        action.setGravity(Gravity.CENTER);
        body.addView(action, lp(-1, -2, 6));

        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> moveTaskToBack(true));      // tocar fora l'amaga
        LinearLayout window = Mac.window(this, "Gramola", () -> Mac.home(this), body);
        Mac.suite(window, this);
        ((LinearLayout.LayoutParams) body.getLayoutParams()).height = 0;
        ((LinearLayout.LayoutParams) body.getLayoutParams()).weight = 1;
        window.setClickable(true);
        // el mateix espai lliure als quatre costats (a la dreta i a baix hi ha 6 d'ombra)
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(desk);
    }

    private static String clock(int ms) {
        int t = ms / 1000, h = t / 3600, m = t / 60 % 60, s = t % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
    }

    private static void set(TextView t, String s) { if (!s.contentEquals(t.getText())) t.setText(s); }

    private void update() {
        PlayerService s = PlayerService.running;
        Item i = PlayerService.now;
        set(title, i == null ? getString(R.string.g_pick) : i.title);
        set(date, !PlayerService.error.isEmpty() ? PlayerService.error : i == null ? "" : s != null && s.duration() == 0 ? getString(R.string.g_loading) : i.date);
        set(elapsed, clock(s == null ? 0 : s.position()));
        set(total, clock(s == null ? 0 : s.duration()));
        spectrum.listen(s != null && s.playing() ? s.audioSession() : 0);
        spectrum.invalidate();
        progress.invalidate();
        play.invalidate();
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { handler.removeCallbacks(tick); spectrum.listen(0); super.onPause(); }

    // ---- pantalles
    private void screen(String name, Runnable parent) {
        visit++;
        picked.clear();
        action.setVisibility(View.GONE);
        up = parent;
        rows.clear();
        adapter.notifyDataSetChanged();
        list.setSelection(0);
        header.setText(name);
        back.setVisibility(parent == null ? View.GONE : View.VISIBLE);
        // a la barra només el que hi cap: Playlist a l'inici; + RSS a l'inici i a les llistes de podcasts
        lists.setVisibility(parent == null ? View.VISIBLE : View.GONE);
        add.setVisibility(parent == null || name.equals(getString(R.string.g_music)) || name.equals(getString(R.string.g_talk)) ? View.VISIBLE : View.GONE);
        // a l'inici, Playlist i + RSS es reparteixen l'ample a parts iguals
        header.setVisibility(parent == null ? View.GONE : View.VISIBLE);
        for (TextView t : new TextView[]{lists, add}) {
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(parent == null ? 0 : -2, -2, parent == null ? 1 : 0);
            q.leftMargin = t == add && parent == null ? dp(6) : 0;
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(q);
        }
        say("");
    }

    private void say(String s) { message.setText(s); message.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE); }

    private void home() {
        listMusic = null;
        screen("", null);                 // el nom ja és a la barra de dalt
        rows.add(new Row(getString(R.string.g_talk), "" + store.list(false).size(), () -> playlist(false), null));
        rows.add(new Row(getString(R.string.g_music), "" + store.list(true).size(), () -> playlist(true), null));
        seed();
        for (String n : names()) rows.add(new Row(n, "" + lists().optJSONArray(n).length(), () -> openList(n), null));
        adapter.notifyDataSetChanged();
    }

    private void playlist(boolean music) {
        listMusic = music;
        screen(music ? getString(R.string.g_music) : getString(R.string.g_talk), this::home);
        rows.add(new Row("▶ " + getString(R.string.g_latest), getString(R.string.g_followed), () -> latest(music), null));
        for (Store.Pod p : store.list(music)) rows.add(new Row(p.title, "", () -> feed(p), () -> options(p)));
        adapter.notifyDataSetChanged();
    }

    private void episodes(List<Item> items) {
        for (int i = 0; i < items.size(); i++) {
            int at = i;
            Item e = items.get(i);
            rows.add(audio(rows.size(), e, () -> PlayerService.play(this, e, items.subList(at + 1, items.size()))));
        }
        adapter.notifyDataSetChanged();
    }

    /** Una fila d'àudio: tap sostingut la tria; amb la tria oberta, un tap n'afegeix o en treu. */
    private Row audio(int at, Item e, Runnable play) {
        boolean on = picked.containsKey(at);
        Runnable flip = () -> {
            if (picked.remove(at) == null) picked.put(at, e);
            rows.set(at, audio(at, e, play));
            adapter.notifyDataSetChanged();
            offer(getString(R.string.g_add_to, picked.size()), picked.size(), () -> addTo(new ArrayList<>(picked.values())));
        };
        return new Row((on ? "■ " : "") + e.title, e.date, () -> { if (picked.isEmpty()) play.run(); else flip.run(); }, flip);
    }

    private void offer(String label, int count, Runnable r) {
        action.setText(label);
        action.setOnClickListener(v -> r.run());
        action.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
    }

    // ---- playlists
    /** El primer cop, sis llistes d'exemple (buides), que es poden eliminar com qualsevol altra. */
    private void seed() {
        if (getSharedPreferences("gramola", 0).getBoolean("exemples", false)) return;
        org.json.JSONObject all = lists();
        for (String n : new String[]{getString(R.string.g_l1), getString(R.string.g_l2), getString(R.string.g_l3), getString(R.string.g_l4), getString(R.string.g_l5), getString(R.string.g_l6)})
            try { if (!all.has(n)) all.put(n, new org.json.JSONArray()); } catch (org.json.JSONException ignored) { }
        keep(all);
        getSharedPreferences("gramola", 0).edit().putBoolean("exemples", true).apply();
    }

    private org.json.JSONObject lists() {
        try { return new org.json.JSONObject(getSharedPreferences("gramola", 0).getString("llistes", "{}")); }
        catch (org.json.JSONException e) { return new org.json.JSONObject(); }
    }

    private void keep(org.json.JSONObject all) { getSharedPreferences("gramola", 0).edit().putString("llistes", all.toString()).apply(); }

    private List<String> names() {
        List<String> out = new ArrayList<>();
        lists().keys().forEachRemaining(out::add);
        out.sort(String::compareToIgnoreCase);
        return out;
    }

    private void playlists() {
        screen("Playlist", this::home);
        rows.add(new Row("+ " + getString(R.string.g_new_list), "", () -> newList(n -> playlists()), null));
        rows.add(new Row(getString(R.string.g_delete), "", this::removeLists, null));
        for (String n : names()) rows.add(new Row(n, "" + lists().optJSONArray(n).length(), () -> openList(n), null));
        adapter.notifyDataSetChanged();
    }

    private void openList(String name) {
        screen(name, this::playlists);
        org.json.JSONArray all = lists().optJSONArray(name);
        List<Item> items = new ArrayList<>();
        for (int i = 0; all != null && i < all.length(); i++) {
            org.json.JSONObject o = all.optJSONObject(i);
            items.add(new Item(o.optString("t"), o.optString("d"), o.optString("u")));
        }
        if (items.isEmpty()) say(getString(R.string.g_empty_list));
        episodes(items);
    }

    private void removeLists() { removeLists(new LinkedHashSet<>()); }

    private void removeLists(Set<String> chosen) {
        screen(getString(R.string.g_delete), this::playlists);
        for (String n : names()) rows.add(new Row((chosen.contains(n) ? "■ " : "□ ") + n, "", () -> {
            if (!chosen.remove(n)) chosen.add(n);
            removeLists(chosen);
        }, null));
        if (rows.isEmpty()) say(getString(R.string.g_no_lists));
        adapter.notifyDataSetChanged();
        offer(getString(R.string.g_delete), chosen.size(), () -> {
            org.json.JSONObject all = lists();
            for (String n : chosen) all.remove(n);
            keep(all);
            playlists();
        });
    }

    private void newList(java.util.function.Consumer<String> then) {
        LinearLayout b = new LinearLayout(this);
        Dialog d = dialog(getString(R.string.g_new_list), b);
        EditText in = new EditText(this);
        in.setHint(getString(R.string.g_name));
        in.setSingleLine();
        in.setTypeface(Mac.mono);
        in.setTextSize(14);
        in.setTextColor(Color.BLACK);
        in.setBackground(Mac.box(this, Color.WHITE));
        in.setPadding(dp(10), dp(12), dp(10), dp(12));
        b.addView(in, lp(-1, -2, 0));
        b.addView(Mac.button(this, getString(R.string.g_create), () -> {
            String n = in.getText().toString().trim();
            if (n.isEmpty()) return;
            org.json.JSONObject all = lists();
            try { if (!all.has(n)) all.put(n, new org.json.JSONArray()); } catch (org.json.JSONException e) { return; }
            keep(all);
            d.dismiss();
            then.accept(n);
        }), lp(-1, -2, 12));
    }

    private void addTo(List<Item> items) {
        LinearLayout b = new LinearLayout(this);
        Dialog d = dialog(getString(R.string.g_add_to_title), b);
        java.util.function.Consumer<String> into = n -> {
            org.json.JSONObject all = lists();
            org.json.JSONArray a = all.optJSONArray(n);
            try {
                for (Item e : items) a.put(new org.json.JSONObject().put("t", e.title).put("d", e.date).put("u", e.url));
            } catch (org.json.JSONException x) { return; }
            keep(all);
            for (int at : new ArrayList<>(picked.keySet())) rows.get(at).hold.run();      // desmarca
            Toast.makeText(this, getString(R.string.g_added, n), Toast.LENGTH_SHORT).show();
        };
        for (String n : names()) b.addView(Mac.button(this, n, () -> { d.dismiss(); into.accept(n); }), lp(-1, -2, 8));
        b.addView(Mac.button(this, "+ " + getString(R.string.g_new_list), () -> { d.dismiss(); newList(into); }), lp(-1, -2, 8));
    }

    private void feed(Store.Pod p) {
        boolean music = p.music;
        screen(p.title, () -> playlist(music));
        say(getString(R.string.g_loading));
        int mine = visit;
        pool.execute(() -> {
            try {
                Net.Feed f = Net.fetch(p.url);
                handler.post(() -> {
                    if (!f.title.isEmpty() && p.title.equals(p.url)) { p.title = f.title; store.save(); }
                    if (mine != visit) return;
                    header.setText(p.title);
                    say(f.episodes.isEmpty() ? getString(R.string.g_no_audio) : "");
                    episodes(new ArrayList<>(f.episodes));
                });
            } catch (Exception e) {
                handler.post(() -> { if (mine == visit) say(getString(R.string.g_cannot_read, e.getMessage())); });
            }
        });
    }

    /** L'episodi més nou de cada podcast de la llista, seguits. */
    private void latest(boolean music) {
        screen(getString(R.string.g_latest), () -> playlist(music));
        say(getString(R.string.g_loading));
        int mine = visit;
        List<Store.Pod> pods = store.list(music);
        new Thread(() -> {
            List<Callable<String[]>> jobs = new ArrayList<>();
            for (Store.Pod p : pods) jobs.add(() -> {
                Net.Feed f = Net.fetch(p.url);
                if (f.episodes.isEmpty()) return null;
                Item e = f.episodes.get(0);
                return new String[]{f.keys.get(0), p.title + " · " + e.title, e.date, e.url};
            });
            List<String[]> got = new ArrayList<>();
            try {
                for (Future<String[]> r : pool.invokeAll(jobs, 45, TimeUnit.SECONDS)) {
                    try { String[] x = r.get(); if (x != null) got.add(x); } catch (Exception ignored) { }
                }
            } catch (InterruptedException ignored) { }
            got.sort((a, b) -> b[0].compareTo(a[0]));
            List<Item> items = new ArrayList<>();
            for (String[] x : got) items.add(new Item(x[1], x[2], x[3]));
            handler.post(() -> {
                if (mine != visit) return;
                int missing = pods.size() - items.size();
                say(missing > 0 ? getString(R.string.g_silent, missing) : "");
                episodes(items);
                if (!items.isEmpty()) PlayerService.play(this, items.get(0), items.subList(1, items.size()));
            });
        }).start();
    }

    // ---- finestres de diàleg, també retro
    private Dialog dialog(String name, LinearLayout body) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(14), dp(14), dp(14));
        d.setContentView(Mac.window(this, name, d::dismiss, body));
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(40), -2);
        return d;
    }

    private void options(Store.Pod p) {
        LinearLayout b = new LinearLayout(this);
        Dialog d = dialog("Podcast", b);
        b.addView(Mac.text(this, p.title, 15, true));
        b.addView(Mac.button(this, getString(p.music ? R.string.g_to_talk : R.string.g_to_music), () -> { p.music = !p.music; store.save(); d.dismiss(); playlist(!p.music); }), lp(-1, -2, 14));
        b.addView(Mac.button(this, getString(R.string.g_delete), () -> { store.pods.remove(p); store.save(); d.dismiss(); playlist(p.music); }), lp(-1, -2, 10));
    }

    private void askFeed() {
        LinearLayout b = new LinearLayout(this);
        Dialog d = dialog(getString(R.string.g_add), b);
        EditText in = new EditText(this);
        in.setHint(getString(R.string.g_rss_address));
        in.setSingleLine();
        in.setTypeface(Mac.mono);
        in.setTextSize(14);
        in.setTextColor(Color.BLACK);
        in.setBackground(Mac.box(this, Color.WHITE));
        in.setPadding(dp(10), dp(12), dp(10), dp(12));
        in.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        b.addView(in, lp(-1, -2, 0));
        b.addView(Mac.button(this, getString(R.string.g_add), () -> {
            String u = in.getText().toString().trim();
            if (!Net.web(u)) { in.setError(getString(R.string.g_https)); return; }
            Store.Pod p = null;
            for (Store.Pod x : store.pods) if (x.url.equals(u)) p = x;
            if (p == null) { p = new Store.Pod(u, u, Boolean.TRUE.equals(listMusic)); store.pods.add(p); store.save(); }
            d.dismiss();
            feed(p);
        }), lp(-1, -2, 12));
    }

    // ---- fitxers del mòbil
    private Item file(Uri u) {
        String name = u.getLastPathSegment();
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (RuntimeException ignored) { }
        return new Item(name == null ? getString(R.string.g_audio) : name.replaceFirst("\\.[A-Za-z0-9]{2,4}$", ""), "", u.toString());
    }

    @Override public void onBackPressed() { if (up != null) up.run(); else moveTaskToBack(true); }
}

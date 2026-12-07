package org.retrosuite;

import android.content.Context;
import android.app.Activity;
import android.graphics.*;
import android.view.View;
import android.os.*;
import android.view.WindowInsets;
import android.widget.*;

/** Suitebox: la llista de les apps amb finestra, per triar-ne una. */
public class MainActivity extends Activity {
    private LinearLayout body, window;
    private int screen;                       // 0 llista, 1 opcions, 2 idiomes, 3 fons

    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putInt("screen", screen); }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) recreate();
        bars();
        Mac.changed = this::bars;
    }

    private LinearLayout minimized;

    /** A baix, la barra de cada app minimitzada: tocar-la hi torna; el quadre la tanca. */
    private void bars() {
        minimized.removeAllViews();
        Mac.small.keySet().removeIf(x -> x.isDestroyed() || x.isFinishing());
        for (java.util.Map.Entry<android.app.Activity, String> e : Mac.small.entrySet()) {
            android.app.Activity app = e.getKey();
            LinearLayout w = Mac.window(this, e.getValue(), () -> { Mac.small.remove(app); app.finish(); bars(); }, new View(this));
            w.getChildAt(0).setClickable(true);
            ((Mac.TitleBar) w.getChildAt(0)).tap = () -> {
                Mac.small.remove(app);
                bars();                  // la barra desapareix ja: les finestres petites deixen veure Suitebox
                startActivity(new android.content.Intent(this, app.getClass()).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            };
            w.getChildAt(1).getLayoutParams().height = 0;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = Mac.dp(this, 4);
            minimized.addView(w, p);
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.bold = Mac.mono = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> finish());
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        window = Mac.window(this, "Suitebox", () -> { if (screen > 0) show(0); else finish(); }, body);   // des d'Opcions, torna a la llista
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        show(b == null ? 0 : b.getInt("screen"));
        window.setClickable(true);
        // la mateixa mida que la Gramola
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.addView(window, new LinearLayout.LayoutParams(-1, 0, 1));
        minimized = new LinearLayout(this);
        minimized.setOrientation(LinearLayout.VERTICAL);
        all.addView(minimized);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(Mac.dp(this, 18), Mac.dp(this, 18), Mac.dp(this, 12), Mac.dp(this, 12));
        desk.addView(all, wp);
        setContentView(desk);
    }

    /** La roda dentada de la llista. */
    void options() { show(1); }

    private EditText search;                  // el cercador d'apps, a baix de la llista
    private ScrollView scrollView;

    /** Torna a omplir la llista segons el que s'ha escrit al cercador. */
    private void refill() {
        if (scrollView == null || screen != 0) return;
        scrollView.removeAllViews();
        scrollView.addView(Mac.apps(this, () -> { }, search == null ? "" : search.getText().toString()));
        scrollView.scrollTo(0, 0);
    }

    /** La llista amb el cercador a baix de tot, les opcions o els idiomes. */
    private void show(int which) {
        screen = which;
        body.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scrollView = scroll;
        scroll.addView(which == 0 ? Mac.apps(this, () -> { }) : which == 1 ? settings() : which == 2 ? languages() : Fons.grid(this));
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        View rule = new View(this);
        rule.setBackgroundColor(Color.BLACK);
        body.addView(rule, new LinearLayout.LayoutParams(-1, Mac.dp(this, 2)));
        foot = column();
        body.addView(foot);
        footer();
    }

    private LinearLayout foot;

    /** El peu: el cercador o «Enrere». */
    private void footer() {
        if (foot == null) return;
        foot.removeAllViews();
        if (screen == 0) foot.addView(searchRow());
        else foot.addView(row("‹ " + getString(R.string.back), () -> show(screen == 1 ? 0 : 1)));
    }

    /** Una lupa a l'esquerra i «Cerca»: filtra les apps en escriure; Enter obre la primera. */
    private View searchRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        View lens = new View(this) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas g) {
                float u = Math.min(getWidth(), getHeight()) / 32f;
                g.translate((getWidth() - 32 * u) / 2, (getHeight() - 32 * u) / 2);
                g.scale(u, u);
                p.setStyle(Paint.Style.STROKE); p.setColor(Color.BLACK); p.setStrokeWidth(2.6f); p.setStrokeCap(Paint.Cap.SQUARE);
                g.drawCircle(13, 13, 8, p);
                g.drawLine(19, 19, 27, 27, p);
            }
        };
        row.addView(lens, new LinearLayout.LayoutParams(Mac.dp(this, 30), Mac.dp(this, 30)));
        search = new EditText(this);
        search.setTypeface(Mac.mono);
        search.setTextSize(18);
        search.setTextColor(Color.BLACK);
        search.setHintTextColor(Color.BLACK);
        search.setHint(getString(R.string.sr_search));
        search.setBackground(null);
        search.setSingleLine(true);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setPadding(Mac.dp(this, 10), Mac.dp(this, 16), Mac.dp(this, 10), Mac.dp(this, 16));
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable e) { refill(); }
        });
        search.setOnEditorActionListener((v, action, ev) -> {
            java.util.List<android.content.pm.ResolveInfo> hits = Mac.found(this, search.getText().toString());
            if (!hits.isEmpty()) {
                android.content.pm.ResolveInfo r = hits.get(0);
                launchFirst(r);
            }
            return true;
        });
        row.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private void launchFirst(android.content.pm.ResolveInfo r) {
        startActivity(new android.content.Intent(Mac.SUITE).setClassName(r.activityInfo.packageName, r.activityInfo.name)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        search.setText("");
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Mac.dp(this, 8), 0, Mac.dp(this, 8), 0);
        return l;
    }

    private LinearLayout languages() {
        LinearLayout list = Mac.ruled(column());
        String now = Lang.chosen(this);
        String[] codes = getResources().getStringArray(R.array.lang_codes), names = getResources().getStringArray(R.array.lang_names);
        for (int i = 0; i < codes.length; i++) {
            String code = codes[i];
            TextView t = row(names[i], () -> {
                if (code.equals(Lang.chosen(this))) return;
                Lang.choose(this, code);
                screen = 1;
                recreate();
            });
            if (code.equals(now)) { t.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
            list.addView(t);
        }
        return list;
    }

    private TextView row(String s, Runnable r) {
        TextView t = Mac.text(this, s, 18, false);
        t.setPadding(Mac.dp(this, 10), Mac.dp(this, 16), Mac.dp(this, 10), Mac.dp(this, 16));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    /** Opcions: l'idioma, el format de la llista, i el que s'hi vagi afegint. */
    private LinearLayout settings() {
        LinearLayout list = Mac.ruled(column());
        String code = Lang.chosen(this), current = getString(R.string.phone_language);
        String[] codes = getResources().getStringArray(R.array.lang_codes);
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(code)) current = getResources().getStringArray(R.array.lang_names)[i];
        list.addView(row(getString(R.string.language) + ": " + current, () -> show(2)));
        boolean icons = Mac.icons(this);
        list.addView(row(getString(R.string.vw_view) + ": " + getString(icons ? R.string.vw_icons : R.string.vw_list), () -> {
            getSharedPreferences("suite", MODE_PRIVATE).edit().putBoolean("icones", !icons).apply();
            show(1);
        }));
        boolean text = Mac.labels(this);
        list.addView(row(getString(R.string.sr_labels) + ": " + getString(text ? R.string.sr_yes : R.string.sr_no), () -> {
            getSharedPreferences("suite", MODE_PRIVATE).edit().putBoolean("etiquetes", !text).apply();
            show(1);
        }));
        list.addView(row(getString(R.string.wp_title), () -> show(3)));
        return list;
    }

    /** En tancar la llista va a l'inici: així el llançador no es queda amb el calaix d'apps obert. */
    @Override public void finish() {
        startActivity(new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        super.finish();
    }

    @Override public void onBackPressed() {
        if (screen > 0) show(screen == 1 ? 0 : 1);
        else finish();
    }

    @Override protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (body != null) show(0);
    }
}

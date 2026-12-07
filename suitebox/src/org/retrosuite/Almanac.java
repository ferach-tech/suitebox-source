package org.retrosuite;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.icu.util.ChineseCalendar;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Almanac: l'agenda de cites escrites a mà, amb avisos. El calendari per mesos és a part (Calendari). */
public class Almanac extends Activity {
    private static final int AGENDA = 0, MES = 1, FITXA = 2, EDITA = 3;
    private LinearLayout body, list;
    private int view = AGENDA, back = AGENDA;
    private Calendar month, day;
    private Cites.Cita cita;
    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    boolean monthly() { return false; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);        // són dades personals: sense captures ni miniatura
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        view = back = monthly() ? MES : AGENDA;
        day = midnight(Calendar.getInstance());
        month = (Calendar) day.clone();
        month.set(Calendar.DAY_OF_MONTH, 1);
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
        LinearLayout window = Mac.window(this, monthly() ? getString(R.string.al_calendar) : getString(R.string.al_appts), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        window.setFocusableInTouchMode(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        setContentView(desk);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        Cites.programa(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) { recreate(); return; }
        if (view != EDITA) show();                    // no es perd el que s'està escrivint
    }

    @Override public void onBackPressed() {
        if (view == EDITA || view == FITXA) { view = view == EDITA && cita != null ? FITXA : back; show(); }
        else Mac.home(this);
    }

    private int dp(float v) { return Mac.dp(this, v); }
    private Locale locale() { return getResources().getConfiguration().getLocales().get(0); }
    private String format(String pattern, long ms) { return new SimpleDateFormat(pattern, locale()).format(new Date(ms)); }
    private String dayName(Calendar d) { return format(android.text.format.DateFormat.getBestDateTimePattern(locale(), "EEEEdMMMM"), d.getTimeInMillis()); }
    private String hour(long ms) { return format("HH:mm", ms); }

    private static Calendar midnight(Calendar c) {
        Calendar d = (Calendar) c.clone();
        d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0);
        return d;
    }

    private static Calendar plus(Calendar c, int field, int n) { Calendar d = (Calendar) c.clone(); d.add(field, n); return d; }

    private static Calendar dayOf(long ms) {
        Calendar d = Calendar.getInstance();
        d.setTimeInMillis(ms);
        return midnight(d);
    }

    private static int key(Calendar c) { return c.get(Calendar.YEAR) * 10000 + c.get(Calendar.MONTH) * 100 + c.get(Calendar.DAY_OF_MONTH); }

    // --- peces

    private TextView add(String s, float sp, boolean strong, int top) {
        TextView t = Mac.text(this, s, sp, strong);
        t.setPadding(dp(6), dp(top), dp(6), dp(4));
        list.addView(t, new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private TextView button(String s, Runnable r) {
        TextView t = Mac.button(this, s, r);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(4), dp(8), dp(4), 0);
        list.addView(t, p);
        return t;
    }

    private void row(String s, boolean marked, Runnable r) {
        TextView t = add(s, 15, false, 10);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        if (marked) { t.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
        t.setOnClickListener(v -> r.run());
    }

    private void event(Cites.Cita c, boolean today) {
        long now = System.currentTimeMillis();
        String when = today && c.inici < midnight(Calendar.getInstance()).getTimeInMillis() ? getString(R.string.al_until, hour(c.fi)) : hour(c.inici);
        rule();
        row(when + "  " + c.titol + (c.avisos.isEmpty() ? "" : "  ●"), false, () -> { cita = c; back = view; view = FITXA; show(); });
    }

    /** Un filet, com a les FAQ, entre cites, calendaris i recordatoris. */
    private void rule() {
        View v = new View(this);
        v.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(2));
        p.setMargins(dp(6), dp(4), dp(6), 0);
        list.addView(v, p);
    }

    private void show() {
        body.removeAllViews();
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (view == AGENDA) agenda();
        else if (view == MES) month();
        else if (view == FITXA) card();
        else edit();
        if (view == FITXA || view == EDITA) button("‹ " + getString(R.string.back), this::onBackPressed);
    }

    private void agenda() {
        Calendar today = midnight(Calendar.getInstance());
        long now = System.currentTimeMillis();
        List<Cites.Cita> all = Cites.entre(this, today.getTimeInMillis(), plus(today, Calendar.DATE, 120).getTimeInMillis());
        button("+ " + getString(R.string.al_new), () -> { cita = null; day = midnight(Calendar.getInstance()); back = AGENDA; view = EDITA; show(); });
        int last = 0, n = 0;
        for (Cites.Cita c : all) {
            if (c.fi <= now || n >= 60) continue;
            Calendar d = dayOf(c.inici);
            if (d.before(today)) d = today;
            if (key(d) != last) { if (n > 0) rule(); last = key(d); add(dayName(d), 16, true, 14); }
            event(c, key(d) == key(today));
            n++;
        }
        if (n == 0) add(getString(R.string.al_none), 15, false, 14);
        else rule();
    }

    private void month() {
        Calendar today = midnight(Calendar.getInstance());
        List<Cites.Cita> all = Cites.entre(this, month.getTimeInMillis(), plus(month, Calendar.MONTH, 1).getTimeInMillis());
        Map<Integer, List<Cites.Cita>> days = new HashMap<>();
        for (Cites.Cita c : all) {
            Calendar end = dayOf(Math.max(c.inici, c.fi - 1));
            for (Calendar d = dayOf(c.inici); !d.after(end); d.add(Calendar.DATE, 1)) days.computeIfAbsent(key(d), k -> new ArrayList<>()).add(c);
        }
        grid(list, month, day, days.keySet(), this::show, d -> { day = d; show(); },
                () -> { day = (Calendar) month.clone(); show(); },
                () -> { day = midnight(Calendar.getInstance()); month = (Calendar) day.clone(); month.set(Calendar.DAY_OF_MONTH, 1); show(); });
        add(dayName(day), 16, true, 12);
        if (!holiday(day).isEmpty()) add(holiday(day), 14, false, 0);
        List<Cites.Cita> here = days.get(key(day));
        if (here == null) add(getString(R.string.al_nothing), 15, false, 8);
        else { for (Cites.Cita c : here) event(c, true); rule(); }
        button("+ " + getString(R.string.al_new_here), () -> { cita = null; back = MES; view = EDITA; show(); });
    }

    /** El mes amb les fletxes: el mateix al Calendari i en triar la data d'una cita. */
    private void grid(LinearLayout into, Calendar month, Calendar day, Set<Integer> dots, Runnable redraw,
                      java.util.function.Consumer<Calendar> pick, Runnable moved, Runnable home) {
        Calendar today = midnight(Calendar.getInstance());
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.addView(Mac.button(this, "‹", () -> { month.add(Calendar.MONTH, -1); moved.run(); }));
        TextView name = Mac.text(this, format("LLLL yyyy", month.getTimeInMillis()), 16, true);
        name.setGravity(Gravity.CENTER);
        name.setOnClickListener(v -> home.run());
        nav.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        nav.addView(Mac.button(this, "›", () -> { month.add(Calendar.MONTH, 1); moved.run(); }));
        into.addView(nav);
        LinearLayout week = null;
        Calendar monday = (Calendar) month.clone();
        monday.add(Calendar.DATE, -((month.get(Calendar.DAY_OF_WEEK) + 5) % 7));
        SimpleDateFormat letters = new SimpleDateFormat("EEEEE", locale());
        LinearLayout head = new LinearLayout(this);
        for (int i = 0; i < 7; i++) {
            TextView t = Mac.text(this, letters.format(plus(monday, Calendar.DATE, i).getTime()), 12, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(8), 0, dp(4));
            head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        into.addView(head);
        Calendar d = (Calendar) monday.clone();
        for (int i = 0; i < 42; i++, d.add(Calendar.DATE, 1)) {
            if (i % 7 == 0) {
                if (i > 0 && d.get(Calendar.MONTH) != month.get(Calendar.MONTH)) break;
                week = new LinearLayout(this);
                into.addView(week);
            }
            boolean inside = d.get(Calendar.MONTH) == month.get(Calendar.MONTH), chosen = key(d) == key(day), now = key(d) == key(today);
            boolean red = d.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY || !holiday(d).isEmpty();
            TextView t = Mac.text(this, inside ? d.get(Calendar.DAY_OF_MONTH) + "\n" + (dots.contains(key(d)) ? "•" : " ") : "", 15, red || now);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(6), 0, dp(4));
            if (red) t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);       // diumenges i festes, subratllats
            if (inside && now) t.setBackground(Mac.box(this, Color.WHITE));
            if (inside && chosen) { t.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
            Calendar mine = (Calendar) d.clone();
            if (inside) t.setOnClickListener(v -> pick.accept(mine));
            week.addView(t, new LinearLayout.LayoutParams(0, dp(52), 1));
        }
    }

    /** Triar la data d'una cita: el mateix mes del Calendari, en una finestra. */
    private void pickDate(Calendar when, Runnable changed) {
        Calendar shown = midnight(when);
        shown.set(Calendar.DAY_OF_MONTH, 1);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(8), dp(10), dp(8));
        Dialog dialog = Mac.dialog(this, getString(R.string.al_calendar), box);
        Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            box.removeAllViews();
            Set<Integer> dots = new HashSet<>();
            for (Cites.Cita c : Cites.entre(this, shown.getTimeInMillis(), plus(shown, Calendar.MONTH, 1).getTimeInMillis())) dots.add(key(dayOf(c.inici)));
            grid(box, shown, when, dots, draw[0], d -> {
                when.set(d.get(Calendar.YEAR), d.get(Calendar.MONTH), d.get(Calendar.DAY_OF_MONTH));
                changed.run();
                dialog.dismiss();
            }, draw[0], () -> { shown.setTimeInMillis(System.currentTimeMillis()); shown.set(Calendar.DAY_OF_MONTH, 1); draw[0].run(); });
        };
        draw[0].run();
    }

    private void reminders(Set<Integer> on, Runnable changed) {
        add(getString(R.string.al_reminders), 16, true, 14);
        for (int h = 1; h <= 3; h++) {
            int n = h;
            rule();
            TextView t = add("", 15, false, 0);
            t.setPadding(dp(10), dp(12), dp(10), dp(12));
            t.setText((on.contains(n) ? "[x] " : "[ ] ") + getString(R.string.al_before, n));
            t.setOnClickListener(v -> {
                if (!on.remove(n)) on.add(n);
                t.setText((on.contains(n) ? "[x] " : "[ ] ") + getString(R.string.al_before, n));
                if (changed != null) changed.run();
            });
        }
        rule();
    }

    private void card() {
        add(cita.titol, 19, true, 6);
        add(dayName(dayOf(cita.inici)) + "\n" + hour(cita.inici) + " – " + hour(cita.fi), 15, false, 6);
        if (!cita.lloc.isEmpty()) add(cita.lloc, 15, false, 4);
        reminders(cita.avisos, () -> Cites.avisos(this, cita));
        button(getString(R.string.al_change), () -> { view = EDITA; show(); });
        button(getString(R.string.ed_pin), () -> Paper.pin(this, cita.titol,
                dayName(dayOf(cita.inici)) + "\n" + hour(cita.inici) + " – " + hour(cita.fi) + (cita.lloc.isEmpty() ? "" : "\n" + cita.lloc), ""));
        boolean[] sure = {false};
        TextView[] t = new TextView[1];
        t[0] = button(getString(R.string.al_delete), () -> {
            if (!sure[0]) { sure[0] = true; t[0].setText(R.string.al_sure); return; }
            Cites.esborra(this, cita.id);
            view = back; show();
        });
    }

    private EditText field(String hint, String value, int type) {
        add(hint, 13, false, 10);
        EditText e = new EditText(this);
        e.setText(value);
        e.setInputType(type);
        e.setTypeface(Mac.mono);
        e.setTextSize(16);
        e.setTextColor(Color.BLACK);
        e.setBackground(Mac.box(this, Color.WHITE));
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(4), 0, dp(4), 0);
        list.addView(e, p);
        return e;
    }

    private void edit() {
        Calendar start = Calendar.getInstance();
        if (cita != null) start.setTimeInMillis(cita.inici);
        else if (key(day) == key(Calendar.getInstance())) { start.add(Calendar.HOUR_OF_DAY, 1); start.set(Calendar.MINUTE, 0); }       // la propera hora en punt
        else { start = (Calendar) day.clone(); start.set(Calendar.HOUR_OF_DAY, 10); }
        start.set(Calendar.SECOND, 0); start.set(Calendar.MILLISECOND, 0);
        Calendar when = start;
        add(getString(cita == null ? R.string.al_new : R.string.al_change), 18, true, 4);
        EditText title = field(getString(R.string.al_what), cita == null ? "" : cita.titol, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        TextView[] d = new TextView[2];
        d[0] = button(dayName(when), () -> pickDate(when, () -> d[0].setText(dayName(when))));
        d[1] = button(hour(when.getTimeInMillis()), () -> Mac.pickTime(this, when, () -> d[1].setText(hour(when.getTimeInMillis()))));
        EditText minutes = field(getString(R.string.al_minutes), String.valueOf(cita == null ? 60 : (cita.fi - cita.inici) / 60000), InputType.TYPE_CLASS_NUMBER);
        EditText place = field(getString(R.string.al_place), cita == null ? "" : cita.lloc, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Set<Integer> on = new TreeSet<>(cita == null ? Arrays.asList(1, 2, 3) : cita.avisos);
        reminders(on, null);
        TextView problem = Mac.text(this, "", 14, true);
        button(getString(R.string.al_save), () -> {
            String t = title.getText().toString().trim();
            int m;
            try { m = Integer.parseInt(minutes.getText().toString()); } catch (NumberFormatException e) { m = 60; }
            if (t.isEmpty() || !Cites.desa(this, cita == null ? "" : cita.id, t, when.getTimeInMillis(),
                    Math.min(1440, Math.max(5, m)), place.getText().toString().trim(), on)) { problem.setText(R.string.al_cannot_save); return; }
            cita = null; view = back; show();
        });
        list.addView(problem);
    }

    // --- festes religioses, nacionals i de Catalunya (les locals no hi són) i l'aniversari de Buda

    private static Calendar easter(int y) {
        int a = y % 19, b = y / 100, c = y % 100, h = (19 * a + b - (b >> 2) - (b - (b + 8) / 25 + 1) / 3 + 15) % 30,
                l = (32 + 2 * (b % 4) + 2 * (c >> 2) - h - c % 4) % 7, m = (a + 11 * h + 22 * l) / 451, n = h + l - 7 * m + 114;
        Calendar r = Calendar.getInstance();
        r.clear();
        r.set(y, n / 31 - 1, n % 31 + 1);
        return r;
    }

    private String holiday(Calendar d) {
        List<String> r = new ArrayList<>();
        Integer fixed = Map.ofEntries(Map.entry(101, R.string.al_f_newyear), Map.entry(106, R.string.al_f_epiphany), Map.entry(423, R.string.al_f_george),
                Map.entry(501, R.string.al_f_labour), Map.entry(624, R.string.al_f_john), Map.entry(815, R.string.al_f_assumption), Map.entry(911, R.string.al_f_catalonia),
                Map.entry(1012, R.string.al_f_national), Map.entry(1101, R.string.al_f_saints), Map.entry(1206, R.string.al_f_constitution),
                Map.entry(1208, R.string.al_f_immaculate), Map.entry(1225, R.string.al_f_christmas), Map.entry(1226, R.string.al_f_stephen))
                .get((d.get(Calendar.MONTH) + 1) * 100 + d.get(Calendar.DAY_OF_MONTH));
        if (fixed != null) r.add(getString(fixed));
        long from = Math.round((d.getTimeInMillis() - easter(d.get(Calendar.YEAR)).getTimeInMillis()) / 86400000.0);
        int moving = from == -7 ? R.string.al_f_palm : from == -3 ? R.string.al_f_maundy : from == -2 ? R.string.al_f_goodfriday : from == 0 ? R.string.al_f_easter
                : from == 1 ? R.string.al_f_eastermonday : from == 49 ? R.string.al_f_pentecost : from == 60 ? R.string.al_f_corpus : 0;
        if (moving != 0) r.add(getString(moving));
        // Vesak: dia 15 del quart mes lunar
        ChineseCalendar c = new ChineseCalendar();
        c.setTimeInMillis(d.getTimeInMillis() + 43200000L);
        if (c.get(ChineseCalendar.MONTH) == 3 && c.get(ChineseCalendar.DAY_OF_MONTH) == 15 && c.get(ChineseCalendar.IS_LEAP_MONTH) == 0) r.add(getString(R.string.al_f_vesak));
        return String.join(" · ", r);
    }
}

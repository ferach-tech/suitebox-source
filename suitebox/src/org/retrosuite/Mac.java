package org.retrosuite;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Les peces de la finestra retro: finestra amb ratlles i quadre de tancar, ombra dura, botons. */
final class Mac {
    static Typeface mono, bold;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, String s, float sp, boolean strong) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.BLACK);
        t.setTypeface(strong ? bold : mono);
        t.setIncludeFontPadding(false);
        return t;
    }

    static android.graphics.drawable.Drawable box(Context c, int fill) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(fill);
        d.setStroke(dp(c, 2), Color.BLACK);
        return d;
    }

    static TextView button(Context c, String s, Runnable r) {
        TextView t = text(c, s, 16, true);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(c, 52));
        t.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        t.setBackground(box(c, Color.WHITE));
        t.setOnTouchListener((v, e) -> {
            boolean down = e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE;
            t.setBackground(box(c, down ? Color.BLACK : Color.WHITE));
            t.setTextColor(down ? Color.WHITE : Color.BLACK);
            return false;
        });
        if (s.startsWith("‹") || s.startsWith("›") || s.startsWith("+") && !c.getClass().getSimpleName().equals("Calc")) {    // fletxes i sumar (menys el teclat de la calculadora), sense requadre
            t.setTextSize(s.length() == 1 ? 26 : 16);
            t.setBackground(null);
            t.setOnTouchListener((v, e) -> {
                t.setAlpha(e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE ? .35f : 1);
                return false;
            });
        }
        if (s.equals("↻")) {                                   // tornar a començar: dibuixat amb el traç de ‹ ›, sense requadre
            t.setText(" ");
            t.setTextSize(26);
            t.setContentDescription("↻");
            t.setBackground(null);
            t.setForeground(again(c));
            t.setOnTouchListener((v, e) -> {
                t.setAlpha(e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE ? .35f : 1);
                return false;
            });
        }
        if (s.equals("×") && !c.getClass().getSimpleName().equals("Calc")) {      // esborrar: › i ‹ encarats, amb el seu gruix
            t.setText(" ");
            t.setContentDescription("×");
            t.setBackground(null);
            t.setForeground(cross(c));
            t.setOnTouchListener((v, e) -> {
                t.setAlpha(e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE ? .35f : 1);
                return false;
            });
        }
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private static android.graphics.drawable.Drawable cross(Context c) {
        float w = dp(c, 15), h = dp(c, 14);
        return new android.graphics.drawable.Drawable() {
            @Override public void draw(Canvas g) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(c, 2.8f));
                p.setColor(Color.BLACK);
                float x = (getBounds().width() - w) / 2, y = (getBounds().height() - h) / 2;
                g.drawLine(x, y, x + w, y + h, p);
                g.drawLine(x + w, y, x, y + h, p);
            }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(android.graphics.ColorFilter f) { }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    /** Una volta de cantonades rectes que acaba en un ‹. */
    private static android.graphics.drawable.Drawable again(Context c) {
        float u = dp(c, 13);
        return new android.graphics.drawable.Drawable() {
            @Override public void draw(Canvas g) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u * .17f);
                p.setColor(Color.BLACK);
                float x = getBounds().width() / 2f - u / 2, y = getBounds().height() / 2f - u * .18f;
                android.graphics.Path way = new android.graphics.Path();
                way.moveTo(x, y);
                way.lineTo(x + u, y);
                way.lineTo(x + u, y + u * .85f);
                way.lineTo(x + u * .1f, y + u * .85f);
                way.moveTo(x + u * .28f, y - u * .24f);
                way.lineTo(x, y);
                way.lineTo(x + u * .28f, y + u * .24f);
                g.drawPath(way, p);
            }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(android.graphics.ColorFilter f) { }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    static final class TitleBar extends View {
        private final Paint p = new Paint();
        private String title;
        private final Runnable close;
        private Runnable menu;       // tocar el nom, només a la finestra principal
        Runnable small, tap;         // fletxa: minimitzar; tocar la barra minimitzada: tornar
        private final Typeface thin;       // el nom, sense negreta
        TitleBar(Context c, String title, Runnable close) { super(c); thin = Typeface.createFromAsset(c.getAssets(), "mono.ttf"); this.title = title; this.close = close; setContentDescription(c.getString(android.R.string.cancel)); }
        void setTitle(String t) { title = t; invalidate(); }
        void setMenu(Runnable m) { menu = m; invalidate(); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), dp(getContext(), 36)); }
        /** Barra blanca: el nom al centre, trama de píxels a banda i banda, a la dreta la fletxa de minimitzar i la X. */
        @Override protected void onDraw(Canvas g) {
            float u = dp(getContext(), 1), w = getWidth(), h = getHeight(), margin = 14 * u, icon = 14 * u;
            float left = margin + 2 * (icon + margin), right = w - left, top = h / 2 - 7 * u;
            g.drawColor(Color.WHITE);
            p.setColor(Color.BLACK);
            p.setAntiAlias(true);
            p.setStrokeWidth(2.8f * u);
            if (close != null) {                         // el teclat només porta la fletxa
                g.drawLine(w - margin - icon, top, w - margin, top + icon, p);
                g.drawLine(w - margin - icon, top + icon, w - margin, top, p);
            }
            if (small != null) {
                float a = w - margin - icon - (close != null ? icon + margin : 0);
                g.drawLine(a, top + 3 * u, a + icon / 2, top + 10 * u, p);
                g.drawLine(a + icon / 2, top + 10 * u, a + icon, top + 3 * u, p);
            }
            if (tap != null) {                           // minimitzada: fletxa amunt per tornar-la a obrir
                float a = w - 2 * icon - 2 * margin;
                g.drawLine(a, top + 10 * u, a + icon / 2, top + 3 * u, p);
                g.drawLine(a + icon / 2, top + 3 * u, a + icon, top + 10 * u, p);
            }
            g.drawRect(0, h - 2 * u, w, h, p);
            p.setTypeface(thin);
            p.setTextSize(16 * getResources().getDisplayMetrics().scaledDensity);
            float half = Math.min(p.measureText(title), right - left) / 2;
            g.save();
            g.clipRect(w / 2 - half, 0, w / 2 + half, h);
            g.drawText(title, w / 2 - half, h / 2 - (p.ascent() + p.descent()) / 2, p);
            g.restore();
            p.setAntiAlias(false);                       // píxels nets
            // la trama omple tot el que queda: de la vora al nom i del nom a les icones
            float end = w - margin - icon - (close != null && (small != null || tap != null) ? icon + margin : 0) - margin;
            for (int row = 0; row < 5; row++) {
                float y = top + row * 3 * u, shift = (row % 2) * 2 * u;
                for (float x = margin + shift; x + 2 * u <= w / 2 - half - margin; x += 4 * u) g.drawRect(x, y, x + 2 * u, y + 2 * u, p);
                for (float x = end - shift - 2 * u; x >= w / 2 + half + margin; x -= 4 * u) g.drawRect(x, y, x + 2 * u, y + 2 * u, p);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float from = getWidth() - e.getX();                  // des de la vora dreta
            boolean x = close != null && from <= dp(getContext(), 35);
            boolean down = small != null && !x && from <= dp(getContext(), close != null ? 72 : 60);
            if (!x && !down && menu == null && tap == null) return false;
            if (e.getAction() == MotionEvent.ACTION_UP) (x ? close : down ? small : tap != null ? tap : menu).run();
            return true;
        }
    }

    /** La suite: les apps que declaren aquesta acció surten a la llista (cap nom escrit al codi). */
    static final String SUITE = "org.macwindow.SUITE";

    static void suite(LinearLayout window, android.app.Activity a) {
        TitleBar bar = (TitleBar) window.getChildAt(0);
        bar.menu = () -> choose(a);
        if (!(a instanceof MainActivity)) bar.small = () -> minimize(a, bar.title);
        bar.invalidate();
    }

    // l'ordre de la llista: el més fet servir a dalt, el més especialitzat al final
    private static final String[] ORDER = {"org.retrosuite.Camera", "org.retrosuite.Galeria", "eu.ferach.gramola.", "org.retrosuite.Recreatius",
            "org.retrosuite.Calendari", "org.retrosuite.Calc", "org.retrosuite.Editor", "org.retrosuite.Almanac", "org.retrosuite.Documents",
            "org.retrosuite.Teletip", "org.retrosuite.Pinta", "org.retrosuite.Faq", "org.retrosuite.Paperera"};

    private static int rank(String name) {
        for (int i = 0; i < ORDER.length; i++) if (name.startsWith(ORDER[i])) return i;
        return ORDER.length;
    }

    /** Filets entre els elements d'una llista, com a les FAQ. */
    static LinearLayout ruled(LinearLayout list) {
        android.graphics.drawable.GradientDrawable line = new android.graphics.drawable.GradientDrawable();
        line.setColor(Color.BLACK);
        line.setSize(0, dp(list.getContext(), 2));
        list.setDividerDrawable(line);
        list.setDividerPadding(dp(list.getContext(), 6));
        list.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE | LinearLayout.SHOW_DIVIDER_BEGINNING);
        return list;
    }

    /** Opcions › Format: la llista com a icones. */
    static boolean icons(Context c) { return c.getSharedPreferences("suite", Context.MODE_PRIVATE).getBoolean("icones", false); }

    /** Opcions › Text a les icones: la llista d'icones amb el nom a sota o sense. */
    static boolean labels(Context c) { return c.getSharedPreferences("suite", Context.MODE_PRIVATE).getBoolean("etiquetes", true); }

    /** El lloc de qualsevol app oberta des d'una finestra de Suitebox: just el contingut de la finestra, així el marc cau al mateix lloc. */
    static android.graphics.Rect place(android.app.Activity a) {
        android.view.WindowMetrics m = a.getWindowManager().getCurrentWindowMetrics();
        android.graphics.Insets in = m.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        android.graphics.Rect s = m.getBounds();
        return new android.graphics.Rect(dp(a, 18) + dp(a, 2), in.top + dp(a, 18) + dp(a, 2) + dp(a, 36),
                s.width() - dp(a, 12) - dp(a, 8), s.height() - in.bottom - dp(a, 12) - dp(a, 8));
    }

    /** Obre una pantalla del telèfon (configuració, enllaços…) en finestra lliure dins del marc, no a pantalla completa. */
    static void start(android.app.Activity a, android.content.Intent i) {
        android.app.ActivityOptions o = android.app.ActivityOptions.makeCustomAnimation(a, R.anim.puja, R.anim.queda);
        o.setLaunchBounds(place(a));
        android.os.Bundle b = o.toBundle();
        b.putInt("android.activity.windowingMode", 5);          // finestra lliure; els límits sols no basten
        a.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK), b);
    }

    /** Sense accents ni majúscules, per al cercador. */
    static String plain(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    private static boolean vowel(char c) {
        return "aeiouy\u03b1\u03b5\u03b7\u03b9\u03bf\u03c5\u03c9\u0430\u0435\u0438\u043e\u0443\u044a\u044e\u044f".indexOf(plain(String.valueOf(c)).charAt(0)) >= 0;
    }

    /** Un nom d'una sola paraula que no hi cap es parteix per síl·labes (Calcula- / dora), sense deixar lletres soltes. */
    static String syllables(String word, Paint p, int width) {
        if (word.equalsIgnoreCase("documents")) return "Docu-\nments";
        int n = word.length();
        if (width <= 0 || n < 6 || word.indexOf(' ') >= 0 || p.measureText(word) <= width) return word;
        for (int pass = 0; pass < 2; pass++)
            for (int i = n - 3; i >= 3; i--) {
                boolean syllable = !vowel(word.charAt(i)) && vowel(word.charAt(i + 1))
                        && (vowel(word.charAt(i - 1)) || vowel(word.charAt(i - 2)));
                if ((pass == 1 || syllable) && p.measureText(word.substring(0, i) + "-") <= width && p.measureText(word, i, n) <= width)
                    return word.substring(0, i) + "-\n" + word.substring(i);
            }
        return word;
    }

    static LinearLayout apps(android.app.Activity a, Runnable done) { return apps(a, done, ""); }

    /** Les apps de la suite que coincideixen amb la cerca (totes, si és buida). */
    static java.util.List<android.content.pm.ResolveInfo> found(android.app.Activity a, String query) {
        android.content.pm.PackageManager pm = a.getPackageManager();
        String q = plain(query.trim());
        java.util.List<android.content.pm.ResolveInfo> out = new java.util.ArrayList<>();
        for (android.content.pm.ResolveInfo r : pm.queryIntentActivities(new android.content.Intent(SUITE).setPackage(a.getPackageName()), 0))
            if (q.isEmpty() || plain(r.loadLabel(pm).toString()).contains(q)) out.add(r);
        out.sort((x, y) -> rank(x.activityInfo.name) - rank(y.activityInfo.name));
        return out;
    }

    static LinearLayout apps(android.app.Activity a, Runnable done, String query) {
        android.content.pm.PackageManager pm = a.getPackageManager();
        java.util.List<android.content.pm.ResolveInfo> apps = found(a, query);
        if (a instanceof MainActivity && query.trim().isEmpty()) apps.add(null);          // la roda dentada, al final
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(a, 3), dp(a, 8), dp(a, 3), dp(a, 8));
        boolean grid = icons(a);
        int columns = a.getResources().getConfiguration().screenWidthDp > 600 ? 5 : 3;
        LinearLayout line = null;
        for (int i = 0; i < apps.size(); i++) {
            android.content.pm.ResolveInfo r = apps.get(i);              // null: la roda dentada de les opcions
            String pkg = r == null ? "" : r.activityInfo.packageName;
            String label = r == null ? a.getString(R.string.options) : r.loadLabel(pm).toString();
            boolean here = r != null && pkg.equals(a.getPackageName()) && r.activityInfo.name.equals(a.getClass().getName());
            TextView t = !grid ? text(a, label, 18, here) : new TextView(a) {
                @Override protected void onMeasure(int w, int h) {
                    String cut = syllables(label, getPaint(), MeasureSpec.getSize(w) - getPaddingLeft() - getPaddingRight());
                    if (!cut.contentEquals(getText())) setText(cut);
                    super.onMeasure(w, h);
                }
            };
            if (grid) { t.setText(label); t.setTextColor(Color.BLACK); t.setTypeface(here ? bold : mono); t.setIncludeFontPadding(false); }
            if (grid) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15);   // la mateixa mida a totes, sense dependre de la lletra gran del sistema
            View item = t;
            if (grid) {
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, dp(a, 14), 0, dp(a, 14));                 // tot l'ample per al nom: «Calculadora» sencera
                cell.addView(new Dibuix(a, r == null ? ".Opcions" : r.activityInfo.name, here), new LinearLayout.LayoutParams(dp(a, 56), dp(a, 56)));
                t.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                t.setMaxLines(2);                       // sempre la mateixa mida de lletra: si no hi cap, dues línies
                t.setLines(2);                          // la mateixa alçada a totes, perquè les icones quedin alineades
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);   // només parteix pels espais
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
                tp.topMargin = dp(a, 6);
                if (labels(a)) cell.addView(t, tp);
                item = cell;
            } else t.setPadding(dp(a, 10), dp(a, 16), dp(a, 10), dp(a, 16));
            if (here) { item.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
            item.setOnClickListener(v -> {
                if (r == null) { ((MainActivity) a).options(); return; }
                if (here) { done.run(); return; }
                android.content.Intent open = new android.content.Intent(SUITE).setClassName(pkg, r.activityInfo.name).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                // les finestres petites sempre damunt la llista de Suitebox, no damunt l'app d'on es ve
                if (!(a instanceof MainActivity) && (r.activityInfo.name.endsWith(".Calc") || r.activityInfo.name.endsWith(".Camera") || r.activityInfo.name.endsWith(".Pinta") || r.activityInfo.name.endsWith(".Teletip")))
                    a.startActivities(new android.content.Intent[]{new android.content.Intent(a, MainActivity.class)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT), open});
                else a.startActivity(open);
                done.run();
            });
            if (!grid) {
                if (i > 0) {                               // un filet entre element i element, com a les FAQ
                    View rule = new View(a);
                    rule.setBackgroundColor(Color.BLACK);
                    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(a, 2));
                    rp.setMargins(dp(a, 6), 0, dp(a, 6), 0);
                    list.addView(rule, rp);
                }
                list.addView(item, new LinearLayout.LayoutParams(-1, -2));
                continue;
            }
            if (i % columns == 0) { line = new LinearLayout(a); list.addView(line, new LinearLayout.LayoutParams(-1, -2)); }
            line.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        for (int i = apps.size(); grid && i % columns != 0; i++) line.addView(new View(a), new LinearLayout.LayoutParams(0, 0, 1));
        return list;
    }

    static android.app.Dialog choose(android.app.Activity a) {
        android.app.Dialog d = new android.app.Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout list = apps(a, d::dismiss);
        d.setContentView(window(a, "Suitebox", d::dismiss, list));
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels - dp(a, 48), -2);
        return d;
    }

    /** El quadre de tancar torna a la llista principal de la suite, si hi és. */
    static final String SUITE_HOME = "org.macwindow.SUITE_HOME";

    /** Les apps minimitzades (com a molt quatre), per ordre: segueixen obertes i Suitebox en mostra la barra. */
    static final java.util.LinkedHashMap<android.app.Activity, String> small = new java.util.LinkedHashMap<>();

    static Runnable changed;          // Suitebox refà les barres, encara que quedi sota una finestra petita

    static void minimize(android.app.Activity a, String title) {
        small.keySet().removeIf(x -> x.isDestroyed() || x.isFinishing());
        if (!small.containsKey(a) && small.size() >= 4) { toast(a, a.getString(R.string.ed_max)); return; }
        small.put(a, title);
        front(a);
        a.getWindow().getDecorView().setVisibility(View.INVISIBLE);         // que no s'entrevegi darrere de Suitebox
    }

    static void home(android.app.Activity a) {
        small.remove(a);
        front(a);
        if (!(a instanceof MainActivity)) a.finish();
    }

    private static void front(android.app.Activity a) {
        android.content.Intent i = new android.content.Intent(SUITE_HOME).addCategory(android.content.Intent.CATEGORY_DEFAULT);
        // tancar és només desaparèixer: cap lliscament cap al costat
        if (i.resolveActivity(a.getPackageManager()) != null)
            a.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT), android.app.ActivityOptions.makeCustomAnimation(a, R.anim.entra, R.anim.surt).toBundle());
        else a.moveTaskToBack(true);
        a.overridePendingTransition(R.anim.entra, R.anim.surt);
    }

    /** Finestra: marc negre de 2, ombra dura desplaçada, barra de títol i contingut. */
    static LinearLayout window(Context c, String title, Runnable close, View content) {
        LinearLayout w = new LinearLayout(c) {
            final Paint p = new Paint();
            @Override protected void onDraw(Canvas g) {
                float s = dp(c, 6), u = dp(c, 2), r = getWidth() - s, b = getHeight() - s;
                p.setColor(Color.BLACK);
                g.drawRect(s, s, getWidth(), getHeight(), p);
                g.drawRect(0, 0, r, b, p);
                p.setColor(Color.WHITE);
                g.drawRect(u, u, r - u, b - u, p);
            }
        };
        w.setWillNotDraw(false);
        w.setOrientation(LinearLayout.VERTICAL);
        w.setPadding(dp(c, 2), dp(c, 2), dp(c, 8), dp(c, 8));
        w.addView(new TitleBar(c, title, close));
        w.addView(content, new LinearLayout.LayoutParams(-1, -2, 0));
        return w;
    }

    // --- finestres del tema que substitueixen les natives: avisos, tria d'una opció, data i hora ---

    /** Una finestra de diàleg amb el marc de Suitebox. */
    static android.app.Dialog dialog(android.app.Activity a, String title, View content) {
        android.app.Dialog d = new android.app.Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(window(a, title, d::dismiss, content));
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels - dp(a, 48), -2);
        return d;
    }

    /** L'avís breu (abans un Toast): una finestra petita a baix que desapareix sola. */
    static void toast(android.app.Activity a, String message) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        try {
            android.app.Dialog d = new android.app.Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            TextView t = text(a, message, 15, false);
            t.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
            d.setContentView(window(a, a.getTitle().toString(), d::dismiss, t));
            Window w = d.getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
            w.setGravity(Gravity.BOTTOM);
            d.show();
            w.setLayout(a.getResources().getDisplayMetrics().widthPixels - dp(a, 48), -2);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { try { d.dismiss(); } catch (RuntimeException e) { } }, 2600);
        } catch (RuntimeException e) { /* l'activitat ja no hi és */ }
    }

    /** Triar l'hora: dues llistes amb filets, hores i minuts de cinc en cinc. */
    static void pickTime(android.app.Activity a, java.util.Calendar when, Runnable changed) {
        int[] hm = {when.get(java.util.Calendar.HOUR_OF_DAY), when.get(java.util.Calendar.MINUTE) / 5 * 5};
        LinearLayout both = new LinearLayout(a);
        both.setPadding(dp(a, 8), 0, dp(a, 8), dp(a, 8));
        android.app.Dialog[] d = new android.app.Dialog[1];
        TextView[][] cells = {new TextView[24], new TextView[12]};
        for (int col = 0; col < 2; col++) {
            LinearLayout list = new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);
            int c = col;
            for (int i = 0; i < cells[col].length; i++) {
                int v = col == 0 ? i : i * 5;
                TextView t = text(a, String.format("%02d", v), 20, false);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, dp(a, 14), 0, dp(a, 14));
                cells[col][i] = t;
                t.setOnClickListener(x -> {
                    hm[c] = v;
                    for (int k = 0; k < cells[c].length; k++) {
                        boolean on = (c == 0 ? k : k * 5) == v;
                        cells[c][k].setBackgroundColor(on ? Color.BLACK : Color.TRANSPARENT);
                        cells[c][k].setTextColor(on ? Color.WHITE : Color.BLACK);
                    }
                });
                if (v == hm[col]) { t.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
                list.addView(t);
            }
            ruled(list);
            ScrollView scroll = new ScrollView(a);
            scroll.addView(list);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(a, 330), 1);
            p.setMargins(dp(a, 6), 0, dp(a, 6), 0);
            both.addView(scroll, p);
        }
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(both);
        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.END);
        foot.setPadding(dp(a, 14), 0, dp(a, 14), dp(a, 12));
        foot.addView(button(a, "OK", () -> {
            when.set(java.util.Calendar.HOUR_OF_DAY, hm[0]);
            when.set(java.util.Calendar.MINUTE, hm[1]);
            d[0].dismiss();
            changed.run();
        }));
        v.addView(foot);
        d[0] = dialog(a, String.format("%02d:%02d", hm[0], hm[1]), v);
        // el desplaçament porta l'hora triada a la vista
        both.post(() -> { for (int col = 0; col < 2; col++) ((ScrollView) both.getChildAt(col)).scrollTo(0, Math.max(0, cells[col][(col == 0 ? hm[0] : hm[1] / 5)].getTop() - dp(a, 100))); });
    }

}

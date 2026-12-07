package eu.ferach.gramola;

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
        t.setOnClickListener(v -> r.run());
        return t;
    }

    static final class TitleBar extends View {
        private final Paint p = new Paint();
        private final String title;
        private final Runnable close;
        private Runnable menu;       // tocar el nom, només a la finestra principal
        public Runnable small;     // la fletxa de minimitzar; només dins de Suitebox
        private final Typeface thin;       // el nom, sense negreta
        TitleBar(Context c, String title, Runnable close) { super(c); thin = Typeface.createFromAsset(c.getAssets(), "mono.ttf"); this.title = title; this.close = close; setContentDescription(c.getString(R.string.g_close)); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), dp(getContext(), 36)); }
        /** Barra blanca: el nom al centre, trama de píxels a banda i banda, a la dreta la fletxa de minimitzar i la X. */
        @Override protected void onDraw(Canvas g) {
            float u = dp(getContext(), 1), w = getWidth(), h = getHeight(), margin = 14 * u, icon = 14 * u;
            float left = margin + 2 * (icon + margin), right = w - left, top = h / 2 - 7 * u;
            g.drawColor(Color.WHITE);
            p.setColor(Color.BLACK);
            p.setAntiAlias(true);
            p.setStrokeWidth(2.8f * u);
            g.drawLine(w - margin - icon, top, w - margin, top + icon, p);
            g.drawLine(w - margin - icon, top + icon, w - margin, top, p);
            if (small != null) {
                float a = w - 2 * icon - 2 * margin;
                g.drawLine(a, top + 3 * u, a + icon / 2, top + 10 * u, p);
                g.drawLine(a + icon / 2, top + 10 * u, a + icon, top + 3 * u, p);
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
            float end = w - margin - icon - (small != null ? icon + margin : 0) - margin;
            for (int row = 0; row < 5; row++) {
                float y = top + row * 3 * u, shift = (row % 2) * 2 * u;
                for (float x = margin + shift; x + 2 * u <= w / 2 - half - margin; x += 4 * u) g.drawRect(x, y, x + 2 * u, y + 2 * u, p);
                for (float x = end - shift - 2 * u; x >= w / 2 + half + margin; x -= 4 * u) g.drawRect(x, y, x + 2 * u, y + 2 * u, p);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float from = getWidth() - e.getX();                  // des de la vora dreta
            boolean x = from <= dp(getContext(), 35), down = small != null && !x && from <= dp(getContext(), 72);
            if (!x && !down && menu == null) return false;
            if (e.getAction() == MotionEvent.ACTION_UP) (x ? close : down ? small : menu).run();
            return true;
        }
    }

    /** La suite: les apps que declaren aquesta acció surten a la llista (cap nom escrit al codi). */
    static final String SUITE = "org.macwindow.SUITE";

    static void suite(LinearLayout window, android.app.Activity a) {
        TitleBar bar = (TitleBar) window.getChildAt(0);
        bar.menu = () -> choose(a);
        bar.invalidate();
    }

    /** L'ordre de la llista, triat per l'usuari; el que no hi és va al final. */
    private static final String[] ORDER = {"org.retrosuite.Editor", "org.retrosuite.Calendari", "org.retrosuite.Almanac", "eu.ferach.gramola.",
            "org.retrosuite.Teletip", "org.retrosuite.Recreatius", "org.retrospace.", "eu.ferach.memoria."};

    private static int rank(String name) {
        for (int i = 0; i < ORDER.length; i++) if (name.startsWith(ORDER[i])) return i;
        return ORDER.length;
    }

    /** La llista de les apps de la suite; done es crida un cop triada. */
    static LinearLayout apps(android.app.Activity a, Runnable done) {
        android.content.pm.PackageManager pm = a.getPackageManager();
        java.util.List<android.content.pm.ResolveInfo> apps = pm.queryIntentActivities(new android.content.Intent(SUITE), 0);
        apps.sort((x, y) -> x.activityInfo.name.equals(y.activityInfo.name) ? 0 : rank(x.activityInfo.name) != rank(y.activityInfo.name)
                ? rank(x.activityInfo.name) - rank(y.activityInfo.name) : x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        for (android.content.pm.ResolveInfo r : apps) {
            String pkg = r.activityInfo.packageName;
            boolean here = pkg.equals(a.getPackageName()) && r.activityInfo.name.equals(a.getClass().getName());
            TextView t = text(a, r.loadLabel(pm).toString(), 18, here);
            t.setPadding(dp(a, 10), dp(a, 16), dp(a, 10), dp(a, 16));
            if (here) { t.setBackgroundColor(Color.BLACK); t.setTextColor(Color.WHITE); }
            t.setOnClickListener(v -> {
                if (here) { done.run(); return; }
                a.startActivity(new android.content.Intent(SUITE).setClassName(pkg, r.activityInfo.name).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
                a.moveTaskToBack(true);        // si no, es veuria darrere la finestra nova
                done.run();
            });
            list.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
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

    static void home(android.app.Activity a) {
        android.content.Intent i = new android.content.Intent(SUITE_HOME).addCategory(android.content.Intent.CATEGORY_DEFAULT);
        if (i.resolveActivity(a.getPackageManager()) != null) a.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        a.moveTaskToBack(true);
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
}

package org.retrosuite;

import android.app.Activity;
import android.content.Intent;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.*;

/** Dibuix senzill: colors de 16 bits (RGB 5-6-5), cinc pinzells i mida variable. Desa PNG a Documents › dibuixos. */
public class Pinta extends Activity {
    private static final int ROUND = 0, SQUARE = 1, PEN = 2, SPRAY = 3, ERASER = 4;
    private int brush = ROUND, color = Color.BLACK, size = 12;
    private final float[] hsv = {0, 1, 0};
    private Sheet sheet;
    private File file;
    private View sample;
    private final View[] brushes = new View[5];

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    /** El color més proper dels 65.536 de 16 bits. */
    private static int to16(int c) {
        int r = Color.red(c) >> 3, g = Color.green(c) >> 2, b = Color.blue(c) >> 3;
        return Color.rgb(r << 3 | r >> 2, g << 2 | g >> 4, b << 3 | b >> 2);
    }

    private int dp(float v) { return Mac.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(8), dp(6), dp(8), dp(6));

        LinearLayout actions = new LinearLayout(this);
        button(actions, getString(R.string.ed_new), () -> { sheet.clear(); file = null; });
        button(actions, getString(R.string.ed_open), this::choose);
        button(actions, getString(R.string.ed_save), this::save);
        body.addView(actions);

        sheet = new Sheet(this);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        FrameLayout paper = new FrameLayout(this);               // el full, i desfer a la cantonada de baix a la dreta
        paper.addView(sheet, new FrameLayout.LayoutParams(-1, -2));
        paper.addView(Mac.button(this, "↻", () -> sheet.undo()), new FrameLayout.LayoutParams(dp(52), dp(48), Gravity.END | Gravity.BOTTOM));
        body.addView(paper, p);

        LinearLayout tools = new LinearLayout(this);
        for (int i = 0; i < brushes.length; i++) {
            int n = i;
            brushes[i] = new Tip(this, n);
            brushes[i].setOnClickListener(v -> { brush = n; for (View t : brushes) t.invalidate(); });
            tools.addView(brushes[i], new LinearLayout.LayoutParams(0, dp(36), 1));
        }
        body.addView(tools);

        LinearLayout width = new LinearLayout(this);
        width.setGravity(Gravity.CENTER_VERTICAL);
        sample = new View(this) {
            private final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas g) {
                q.setColor(color);
                g.drawCircle(getWidth() / 2f, getHeight() / 2f, Math.min(dp(size), getHeight()) / 2f, q);
            }
        };
        width.addView(sample, new LinearLayout.LayoutParams(dp(40), dp(40)));
        SeekBar bar = new SeekBar(this);
        bar.setMax(59);
        bar.setProgress(size - 1);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.BLACK));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.BLACK));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { size = v + 1; sample.invalidate(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        width.addView(bar, new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(width);

        // tres tires: to, intensitat i claror; entre les tres donen qualsevol dels colors de 16 bits
        for (int i = 0; i < 3; i++) {
            LinearLayout.LayoutParams s = new LinearLayout.LayoutParams(-1, dp(26));
            s.topMargin = dp(4);
            body.addView(new Strip(this, i), s);
        }

        FrameLayout desk = new FrameLayout(this);
        LinearLayout window = Mac.window(this, getString(R.string.ed_draw), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL);
        wp.setMargins(dp(32), dp(18), dp(26), dp(12));       // com la càmera: Suitebox es veu al voltant
        desk.addView(window, wp);
        window.setClickable(true);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        // pintar prop de les vores no ha de disparar el gest d'enrere
        desk.addOnLayoutChangeListener((v, l, t, r, bottom, a, c, d, e) -> {
            Rect area = new Rect();
            sheet.getDrawingRect(area);
            sheet.setSystemGestureExclusionRects(Collections.singletonList(area));
        });
        setContentView(desk);
        take(getIntent());
    }

    private void button(LinearLayout row, String label, Runnable r) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = row.getChildCount() > 0 ? dp(8) : 0;      // a ran del full, amb el mateix espai entre ells
        TextView t = Mac.button(this, label, r);
        t.setSingleLine();                                       // tres botons: la lletra s'ajusta a l'idioma
        t.setPadding(dp(2), 0, dp(2), 0);
        t.setGravity(Gravity.CENTER);
        t.setAutoSizeTextTypeUniformWithConfiguration(9, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        p.height = dp(44);
        row.addView(t, p);
    }

    @Override public void onBackPressed() { Mac.home(this); }

    /** Les fotos i els dibuixos de Suitebox. */
    private void choose() {
        android.app.Dialog d = new android.app.Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(8), dp(8), dp(8), dp(8));
        Carpetes folders = new Carpetes(this, f -> {
            if (!Carpetes.image(f)) return;
            d.dismiss();
            file = f.getParentFile().equals(Suite.drawings()) ? f : null;        // una foto no se sobreescriu
            sheet.load(BitmapFactory.decodeFile(f.getPath()));
        }, d::dismiss);
        v.addView(folders, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout w = Mac.window(this, getString(R.string.ed_open), d::dismiss, v);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        d.setContentView(w);
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(30), getResources().getDisplayMetrics().heightPixels * 7 / 10);
        folders.show();
    }

    /** Desa com a PNG a la carpeta dibuixos, al costat de la de les notes. */
    private void save() {
        if (sheet.picture == null) return;
        File to = file;
        for (int n = 1; to == null; n++) {
            File f = new File(Suite.drawings(), "dibuix " + n + ".png");
            if (!f.exists()) to = f;
        }
        try (OutputStream o = new FileOutputStream(to)) {
            sheet.picture.compress(Bitmap.CompressFormat.PNG, 100, o);
            file = to;
            Mac.toast(this, getString(R.string.ed_saved));
        } catch (java.io.IOException e) { Mac.toast(this, getString(R.string.ed_cannot_save)); }
    }

    /** Documents o una finestra de l'inici hi envien un dibuix per seguir-lo. */
    private void take(Intent i) {
        String path = i == null ? null : i.getStringExtra("fitxer");
        if (path == null) return;
        i.removeExtra("fitxer");
        file = new File(path);
        sheet.open();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); take(i); }

    /** El full on es pinta. */
    private final class Sheet extends View {
        Bitmap picture;
        private Canvas on;
        private final Deque<Bitmap> before = new ArrayDeque<>();
        private final Paint q = new Paint(), frame = new Paint();
        private final Random random = new Random();
        private float x, y;

        Sheet(Context c) { super(c); }

        @Override protected void onMeasure(int w, int h) { super.onMeasure(w, w); }     // quadrat, com les fotos

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w == 0 || h == 0 || picture != null) return;
            picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            picture.eraseColor(Color.WHITE);
            on = new Canvas(picture);
            if (waiting != null) load(waiting); else open();
        }

        /** El dibuix obert, centrat i sencer. */
        void open() { if (file != null) load(BitmapFactory.decodeFile(file.getPath())); }

        private Bitmap waiting;                        // arribada abans que el full tingui mida

        void load(Bitmap b) {
            if (b == null) return;
            if (picture == null) { waiting = b; return; }
            waiting = null;
            before.clear();
            picture.eraseColor(Color.WHITE);
            Matrix m = new Matrix();
            m.setRectToRect(new RectF(0, 0, b.getWidth(), b.getHeight()), new RectF(0, 0, picture.getWidth(), picture.getHeight()), Matrix.ScaleToFit.CENTER);
            on.drawBitmap(b, m, new Paint(Paint.FILTER_BITMAP_FLAG));
            invalidate();
        }

        @Override protected void onDraw(Canvas g) {
            if (picture != null) g.drawBitmap(picture, 0, 0, null);
            frame.setStyle(Paint.Style.STROKE);
            frame.setStrokeWidth(dp(4));
            g.drawRect(0, 0, getWidth(), getHeight(), frame);
        }

        private void keep() {
            before.push(picture.copy(Bitmap.Config.ARGB_8888, false));
            if (before.size() > 8) before.removeLast();
        }

        void clear() {
            if (picture == null) return;
            keep();
            picture.eraseColor(Color.WHITE);
            invalidate();
        }

        void undo() {
            if (before.isEmpty()) return;
            on.drawBitmap(before.pop(), 0, 0, null);
            invalidate();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (picture == null) return false;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                keep();
                x = e.getX(); y = e.getY();
                stroke(x, y);
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) stroke(e.getX(), e.getY());
            invalidate();
            return true;
        }

        private void stroke(float nx, float ny) {
            float w = dp(size);
            q.reset();
            q.setColor(brush == ERASER ? Color.WHITE : color);
            if (brush == ROUND || brush == ERASER) {
                q.setAntiAlias(true);
                q.setStrokeWidth(w);
                q.setStrokeCap(Paint.Cap.ROUND);
                on.drawLine(x, y, nx, ny, q);
                on.drawCircle(nx, ny, w / 2, q);
            } else {
                int steps = 1 + (int) (Math.hypot(nx - x, ny - y) / (brush == SPRAY ? Math.max(4, w / 3) : 2));
                for (int i = 1; i <= steps; i++) {
                    float px = x + (nx - x) * i / steps, py = y + (ny - y) * i / steps;
                    if (brush == SQUARE) on.drawRect(px - w / 2, py - w / 2, px + w / 2, py + w / 2, q);
                    else if (brush == PEN) {                       // plomí inclinat
                        q.setStrokeWidth(Math.max(3, w / 5));
                        on.drawLine(px - w / 2, py + w / 2, px + w / 2, py - w / 2, q);
                    } else for (int n = 0; n < 12; n++) {          // esprai
                        double a = random.nextDouble() * 2 * Math.PI, r = Math.sqrt(random.nextDouble()) * w;
                        on.drawCircle(px + (float) (Math.cos(a) * r), py + (float) (Math.sin(a) * r), dp(0.8f), q);
                    }
                }
            }
            x = nx; y = ny;
        }
    }

    /** El botó d'un pinzell: mostra el traç que fa. */
    private final class Tip extends View {
        private final int kind;
        private final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);

        Tip(Context c, int kind) { super(c); this.kind = kind; }

        @Override protected void onDraw(Canvas g) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = dp(9);
            boolean on = brush == kind;
            g.drawColor(on ? Color.BLACK : Color.WHITE);
            q.setColor(on ? Color.WHITE : Color.BLACK);
            q.setStrokeWidth(dp(3));
            q.setStyle(Paint.Style.FILL);
            if (kind == ROUND) g.drawCircle(cx, cy, r, q);
            else if (kind == SQUARE) g.drawRect(cx - r, cy - r, cx + r, cy + r, q);
            else if (kind == PEN) g.drawLine(cx - r, cy + r, cx + r, cy - r, q);
            else if (kind == SPRAY) for (int i = 0; i < 24; i++) g.drawCircle(cx + (float) Math.cos(i * 2.4) * r * (i % 5 + 1) / 4, cy + (float) Math.sin(i * 2.4) * r * (i % 5 + 1) / 4, dp(1), q);
            else {                                                 // goma
                q.setStyle(Paint.Style.STROKE);
                g.drawRect(cx - r * 1.3f, cy - r * 0.7f, cx + r * 1.3f, cy + r * 0.7f, q);
                g.drawLine(cx, cy - r * 0.7f, cx, cy + r * 0.7f, q);
            }
        }
    }

    /** Una tira de color: 0 el to, 1 la intensitat, 2 la claror. */
    private final class Strip extends View {
        private final int which;
        private final Paint q = new Paint();
        private final List<Strip> all;

        Strip(Context c, int which) {
            super(c);
            this.which = which;
            all = strips;
            all.add(this);
        }

        @Override protected void onDraw(Canvas g) {
            float[] c = hsv.clone();
            int n = 64;
            for (int i = 0; i < n; i++) {
                c[which] = which == 0 ? i * 360f / n : i / (n - 1f);
                if (which == 0) { c[1] = 1; c[2] = 1; }
                if (which == 1) c[2] = Math.max(c[2], 0.6f);
                q.setColor(to16(Color.HSVToColor(c)));
                g.drawRect(i * getWidth() / (float) n, 0, (i + 1) * getWidth() / (float) n + 1, getHeight(), q);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            float v = Math.max(0, Math.min(1, e.getX() / getWidth()));
            hsv[which] = which == 0 ? v * 359 : v;
            if (which == 0 && hsv[2] < 0.15f) { hsv[1] = 1; hsv[2] = 1; }          // venint del negre, que el to es vegi
            color = to16(Color.HSVToColor(hsv));
            if (brush == ERASER) { brush = ROUND; for (View t : brushes) t.invalidate(); }
            for (Strip s : all) s.invalidate();
            sample.invalidate();
            return true;
        }
    }

    private final List<Strip> strips = new ArrayList<>();
}

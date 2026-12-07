package org.retrosuite;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.FrameLayout;

/** El teclat de Suitebox dibuixat dins de les finestres de l'app, sense haver d'activar-lo a Android. */
public class Dedins extends Teclat {
    private final Window win;
    private final Handler h = new Handler(Looper.getMainLooper());
    private View field, keys;
    private InputConnection ic;
    private EditorInfo info = new EditorInfo();
    private final Runnable watch = new Runnable() {
        @Override public void run() { look(); h.postDelayed(this, 150); }
    };

    Dedins(Activity a) { this(a, a.getWindow()); }

    private Dedins(Context c, Window w) {
        win = w;
        attachBaseContext(c);
    }

    /** Les finestretes són finestres a part: les que tenen on escriure passen a ocupar la pantalla i porten el seu teclat. */
    public static void dialog(Dialog d) {
        Window w = d.getWindow();
        ViewGroup content = w.findViewById(android.R.id.content);
        View box = content.getChildAt(0);
        if (box == null || !writes(box)) return;
        FrameLayout desk = new FrameLayout(d.getContext());
        desk.setOnClickListener(v -> d.cancel());
        content.removeView(box);
        box.setClickable(true);
        desk.addView(box, new FrameLayout.LayoutParams(w.getAttributes().width, -2, Gravity.CENTER));
        content.addView(desk, new FrameLayout.LayoutParams(-1, -1));
        w.setLayout(-1, -1);
        if (android.os.Build.VERSION.SDK_INT >= 30) {                 // fins a baix de tot, també sota la barra del sistema
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.setFitInsetsTypes(WindowInsets.Type.statusBars());
            w.setAttributes(lp);
            WindowInsetsController bars = w.getInsetsController();       // sense barra, com a les finestres de l'app
            if (bars != null) {
                bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                bars.hide(WindowInsets.Type.navigationBars());
            }
        }
        Dedins k = new Dedins(d.getContext(), w);
        desk.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { }
            public void onViewDetachedFromWindow(View v) { k.off(); }
        });
        k.on();
    }

    private static boolean writes(View v) {
        if (v instanceof EditText) return true;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (writes(((ViewGroup) v).getChildAt(i))) return true;
        return false;
    }

    void on() {
        win.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);       // el teclat del telèfon no surt
        h.removeCallbacks(watch);
        h.post(watch);
    }

    void off() { h.removeCallbacks(watch); }

    /** Segueix el camp on s'escriu (també els de dins de les pàgines web, que no avisen). */
    private void look() {
        View f = win.getCurrentFocus();
        if (f != null && !f.onCheckIsTextEditor()) f = null;
        if (f != field) {
            field = f;
            ic = null;
            if (f != null) { connect(); refresh(); }
        }
        FrameLayout content = win.findViewById(android.R.id.content);
        if (field != null && keys == null) {
            strip = android.graphics.Color.BLACK;
            keys = onCreateInputView();
            keys.setOnApplyWindowInsetsListener((v, in) -> in);     // dins l'app no hi ha barra a sota: les tecles arriben a baix de tot
            FrameLayout.LayoutParams down = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            
            keys.setPadding(0, 0, 0, Mac.dp(this, 16));            // franja negra sota les tecles: les cantonades de la pantalla no les tallen
            content.addView(keys, down);
        }
        if (keys != null) keys.setVisibility(field != null ? View.VISIBLE : View.GONE);
        View window = content.getChildAt(0);                       // la finestra puja per no quedar tapada
        if (window == null || window == keys) return;
        int under = field != null ? keys.getHeight() : 0;
        // la finestra s'enganxa al teclat (sense marge ni ombra): així no s'entreveu la llista de darrere
        if (under > 0 && win.getCallback() instanceof android.app.Activity) under -= Mac.dp(this, 20);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) window.getLayoutParams();
        if (p.bottomMargin != under) { p.bottomMargin = under; window.setLayoutParams(p); }
    }

    private void connect() {
        info = new EditorInfo();
        ic = field.onCreateInputConnection(info);
    }

    @Override public InputConnection getCurrentInputConnection() {
        if (ic == null && field != null) connect();
        return ic;
    }

    @Override public EditorInfo getCurrentInputEditorInfo() { return info; }

    @Override public void requestHideSelf(int flags) {
        if (field != null) field.clearFocus();
    }
}

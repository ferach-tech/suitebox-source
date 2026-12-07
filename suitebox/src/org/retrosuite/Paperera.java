package org.retrosuite;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.HashSet;
import java.util.Set;

/** La paperera: les apps tretes de la llista només es poden recuperar; notes, fotos i documents també es poden esborrar del tot. */
public class Paperera extends Activity {
    private LinearLayout list;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("paperera", 0); }

    private static File bin(Context c) {
        File d = new File(c.getFilesDir(), "paperera");
        d.mkdirs();
        return d;
    }

    /** Un nom lliure a la carpeta, conservant l'extensió. */
    private static File free(File dir, String name) {
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name, ext = dot > 0 ? name.substring(dot) : "";
        File f = new File(dir, name);
        for (int n = 2; f.exists(); n++) f = new File(dir, base + " " + n + ext);
        return f;
    }

    static void take(Context c, File f) {
        File to = free(bin(c), f.getName());
        if (f.renameTo(to)) prefs(c).edit().putString("from_" + to.getName(), f.getParent()).apply();
    }

    private void restore(File f) {
        File dir = new File(prefs(this).getString("from_" + f.getName(), Suite.docs().getPath()));
        dir.mkdirs();
        if (f.renameTo(free(dir, f.getName()))) prefs(this).edit().remove("from_" + f.getName()).apply();
        show();
    }

    private static void erase(File f) {
        File[] all = f.listFiles();
        if (all != null) for (File x : all) erase(x);
        f.delete();
    }

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    private int dp(float v) { return Mac.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(8), dp(8), dp(8), dp(8));
        ScrollView body = new ScrollView(this);
        body.addView(list);
        FrameLayout desk = new FrameLayout(this);
        LinearLayout window = Mac.window(this, getString(R.string.ed_trash), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(desk);
    }

    @Override protected void onResume() { super.onResume(); show(); }
    @Override public void onBackPressed() { Mac.home(this); }

    private void show() {
        list.removeAllViews();
        File[] all = bin(this).listFiles();
        if (all != null) for (File f : all)
            row(new Dibuix(this, f.isDirectory() ? ".Documents" : Carpetes.image(f) ? ".Galeria" : ".Editor", false), f.getName(), () -> restore(f), () -> {
                TextView sure = Mac.text(this, f.getName(), 15, true);
                sure.setPadding(dp(12), dp(12), dp(12), dp(12));
                LinearLayout v = new LinearLayout(this);
                v.setOrientation(LinearLayout.VERTICAL);
                v.addView(sure);
                android.app.Dialog d = Mac.dialog(this, getString(R.string.ed_trash), v);
                v.addView(Mac.button(this, getString(R.string.remove), () -> {
                    erase(f);
                    prefs(this).edit().remove("from_" + f.getName()).apply();
                    d.dismiss();
                    show();
                }));
            });
    }

    private void row(View icon, String name, Runnable back, Runnable erase) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, dp(6), 0, dp(6));
        line.addView(icon, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView t = Mac.text(this, name, 15, false);
        t.setPadding(dp(8), 0, dp(8), 0);
        line.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(Mac.button(this, "↶", back), new LinearLayout.LayoutParams(dp(48), -2));
        View x = erase == null ? new View(this) : Mac.button(this, "×", erase);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(48), erase == null ? 0 : -2);
        p.leftMargin = dp(6);
        line.addView(x, p);
        list.addView(line);
    }
}

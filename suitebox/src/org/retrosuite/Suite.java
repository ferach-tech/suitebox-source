package org.retrosuite;

import android.app.*;
import android.os.Bundle;
import android.os.Environment;
import java.io.File;

/** Sap si ara mateix hi ha alguna finestra de Suitebox a la pantalla. */
public class Suite extends Application {
    private static int started;
    private final java.util.WeakHashMap<Activity, Dedins> keyboards = new java.util.WeakHashMap<>();
    /** El llançador ho posa abans d'obrir una app de la suite: la seva finestra puja sencera, com el calaix. */
    static boolean pujar;
    static boolean visible() { return started > 0; }

    private static Application me;

    /** La carpeta dels fons, dins l'app. */
    static File walls() {
        File dir = new File(me.getFilesDir(), "wallpapers");
        return dir;
    }

    /** Els documents de Suitebox: dins l'app, privats. */
    static File docs() { return new File(me.getFilesDir(), "documents"); }

    /** La carpeta dels dibuixos; sempre hi és. */
    static File drawings() {
        File dir = new File(docs(), "dibuixos");
        dir.mkdirs();
        return dir;
    }

    /** La carpeta de les fotos pixelades; sempre hi és. */
    static File photos() {
        File dir = new File(docs(), "fotos");
        dir.mkdirs();
        return dir;
    }

    /** La carpeta dels vídeos de la càmera; sempre hi és. Els d'abans eren a fotos. */
    static File videos() {
        File dir = new File(docs(), "videos");
        dir.mkdirs();
        File[] old = photos().listFiles((d, n) -> n.endsWith(".mp4"));
        if (old != null) for (File f : old) {
            File to = new File(dir, f.getName());
            if (!to.exists()) f.renameTo(to);
        }
        return dir;
    }

    /** La carpeta de les notes; sempre hi és. */
    static File notes() {
        File dir = new File(docs(), "notes");
        dir.mkdirs();
        drawings();
        photos();
        videos();
        return dir;
    }

    /** La Gramola porta la seva barra: se li dona la mateixa fletxa de minimitzar. */
    private static void borrowed(Activity a, android.view.View v) {
        if (v.getClass().getName().endsWith("Mac$TitleBar")) {
            try {
                v.getClass().getField("small").set(v, (Runnable) () -> Mac.minimize(a, String.valueOf(a.getTitle())));
                v.invalidate();
            } catch (ReflectiveOperationException | IllegalArgumentException e) { android.util.Log.w("Suitebox", e); }
        } else if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) borrowed(a, g.getChildAt(i));
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        me = this;
        // tan aviat com Android engega l'app: en obrir-la el primer cop i just després d'actualitzar-la
        notes();
        walls();
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            // cap transició del sistema (finestra per un costat i contingut per l'altre) a cap finestra de Suitebox
            public void onActivityPreCreated(Activity a, Bundle b) {
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    a.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0);
                    a.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0);
                } else a.overridePendingTransition(0, 0);
            }
            public void onActivityStarted(Activity a) { started++; }
            public void onActivityStopped(Activity a) { started--; }
            public void onActivityCreated(Activity a, Bundle b) { open.add(a); }
            private final java.util.Set<Activity> open = new java.util.LinkedHashSet<>();
            private Activity home;
            /** Les finestres són translúcides: a sota de la que és davant només s'ha de veure l'última llista de Suitebox. */
            private void alone(Activity front) {
                if (front instanceof MainActivity) home = front;
                for (Activity x : open) {
                    if (x.getTaskId() != front.getTaskId()) continue;
                    boolean seen = x == front || x == home && !(front instanceof MainActivity);
                    x.getWindow().getDecorView().setVisibility(seen ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
                }
            }
            public void onActivityPreResumed(Activity a) {
                if (pujar && !(a instanceof MainActivity)) a.findViewById(android.R.id.content).setTranslationY(a.getResources().getDisplayMetrics().heightPixels);
            }
            public void onActivityResumed(Activity a) {
                if (Mac.small.remove(a) != null && Mac.changed != null) Mac.changed.run();      // si torna al davant ja no és minimitzada
                alone(a);
                if (!a.getClass().getName().startsWith("org.retrosuite.")) borrowed(a, a.getWindow().getDecorView());
                Dedins k = keyboards.get(a);
                if (k == null) keyboards.put(a, k = new Dedins(a));
                k.on();
                android.view.WindowInsetsController bars = a.getWindow().getInsetsController();       // la barra de tres botons només es veu amb el teclat desplegat
                if (bars != null) {
                    bars.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    bars.hide(android.view.WindowInsets.Type.navigationBars());
                    bars.setSystemBarsAppearance(android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS, android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                }
                if (!pujar || a instanceof MainActivity) return;
                pujar = false;
                a.findViewById(android.R.id.content).animate().translationY(0).setDuration(420)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            }
            public void onActivityPaused(Activity a) { Dedins k = keyboards.get(a); if (k != null) k.off(); }
            public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            public void onActivityDestroyed(Activity a) { open.remove(a); if (home == a) home = null; }
        });
    }
}

package org.retrosuite;

import android.app.Activity;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.TextView;
import android.widget.Toast;

/** Una finestra de Suitebox en un espai de la pantalla d'inici: una nota o una cita, fins que es tanca. */
public class Paper extends AppWidgetProvider {
    private static final String PINNED = "org.retrosuite.PINNED", CLOSE = "org.retrosuite.CLOSE";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("paper", 0); }

    /** Demana a Android que la posi a l'inici (ell demana confirmació). file: la nota d'on surt, o "". */
    static void pin(Activity a, String title, String text, String file) {
        AppWidgetManager m = a.getSystemService(AppWidgetManager.class);
        if (android.os.Build.VERSION.SDK_INT < 31 || m == null || !m.isRequestPinAppWidgetSupported()) {
            Toast.makeText(a, R.string.no_app, Toast.LENGTH_SHORT).show();
            return;
        }
        prefs(a).edit().putString("title", title).putString("text", text.length() > 20000 ? text.substring(0, 20000) : text).putString("file", file).apply();
        PendingIntent done = PendingIntent.getBroadcast(a, 0, new Intent(a, Inside.class).setAction(PINNED),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);           // el sistema hi posa quina és
        m.requestPinAppWidget(new ComponentName(a, Paper.class), null, done);
    }

    /** Els avisos propis (fixat, tancar) van a un receptor tancat: cap altra app no els pot enviar. */
    public static final class Inside extends android.content.BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) { own(c, i); }
    }

    private static void own(Context c, Intent i) {
        String action = i.getAction();
        if (PINNED.equals(action)) {
            int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
            SharedPreferences p = prefs(c);
            if (id == 0 || !p.contains("title")) return;
            p.edit().putString("title_" + id, p.getString("title", "")).putString("text_" + id, p.getString("text", ""))
                    .putString("file_" + id, p.getString("file", ""))
                    .remove("title").remove("text").remove("file").apply();
            draw(c, id);
        } else if (CLOSE.equals(action) && i.getData() != null) {
            int id = Integer.parseInt(i.getData().getSchemeSpecificPart());
            forget(c, id);
            draw(c, id);
        }
    }

    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) {          // en actualitzar l'app es tornen a dibuixar
            AppWidgetManager m = c.getSystemService(AppWidgetManager.class);
            onUpdate(c, m, m.getAppWidgetIds(new ComponentName(c, Paper.class)));
        } else super.onReceive(c, i);
    }

    private static void forget(Context c, int id) { prefs(c).edit().remove("title_" + id).remove("text_" + id).remove("file_" + id).apply(); }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) draw(c, id); }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) { draw(c, id); }
    @Override public void onDeleted(Context c, int[] ids) { for (int id : ids) forget(c, id); }

    static void draw(Context c, int id) {
        if (android.os.Build.VERSION.SDK_INT < 31) return;
        AppWidgetManager m = c.getSystemService(AppWidgetManager.class);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.paper);
        String title = prefs(c).getString("title_" + id, "");
        v.setViewVisibility(R.id.paper_box, title.isEmpty() ? View.INVISIBLE : View.VISIBLE);       // tancada: no es veu res
        if (!title.isEmpty()) {
            android.os.Bundle o = m.getAppWidgetOptions(id);
            int width = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 132), height = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 132);
            Bitmap b = picture(c, title, prefs(c).getString("text_" + id, ""), prefs(c).getString("file_" + id, ""));
            // petita, perquè en càpiguen sis per pàgina, cadascuna en un forat de 2×2: es redueix sencera fins que hi entra
            float density = c.getResources().getDisplayMetrics().density, wide = b.getWidth() / density, high = b.getHeight() / density;
            float k = Math.min(1, Math.min(width / wide, height / high));
            v.setViewLayoutWidth(R.id.paper_picture, wide * k, TypedValue.COMPLEX_UNIT_DIP);
            v.setViewLayoutHeight(R.id.paper_picture, high * k, TypedValue.COMPLEX_UNIT_DIP);
            v.setImageViewBitmap(R.id.paper_picture, b);
            Uri which = Uri.fromParts("paper", String.valueOf(id), null);
            v.setOnClickPendingIntent(R.id.paper_close, PendingIntent.getBroadcast(c, 0,
                    new Intent(c, Inside.class).setAction(CLOSE).setData(which), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            // un toc la posa gran i dreta
            v.setOnClickPendingIntent(R.id.paper_picture, PendingIntent.getActivity(c, 0,
                    new Intent(c, Retoc.class).setData(which).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        m.updateAppWidget(id, v);
    }

    /** La finestra dibuixada: sota la barra, l'espai blanc és quadrat. */
    private static Bitmap picture(Context c, String title, String text, String file) {
        Mac.mono = Typeface.createFromAsset(c.getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(c.getAssets(), "mono-bold.ttf");
        int side = Mac.dp(c, 160), pad = Mac.dp(c, 10);
        TextView t = Mac.text(c, text, 17, false);                // gran, que després es redueix
        t.setPadding(pad, pad, pad, pad);
        View content = t;
        if (file.endsWith(".png")) {
            android.widget.ImageView image = new android.widget.ImageView(c);
            image.setImageBitmap(BitmapFactory.decodeFile(file));
            content = image;
        }
        LinearLayout w = Mac.window(c, title, () -> { }, content);
        content.setLayoutParams(new LinearLayout.LayoutParams(side, side));
        w.measure(View.MeasureSpec.makeMeasureSpec(side + w.getPaddingLeft() + w.getPaddingRight(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        w.layout(0, 0, w.getMeasuredWidth(), w.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w.getWidth(), w.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(b);
        w.draw(g);
        return b;
    }
}

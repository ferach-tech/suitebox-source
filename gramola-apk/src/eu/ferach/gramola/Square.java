package eu.ferach.gramola;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.*;
import android.widget.RemoteViews;

/** El dibuix quadrat a la pantalla d'inici, sense el cercle que el llançador posa a les icones. */
public class Square extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.quadrat);
        v.setOnClickPendingIntent(R.id.quadrat, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(ids, v);
    }

    /** La primera vegada es demana de posar-lo: només cal confirmar. */
    static void offer(Context c) {
        SharedPreferences p = c.getSharedPreferences("gramola", Context.MODE_PRIVATE);
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        ComponentName me = new ComponentName(c, Square.class);
        if (p.getBoolean("quadrat", false) || m.getAppWidgetIds(me).length > 0 || !m.isRequestPinAppWidgetSupported()) return;
        p.edit().putBoolean("quadrat", true).apply();
        m.requestPinAppWidget(me, null, null);
    }
}

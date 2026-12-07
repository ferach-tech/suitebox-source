package org.retrosuite;

import android.app.*;
import android.content.*;
import android.net.Uri;
import java.util.*;
import org.json.*;

/** Les cites: s'escriuen a mà i només es guarden aquí; cap calendari del telèfon ni cap compte. Avisos d'1, 2 i 3 h abans. */
final class Cites {
    static final class Cita {
        String id, titol, lloc; long inici, fi; final Set<Integer> avisos = new TreeSet<>();
    }

    private static SharedPreferences desades(Context x) { return x.getSharedPreferences("agenda", 0); }

    private static Cita llegeix(Context x, String id) {
        try {
            JSONObject m = new JSONObject(desades(x).getString(id, ""));
            Cita t = new Cita();
            t.id = id;
            t.titol = m.getString("titol");
            t.lloc = m.optString("lloc");
            t.inici = m.getLong("inici");
            t.fi = m.getLong("fi");
            JSONArray v = m.optJSONArray("avisos");
            for (int i = 0; v != null && i < v.length(); i++) t.avisos.add(v.getInt(i));
            return t;
        } catch (JSONException e) { return null; }
    }

    static List<Cita> entre(Context x, long des, long fins) {
        List<Cita> r = new ArrayList<>();
        for (String id : desades(x).getAll().keySet()) {
            Cita t = llegeix(x, id);
            if (t != null && t.inici < fins && t.fi > des) r.add(t);
        }
        r.sort(Comparator.comparingLong(t -> t.inici));
        return r;
    }

    private static boolean escriu(Context x, Cita t) {
        try {
            return desades(x).edit().putString(t.id, new JSONObject().put("titol", t.titol).put("lloc", t.lloc).put("inici", t.inici)
                    .put("fi", t.fi).put("avisos", new JSONArray(t.avisos)).toString()).commit();
        } catch (JSONException e) { return false; }
    }

    static void avisos(Context x, Cita t) {
        cancela(x, t.id);
        escriu(x, t);
        programa(x);
    }

    /** Crea (id buit) o canvia una cita. */
    static boolean desa(Context x, String id, String titol, long inici, int minuts, String lloc, Collection<Integer> avisos) {
        Cita t = new Cita();
        t.id = id.isEmpty() ? UUID.randomUUID().toString() : id;
        t.titol = titol;
        t.lloc = lloc;
        t.inici = inici;
        t.fi = inici + minuts * 60000L;
        t.avisos.addAll(avisos);
        cancela(x, t.id);
        if (!escriu(x, t)) return false;
        programa(x);
        return true;
    }

    static void esborra(Context x, String id) {
        cancela(x, id);
        desades(x).edit().remove(id).commit();
    }

    private static PendingIntent alarma(Context x, String id, int h, long inici) {
        Intent i = new Intent(x, AvisCita.class).setData(Uri.parse("cita://" + id + "/" + h))
                .putExtra("id", id).putExtra("h", h).putExtra("inici", inici);
        return PendingIntent.getBroadcast(x, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void cancela(Context x, String id) {
        for (int h = 1; h <= 3; h++) x.getSystemService(AlarmManager.class).cancel(alarma(x, id, h, 0));
    }

    /** Torna a posar totes les alarmes, i es torna a cridar d'aquí a dues hores. */
    static void programa(Context x) {
        AlarmManager al = x.getSystemService(AlarmManager.class);
        al.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 7200000L,
                PendingIntent.getBroadcast(x, 1, new Intent(x, AvisCita.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        long ara = System.currentTimeMillis();
        for (String id : desades(x).getAll().keySet()) {
            Cita t = llegeix(x, id);
            if (t == null) continue;
            for (int h : t.avisos) {
                long quan = t.inici - h * 3600000L;
                if (quan <= ara) continue;
                al.setAndAllowWhileIdle(      // sense permís d'alarmes exactes: pot arribar uns minuts tard
                        AlarmManager.RTC_WAKEUP, quan, alarma(x, id, h, t.inici));
            }
        }
    }

    static void avisa(Context x, String id, int h, long inici) {
        Cita t = llegeix(x, id);
        if (t != null && t.inici == inici && t.avisos.contains(h)) mostra(x, id, h, inici, t.titol);
    }

    static void mostra(Context x, String id, int h, long inici, String titol) {
        Context l = Lang.wrap(x);
        NotificationManager n = x.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("cites", l.getString(R.string.al_agenda), NotificationManager.IMPORTANCE_HIGH));
        String quan = l.getString(R.string.al_in, h, String.format("%tR", inici));
        Intent finestra = new Intent(x, Finestreta.class).setData(Uri.parse("cita://" + id + "/" + h)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("titol", titol).putExtra("quan", quan).putExtra("id", id).putExtra("n", 100 + h);
        PendingIntent obre = PendingIntent.getActivity(x, 2, finestra, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // a la pantalla bloquejada no es veu de què és la cita
        Notification publica = new Notification.Builder(x, "cites").setSmallIcon(R.drawable.campana).setContentTitle(l.getString(R.string.al_one)).setContentText(quan).build();
        n.notify(id, 100 + h, new Notification.Builder(x, "cites").setSmallIcon(R.drawable.campana)
                .setContentTitle(titol).setContentText(quan).setContentIntent(obre).setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(publica).build());
        // la finestra surt sola amb Suitebox a la pantalla; si no, s'obre tocant la notificació
        if (Suite.visible()) x.startActivity(finestra);
    }
}

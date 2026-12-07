package eu.ferach.gramola;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Llista de podcasts (en dues llistes) i on s'ha deixat cada episodi. */
final class Store {
    static final class Pod { String url, title; boolean music; Pod(String u, String t, boolean m) { url = u; title = t; music = m; } }
    final List<Pod> pods = new ArrayList<>();
    private final SharedPreferences prefs;

    Store(Context c) {
        prefs = c.getSharedPreferences("gramola", Context.MODE_PRIVATE);
        String json = prefs.getString("pods", null);
        if (json == null) {               // la primera vegada, la llista del PC
            try (InputStream in = c.getAssets().open("feeds.json")) {
                json = new String(Net.readAll(in, 1 << 20), StandardCharsets.UTF_8);
            } catch (IOException e) { json = "[]"; }
        }
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                pods.add(new Pod(o.getString("url"), o.optString("title", o.getString("url")), o.optBoolean("music")));
            }
        } catch (JSONException ignored) { }
    }

    void save() {
        JSONArray a = new JSONArray();
        try { for (Pod p : pods) a.put(new JSONObject().put("url", p.url).put("title", p.title).put("music", p.music)); }
        catch (JSONException ignored) { }
        prefs.edit().putString("pods", a.toString()).apply();
    }

    List<Pod> list(boolean music) {
        List<Pod> r = new ArrayList<>();
        for (Pod p : pods) if (p.music == music) r.add(p);
        return r;
    }

    static int position(Context c, String url) { return c.getSharedPreferences("pos", Context.MODE_PRIVATE).getInt(url, 0); }

    static void position(Context c, String url, int ms) {
        SharedPreferences.Editor e = c.getSharedPreferences("pos", Context.MODE_PRIVATE).edit();
        if (ms > 5000) e.putInt(url, ms); else e.remove(url);
        e.apply();
    }
}

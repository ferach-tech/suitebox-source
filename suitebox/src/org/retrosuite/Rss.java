package org.retrosuite;

import android.util.Xml;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;

/** Baixa i llegeix un feed RSS o Atom. */
final class Rss {
    static JSONObject fetch(String url) throws Exception {
        for (int hop = 0; hop < 6; hop++) {
            if (!url.startsWith("https://")) throw new IOException("https only");
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", "teletip/1.0");
            int code = c.getResponseCode();
            if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
                url = new URL(new URL(url), c.getHeaderField("Location")).toString();
                continue;
            }
            if (code != 200) throw new IOException("error " + code);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] b = new byte[16384];
                for (int n; (n = in.read(b)) > 0; ) {
                    out.write(b, 0, n);
                    if (out.size() > 30 << 20) throw new IOException("feed too large");
                }
                return parse(new ByteArrayInputStream(out.toByteArray()));
            }
        }
        throw new IOException("too many redirects");
    }

    /** Tot el text de dins l'etiqueta oberta, encara que porti més etiquetes (Atom xhtml). */
    private static String inner(XmlPullParser x) throws Exception {
        StringBuilder s = new StringBuilder();
        for (int depth = 1; depth > 0; ) {
            int e = x.next();
            if (e == XmlPullParser.START_TAG) { depth++; if (x.getName().equals("p") || x.getName().equals("br")) s.append("<br>"); }
            else if (e == XmlPullParser.END_TAG) depth--;
            else if (e == XmlPullParser.TEXT) s.append(x.getText());
            else if (e == XmlPullParser.END_DOCUMENT) break;
        }
        return s.toString().trim();
    }

    private static String line(String s) {
        s = android.text.Html.fromHtml(s, 0).toString().replaceAll("\\s+", " ").trim();
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    private static long when(String s) {
        s = s.trim().replaceAll("Z$", "+00:00").replaceAll("\\.\\d+", "");
        for (String f : new String[]{"EEE, d MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss z", "d MMM yyyy HH:mm:ss Z", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd"}) {
            try { return new SimpleDateFormat(f, Locale.US).parse(s).getTime(); } catch (Exception no) { }
        }
        return 0;
    }

    static JSONObject parse(InputStream in) throws Exception {
        XmlPullParser x = Xml.newPullParser();
        x.setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true);
        x.setInput(in, null);
        String name = "";
        JSONArray items = new JSONArray();
        JSONObject it = null;
        boolean root = false;
        for (int e = x.next(); e != XmlPullParser.END_DOCUMENT && items.length() < 60; e = x.next()) {
            if (e == XmlPullParser.START_TAG) {
                String n = x.getName();
                if (n.equals("rss") || n.equals("feed") || n.equals("rdf:RDF")) root = true;
                else if (n.equals("item") || n.equals("entry")) it = new JSONObject();
                else if (n.equals("title")) {
                    String t = line(inner(x));
                    if (it != null) it.put("t", t); else if (name.isEmpty()) name = t;
                } else if (it == null) continue;
                else if (n.equals("link")) {
                    String href = x.getAttributeValue(null, "href"), rel = x.getAttributeValue(null, "rel");
                    if (href == null) it.put("link", inner(x));
                    else if (rel == null || rel.equals("alternate")) it.put("link", href);
                } else if (n.equals("guid") || n.equals("id")) it.put("id", inner(x));
                else if (n.equals("pubDate") || n.equals("published") || n.equals("updated") || n.equals("dc:date")) {
                    long w = when(inner(x));
                    if (w > 0 && !(n.equals("updated") && it.has("w"))) it.put("w", w);
                } else if (n.equals("enclosure")) {
                    String u = x.getAttributeValue(null, "url"), type = x.getAttributeValue(null, "type");
                    if (u != null && (type == null || type.startsWith("audio"))) it.put("audio", u.trim());
                } else if (n.equals("description") || n.equals("summary") || n.equals("content") || n.equals("content:encoded")) {
                    String b = inner(x);
                    if (b.length() > 40000) b = b.substring(0, 40000);
                    if (b.length() > it.optString("body").length()) it.put("body", b);
                }
            } else if (e == XmlPullParser.END_TAG && it != null && (x.getName().equals("item") || x.getName().equals("entry"))) {
                if (!it.has("id")) it.put("id", it.optString("link", it.optString("t")));
                items.put(it);
                it = null;
            }
        }
        if (!root) throw new IOException("not a feed");
        return new JSONObject().put("name", name).put("items", items);
    }
}

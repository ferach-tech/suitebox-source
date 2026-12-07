package eu.ferach.gramola;

import android.util.Xml;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import org.xmlpull.v1.XmlPullParser;

final class Net {
    static final class Feed { String title = ""; final List<Item> episodes = new ArrayList<>(); final List<String> keys = new ArrayList<>(); }

    static byte[] readAll(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) {
            out.write(b, 0, n);
            if (out.size() > max) throw new IOException("RSS too large");
        }
        return out.toByteArray();
    }

    static Feed fetch(String url) throws Exception {
        for (int hop = 0; hop < 6; hop++) {
            url = secure(url);
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", "gramola/1.0");
            int code = c.getResponseCode();
            if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
                url = new URL(new URL(url), c.getHeaderField("Location")).toString();
                if (!web(url)) break;
                continue;
            }
            if (code != 200) throw new IOException("error " + code);
            try (InputStream in = c.getInputStream()) { return parse(new ByteArrayInputStream(readAll(in, 30 << 20))); }
        }
        throw new IOException("too many redirects");
    }

    /** Només https: les adreces http es demanen xifrades. */
    static String secure(String s) { return s.startsWith("http://") ? "https://" + s.substring(7) : s; }

    static boolean web(String s) { return s.startsWith("http://") || s.startsWith("https://"); }

    private static final String DATE = "\\(?\\b\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2}(?:\\d{2})?\\b\\)?";

    static String shortTitle(String t) {
        String s = t.replaceAll("\\s*[-–—|:,]?\\s*" + DATE + "\\s*$", "").replaceAll("^\\s*" + DATE + "\\s*[-–—|:,]?\\s*", "").trim();
        return s.isEmpty() ? t.trim() : s;
    }

    private static final Pattern RFC = Pattern.compile("(\\d{1,2})\\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+(\\d{4})");
    private static final String MONTHS = "JanFebMarAprMayJunJulAugSepOctNovDec";

    private static String clean(String s) {
        s = s.replaceAll("\\p{Cntrl}|\\s+", " ").trim();
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    static Feed parse(InputStream in) throws Exception {
        XmlPullParser x = Xml.newPullParser();
        x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true);
        x.setInput(in, null);
        Feed f = new Feed();
        boolean item = false;
        String title = "", date = "", key = "", audio = null;
        for (int e = x.next(); e != XmlPullParser.END_DOCUMENT && f.episodes.size() < 500; e = x.next()) {
            if (e == XmlPullParser.START_TAG) {
                boolean plain = x.getNamespace().isEmpty();
                String n = x.getName();
                if (n.equals("item")) { item = true; title = date = key = ""; audio = null; }
                else if (plain && n.equals("title")) {
                    String t = clean(x.nextText());
                    if (item) title = t; else if (f.title.isEmpty()) f.title = t;
                } else if (item && plain && n.equals("pubDate")) {
                    Matcher m = RFC.matcher(x.nextText());
                    if (m.find()) {
                        int month = MONTHS.indexOf(m.group(2)) / 3 + 1, day = Integer.parseInt(m.group(1));
                        date = String.format(Locale.ROOT, "%02d/%02d/%s", day, month, m.group(3));
                        key = String.format(Locale.ROOT, "%s%02d%02d", m.group(3), month, day);
                    }
                } else if (item && n.equals("enclosure")) {
                    String u = x.getAttributeValue(null, "url");
                    if (u != null && web(u.trim())) audio = u.trim();
                }
            } else if (e == XmlPullParser.END_TAG && x.getName().equals("item")) {
                item = false;
                if (audio != null) {
                    f.episodes.add(new Item(date.isEmpty() ? title : shortTitle(title), date, audio));
                    f.keys.add(key);
                }
            }
        }
        return f;
    }
}

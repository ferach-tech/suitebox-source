package org.retrosuite;

import java.util.*;
import java.util.regex.*;

/** Treu les adreces de feeds d'un text: una per línia, com el fitxer «urls» del newsboat, o dins d'un OPML. */
final class Llista {
    private static final Pattern URL = Pattern.compile("https?://[^\\s\"'<>]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern XML = Pattern.compile("xmlUrl\\s*=\\s*[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOM = Pattern.compile("\"~([^\"]+)\"");

    /** Adreça (sempre https) i, si el fitxer en porta, el nom. */
    static Map<String, String> llegeix(String text) {
        Map<String, String> r = new LinkedHashMap<>();
        Matcher x = XML.matcher(text);
        while (x.find() && r.size() < 500) posa(r, x.group(1).replace("&amp;", "&"), "");
        if (!r.isEmpty()) return r;
        for (String line : text.split("\\R")) {
            line = line.trim();
            if (line.startsWith("#") || r.size() >= 500) continue;
            Matcher m = URL.matcher(line);
            if (!m.find()) continue;
            Matcher n = NOM.matcher(line);
            posa(r, m.group().replaceAll("[,;]+$", ""), n.find() ? n.group(1) : "");
        }
        return r;
    }

    private static void posa(Map<String, String> r, String u, String nom) {
        u = u.trim();
        if (u.regionMatches(true, 0, "http://", 0, 7)) u = "https://" + u.substring(7);
        if (u.regionMatches(true, 0, "https://", 0, 8)) r.putIfAbsent(u, nom);
    }
}

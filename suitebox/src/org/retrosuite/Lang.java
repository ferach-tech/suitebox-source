package org.retrosuite;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

/** L'idioma: anglès per defecte, o el triat a Opcions. */
public final class Lang {
    static String chosen(Context c) {
        String code = c.getSharedPreferences("suite", Context.MODE_PRIVATE).getString("lang", "");
        return code.isEmpty() ? "en" : code;
    }
    static void choose(Context c, String code) { c.getSharedPreferences("suite", Context.MODE_PRIVATE).edit().putString("lang", code).apply(); }

    public static Context wrap(Context base) {
        String code = chosen(base);
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.setLocale(Locale.forLanguageTag(code));
        return base.createConfigurationContext(c);
    }
}

package org.retrosuite;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Preguntes freqüents: es toca la pregunta i s'obre la resposta. */
public class Faq extends Activity {
    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    private static final String CREDITS =
            "JetBrains Mono\ngithub.com/JetBrains/JetBrainsMono\nCopyright 2020 The JetBrains Mono Project Authors · SIL OFL 1.1\n\n"
            + "Nerd Fonts\nRyan L McIntyre\ngithub.com/ryanoasis/nerd-fonts\nCopyright (c) 2014 Ryan L McIntyre · MIT\n\n"
            + "— Gramola —\n\n"
            + "Android MediaPlayer\nThe Android Open Source Project · Apache 2.0\nsource.android.com\n\n"
            + "Podcasts (RSS): © their authors.\n\n"
            + "MIT License\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated "
            + "documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights "
            + "to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to "
            + "whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this "
            + "permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED "
            + "\"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, "
            + "FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY "
            + "CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN "
            + "CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.";

    private String about() {
        String version = "";
        try { version = " " + getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { }
        return "Suitebox" + version + "\n© 2026 Ferach\n\nbarresibits@gmail.com\n\ngithub.com/ferach-tech/suitebox-source";
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) recreate();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(6), dp(14), dp(14));
        String[] all = getResources().getStringArray(R.array.faq), keys = getResources().getStringArray(R.array.faq_claus);
        // les acreditacions: noms, llicències i adreces, iguals en tots els idiomes
        all = java.util.Arrays.copyOf(all, all.length + 4);
        all[1] = all[1] + "\n\n" + getString(R.string.about_text);       // «Què és Suitebox?»
        all[all.length - 4] = "Contact";
        all[all.length - 3] = about();
        all[all.length - 2] = getString(R.string.credits);
        all[all.length - 1] = CREDITS;
        keys = java.util.Arrays.copyOf(keys, keys.length + 2);
        keys[keys.length - 2] = "Suitebox, Ferach";
        keys[keys.length - 1] = "MIT, OFL, GitHub";
        // després de «Què és Suitebox?», qui l'ha fet
        List<String> qa = new ArrayList<>(java.util.Arrays.asList(all)), k2 = new ArrayList<>(java.util.Arrays.asList(keys));
        qa.add(2, getString(R.string.creator_q));
        qa.add(3, getString(R.string.creator_a));
        k2.add(1, "Ferach");
        all = qa.toArray(new String[0]);
        keys = k2.toArray(new String[0]);
        List<LinearLayout> topics = new ArrayList<>();
        List<String> words = new ArrayList<>();
        for (int i = 0; i + 1 < all.length; i += 2) {
            LinearLayout topic = new LinearLayout(this);
            topic.setOrientation(LinearLayout.VERTICAL);
            View rule = new View(this);                      // un filet entre pregunta i pregunta
            rule.setBackgroundColor(Color.BLACK);
            topic.addView(rule, new LinearLayout.LayoutParams(-1, dp(2)));
            TextView q = Mac.text(this, all[i], 16, true);
            q.setPadding(0, dp(15), 0, dp(15));
            LinearLayout answer = new LinearLayout(this);
            answer.setOrientation(LinearLayout.VERTICAL);
            answer.setPadding(0, 0, 0, dp(15));
            TextView a = Mac.text(this, all[i + 1], 14, false);
            a.setLineSpacing(dp(4), 1);
            answer.addView(a);
            TextView k = Mac.text(this, keys[i / 2].replace(", ", " \u00b7 "), 12, true);
            k.setPadding(0, dp(10), 0, 0);
            answer.addView(k);
            answer.setVisibility(View.GONE);
            q.setOnClickListener(v -> answer.setVisibility(answer.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
            topic.addView(q, new LinearLayout.LayoutParams(-1, -2));
            topic.addView(answer);
            list.addView(topic);
            topics.add(topic);
            words.add(plain(all[i] + " " + all[i + 1] + " " + keys[i / 2]));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);

        // el cercador: la lupa i el que s'hi escriu, a les preguntes, les respostes i les paraules clau
        LinearLayout search = new LinearLayout(this);
        search.setBaselineAligned(false);
        search.setPadding(dp(14), dp(12), dp(14), dp(10));
        TextView glass = Mac.text(this, "", 16, true);
        glass.setForeground(new Lupa(glass));
        search.addView(glass, new LinearLayout.LayoutParams(dp(34), dp(46)));
        EditText field = new EditText(this);
        field.setSingleLine();
        field.setTypeface(Mac.mono);
        field.setTextSize(15);
        field.setTextColor(Color.BLACK);
        field.setBackground(Mac.box(this, Color.WHITE));
        field.setPadding(dp(10), dp(8), dp(10), dp(8));
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(46), 1);
        fp.leftMargin = dp(8);
        search.addView(field, fp);
        glass.setOnClickListener(v -> {
            field.requestFocus();
            getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(field, 0);
        });
        field.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(Editable s) {
                String q = plain(s.toString().trim());
                for (int i = 0; i < topics.size(); i++) topics.get(i).setVisibility(words.get(i).contains(q) ? View.VISIBLE : View.GONE);
                scroll.scrollTo(0, 0);
            }
        });
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(search);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout window = Mac.window(this, "About", () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        window.setFocusableInTouchMode(true);               // el teclat no surt fins que es toca el cercador
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        setContentView(desk);
    }

    /** Sense majúscules ni accents. */
    private static String plain(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{Mn}", "").toLowerCase(java.util.Locale.ROOT);
    }

    private int dp(float v) { return Mac.dp(this, v); }
}

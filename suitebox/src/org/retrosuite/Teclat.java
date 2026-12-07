package org.retrosuite;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

/** El teclat de Suitebox: tecles blanques amb marc negre; premudes, fons negre i lletra blanca. */
public class Teclat extends InputMethodService {
    /** Codi d'idioma, nom, fila 1, fila 2, fila 3. Les lletres amb accent que no hi són surten amb un tap sostingut. */
    static final String[][] LAYOUTS = {
            {"en", "English · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"ca", "Català · QWERTY", "qwertyuiop", "asdfghjklç", "zxcvbnm"},
            {"es", "Español · QWERTY", "qwertyuiop", "asdfghjklñ", "zxcvbnm"},
            {"pt", "Português · QWERTY", "qwertyuiop", "asdfghjklç", "zxcvbnm"},
            {"it", "Italiano · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"fr", "Français · AZERTY", "azertyuiop", "qsdfghjklm", "wxcvbn"},
            {"de", "Deutsch · QWERTZ", "qwertzuiopü", "asdfghjklöä", "yxcvbnm"},
            {"nl", "Nederlands · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"da", "Dansk · QWERTY", "qwertyuiopå", "asdfghjklæø", "zxcvbnm"},
            {"sv", "Svenska · QWERTY", "qwertyuiopå", "asdfghjklöä", "zxcvbnm"},
            {"fi", "Suomi · QWERTY", "qwertyuiopå", "asdfghjklöä", "zxcvbnm"},
            {"et", "Eesti · QWERTY", "qwertyuiopõ", "asdfghjklöä", "zxcvbnm"},
            {"pl", "Polski · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"cs", "Čeština · QWERTZ", "qwertzuiop", "asdfghjkl", "yxcvbnm"},
            {"sk", "Slovenčina · QWERTZ", "qwertzuiop", "asdfghjkl", "yxcvbnm"},
            {"hu", "Magyar · QWERTZ", "qwertzuiopő", "asdfghjkléá", "yxcvbnm"},
            {"hr", "Hrvatski · QWERTZ", "qwertzuiopš", "asdfghjklčć", "yxcvbnmž"},
            {"sl", "Slovenščina · QWERTZ", "qwertzuiopš", "asdfghjklčć", "yxcvbnmž"},
            {"ro", "Română · QWERTY", "qwertyuiopă", "asdfghjklșț", "zxcvbnmâî"},
            {"lt", "Lietuvių · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"lv", "Latviešu · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"mt", "Malti · QWERTY", "qwertyuiop", "asdfghjklħ", "zxcvbnmż"},
            {"ga", "Gaeilge · QWERTY", "qwertyuiop", "asdfghjkl", "zxcvbnm"},
            {"el", "Ελληνικά", ";ςερτυθιοπ", "ασδφγηξκλ", "ζχψωβνμ"},
            {"bg", "Български", "яертъуиопч", "асдфгхйкл", "зьцжбнмш"},
            {"dv", "Dvorak", "',.pyfgcrl", "aoeuidhtns", "qjkxbmwvz"},
            {"cm", "Colemak", "qwfpgjluy;", "arstdhneio", "zxcvbkm"}};
    // La capa de signes (Alt): cada signe a la columna de la lletra que té a sota. 1a fila = números, després q…p, a…ç, z…m.
    static final String NUMS = "1234567890";
    private static final String PUNCT = "()!?:-.,'\"";
    static final String SIGNS_NUM = "ª\"·$%&/()=";
    static final String[] SIGNS = {"_¿¡*+;<>|\\", "@#€~^`{}[]", ",.?!:;'"};
    static final String ACCENTS = "a:àáâäãåæąăā|e:èéêëěęėē€|i:íìîïįī|o:óòôöõœøő|u:úùûüůűųū|c:çćčċ|n:ñńňņ|s:šśșßş|t:țť|y:ýÿ|z:žźż|l:łļľ|d:ďđð|g:ğġģ|r:řŕ|h:ħ|k:ķ";

    static Teclat inst;                                                 // el teclat que hi ha en marxa: 
    @Override public void onDestroy() { if (inst == this) inst = null; super.onDestroy(); }

    private LinearLayout root;
    private int layout, page;                    // disposició; 0 lletres, 1 i 2 símbols
    private int shift;                           // 0 minúscules, 1 una majúscula, 2 bloqueig
    private final Handler h = new Handler(Looper.getMainLooper());
    private PopupWindow pop;
    private boolean dark;                        // tema fosc: tecles negres amb filet blanc; en prémer-les, vermelles
    private int ink() { return dark ? Color.WHITE : Color.BLACK; }
    private int paper() { return dark ? Color.BLACK : Color.WHITE; }
    private int gruix() { return Math.max(2, dp(2)); }

    private SharedPreferences prefs() { return getSharedPreferences("suite", Context.MODE_PRIVATE); }
    private int dp(int v) { return Mac.dp(this, v); }

    @Override public View onCreateInputView() {
        inst = this;
        layout = pick();
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setPadding(0, 0, 0, 0);         // sota, la zona de la barra del sistema (fletxa i botó de canvi de teclat): les tecles no hi arriben
        root.setOnApplyWindowInsetsListener((v, ins) -> {              // el sistema dibuixa la fletxa i la ratlla de gest sobre el teclat: les tecles queden damunt de la barra
            int b = ins.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom + dp(6);
            if (v.getPaddingBottom() != b) v.setPadding(0, 0, 0, b);
            return ins;
        });
        draw();
        return root;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        android.view.Window w = getWindow().getWindow();
        if (w != null) {                                                    // barra de navegació: fons blanc i botons negres
            w.setNavigationBarColor(Color.WHITE);
            w.setNavigationBarContrastEnforced(false);
            android.view.View dv = w.getDecorView();
            dv.setSystemUiVisibility(dv.getSystemUiVisibility() & ~android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);       // icones blanques sobre blanc: no es veuen
            android.view.WindowInsetsController wc = w.getInsetsController();
            if (wc != null) wc.setSystemBarsAppearance(0, android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        }
        setBackDisposition(BACK_DISPOSITION_ADJUST_NOTHING);          // que el sistema no canviï la fletxa de tornar
        page = 0;
        InputConnection ic = getCurrentInputConnection();
        shift = ic != null && ic.getCursorCapsMode(info.inputType) != 0 ? 1 : 0;
        if (root != null) draw();
    }

    /** La disposició triada, o la de l'idioma de l'app. */
    private int pick() {
        String code = prefs().getString("teclat_idioma", "");
        if (code.isEmpty()) code = Lang.chosen(this);
        for (int i = 0; i < LAYOUTS.length; i++) if (LAYOUTS[i][0].equals(code)) return i;
        return 0;
    }

    private Typeface font() { return Mac.mono != null ? Mac.mono : Typeface.createFromAsset(getAssets(), "mono-bold.ttf"); }

    /** Una tecla: blanca amb marc negre; premuda, negra amb la lletra blanca. */
    private int cell;                                   // el costat d'una tecla de lletra: quadrada (es calcula a draw())
                                      // el següent signe de farciment: cap es repeteix al mateix teclat
    private int fi;                                      // el següent signe de farciment: cap es repeteix al mateix teclat
    private char fill() { String pool = page == 0 ? "'-@/:;\"_()+*#=" : "_£¥•…¤¶"; return pool.charAt(fi++ % pool.length()); }

    private int keyH() { return cell * 3 / 2; }          // la mateixa a les lletres i als signes: el de signes és més baix
    private int gridUnits, col;                         // la graella: columnes totals i columna on toca la tecla següent (0 = fora de la graella)

    /** Posició en píxels de la vora de la columna c: la mateixa per a totes les files, així els filets formen una retícula. */
    private int bound(int c) { return Math.round(c * (float) getResources().getDisplayMetrics().widthPixels / gridUnits); }


    private TextView key(String label, float weight) {
        TextView t = new TextView(this);
        boolean icon = label.length() > 1 && label.startsWith("@");      // «@» sol és un caràcter, no una icona
        if (!icon) t.setText(label);
        else {
            IconDrawable d = new IconDrawable(label, t);
            d.setBounds(0, 0, dp(32), keyH() - 2 * gruix());          // tota l'alçada: la icona queda centrada
            t.setCompoundDrawables(null, d, null, null);
            t.setIncludeFontPadding(false);
        }
        t.setTypeface(font());
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, icon ? 1 : 20);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine();
        t.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_pressed}, {}}, new int[]{Color.WHITE, ink()}));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed}, shape(dark ? Color.rgb(220, 30, 30) : Color.BLACK));
        bg.addState(new int[]{}, shape(paper()));
        t.setBackground(bg);
        int w = gruix();
        LinearLayout.LayoutParams p;
        if (gridUnits > 0 && weight > 0) {                // dins la graella: amplada exacta en píxels, segons les columnes
            int units = Math.round(weight), x0 = bound(col), x1 = bound(col + units);
            boolean last = col + units >= gridUnits;
            p = new LinearLayout.LayoutParams(x1 - x0 + w + (last ? w : 0), keyH());      // comença un filet abans (solapa el veí) i l'última amaga el de la vora
            p.setMargins(col == 0 ? 0 : -w, -w, 0, 0);
            col += units;
        } else {
            p = new LinearLayout.LayoutParams(0, keyH(), weight);
            p.setMargins(-w, -w, 0, 0);               // els marcs veïns se solapen: un sol filet, el mateix gruix a tot arreu
        }
        t.setLayoutParams(p);
        return t;
    }

    /** Icona plena (sense buits) del color de la lletra de la tecla: majúscula, bloqueig, esborrar i retorn. */
    private final class IconDrawable extends android.graphics.drawable.Drawable {
        private final String kind;
        private final TextView owner;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        IconDrawable(String kind, TextView owner) { this.kind = kind; this.owner = owner; }
        @Override public void draw(android.graphics.Canvas g) {
            android.graphics.Rect r = getBounds();
            float u = Math.min(r.width(), r.height()) / 72f;
            g.save();
            g.translate(r.exactCenterX(), r.exactCenterY());
            g.scale(u, u);
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(owner.getCurrentTextColor());
            path.reset();
            switch (kind) {
                case "@SHIFT": case "@LOCK": {
                    float dy = kind.equals("@LOCK") ? -3 : 0;
                    path.moveTo(0, -16 + dy); path.lineTo(15, 1 + dy); path.lineTo(6, 1 + dy); path.lineTo(6, 12 + dy);
                    path.lineTo(-6, 12 + dy); path.lineTo(-6, 1 + dy); path.lineTo(-15, 1 + dy); path.close();
                    if (kind.equals("@LOCK")) path.addRect(-6, 15, 6, 19, android.graphics.Path.Direction.CW);
                    break;
                }
                case "@ENTER":                                  // fletxa de retorn plena
                    path.moveTo(-16, 4); path.lineTo(-3, -9); path.lineTo(-3, -2); path.lineTo(10, -2); path.lineTo(10, -14);
                    path.lineTo(16, -14); path.lineTo(16, 10); path.lineTo(-3, 10); path.lineTo(-3, 17); path.close();
                    break;
                default:                                        // esborrar: pentàgon ple amb una creu en negatiu
                    path.moveTo(-17, 0); path.lineTo(-7, -13); path.lineTo(16, -13); path.lineTo(16, 13); path.lineTo(-7, 13); path.close();
                    break;
            }
            g.drawPath(path, p);
            if (kind.equals("@BACK")) {                         // la creu, del color de la tecla
                p.setColor(owner.isPressed() ? (dark ? Color.rgb(220, 30, 30) : Color.BLACK) : paper());
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(3.4f);
                g.drawLine(-1, -6, 9, 6, p);
                g.drawLine(9, -6, -1, 6, p);
            }
            g.restore();
        }
        @Override public boolean isStateful() { return true; }
        @Override protected boolean onStateChange(int[] state) { invalidateSelf(); return true; }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private GradientDrawable shape(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setStroke(gruix(), ink());
        return g;
    }

    private LinearLayout line() {
        col = 0;
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER);
        l.setClipChildren(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(-gruix(), 0, -gruix(), 0);                // els filets de les vores de la pantalla queden fora
        root.addView(l, lp);
        return l;
    }

    private void draw() {
        dark = false;                                            // el teclat només té tema clar
        fi = 0;
        root.setBackgroundColor(strip);
        root.removeAllViews();
        LinearLayout bar = new LinearLayout(this);               // la barra de finestra de Suitebox, sempre clara
        bar.setBackgroundColor(Color.WHITE);
        Mac.TitleBar title = new Mac.TitleBar(this, getString(R.string.kb_name), null);
        title.small = () -> requestHideSelf(0);                  // amagar-lo: només la fletxa
        title.setMenu(() -> layouts(root));                      // tocar el nom: tria de disposició i d'idioma
        bar.addView(title, new LinearLayout.LayoutParams(-1, -2));
        View top = new View(this);                               // el filet de dalt de la barra
        top.setBackgroundColor(Color.BLACK);
        root.addView(top, new LinearLayout.LayoutParams(-1, gruix()));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        if (extras != null) {                                             // variants / accents: una fila de tecles damunt de tot; en triar, desapareix
            gridUnits = 12;
            cell = getResources().getDisplayMetrics().widthPixels / 12;
            LinearLayout xr = line();
            int spare = 12 - extras.length, lead = extrasCol >= 0 ? Math.min(extrasCol, spare) : spare / 2;          // el que sobra, a banda i banda en unitats senceres (sempre sobre la graella)
            for (int i = 0; i < lead; i++) xr.addView(key("", 1));
            for (String x : extras) {
                TextView t = key(x, 1);
                t.setOnClickListener(v -> pick(x));
                xr.addView(t);
            }
            for (int i = 0; i < spare - lead; i++) xr.addView(key("", 1));
        }
        String[] rows = page == 0 ? new String[]{LAYOUTS[layout][2], LAYOUTS[layout][3], LAYOUTS[layout][4]} : SIGNS;
        drawOrto(rows);                                                   // el teclat és sempre ortolineal: totes les files alineades en columnes
    }

    /** Ortolineal de 10 columnes: números i dues files de lletres senceres; a baix, lletres, la tecla que canvia, Maj i esborrar. */
    private void drawOrto(String[] rows) {
        int units = Math.max(10, Math.max(rows[0].length(), Math.max(rows[1].length(), rows[2].length() + 3)));
        gridUnits = units;
        cell = getResources().getDisplayMetrics().widthPixels / units;
        String[] all = {page == 0 ? NUMS : SIGNS_NUM, rows[0], rows[1]};
        for (int r = 0; r < all.length; r++) {
            LinearLayout l = line();
            for (int i = 0; i < all[r].length(); i++) l.addView(r == 0 ? numKey(all[r].charAt(i), i) : letter(all[r].charAt(i)));
            for (int i = all[r].length(); i < units; i++) l.addView(punct(fill()));
        }
        if (page == 0) {                                            // als signes aquesta fila no hi és
        LinearLayout l = line();
        for (int i = 0; i < rows[2].length(); i++) l.addView(letter(rows[2].charAt(i)));
        for (int i = rows[2].length(); i < units - 3; i++) l.addView(punct(fill()));
        smart = smartSign();
        if (page == 0) l.addView(punct(smart)); else l.addView(punct('/'));
        TextView bk = key("@BACK", 2);
        bk.setOnTouchListener(this::repeat);
        l.addView(bk);
        }
        if (page == 0) {
        LinearLayout marks = line();                               // puntuació, damunt de l'espai: la més freqüent, cap al polze dret
        for (int i = 0; i < units; i++) marks.addView(punct(i < PUNCT.length() ? PUNCT.charAt(i) : fill()));
        }
        bottomRow(units);
        gridUnits = 0;
    }

    /** Maj, Sym, espai i retorn. L'espai, que és el que més es prem, queda a la dreta, a l'abast del polze dret. */
    private void bottomRow(int units) {
        LinearLayout l = line();
        if (page == 0) {                                          // cada key() ocupa columnes de la graella: només es crea la que s'hi posa
            TextView sh = key(shift == 2 ? "@LOCK" : "@SHIFT", 2);
            if (shift > 0) { sh.setBackground(shape(ink())); sh.setTextColor(paper()); }
            sh.setOnClickListener(v -> { shift = shift == 0 ? 1 : shift == 1 ? 2 : 0; draw(); });
            l.addView(sh);
        } else {                                                  // als signes no cal Maj: hi va esborrar
            TextView bk = key("@BACK", 2);
            bk.setOnTouchListener(this::repeat);
            l.addView(bk);
        }
        TextView sym = key(page == 0 ? "Sym" : "abc", 2);
        sym.setOnClickListener(v -> { page = page == 0 ? 1 : 0; draw(); });
        l.addView(sym);
        TextView space = key("Spc", units - 6);
        space.setOnClickListener(v -> space());
        l.addView(space);
        TextView en = key("@ENTER", 2);
        en.setOnClickListener(v -> enter());
        l.addView(en);
    }

    private long spaced;                                        // quan s'ha premut l'espai
    private char smart = '@';
    int strip = Color.WHITE;                                    // el color de sota les tecles                                   // el signe que ara mostra la tecla que canvia

    /** Dos espais seguits fan punt i espai. */
    private void space() {
        InputConnection ic = getCurrentInputConnection();
        long now = android.os.SystemClock.uptimeMillis();
        CharSequence two = ic == null ? null : ic.getTextBeforeCursor(2, 0);
        if (deadMark == null && now - spaced < 500 && two != null && two.length() == 2 && two.charAt(1) == ' ' && Character.isLetterOrDigit(two.charAt(0))) {
            ic.deleteSurroundingText(1, 0);
            send(". ");
            spaced = 0;
        } else {
            send(" ");
            spaced = now;
        }
        refresh();
    }

    /** La tecla que canvia: «/» a les adreces, apòstrof després de l, d, s, m, n o t soltes, i si no «@». */
    private char smartSign() {
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && (info.inputType & android.text.InputType.TYPE_MASK_CLASS) == android.text.InputType.TYPE_CLASS_TEXT
                && (info.inputType & android.text.InputType.TYPE_MASK_VARIATION) == android.text.InputType.TYPE_TEXT_VARIATION_URI) return '/';
        String code = LAYOUTS[layout][0];
        InputConnection ic = getCurrentInputConnection();
        CharSequence two = ic == null ? null : ic.getTextBeforeCursor(2, 0);
        if ((code.equals("ca") || code.equals("fr") || code.equals("it")) && two != null && two.length() > 0
                && "ldsmnt".indexOf(Character.toLowerCase(two.charAt(two.length() - 1))) >= 0
                && (two.length() == 1 || !Character.isLetter(two.charAt(0)))) return '\'';
        return '@';
    }

    /** Torna a dibuixar només si la tecla que canvia ha de mostrar un altre signe. */
    void refresh() { if (root != null && page == 0 && smartSign() != smart) draw(); }

    /** Una tecla de puntuació d'una unitat. */
    /** Una tecla de la fila de números; amb tap sostingut, el seu signe apareix a la fila de dalt, a la mateixa columna. */
    private TextView numKey(char c, int col) {
        TextView t = punct(c);
        if (page == 0 && col < SIGNS_NUM.length()) t.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            extras = new String[]{String.valueOf(SIGNS_NUM.charAt(col))};
            extrasCol = col;
            extrasMarks = false;
            draw();
            return true;
        });
        return t;
    }

    private TextView punct(char c) {
        TextView t = key(String.valueOf(c), 1);
        t.setOnClickListener(v -> { send(String.valueOf(c)); refresh(); });
        if (c == '\'') {                                     // l'apòstrof: tap sostingut = tots els accents i tildes
            if (deadMark != null) { t.setText(deadMark); t.setBackground(shape(ink())); t.setTextColor(paper()); }
            t.setOnLongClickListener(v -> { marks(t); return true; });
        }
        return t;
    }

    /** Els accents i tildes solts, amb el signe combinant que els correspon. */
    private static final String MARKS = "\u00b4`\u00a8^~\u00b8\u02c7\u02d8\u02da\u02d9\u02dd\u02db";
    private static final String[] COMBINING = {"\u0301", "\u0300", "\u0308", "\u0302", "\u0303", "\u0327", "\u030c", "\u0306", "\u030a", "\u0307", "\u030b", "\u0328"};
    private String deadMark;                                  // l'accent triat, pendent de la lletra següent

    private void marks(View anchor) {
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        extras = new String[MARKS.length()];
        for (int i = 0; i < extras.length; i++) extras[i] = String.valueOf(MARKS.charAt(i));
        extrasMarks = true;
        extrasCol = -1;
        draw();
    }

    private int extrasCol = -1;                              // columna de la fila de variants si va alineada amb una tecla (-1 = centrada)
    private String[] extras;                                  // la fila superior de variants (null = amagada)
    private boolean extrasMarks;                              // true: són accents solts; false: variants d'una lletra

    private void pick(String x) {
        boolean marks = extrasMarks;
        extras = null;
        if (marks) { deadMark = x; draw(); return; }
        send(x);
        if (shift == 1) shift = 0;
        draw();
    }

    /** Amb un accent pendent, la lletra següent s'hi combina (´ + e = é); amb espai, surt l'accent sol. */
    private String compose(String s) {
        String mark = deadMark, comb = COMBINING[MARKS.indexOf(mark)];
        deadMark = null;
        if (s.equals(" ")) return mark;
        String n = java.text.Normalizer.normalize(s + comb, java.text.Normalizer.Form.NFC);
        return n.codePointCount(0, n.length()) == 1 ? n : mark + s;
    }

    /** La llista de disposicions (una per idioma), amb filets, sobre el teclat. */
    private void layouts(View anchor) {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < LAYOUTS.length; i++) {
            int n = i;
            TextView t = new TextView(this);
            t.setText(LAYOUTS[i][1]);
            t.setTypeface(font());
            t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17);
            t.setPadding(dp(14), dp(12), dp(14), dp(12));
            t.setBackgroundColor(i == layout ? ink() : paper());
            t.setTextColor(i == layout ? paper() : ink());
            t.setOnClickListener(v -> {
                layout = n;
                prefs().edit().putString("teclat_idioma", LAYOUTS[n][0]).apply();
                page = 0;
                if (pop != null) pop.dismiss();
                draw();
            });
            if (i > 0) { View r = new View(this); r.setBackgroundColor(ink()); list.addView(r, new LinearLayout.LayoutParams(-1, gruix())); }
            list.addView(t);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(list);
        View frame = Mac.window(this, getString(R.string.kb_name), () -> { if (pop != null) pop.dismiss(); }, sv);
        pop = new PopupWindow(frame, getResources().getDisplayMetrics().widthPixels - dp(16), dp(420));
        pop.setOutsideTouchable(true);
        pop.setFocusable(false);
        pop.showAtLocation(root, Gravity.BOTTOM | Gravity.START, dp(8), dp(70));
    }

    private TextView letter(char c) {
        String shown = page == 0 && shift > 0 ? String.valueOf(c).toUpperCase() : String.valueOf(c);
        TextView t = key(shown, 1f);
        t.setOnClickListener(v -> {
            send(shown);
            if (shift == 1) { shift = 0; draw(); } else refresh();
        });
        String variants = page == 0 ? variants(c) : null;
        if (variants != null) t.setOnLongClickListener(v -> { variants(t, variants); return true; });
        return t;
    }

    private String variants(char c) {
        for (String e : ACCENTS.split("\\|")) if (e.charAt(0) == c) return e.substring(2);
        return null;
    }

    /** Les variants amb accent d'una lletra, en una filera sobre la tecla. */
    private void variants(View anchor, String list) {
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        extras = new String[list.length()];
        for (int i = 0; i < extras.length; i++) {
            String c = String.valueOf(list.charAt(i));
            extras[i] = shift > 0 ? c.toUpperCase() : c;
        }
        extrasMarks = false;
        extrasCol = -1;
        draw();
    }

    private void send(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        boolean hadMark = deadMark != null;
        if (hadMark) s = compose(s);
        ic.commitText(s, 1);
        if (hadMark) draw();
    }

    private void enter() {
        EditorInfo info = getCurrentInputEditorInfo();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        int action = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (info != null && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 && action != EditorInfo.IME_ACTION_NONE) ic.performEditorAction(action);
        else ic.commitText("\n", 1);
    }

    private final Runnable erase = new Runnable() {
        @Override public void run() { back(); h.postDelayed(this, 60); }
    };

    private void back() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) ic.commitText("", 1); else ic.deleteSurroundingText(1, 0);
    }

    /** Esborrar: un cop en prémer-lo i repetit si es manté. */
    private boolean repeat(View v, MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN: v.setPressed(true); back(); h.postDelayed(erase, 400); return true;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: v.setPressed(false); h.removeCallbacks(erase); refresh(); return true;
        }
        return true;
    }
}

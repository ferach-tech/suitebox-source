package org.retrosuite;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.math.BigDecimal;
import java.math.MathContext;

/** Calculadora simple: suma, resta, multiplica i divideix, per ordre d'entrada. */
public class Calc extends Activity {
    private TextView shown;
    private String typed = "";
    private BigDecimal total;
    private char op;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    private int dp(float v) { return Mac.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(8), dp(8), dp(8), dp(8));
        shown = Mac.text(this, "0", 40, true);
        shown.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        shown.setSingleLine();
        shown.setAutoSizeTextTypeUniformWithConfiguration(14, 40, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        shown.setBackground(Mac.box(this, android.graphics.Color.WHITE));
        shown.setPadding(dp(10), 0, dp(10), 0);
        body.addView(shown, new LinearLayout.LayoutParams(-1, dp(80)));
        shown.setOnLongClickListener(v -> {                       // enviar el que es veu
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(android.content.Intent.EXTRA_TEXT, shown.getText().toString());
            Mac.start(this, android.content.Intent.createChooser(i, null));
            return true;
        });
        for (String line : new String[]{"C ⌫ ÷", "7 8 9 ×", "4 5 6 −", "1 2 3 +", "0 . ="}) {
            LinearLayout row = new LinearLayout(this);
            row.setBaselineAligned(false);
            for (String k : line.split(" ")) {
                TextView t = Mac.button(this, k, () -> press(k.charAt(0)));
                t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 20);              // la lletra del teclat
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, 0, 0, 0);
                // les files amb menys tecles: la primera n'ocupa dues
                // cada tecla dins una casella: el pes reparteix l'ample sencer i les columnes quadren
                FrameLayout cell = new FrameLayout(this);
                cell.setPadding(dp(3), dp(6), dp(3), 0);
                cell.addView(t, new FrameLayout.LayoutParams(-1, -1));
                row.addView(cell, new LinearLayout.LayoutParams(0, -1, k.equals("C") || k.equals("0") ? 2 : 1));
            }
            // la mateixa alçada que una tecla del teclat
            body.addView(row, new LinearLayout.LayoutParams(-1, getResources().getDisplayMetrics().widthPixels / 10 * 3 / 2 + dp(6)));
        }
        FrameLayout desk = new FrameLayout(this);
        LinearLayout window = Mac.window(this, getString(R.string.ed_calc), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL);
        wp.setMargins(dp(32), dp(18), dp(26), dp(12));       // petita: Suitebox es veu al voltant
        desk.addView(window, wp);
        window.setClickable(true);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(desk);
    }

    @Override public void onBackPressed() { Mac.home(this); }

    private void press(char k) {
        if (k >= '0' && k <= '9') { if (typed.length() < 15) typed = typed.equals("0") ? "" + k : typed + k; if (op == 0) total = null; }
        else if (k == '.') { if (!typed.contains(".")) typed = typed.isEmpty() ? "0." : typed + "."; if (op == 0) total = null; }
        else if (k == '⌫') { if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1); }
        else if (k == 'C') { typed = ""; total = null; op = 0; }
        else {
            if (!typed.isEmpty()) {
                BigDecimal n = new BigDecimal(typed.endsWith(".") ? typed + "0" : typed);
                if (total == null || op == 0) total = n;
                else if (op == '+') total = total.add(n, MathContext.DECIMAL64);
                else if (op == '−') total = total.subtract(n, MathContext.DECIMAL64);
                else if (op == '×') total = total.multiply(n, MathContext.DECIMAL64);
                else if (n.signum() == 0) { typed = ""; total = null; op = 0; shown.setText("÷ 0"); return; }
                else total = total.divide(n, MathContext.DECIMAL64);
                typed = "";
            }
            op = k == '=' ? 0 : k;
        }
        String result = total == null ? "0" : total.signum() == 0 ? "0" : total.stripTrailingZeros().toPlainString();
        if (result.length() > 18) result = total.round(new MathContext(10)).toString();
        shown.setText(!typed.isEmpty() ? typed : k == '⌫' && op == 0 && total == null ? "0" : result);
    }
}

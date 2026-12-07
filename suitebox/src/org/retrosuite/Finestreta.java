package org.retrosuite;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** L'avís d'una cita en una finestra emergent, al mig de la pantalla. */
public class Finestreta extends Activity {
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        show();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); show(); }

    private void show() {
        Intent i = getIntent();
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView title = Mac.text(this, String.valueOf(i.getStringExtra("titol")), 19, true);
        title.setMaxLines(8);
        body.addView(title);
        TextView when = Mac.text(this, String.valueOf(i.getStringExtra("quan")), 15, false);
        when.setPadding(0, dp(10), 0, dp(6));
        body.addView(when);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(10), 0, 0);
        buttons.addView(Mac.button(this, getString(R.string.al_agenda), () -> {
            startActivity(new Intent(this, Almanac.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            done();
        }));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(10);
        buttons.addView(Mac.button(this, "OK", this::done), p);
        body.addView(buttons);
        FrameLayout desk = new FrameLayout(this);
        LinearLayout window = Mac.window(this, getString(R.string.al_appts), this::done, body);
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        wp.setMargins(dp(24), dp(24), dp(18), dp(18));
        desk.addView(window, wp);
        setContentView(desk);
    }

    private void done() {
        getSystemService(NotificationManager.class).cancel(getIntent().getStringExtra("id"), getIntent().getIntExtra("n", 0));
        finishAndRemoveTask();
    }

    private int dp(float v) { return Mac.dp(this, v); }
}

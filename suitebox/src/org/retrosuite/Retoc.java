package org.retrosuite;

import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** L'edició d'una finestra de l'inici: en sortir es desa, a la finestra i a la nota d'on surt. */
public class Retoc extends Activity {
    private EditText text;
    private int id;

    @Override protected void attachBaseContext(android.content.Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        try { id = Integer.parseInt(getIntent().getData().getSchemeSpecificPart()); }
        catch (RuntimeException e) { finish(); return; }
        String title = Paper.prefs(this).getString("title_" + id, "");
        if (title.isEmpty()) { finish(); return; }
        String file = Paper.prefs(this).getString("file_" + id, "");
        if (file.endsWith(".png")) {                                 // un dibuix s'obre a Dibuix
            if (new File(file).isFile()) startActivity(new android.content.Intent(this, Pinta.class)
                    .putExtra("fitxer", file).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            finish();
            return;
        }
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> finish());
        text = new EditText(this);
        text.setText(Paper.prefs(this).getString("text_" + id, ""));
        text.setTypeface(Mac.mono);
        text.setTextSize(15);
        text.setTextColor(Color.BLACK);
        text.setBackground(null);
        text.setGravity(Gravity.TOP | Gravity.START);
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        text.setPadding(Mac.dp(this, 10), Mac.dp(this, 10), Mac.dp(this, 10), Mac.dp(this, 10));
        LinearLayout window = Mac.window(this, title, this::finish, text);
        window.setClickable(true);
        int side = getResources().getDisplayMetrics().widthPixels - Mac.dp(this, 30) - window.getPaddingLeft() - window.getPaddingRight();     // com les de Suitebox
        text.setLayoutParams(new LinearLayout.LayoutParams(side, side));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(side + window.getPaddingLeft() + window.getPaddingRight(), -2,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        p.topMargin = Mac.dp(this, 48);
        desk.addView(window, p);
        setContentView(desk);
        window.setFocusableInTouchMode(true);              // el teclat surt en tocar el text, no abans
        window.requestFocus();
    }

    @Override protected void onStop() {
        super.onStop();
        if (text == null) return;
        String now = text.getText().toString();
        String before = Paper.prefs(this).getString("text_" + id, "");
        if (!now.equals(before)) {
            Paper.prefs(this).edit().putString("text_" + id, now).apply();
            String file = Paper.prefs(this).getString("file_" + id, "");
            if (!file.isEmpty() && new File(file).isFile()) {
                try { Files.write(new File(file).toPath(), now.getBytes(StandardCharsets.UTF_8)); }
                catch (java.io.IOException e) { Toast.makeText(this, R.string.ed_cannot_save, Toast.LENGTH_SHORT).show(); }
            }
        }
        if (!now.equals(before)) Paper.draw(this, id);
        finish();
    }
}

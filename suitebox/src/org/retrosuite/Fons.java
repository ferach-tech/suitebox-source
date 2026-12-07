package org.retrosuite;

import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Els fons de pantalla: els que porta l'app, que porta l'app. */
final class Fons {
    private static final java.util.concurrent.ExecutorService loader = java.util.concurrent.Executors.newSingleThreadExecutor();

    private interface Source { InputStream open() throws IOException; }

    private static final class Item {
        final Source source;
        Item(Source source) { this.source = source; }
    }

    private static List<Item> all(Activity a) {
        List<Item> l = new ArrayList<>();
        try {
            for (String n : a.getAssets().list("wallpapers")) l.add(new Item(() -> a.getAssets().open("wallpapers/" + n)));
        } catch (IOException e) { }
        return l;
    }

    private static Bitmap small(Source s, int width) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = s.open()) { BitmapFactory.decodeStream(in, null, o); }
            o.inSampleSize = Math.max(1, o.outWidth / width);
            o.inJustDecodeBounds = false;
            try (InputStream in = s.open()) { return BitmapFactory.decodeStream(in, null, o); }
        } catch (IOException e) { return null; }
    }

    /** Posa de fons una foto de la galeria. */
    static void askUri(Activity a, android.net.Uri u) { ask(a, () -> a.getContentResolver().openInputStream(u)); }

    /** Una icona amb el seu nom: la galeria i la càmera, dalt de tot del menú. */
    private static View tool(Activity a, String app, String label, Runnable go) {
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        cell.setPadding(0, Mac.dp(a, 10), 0, Mac.dp(a, 10));
        cell.addView(new Dibuix(a, app, false), new LinearLayout.LayoutParams(Mac.dp(a, 56), Mac.dp(a, 56)));
        TextView t = Mac.text(a, label, 11, false);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11);
        t.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = Mac.dp(a, 6);
        cell.addView(t, p);
        cell.setOnClickListener(v -> go.run());
        return cell;
    }

    static LinearLayout grid(Activity a) {
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Mac.dp(a, 8), Mac.dp(a, 8), Mac.dp(a, 8), Mac.dp(a, 8));
        LinearLayout tools = new LinearLayout(a);
        tools.addView(tool(a, ".Galeria", a.getString(R.string.ga_title), () -> a.startActivity(
                new android.content.Intent(Mac.SUITE).setClassName(a.getPackageName(), a.getPackageName() + ".Galeria").putExtra("fons", true).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))), new LinearLayout.LayoutParams(0, -2, 1));
        tools.addView(tool(a, ".Camera", a.getString(R.string.ga_camera), () -> a.startActivity(
                new android.content.Intent(a, Camera.class).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))), new LinearLayout.LayoutParams(0, -2, 1));
        tools.addView(new View(a), new LinearLayout.LayoutParams(0, 0, 1));
        list.addView(tools);
        section(a, list, R.string.wp_colors, all(a));
        return list;
    }

    /** Un apartat: filet (si no és el primer), títol i cercles. */
    private static void section(Activity a, LinearLayout list, int title, List<Item> items) {
        if (items.isEmpty()) return;
        if (list.getChildCount() > 0) {
            View rule = new View(a);
            rule.setBackgroundColor(Color.BLACK);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Mac.dp(a, 2));
            p.setMargins(Mac.dp(a, 6), Mac.dp(a, 6), Mac.dp(a, 6), 0);
            list.addView(rule, p);
        }
        TextView t = Mac.text(a, a.getString(title), 16, true);
        t.setPadding(Mac.dp(a, 10), Mac.dp(a, 12), Mac.dp(a, 10), 0);
        list.addView(t);
        circles(a, list, items);
    }

    private static void circles(Activity a, LinearLayout list, List<Item> items) {
        int columns = a.getResources().getConfiguration().screenWidthDp > 600 ? 5 : 3;
        LinearLayout line = null;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            if (i % columns == 0) { line = new LinearLayout(a); list.addView(line, new LinearLayout.LayoutParams(-1, -2)); }
            FrameLayout cell = new FrameLayout(a);
            ImageView image = new ImageView(a);                    // un cercle, sense filet
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            loader.execute(() -> { Bitmap b = small(item.source, 270); image.post(() -> image.setImageBitmap(b)); });
            image.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
            });
            image.setClipToOutline(true);
            image.setOnClickListener(v -> ask(a, item.source));
            cell.addView(image, new FrameLayout.LayoutParams(Mac.dp(a, 56), Mac.dp(a, 56), android.view.Gravity.CENTER_HORIZONTAL));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(0, Mac.dp(a, 18), 0, Mac.dp(a, 18));
            line.addView(cell, p);
        }
        for (int i = items.size(); i % columns != 0; i++) line.addView(new View(a), new LinearLayout.LayoutParams(0, 0, 1));
    }

    /** La mostra gran i un sol botó: el posa a la pantalla d'inici i a la de bloqueig. */
    private static void ask(Activity a, Source s) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        v.setPadding(Mac.dp(a, 14), Mac.dp(a, 14), Mac.dp(a, 14), Mac.dp(a, 14));
        ImageView image = new ImageView(a);
        image.setAdjustViewBounds(true);
        image.setImageBitmap(small(s, 540));
        v.addView(image, new LinearLayout.LayoutParams(-1, (int) (a.getResources().getDisplayMetrics().heightPixels * .55f)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = Mac.dp(a, 14);
        v.addView(Mac.button(a, a.getString(R.string.wp_set), () -> {
            d.dismiss();
            Context app = a.getApplicationContext();
            String done = a.getString(R.string.wp_done), fail = a.getString(R.string.wp_fail);
            new Thread(() -> {
                String said = done;
                try (InputStream in = s.open()) { WallpaperManager.getInstance(app).setStream(in, null, true, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK); }
                catch (Exception e) { said = fail; }
                String text = said;
                new android.os.Handler(app.getMainLooper()).post(() -> Mac.toast(a, text));
            }).start();
        }), p);
        d.setContentView(Mac.window(a, a.getString(R.string.wp_title), d::dismiss, v));
        d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        d.getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels - Mac.dp(a, 48), -2);
    }
}

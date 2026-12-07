package org.retrosuite;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.*;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Galeria de Suitebox: només les fotos i els vídeos fets aquí (Documents › fotos i videos). No mira la galeria del telèfon. */
public class Galeria extends Activity {
    private String language;
    private LinearLayout body;
    private File shown;                                    // el que hi ha obert; null a la graella
    private final ExecutorService pool = Executors.newFixedThreadPool(3);

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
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
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Mac.dp(this, 6), Mac.dp(this, 6), Mac.dp(this, 6), Mac.dp(this, 6));
        LinearLayout window = Mac.window(this, getString(R.string.ga_title), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(Mac.dp(this, 18), Mac.dp(this, 18), Mac.dp(this, 12), Mac.dp(this, 12));
        desk.addView(window, wp);
        setContentView(desk);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) { recreate(); return; }
        if (shown == null) grid();
    }

    private List<File> files() {
        List<File> all = new ArrayList<>();
        for (File dir : new File[]{Suite.photos(), Suite.videos()}) {
            File[] here = dir.listFiles(f -> Carpetes.image(f) || Carpetes.video(f));
            if (here != null) all.addAll(Arrays.asList(here));
        }
        all.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return all;
    }

    private void grid() {
        shown = null;
        body.removeAllViews();
        List<File> all = files();
        if (all.isEmpty()) { body.addView(Mac.text(this, getString(R.string.ga_empty), 15, false)); return; }
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int columns = getResources().getConfiguration().screenWidthDp > 600 ? 5 : 3;
        int side = (getResources().getDisplayMetrics().widthPixels - Mac.dp(this, 18 + 12 + 12 + 6)) / columns - Mac.dp(this, 2);
        LinearLayout line = null;
        for (int i = 0; i < all.size(); i++) {
            File f = all.get(i);
            if (i % columns == 0) { line = new LinearLayout(this); list.addView(line); }
            FrameLayout cell = new FrameLayout(this);
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(Color.rgb(230, 230, 230));
            cell.addView(image, new FrameLayout.LayoutParams(-1, -1));
            if (Carpetes.video(f)) {
                TextView mark = Mac.text(this, "▶", 22, true);
                mark.setTextColor(Color.WHITE);
                mark.setShadowLayer(6, 0, 0, Color.BLACK);
                cell.addView(mark, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            }
            image.setOnClickListener(v -> {
                if (getIntent().getBooleanExtra("fons", false) && Carpetes.image(f)) Fons.askUri(this, Envia.of(f)); else open(f);
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(side, side);
            p.setMargins(Mac.dp(this, 1), Mac.dp(this, 1), Mac.dp(this, 1), Mac.dp(this, 1));
            line.addView(cell, p);
            pool.execute(() -> {
                try {
                    Bitmap t = Carpetes.video(f) ? ThumbnailUtils.createVideoThumbnail(f, new Size(side, side), null) : BitmapFactory.decodeFile(f.getPath());
                    image.post(() -> image.setImageBitmap(t));
                } catch (Exception e) { /* es queda gris */ }
            });
        }
        scroll.addView(list);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /** Una foto o un vídeo sol, amb Enrere, Envia i Treu (a la paperera). */
    private void open(File f) {
        shown = f;
        body.removeAllViews();
        FrameLayout stage = new FrameLayout(this);
        if (Carpetes.video(f)) {
            VideoView video = new VideoView(this);
            video.setVideoPath(f.getPath());
            video.setOnPreparedListener(m -> { m.setLooping(true); video.start(); });
            video.setOnClickListener(v -> { if (video.isPlaying()) video.pause(); else video.start(); });
            stage.addView(video, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        } else {
            ImageView image = new ImageView(this);
            android.graphics.drawable.BitmapDrawable blocks = new android.graphics.drawable.BitmapDrawable(getResources(), f.getPath());
            blocks.setFilterBitmap(false);
            image.setImageDrawable(blocks);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            stage.addView(image, new FrameLayout.LayoutParams(-1, -1));
        }
        body.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this);
        row.addView(Mac.button(this, "‹", this::grid), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Mac.button(this, getString(R.string.ed_send), () -> send(f)), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Mac.button(this, getString(R.string.remove), () -> { Paperera.take(this, f); grid(); }), new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(row);
    }

    private void send(File f) {
        Uri u = Envia.of(f);
        Intent i = new Intent(Intent.ACTION_SEND).setType(Carpetes.video(f) ? "video/mp4" : "image/png")
                .putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("", u));
        Mac.start(this, Intent.createChooser(i, null));
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (body != null) grid();
    }

    @Override public void onBackPressed() { if (shown != null) grid(); else Mac.home(this); }
}

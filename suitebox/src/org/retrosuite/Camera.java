package org.retrosuite;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.Collections;

/** Càmera de pocs píxels i grisos: la imatge real no es mostra ni es guarda mai. Només es llegeix la claror (el pla Y);
    sense reconeixement de res, sense xarxa, i el PNG es fa dels píxels: sense EXIF ni cap altra dada. */
public class Camera extends Activity {
    private static final String[] NAMES = {"1 bit", "8 bit", "ASCII"};
    private static final int[] WIDE = {120, 96, 60}, GREYS = {2, 4, 5};
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private volatile int mode = 1, zoom = 1;
    private int bits = 1;
    private static final int[] ZOOMS = {1, 2, 4};
    private boolean front, resumed;
    private volatile Bitmap seen;
    private View screen, allow;
    private boolean refused;
    private final TextView[] modes = new TextView[2];
    private CameraDevice device;
    private ImageReader reader;
    private TextView video;
    private android.media.MediaRecorder recorder;
    private Surface film;                          // on es pinten els mateixos píxels que es veuen
    private File filming;
    private final Object reel = new Object();
    private int left;
    /** Compte enrere al botó, de 10 a 0; en arribar a 0 s'atura sol. */
    private final Runnable cut = new Runnable() {
        public void run() {
            video.setText(String.valueOf(left));
            if (left-- > 0) video.postDelayed(this, 1000);
            else finishVideo();
        }
    };
    private HandlerThread thread;
    private Handler work;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    private int dp(float v) { return Mac.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(8), dp(6), dp(8), dp(6));
        screen = new View(this) {
            @Override protected void onMeasure(int w, int h) { super.onMeasure(w, w); }     // quadrada, com la foto
            private final Paint blocks = new Paint();          // sense suavitzat: els píxels es veuen quadrats
            @Override protected void onDraw(Canvas g) {
                g.drawColor(Color.BLACK);
                Bitmap s = seen;
                if (s == null) return;
                float k = Math.min(getWidth() / (float) s.getWidth(), getHeight() / (float) s.getHeight());
                float w = s.getWidth() * k, h = s.getHeight() * k, x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
                g.drawBitmap(s, null, new RectF(x, y, x + w, y + h), blocks);
                blocks.setTypeface(Mac.bold);
                blocks.setTextSize(dp(14));
                blocks.setColor(Color.BLACK);
                g.drawRect(x + dp(6), y + dp(6), x + dp(40), y + dp(28), blocks);
                blocks.setColor(Color.WHITE);
                g.drawText(zoom + "×", x + dp(12), y + dp(22), blocks);
            }
        };
        screen.setOnClickListener(v -> {                     // cada tap a la imatge, el zoom següent
            for (int i = 0; i < ZOOMS.length; i++) if (ZOOMS[i] == zoom) { zoom = ZOOMS[(i + 1) % ZOOMS.length]; break; }
            screen.invalidate();
        });
        body.addView(screen, new LinearLayout.LayoutParams(-1, -2));
        allow = Mac.button(this, getString(R.string.al_allow), this::ask);
        body.addView(allow);
        LinearLayout kinds = new LinearLayout(this);
        // un sol botó per a 1 bit i 8 bit: tocar-lo quan ja està triat passa de l'un a l'altre
        modes[0] = button(kinds, "1/8 bit", () -> { mode = mode == 2 ? bits : 1 - mode; bits = mode; screen.post(this::mark); });
        modes[1] = button(kinds, NAMES[2], () -> { mode = 2; screen.post(this::mark); });
        mark();
        body.addView(kinds);
        LinearLayout actions = new LinearLayout(this);
        actions.setBaselineAligned(false);                   // si no, el ↻ desplaça i talla els altres botons
        TextView flip = button(actions, "↻", () -> { finishVideo(); front = !front; close(); open(); });
        flip.setPadding(0, 0, 0, 0);
        flip.setSingleLine(false);                           // en una sola línia el text es desplaça i el dibuix surt fora
        LinearLayout.LayoutParams square = (LinearLayout.LayoutParams) flip.getLayoutParams();
        square.width = dp(42);                               // quadrat; Foto i Vídeo es reparteixen la resta
        square.height = -1;                                  // l'alçada de la fila: alineat amb els altres
        square.weight = 0;
        button(actions, getString(R.string.photo), this::save);
        video = button(actions, "Rec", () -> { if (recorder == null) record(); else finishVideo(); });
        video.setText(rec());
        body.addView(actions);
        LinearLayout share = new LinearLayout(this);          // envien o fixen el que es veu; abans es desa
        button(share, getString(R.string.ed_send), this::send);
        button(share, getString(R.string.ed_pin), () -> {
            File f = save();
            if (f != null) Paper.pin(this, f.getName().replaceFirst("\\.png$", ""), "", f.getPath());
        });
        button(share, "Img", this::images);
        body.addView(share);

        FrameLayout desk = new FrameLayout(this);
        LinearLayout window = Mac.window(this, getString(R.string.ed_camera), () -> Mac.home(this), body);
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
        if (!granted()) requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
    }

    private boolean granted() { return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED; }

    /** Si Android ja no torna a preguntar, s'obre la pàgina de permisos de l'app. */
    private void ask() {
        if (refused && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
            Mac.start(this, new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + getPackageName())));
        else requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
    }

    private TextView button(LinearLayout row, String label, Runnable r) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), dp(6), dp(3), 0);
        TextView t = Mac.button(this, label, r);
        t.setSingleLine();
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, dp(8));
        row.addView(t, p);
        return t;
    }

    /** El filtre triat: lletra blanca sobre negre, sense cap punt al nom. */
    private void mark() {
        for (int i = 0; i < 2; i++) if (modes[i] != null) {
            boolean on = (mode == 2) == (i == 1);
            modes[i].setBackground(Mac.box(this, on ? Color.BLACK : Color.WHITE));
            modes[i].setTextColor(on ? Color.WHITE : Color.BLACK);
        }
    }

    @Override protected void onResume() { super.onResume(); resumed = true; allow.setVisibility(granted() ? View.GONE : View.VISIBLE); open(); }
    @Override protected void onPause() { resumed = false; finishVideo(); close(); super.onPause(); }
    @Override public void onBackPressed() { Mac.home(this); }
    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) { refused = !granted(); allow.setVisibility(granted() ? View.GONE : View.VISIBLE); if (resumed) open(); }

    private void open() {
        if (thread != null || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
        try {
            CameraManager manager = getSystemService(CameraManager.class);
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (facing == null || facing != (front ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK)) continue;
                Size small = null;                      // la més petita que ja serveix: no cal demanar més detall
                for (Size s : c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP).getOutputSizes(ImageFormat.YUV_420_888))
                    if (s.getWidth() >= 640 && s.getWidth() * 3 == s.getHeight() * 4 && (small == null || s.getWidth() < small.getWidth())) small = s;
                if (small == null) small = new Size(640, 480);
                int turn = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
                boolean mirror = front;
                thread = new HandlerThread("camera");
                thread.start();
                work = new Handler(thread.getLooper());
                reader = ImageReader.newInstance(small.getWidth(), small.getHeight(), ImageFormat.YUV_420_888, 2);
                reader.setOnImageAvailableListener(r -> {
                    try (Image image = r.acquireLatestImage()) {
                        if (image != null) { seen = pixels(image, turn, mirror); screen.postInvalidate(); roll(seen); }
                    } catch (IllegalStateException e) { }          // s'està tancant
                }, work);
                manager.openCamera(id, new CameraDevice.StateCallback() {
                    @Override public void onOpened(CameraDevice d) { start(d); }
                    @Override public void onDisconnected(CameraDevice d) { d.close(); }
                    @Override public void onError(CameraDevice d, int error) { d.close(); }
                }, new Handler(Looper.getMainLooper()));
                return;
            }
        } catch (CameraAccessException | SecurityException e) { Mac.toast(this, getString(R.string.no_app)); }
    }

    @SuppressWarnings("deprecation")
    private void start(CameraDevice d) {
        if (!resumed || reader == null) { d.close(); return; }
        device = d;
        try {
            CaptureRequest.Builder request = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(reader.getSurface());
            d.createCaptureSession(Collections.singletonList(reader.getSurface()), new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) {
                    try { s.setRepeatingRequest(request.build(), null, work); }
                    catch (CameraAccessException | IllegalStateException e) { }
                }
                @Override public void onConfigureFailed(CameraCaptureSession s) { }
            }, work);
        } catch (CameraAccessException | IllegalStateException e) { }
    }

    private void close() {
        if (device != null) device.close();
        device = null;
        if (thread != null) {
            thread.quitSafely();
            try { thread.join(500); } catch (InterruptedException e) { }
        }
        thread = null;
        if (reader != null) reader.close();
        reader = null;
    }

    /** La claror de cada bloc, dreta, en uns quants grisos amb trama. */
    private Bitmap pixels(Image image, int turn, boolean mirror) {
        int m = mode, sw = image.getWidth(), sh = image.getHeight();
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer data = plane.getBuffer();
        int row = plane.getRowStride(), step = plane.getPixelStride();
        boolean side = turn == 90 || turn == 270;
        int pw = side ? sh : sw, ph = side ? sw : sh, w = WIDE[m], h = w, greys = GREYS[m], cut = Math.min(pw, ph) / zoom;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int sum = 0;
            for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++) {
                int u = (pw - cut) / 2 + (int) ((x + 0.25f + i * 0.5f) * cut / w), v = (ph - cut) / 2 + (int) ((y + 0.25f + j * 0.5f) * cut / h);
                if (mirror) u = pw - 1 - u;
                int sx = turn == 90 ? v : turn == 270 ? sw - 1 - v : turn == 180 ? sw - 1 - u : u;
                int sy = turn == 90 ? sh - 1 - u : turn == 270 ? u : turn == 180 ? sh - 1 - v : v;
                sum += data.get(sy * row + sx * step) & 255;
            }
            float level = sum / 4f / 255 * (greys - 1) + (BAYER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16;
            int grey = Math.min(greys - 1, (int) level) * 255 / (greys - 1);
            out[y * w + x] = Color.rgb(grey, grey, grey);
        }
        Bitmap grid = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888);
        return m == 2 ? dots(out, w, h) : grid;
    }

    /** Filtre de punts: cada bloc és un caràcter, més gros com més clar. */
    private Bitmap dots(int[] greys, int w, int h) {
        final String[] ramp = {" ", ".", ":", "•", "●"};
        Bitmap b = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(b);
        g.drawColor(Color.BLACK);
        Paint ink = new Paint();
        ink.setTypeface(Typeface.MONOSPACE);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setColor(Color.WHITE);
        float cell = 480f / w;
        ink.setTextSize(cell * 1.5f);
        Rect box = new Rect();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            String c = ramp[(greys[y * w + x] & 255) * (ramp.length - 1) / 255];
            ink.getTextBounds(c, 0, 1, box);
            g.drawText(c, (x + 0.5f) * cell, (y + 0.5f) * cell - box.exactCenterY(), ink);      // centrat a la cel·la
        }
        return b;
    }

    /** Les fotos i els vídeos fets: la Galeria. */
    private void images() {
        finishVideo();
        startActivity(new android.content.Intent(this, Galeria.class).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    private void send() {
        File f = save();
        if (f == null) return;
        android.net.Uri u = Envia.of(f);
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND).setType("image/png")
                .putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(android.content.ClipData.newRawUri("", u));
        Mac.start(this, android.content.Intent.createChooser(i, null));
    }

    /** Vídeo sense so (no es demana el micròfon): només els quadres pixelats. */
    private void record() {
        if (seen == null) return;
        File to = null;
        for (int n = 1; to == null; n++) {
            File f = new File(Suite.videos(), "video " + n + ".mp4");
            if (!f.exists()) to = f;
        }
        android.media.MediaRecorder m = new android.media.MediaRecorder();
        try {
            m.setVideoSource(android.media.MediaRecorder.VideoSource.SURFACE);
            m.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            m.setVideoEncoder(android.media.MediaRecorder.VideoEncoder.H264);
            m.setVideoSize(480, 480);
            m.setVideoFrameRate(30);
            m.setVideoEncodingBitRate(4_000_000);
            m.setOutputFile(to.getPath());
            m.prepare();
            m.start();
            synchronized (reel) { recorder = m; film = m.getSurface(); filming = to; }
            left = 10;
            cut.run();
        } catch (java.io.IOException | RuntimeException e) {
            m.release();
            to.delete();
            Mac.toast(this, getString(R.string.ed_cannot_save));
        }
    }

    private void roll(Bitmap s) {
        synchronized (reel) {
            if (film == null) return;
            Canvas g = film.lockHardwareCanvas();
            Paint blocks = new Paint();
            blocks.setFilterBitmap(false);
            g.drawBitmap(s, null, new Rect(0, 0, 480, 480), blocks);
            film.unlockCanvasAndPost(g);
        }
    }

    private void finishVideo() {
        synchronized (reel) {
            if (recorder == null) return;
            video.removeCallbacks(cut);
            film = null;
            try { recorder.stop(); Mac.toast(this, getString(R.string.ed_saved)); }
            catch (RuntimeException e) { filming.delete(); }                    // massa curt: no hi ha res
            recorder.release();
            recorder = null;
        }
        video.setText(rec());
    }

    /** «Rec» amb el cercle vermell. */
    private static CharSequence rec() {
        android.text.SpannableString s = new android.text.SpannableString("● Rec");
        s.setSpan(new android.text.style.ForegroundColorSpan(Color.RED), 0, 1, 0);
        return s;
    }

    /** El mateix que es veu, ampliat a blocs, a Documents › fotos. */
    private File save() {
        Bitmap s = seen;
        if (s == null) return null;
        Bitmap big = s.getWidth() >= 480 ? s : Bitmap.createScaledBitmap(s, s.getWidth() * 6, s.getHeight() * 6, false);
        File to = null;
        for (int n = 1; to == null; n++) {
            File f = new File(Suite.photos(), "foto " + n + ".png");
            if (!f.exists()) to = f;
        }
        try (OutputStream o = new FileOutputStream(to)) {
            big.compress(Bitmap.CompressFormat.PNG, 100, o);
            Mac.toast(this, getString(R.string.ed_saved));
            return to;
        } catch (java.io.IOException e) { Mac.toast(this, getString(R.string.ed_cannot_save)); return null; }
    }
}

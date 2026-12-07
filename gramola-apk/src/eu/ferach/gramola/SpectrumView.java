package eu.ferach.gramola;

import android.content.Context;
import android.graphics.*;
import android.media.audiofx.Visualizer;
import android.view.View;

/** Tres cava que es reparteixen l'amplada: greus gruixuts, mitjos i aguts fins. */
final class SpectrumView extends View {
    private static final int[] BARS = {7, 14, 28};
    private static final float[][] HZ = {{40, 250}, {250, 2000}, {2000, 12000}};
    private final Paint p = new Paint();
    private final float[][] target = new float[3][], shown = new float[3][];
    private Visualizer vis;
    private int session;
    private float peak = 40;
    private long last;

    SpectrumView(Context c) {
        super(c);
        for (int i = 0; i < 3; i++) { target[i] = new float[BARS[i]]; shown[i] = new float[BARS[i]]; }
    }

    /** Escolta la sessió d'àudio que sona; 0 per deixar-ho. */
    void listen(int s) {
        if (s == session) return;
        if (vis != null) { vis.release(); vis = null; }
        session = s;
        for (float[] t : target) java.util.Arrays.fill(t, 0);
        if (s == 0) return;
        try {
            vis = new Visualizer(s);
            vis.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            vis.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                public void onWaveFormDataCapture(Visualizer v, byte[] w, int rate) { }
                public void onFftDataCapture(Visualizer v, byte[] fft, int rate) { take(fft, rate / 1000f); }
            }, Visualizer.getMaxCaptureRate(), false, true);
            vis.setEnabled(true);
        } catch (RuntimeException e) { vis = null; session = 0; }    // sense permís: barres planes
    }

    private static float mag(byte[] fft, int k) { return 2 * k + 1 < fft.length ? (float) Math.hypot(fft[2 * k], fft[2 * k + 1]) : 0; }

    private void take(byte[] fft, float rate) {
        int n = fft.length;
        float max = 0;
        for (int b = 0; b < 3; b++) {
            double lo = HZ[b][0], ratio = HZ[b][1] / lo;
            for (int i = 0; i < BARS[b]; i++) {
                double from = lo * Math.pow(ratio, i / (double) BARS[b]) * n / rate, to = lo * Math.pow(ratio, (i + 1) / (double) BARS[b]) * n / rate;
                float m = 0;
                if (to - from < 1) {            // greus: menys d'una casella per barra, s'interpola
                    double mid = Math.max(1, (from + to) / 2);
                    int k = (int) mid;
                    m = (float) (mag(fft, k) * (1 - (mid - k)) + mag(fft, k + 1) * (mid - k));
                } else for (int k = Math.max(1, (int) from); k < to; k++) m = Math.max(m, mag(fft, k));
                float db = m > 1 ? (float) (20 * Math.log10(m)) : 0;
                target[b][i] = db;
                max = Math.max(max, db);
            }
        }
        peak = Math.max(25, Math.max(max, peak * .995f));
    }

    @Override protected void onDraw(Canvas g) {
        float u = Mac.dp(getContext(), 1), gap = 10 * u, part = (getWidth() - 2 * gap) / 3, h = getHeight();
        p.setColor(Color.BLACK);
        boolean moving = false;
        // segons el temps, no les imatges: igual a 60 que a 120 Hz
        long t0 = System.nanoTime();
        float dt = Math.min(.1f, (t0 - last) / 1e9f);
        last = t0;
        float rise = (float) (1 - Math.exp(-dt / .12)), fall = (float) (1 - Math.exp(-dt / .35));
        for (int b = 0; b < 3; b++) {
            float space = (b == 0 ? 3 : b == 1 ? 2 : 1.5f) * u, w = (part - (BARS[b] - 1) * space) / BARS[b];
            for (int i = 0; i < BARS[b]; i++) {
                float t = (float) Math.pow(Math.min(1, target[b][i] / peak), 2.2);
                shown[b][i] += (t - shown[b][i]) * (t > shown[b][i] ? rise : fall);   // puja de pressa, baixa suau
                if (Math.abs(t - shown[b][i]) > .01f) moving = true;
                float x = b * (part + gap) + i * (w + space);
                g.drawRect(x, h - Math.max(2 * u, shown[b][i] * h), x + w, h, p);
            }
        }
        if (moving || vis != null) postInvalidateOnAnimation();
    }
}

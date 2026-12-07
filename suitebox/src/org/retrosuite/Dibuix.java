package org.retrosuite;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** La icona de cada element de la llista, dibuixada a l'estil d'un bit: línia negra sobre blanc.
    Es dibuixa amb el color demanat per poder-la invertir quan és la triada. */
final class Dibuix extends View {
    private final String app;
    private final int ink, paper;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;

    Dibuix(Context x, String activity, boolean inverted) {
        super(x);
        app = activity;
        ink = inverted ? Color.WHITE : Color.BLACK;
        paper = inverted ? Color.BLACK : Color.WHITE;
    }

    private void line(float... v) {
        p.setStyle(Paint.Style.STROKE); p.setColor(ink);
        for (int i = 0; i + 3 < v.length; i += 2) c.drawLine(v[i], v[i + 1], v[i + 2], v[i + 3], p);
    }

    private void shape(boolean filled, float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(filled ? ink : paper); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setColor(ink); c.drawPath(path, p);
    }

    private void box(boolean filled, float l, float t, float r, float b) { shape(filled, l, t, r, t, r, b, l, b); }

    private void circle(boolean filled, float x, float y, float radius) {
        p.setStyle(Paint.Style.FILL); p.setColor(filled ? ink : paper); c.drawCircle(x, y, radius, p);
        p.setStyle(Paint.Style.STROKE); p.setColor(ink); c.drawCircle(x, y, radius, p);
    }

    @Override protected void onDraw(Canvas canvas) {
        c = canvas;
        float u = Math.min(getWidth(), getHeight()) / 32f;
        c.translate((getWidth() - 32 * u) / 2, (getHeight() - 32 * u) / 2);
        c.scale(u, u);
        p.setStrokeWidth(1.4f);
        p.setStrokeJoin(Paint.Join.MITER);
        if (app.endsWith(".Editor")) {                    // un full
            shape(false, 7, 4, 19, 4, 25, 10, 25, 28, 7, 28);
            line(19, 4, 19, 10, 25, 10);
        } else if (app.endsWith(".Pinta")) {              // una paleta de pintor amb tres colors
            Path palette = new Path();
            palette.moveTo(16, 5);
            palette.cubicTo(8, 5, 3, 10, 3, 16.5f);
            palette.cubicTo(3, 23, 9, 27.5f, 16, 27.5f);
            palette.cubicTo(20, 27.5f, 20.5f, 25, 19.5f, 23);
            palette.cubicTo(18.5f, 20.5f, 20.5f, 19, 23, 19.5f);
            palette.cubicTo(27, 20.5f, 29, 18, 29, 15);
            palette.cubicTo(29, 9, 23, 5, 16, 5);
            palette.close();
            p.setStyle(Paint.Style.STROKE); p.setColor(ink); c.drawPath(palette, p);
            circle(false, 11, 21, 1.8f);                  // el forat del dit
            int[] paints = {0xff000000, 0xff666666, 0xffbbbbbb};   // tres grisos
            float[][] at = {{9, 13}, {16, 10}, {23, 12.5f}};
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) { p.setColor(paints[i]); c.drawCircle(at[i][0], at[i][1], 2.6f, p); }
        } else if (app.endsWith(".Calc")) {               // una calculadora
            box(false, 7, 4, 25, 28);
            box(false, 10, 7, 22, 12);
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) box(true, 10.5f + x * 4.5f, 15.5f + y * 4, 12.5f + x * 4.5f, 17.5f + y * 4);
        } else if (app.endsWith(".Paperera")) {           // un cubell amb tapa
            shape(false, 8, 10, 24, 10, 22, 28, 10, 28);
            line(5, 10, 27, 10); line(13, 10, 13, 6, 19, 6, 19, 10);
            line(13.5f, 14, 14, 24); line(18.5f, 14, 18, 24);
        } else if (app.endsWith(".Calendari")) {
            box(false, 5, 6, 27, 28);
            line(5, 12, 27, 12);
        } else if (app.endsWith(".Almanac")) {            // un rellotge
            circle(false, 16, 16, 12);
            line(16, 9, 16, 16, 21, 16);
        } else if (app.startsWith("eu.ferach.gramola.")) { // un disc
            circle(false, 16, 16, 12);
            circle(false, 16, 16, 3);
        } else if (app.endsWith(".Teletip")) {            // una pantalla
            box(false, 4, 7, 28, 25);
            line(9, 13, 23, 13); line(9, 19, 18, 19);
        } else if (app.endsWith(".Recreatius")) {         // una palanca
            line(16, 13, 16, 26); line(7, 26, 25, 26);
            circle(false, 16, 9, 4);
        } else if (app.endsWith(".Opcions")) {            // una roda dentada: vuit dents
            float[] g = new float[64];
            double step = Math.PI / 4, wt = step * 0.17, wv = step * 0.12;
            for (int t = 0; t < 8; t++) {
                double a0 = step * t, b0 = a0 + step / 2;
                double[] ang = {a0 - wt, a0 + wt, b0 - wv, b0 + wv};
                float[] rad = {12.5f, 12.5f, 9.5f, 9.5f};
                for (int k = 0; k < 4; k++) {
                    g[8 * t + 2 * k] = 16 + (float) Math.cos(ang[k]) * rad[k];
                    g[8 * t + 2 * k + 1] = 16 + (float) Math.sin(ang[k]) * rad[k];
                }
            }
            shape(false, g);
            circle(false, 16, 16, 4);
        } else if (app.endsWith(".Faq")) {                // un interrogant
            circle(false, 16, 16, 12);
            p.setStyle(Paint.Style.STROKE); p.setColor(ink);
            c.drawArc(12, 8.5f, 20, 16.5f, 180, 270, false, p);
            line(16, 16.5f, 16, 19);
            box(true, 15.4f, 22, 16.6f, 23.2f);
        } else if (app.endsWith(".Documents")) {          // una carpeta
            shape(false, 17, 4, 28, 4, 28, 8, 17, 8);
            shape(false, 4, 8, 28, 8, 28, 29, 4, 29);
        } else if (app.endsWith(".Galeria")) {            // un quadre amb muntanya i sol
            box(false, 4, 6, 28, 26);
            line(4, 22, 12, 14); line(12, 14, 18, 20); line(18, 20, 22, 16); line(22, 16, 28, 22);
            circle(false, 21, 11, 2.2f);
        } else if (app.endsWith(".Camera")) {              // una càmera de fotos
            box(false, 4, 10, 28, 26);
            box(false, 11, 6, 21, 10);
            circle(false, 16, 18, 4.5f);
        } else {
            box(false, 6, 6, 26, 26);
        }
    }
}

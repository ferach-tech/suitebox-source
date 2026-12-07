package org.retrosuite;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** La carpeta, dibuixada a l’estil retro d’un bit: blanc, vora negra. */
final class Icona extends View {
    private final Paint paint = new Paint();

    Icona(Context c) { super(c); }

    private void shape(Canvas c, Path p) {
        paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE); c.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setColor(Color.BLACK); c.drawPath(p, paint);
    }

    private static Path poly(float... v) {
        Path p = new Path();
        p.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) p.lineTo(v[i], v[i + 1]);
        p.close();
        return p;
    }

    @Override protected void onDraw(Canvas c) {
        float u = Math.min(getWidth(), getHeight()) / 32f;
        c.translate((getWidth() - 32 * u) / 2, (getHeight() - 32 * u) / 2);
        c.scale(u, u);
        paint.setStrokeWidth(1.4f);
        shape(c, poly(17, 4, 28, 4, 28, 8, 17, 8));       // la pestanya, un rectangle petit a la dreta
        shape(c, poly(4, 8, 28, 8, 28, 29, 4, 29));
    }
}

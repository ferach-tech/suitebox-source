package org.retrosuite;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.TextView;

/** La lupa, dibuixada del color que tingui el text on va posada. */
final class Lupa extends Drawable {
    private final TextView of;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Lupa(TextView of) { this.of = of; }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float u = b.height() / 37f, x = b.exactCenterX(), y = b.exactCenterY();
        paint.setColor(of.getCurrentTextColor());
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.7f * u);
        c.drawCircle(x - 1.5f * u, y - 1.5f * u, 4.5f * u, paint);
        paint.setStrokeWidth(2.4f * u);
        c.drawLine(x + 1.8f * u, y + 1.8f * u, x + 6 * u, y + 6 * u, paint);
    }
    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}

package dev.coldos.motion;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Logo de ColdOS: una C de hielo con un copo dentro, animada con muelle. */
class ColdLogo extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), flake = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Anim t;

    ColdLogo(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        flake.setStrokeCap(Paint.Cap.ROUND);
        flake.setColor(Color.WHITE);
        t = new Anim(0.002f, v -> invalidate());
    }
    void play() { t.set(0); t.to(1, 0.65f, 60, 0); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); play(); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        ring.setShader(new SweepGradient(w / 2f, h / 2f,
            new int[]{Color.WHITE, 0xFF9BE7FF, 0xFF4CC3F1, Color.WHITE}, null));
    }
    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y), k = t.get();
        ring.setStrokeWidth(r * 0.2f);
        flake.setStrokeWidth(r * 0.09f);
        c.save();
        c.rotate((1 - k) * -180, x, y);
        float a = r * 0.82f;
        c.drawArc(x - a, y - a, x + a, y + a, 40, Math.max(0, Math.min(310, 280 * k)), false, ring);
        c.restore();
        c.rotate((1 - k) * 120, x, y);
        for (int i = 0; i < 6; i++) {
            float end = y - r * 0.4f * k;
            c.drawLine(x, y, x, end, flake);
            c.drawLine(x, y - r * 0.24f * k, x - r * 0.1f * k, end + r * 0.04f, flake);
            c.drawLine(x, y - r * 0.24f * k, x + r * 0.1f * k, end + r * 0.04f, flake);
            c.rotate(60, x, y);
        }
    }
}

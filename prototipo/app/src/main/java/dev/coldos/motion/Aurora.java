package dev.coldos.motion;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Fondo vivo: luces que fluyen y nieve fina. */
class Aurora extends View {
    private static final int[] COLORS = {0xFF1D6BFF, 0xFF27D3C4, 0xFF6B4BFF, 0xFF0FA3E8};
    private final Paint[] blobs = new Paint[4];
    private final Paint snow = new Paint(Paint.ANTI_ALIAS_FLAG);
    Aurora(Context c) { super(c); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        for (int i = 0; i < 4; i++) {
            blobs[i] = new Paint();
            blobs[i].setShader(new RadialGradient(0, 0, Math.max(1, w * 0.65f),
                COLORS[i] & 0x99FFFFFF, COLORS[i] & 0x00FFFFFF, Shader.TileMode.CLAMP));
        }
    }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = (SystemClock.uptimeMillis() % 600000) / 1000f;
        c.drawColor(0xFF050D1F);
        for (int i = 0; i < 4; i++) {
            c.save();
            c.translate(w * (0.5f + 0.45f * (float) Math.sin(t * (0.23f + i * 0.05f) + i * 1.9f)),
                        h * (0.45f + 0.4f * (float) Math.cos(t * (0.17f + i * 0.04f) + i * 2.6f)));
            c.drawCircle(0, 0, w * 0.65f, blobs[i]);
            c.restore();
        }
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < 45; i++) {
            float size = 0.6f + (i % 4) * 0.35f;
            float x = (i * 137.5f) % 100 / 100 * w + (float) Math.sin(t + i) * 6 * d;
            float y = ((i * 61.8f) % 100 / 100 * h + t * size * 9 * d) % h;
            snow.setColor(Color.argb(40 + (i % 5) * 28, 255, 255, 255));
            c.drawCircle(x, y, size * d, snow);
        }
        postInvalidateOnAnimation();
    }
}

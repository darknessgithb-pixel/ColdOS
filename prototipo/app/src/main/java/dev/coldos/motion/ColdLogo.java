package dev.coldos.motion;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import androidx.dynamicanimation.animation.*;
import java.util.HashMap;

/** Logo de ColdOS: hielo en 3D iluminado píxel a píxel, con brillo móvil e inclinación al tocar. */
class ColdLogo extends View {
    private static final HashMap<Integer, Bitmap[]> CACHE = new HashMap<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shine = new Paint();
    private final Matrix matrix = new Matrix();
    private final ValueAnimator loop = ValueAnimator.ofFloat(0, 1);
    private final Anim t = new Anim(0.002f, v -> invalidate());
    private LinearGradient band;
    private Bitmap[] layers;
    private Bitmap[] shadows;
    boolean interactive;

    ColdLogo(Context c) {
        super(c);
        loop.setDuration(3600);
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.addUpdateListener(a -> invalidate());
        setCameraDistance(9000 * getResources().getDisplayMetrics().density);
    }
    void play() { t.set(0); t.to(1, 0.65f, 50, 0); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); loop.start(); play(); }
    @Override protected void onDetachedFromWindow() { loop.cancel(); super.onDetachedFromWindow(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        band = new LinearGradient(0, 0, w * 0.5f, h * 0.25f,
            new int[]{0x00FFFFFF, 0xAAFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        shine.setShader(band);
        shine.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        int size = Math.max(1, Math.min(480, Math.min(w, h)));
        synchronized (CACHE) { layers = CACHE.get(size); }
        if (layers != null) { shade(); return; }
        new Thread(() -> {
            Bitmap[] made = {render(size, false), render(size, true)};
            synchronized (CACHE) { CACHE.put(size, made); }
            post(() -> { layers = made; shade(); play(); });
        }).start();
    }
    private void shade() {
        shadows = new Bitmap[]{layers[0].extractAlpha(), layers[1].extractAlpha()};
        invalidate();
    }

    /** Calcula el volumen: cada forma es un tubo y la luz sale de su normal. */
    private static Bitmap render(int n, boolean flake) {
        float[][] lines = new float[18][];
        for (int i = 0; i < 6; i++) {
            float a = (float) (i * Math.PI / 3 - Math.PI / 2), c = (float) Math.cos(a), s = (float) Math.sin(a);
            lines[i * 3] = new float[]{0, 0, c * 0.40f, s * 0.40f, 0.052f};
            for (int side = 0; side < 2; side++) {
                float o = side == 0 ? 0.11f : -0.11f;
                lines[i * 3 + 1 + side] = new float[]{c * 0.21f, s * 0.21f, c * 0.33f - s * o, s * 0.33f + c * o, 0.036f};
            }
        }
        int[] out = new int[n * n];
        float px = 2f / n;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            float x = (i + 0.5f) * px - 1, y = (j + 0.5f) * px - 1;
            float dx = 0, dy = 0, r = 0.15f, sd = 9;
            if (flake) {
                for (float[] l : lines) {
                    float vx = l[2] - l[0], vy = l[3] - l[1];
                    float k = Math.max(0, Math.min(1, ((x - l[0]) * vx + (y - l[1]) * vy) / (vx * vx + vy * vy)));
                    float ex = x - l[0] - vx * k, ey = y - l[1] - vy * k;
                    float d = (float) Math.sqrt(ex * ex + ey * ey) - l[4];
                    if (d < sd) { sd = d; dx = ex; dy = ey; r = l[4]; }
                }
            } else {
                double angle = (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
                double edge = angle < 40 || angle > 320 ? Math.toRadians(angle < 180 ? 40 : 320) : Math.atan2(y, x);
                dx = x - (float) Math.cos(edge) * 0.69f;
                dy = y - (float) Math.sin(edge) * 0.69f;
                sd = (float) Math.sqrt(dx * dx + dy * dy) - r;
            }
            float cover = Math.max(0, Math.min(1, 0.5f - sd / px));
            float glow = (float) Math.exp(-Math.max(0, sd) / 0.05f) * 0.3f;
            float nx = dx / r, ny = dy / r, nz = (float) Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
            float diffuse = Math.max(0, -0.48f * nx - 0.66f * ny + 0.58f * nz);
            float spec = (float) Math.pow(Math.max(0, -0.27f * nx - 0.37f * ny + 0.89f * nz), 38);
            float back = (float) Math.pow(Math.max(0, 0.45f * nx + 0.55f * ny + 0.7f * nz), 14);
            float rim = (1 - nz) * (1 - nz);
            float g = Math.max(0, Math.min(1, (y + 0.85f) / 1.7f));
            float grain = (((i * 73856093) ^ (j * 19349663)) & 255) / 255f * 0.05f - 0.025f;
            float light = 0.38f + 0.62f * diffuse;
            float red = (0.80f - 0.66f * g) * light + rim * 0.35f + spec + back * 0.15f + grain;
            float green = (0.95f - 0.50f * g) * light + rim * 0.60f + spec + back * 0.50f + grain;
            float blue = (1.00f - 0.12f * g) * light + rim * 0.75f + spec + back * 0.60f + grain;
            float alpha = cover * Math.min(1, 0.86f + rim * 0.14f + spec) + (1 - cover) * glow;
            float mix = alpha > 0 ? cover / Math.max(cover, alpha) : 0;
            out[j * n + i] = Color.argb(byteOf(alpha), byteOf(red * mix + 0.35f * (1 - mix)),
                byteOf(green * mix + 0.80f * (1 - mix)), byteOf(blue * mix + (1 - mix)));
        }
        return Bitmap.createBitmap(out, n, n, Bitmap.Config.ARGB_8888);
    }
    private static int byteOf(float v) { return (int) (Math.max(0, Math.min(1, v)) * 255); }

    @Override protected void onDraw(Canvas c) {
        if (layers == null || shadows == null) return;
        float w = getWidth(), h = getHeight(), k = t.get();
        RectF box = new RectF(0, 0, w, h);
        int layer = c.saveLayer(0, 0, w, h, null);
        for (int i = 0; i < 2; i++) {
            c.save();
            c.rotate((1 - k) * (i == 0 ? -160 : 140), w / 2, h / 2);
            c.scale(0.6f + 0.4f * k, 0.6f + 0.4f * k, w / 2, h / 2);
            paint.setColor(0x55000814);
            c.translate(0, h * 0.045f);
            c.drawBitmap(shadows[i], null, box, paint);
            c.translate(0, -h * 0.045f);
            paint.setColor(0xFF000000);
            c.drawBitmap(layers[i], null, box, paint);
            c.restore();
        }
        matrix.setTranslate(loop.getAnimatedFraction() * w * 3 - w, 0);
        band.setLocalMatrix(matrix);
        c.drawRect(box, shine);
        c.restoreToCount(layer);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!interactive) return super.onTouchEvent(e);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            setRotationY(Math.max(-1, Math.min(1, e.getX() / getWidth() * 2 - 1)) * 28);
            setRotationX(Math.max(-1, Math.min(1, 1 - e.getY() / getHeight() * 2)) * 28);
        } else {
            for (DynamicAnimation.ViewProperty p : new DynamicAnimation.ViewProperty[]{
                    DynamicAnimation.ROTATION_X, DynamicAnimation.ROTATION_Y}) {
                SpringAnimation s = new SpringAnimation(this, p, 0);
                s.getSpring().setDampingRatio(0.3f).setStiffness(200);
                s.start();
            }
            if (a == MotionEvent.ACTION_UP && e.getEventTime() - e.getDownTime() < 180) play();
        }
        return true;
    }
}

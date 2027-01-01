package dev.coldos.motion;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;

class AppWindow extends TextView {
    private final GradientDrawable bg = new GradientDrawable();
    private final SpringAnimation sx, sy, tx, ty;
    private View source;
    private boolean closing;

    AppWindow(Context c) {
        super(c);
        setText("Desliza hacia arriba para cerrar");
        setTextColor(Color.parseColor("#07131F"));
        setTextSize(18);
        setGravity(Gravity.CENTER);
        setBackground(bg);
        setPivotX(0);
        setPivotY(0);
        setVisibility(INVISIBLE);
        sx = spring(DynamicAnimation.SCALE_X); sy = spring(DynamicAnimation.SCALE_Y);
        tx = spring(DynamicAnimation.TRANSLATION_X); ty = spring(DynamicAnimation.TRANSLATION_Y);
        sx.addUpdateListener((a, v, vel) -> round());
        sx.addEndListener((a, canceled, v, vel) -> {
            if (canceled) return;
            performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            if (closing) { setVisibility(INVISIBLE); source.setVisibility(VISIBLE); }
        });
        dragToClose();
    }
    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    private float w() { return ((View) getParent()).getWidth(); }
    private float h() { return ((View) getParent()).getHeight(); }
    private SpringAnimation spring(DynamicAnimation.ViewProperty p) {
        SpringAnimation a = new SpringAnimation(this, p);
        a.setSpring(new SpringForce());
        return a;
    }
    private void go(SpringAnimation a, float to, float d, float k, float v) {
        a.getSpring().setDampingRatio(d).setStiffness(k);
        if (!a.isRunning()) a.setStartVelocity(v);
        a.animateToFinalPosition(to);
    }
    private void round() {
        float s = Math.max(getScaleX(), 0.1f);
        bg.setCornerRadius(dp(18) / s + dp(10) * s);
    }
    private void cancelAll() { sx.cancel(); sy.cancel(); tx.cancel(); ty.cancel(); }

    /** Abre desde el rectángulo dado y al cerrar vuelve a icon. */
    void open(View icon, int color, float x, float y, float width, float height) {
        if (!(getVisibility() == VISIBLE && source == icon)) {
            cancelAll();
            if (source != null) source.setVisibility(VISIBLE);
            source = icon;
            setTranslationX(x); setTranslationY(y);
            setScaleX(width / w()); setScaleY(height / h());
            bg.setColor(color);
            round();
            setVisibility(VISIBLE);
            icon.setVisibility(INVISIBLE);
        }
        expand(0, 0);
    }
    private void expand(float vx, float vy) {
        closing = false;
        go(tx, 0, 0.85f, 380, vx); go(ty, 0, 0.85f, 380, vy);
        go(sx, 1, 0.85f, 380, 0); go(sy, 1, 0.85f, 380, 0);
    }
    private void close(float vx, float vy) {
        closing = true;
        go(tx, source.getTranslationX(), 0.80f, 300, vx);
        go(ty, source.getTranslationY(), 0.80f, 300, vy);
        go(sx, source.getWidth() / w(), 0.80f, 300, vy / h());
        go(sy, source.getHeight() / h(), 0.80f, 300, vy / h());
    }
    private static float clamp(float v) { return Math.max(0.2f, Math.min(1f, v)); }

    private void dragToClose() {
        setOnTouchListener(new OnTouchListener() {
            VelocityTracker t;
            float downY, lx, ly, s0x, s0y;
            public boolean onTouch(View v, MotionEvent e) {
                float x = e.getRawX(), y = e.getRawY();
                int[] o = new int[2];
                ((View) getParent()).getLocationOnScreen(o);
                x -= o[0]; y -= o[1];
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    cancelAll();
                    t = VelocityTracker.obtain();
                    downY = y; s0x = getScaleX(); s0y = getScaleY();
                    lx = (x - getTranslationX()) / s0x;
                    ly = (y - getTranslationY()) / s0y;
                }
                MotionEvent m = MotionEvent.obtain(e);
                m.setLocation(x, y); t.addMovement(m); m.recycle();
                if (a == MotionEvent.ACTION_MOVE) {
                    float d = (y - downY) / h();
                    setScaleX(clamp(s0x + d)); setScaleY(clamp(s0y + d));
                    setTranslationX(x - lx * getScaleX());
                    setTranslationY(y - ly * getScaleY());
                    round();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    t.computeCurrentVelocity(1000);
                    float vx = t.getXVelocity(), vy = t.getYVelocity();
                    t.recycle();
                    boolean tap = Math.abs(y - downY) < dp(8);
                    if (!tap && (vy < -dp(300) || (vy < dp(300) && getScaleX() < 0.7f))) close(vx, vy);
                    else expand(vx, vy);
                }
                return true;
            }
        });
    }
}

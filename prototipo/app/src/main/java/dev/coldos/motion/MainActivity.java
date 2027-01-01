package dev.coldos.motion;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

public class MainActivity extends Activity {
    private FrameLayout root;
    private GridLayout grid;
    private TextView window;
    private View source;
    private final GradientDrawable windowBg = new GradientDrawable();
    private SpringAnimation sx, sy, tx, ty;
    private boolean closing;

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.preferredRefreshRate = 120f;
        getWindow().setAttributes(lp);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#07131F"));
        grid = new GridLayout(this);
        grid.setColumnCount(4);
        String[] colors = {"#9BE7FF", "#4CC3F1", "#2A7FD4", "#5B6CE8",
                           "#7FE3CF", "#2BB3B1", "#B9C8FF", "#E8F6FF"};
        for (String c : colors) addIcon(Color.parseColor(c));
        FrameLayout.LayoutParams g = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        g.bottomMargin = (int) dp(96);
        root.addView(grid, g);

        window = new TextView(this);
        window.setText("Desliza hacia arriba para cerrar");
        window.setTextColor(Color.parseColor("#07131F"));
        window.setTextSize(18);
        window.setGravity(Gravity.CENTER);
        window.setBackground(windowBg);
        window.setPivotX(0);
        window.setPivotY(0);
        window.setVisibility(View.INVISIBLE);
        root.addView(window, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        sx = spring(window, DynamicAnimation.SCALE_X);
        sy = spring(window, DynamicAnimation.SCALE_Y);
        tx = spring(window, DynamicAnimation.TRANSLATION_X);
        ty = spring(window, DynamicAnimation.TRANSLATION_Y);
        sx.addUpdateListener((a, value, velocity) -> round());
        sx.addEndListener((a, canceled, value, velocity) -> {
            if (canceled) return;
            window.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            if (closing) {
                window.setVisibility(View.INVISIBLE);
                source.setAlpha(1);
            }
        });
        dragToClose();
    }

    private SpringAnimation spring(View v, DynamicAnimation.ViewProperty p) {
        SpringAnimation a = new SpringAnimation(v, p);
        a.setSpring(new SpringForce());
        return a;
    }

    private void go(SpringAnimation a, float to, float damping, float stiffness, float velocity) {
        a.getSpring().setDampingRatio(damping).setStiffness(stiffness);
        if (!a.isRunning()) a.setStartVelocity(velocity);
        a.animateToFinalPosition(to);
    }

    private void round() {
        float s = Math.max(window.getScaleX(), 0.1f);
        windowBg.setCornerRadius(dp(18) / s + dp(10) * s);
    }

    private void addIcon(int color) {
        View icon = new View(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(18));
        icon.setBackground(bg);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = p.height = (int) dp(64);
        p.setMargins((int) dp(11), (int) dp(14), (int) dp(11), (int) dp(14));
        grid.addView(icon, p);

        SpringAnimation px = spring(icon, DynamicAnimation.SCALE_X);
        SpringAnimation py = spring(icon, DynamicAnimation.SCALE_Y);
        icon.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_MOVE) return true;
            float to = action == MotionEvent.ACTION_DOWN ? 0.94f : 1f;
            go(px, to, 0.90f, 900f, 0);
            go(py, to, 0.90f, 900f, 0);
            if (action == MotionEvent.ACTION_UP && e.getX() >= 0 && e.getX() <= v.getWidth()
                    && e.getY() >= 0 && e.getY() <= v.getHeight()) open(v, color);
            return true;
        });
    }

    private void cancelAll() { sx.cancel(); sy.cancel(); tx.cancel(); ty.cancel(); }

    private void open(View icon, int color) {
        boolean same = window.getVisibility() == View.VISIBLE && source == icon;
        if (!same) {
            cancelAll();
            if (source != null) source.setAlpha(1);
            source = icon;
            window.setTranslationX(grid.getLeft() + icon.getLeft());
            window.setTranslationY(grid.getTop() + icon.getTop());
            window.setScaleX((float) icon.getWidth() / root.getWidth());
            window.setScaleY((float) icon.getHeight() / root.getHeight());
            windowBg.setColor(color);
            round();
            window.setVisibility(View.VISIBLE);
            icon.setAlpha(0);
        }
        expand(0, 0);
    }

    private void expand(float vx, float vy) {
        closing = false;
        go(tx, 0, 0.85f, 380f, vx);
        go(ty, 0, 0.85f, 380f, vy);
        go(sx, 1, 0.85f, 380f, 0);
        go(sy, 1, 0.85f, 380f, 0);
    }

    private void close(float vx, float vy) {
        closing = true;
        go(tx, grid.getLeft() + source.getLeft(), 0.80f, 300f, vx);
        go(ty, grid.getTop() + source.getTop(), 0.80f, 300f, vy);
        go(sx, (float) source.getWidth() / root.getWidth(), 0.80f, 300f, vy / root.getHeight());
        go(sy, (float) source.getHeight() / root.getHeight(), 0.80f, 300f, vy / root.getHeight());
    }

    private static float clamp(float v) { return Math.max(0.2f, Math.min(1f, v)); }

    private void dragToClose() {
        window.setOnTouchListener(new View.OnTouchListener() {
            private VelocityTracker tracker;
            private final int[] origin = new int[2];
            private float downY, localX, localY, startSx, startSy;

            @Override public boolean onTouch(View v, MotionEvent e) {
                root.getLocationOnScreen(origin);
                float x = e.getRawX() - origin[0], y = e.getRawY() - origin[1];
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    cancelAll();
                    tracker = VelocityTracker.obtain();
                    downY = y;
                    startSx = v.getScaleX();
                    startSy = v.getScaleY();
                    localX = (x - v.getTranslationX()) / startSx;
                    localY = (y - v.getTranslationY()) / startSy;
                }
                MotionEvent raw = MotionEvent.obtain(e);
                raw.setLocation(x, y);
                tracker.addMovement(raw);
                raw.recycle();
                if (action == MotionEvent.ACTION_MOVE) {
                    float d = (y - downY) / root.getHeight();
                    v.setScaleX(clamp(startSx + d));
                    v.setScaleY(clamp(startSy + d));
                    v.setTranslationX(x - localX * v.getScaleX());
                    v.setTranslationY(y - localY * v.getScaleY());
                    round();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    tracker.computeCurrentVelocity(1000);
                    float vx = tracker.getXVelocity(), vy = tracker.getYVelocity();
                    tracker.recycle();
                    boolean tap = Math.abs(y - downY) < dp(8);
                    if (!tap && (vy < -dp(300) || (vy < dp(300) && v.getScaleX() < 0.7f))) close(vx, vy);
                    else expand(vx, vy);
                }
                return true;
            }
        });
    }
}

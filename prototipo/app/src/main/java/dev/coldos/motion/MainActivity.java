package dev.coldos.motion;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;
import android.app.Activity;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static class Icon extends View {
        int page, slot, color;
        Icon(Context c) { super(c); }
        @Override public boolean hasOverlappingRendering() { return false; }
    }
    private final ArrayList<Icon> icons = new ArrayList<>();
    private final ArrayList<Integer> recentApps = new ArrayList<>();
    private FrameLayout root, home;
    private TextView dots;
    private AppWindow window;
    private Recents recents;
    private Panel notes, control, panel;
    private Anim scroll;
    private int pages = 1, slop;
    private Icon dragged;

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowManager.LayoutParams wl = getWindow().getAttributes();
        wl.preferredRefreshRate = 120f;
        for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) {
            Display.Mode now = getWindowManager().getDefaultDisplay().getMode();
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getRefreshRate() >= 119) wl.preferredDisplayModeId = m.getModeId();
        }
        getWindow().setAttributes(wl);
        slop = ViewConfiguration.get(this).getScaledTouchSlop();

        root = new FrameLayout(this) {
            @Override public boolean onInterceptTouchEvent(MotionEvent e) { return gesture(e, true); }
            @Override public boolean onTouchEvent(MotionEvent e) { gesture(e, false); return true; }
        };
        root.setBackgroundColor(Color.parseColor("#07131F"));
        home = new FrameLayout(this);
        root.addView(home);
        dots = new TextView(this);
        dots.setTextColor(Color.WHITE);
        dots.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        dl.bottomMargin = (int) dp(56);
        home.addView(dots, dl);
        scroll = new Anim(0.002f, v -> place());

        String[] colors = {"#9BE7FF", "#4CC3F1", "#2A7FD4", "#5B6CE8", "#7FE3CF", "#2BB3B1",
                           "#B9C8FF", "#E8F6FF", "#8FA8FF", "#63D4E8", "#3E63C9", "#C5F2EA"};
        for (int i = 0; i < colors.length; i++) addIcon(Color.parseColor(colors[i]), i);
        for (int i = 0; i < 4; i++) recentApps.add(icons.get(i).color);

        notes = new Panel(this, false, this::blur);
        control = new Panel(this, true, this::blur);
        recents = new Recents(this, recentApps);
        window = new AppWindow(this);
        root.addView(notes); root.addView(control); root.addView(recents); root.addView(window);
        recents.opener = (color, x, y, w, h) -> {
            for (Icon i : icons) if (i.color == color) {
                scroll.set(i.page);
                remember(color);
                window.open(i, color, x, y, w, h);
                return;
            }
        };
        TextView button = new TextView(this);
        button.setText("Recientes");
        button.setTextColor(Color.WHITE);
        button.setPadding((int) dp(22), (int) dp(10), (int) dp(22), (int) dp(10));
        button.setBackground(Anim.box(0x33FFFFFF, dp(24)));
        button.setOnClickListener(v -> recents.open());
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.bottomMargin = (int) dp(96);
        home.addView(button, bp);
        swap = new Anim(0.001f, t -> {
            if (!swapping) return;
            notes.setTranslationX(-t * root.getWidth());
            control.setTranslationX((1 - t) * root.getWidth());
        });
        swap.onEnd(this::finishSwap);
        Island island = new Island(this);
        root.addView(island);
        LinearLayout demos = new LinearLayout(this);
        String[] names = {"Temporizador", "Llamada"};
        for (int i = 0; i < 2; i++) {
            TextView demo = new TextView(this);
            demo.setText(names[i]);
            demo.setTextColor(Color.WHITE);
            demo.setPadding((int) dp(18), (int) dp(10), (int) dp(18), (int) dp(10));
            demo.setBackground(Anim.box(0x22FFFFFF, dp(24)));
            int which = i;
            demo.setOnClickListener(v -> { if (which == 0) island.timer(60); else island.call(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins((int) dp(6), 0, (int) dp(6), 0);
            demos.addView(demo, lp);
        }
        FrameLayout.LayoutParams dp0 = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dp0.bottomMargin = (int) dp(150);
        home.addView(demos, dp0);
        setContentView(root);
        root.post(this::place);
    }

    /** Pantalla completa: los gestos llegan a la app y no al sistema a la primera. */
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private void remember(int color) {
        recentApps.remove(Integer.valueOf(color));
        recentApps.add(0, color);
    }

    private final Object[] effects = new Object[17];
    private int blurLevel;
    private void blur() {
        if (Build.VERSION.SDK_INT < 31 || notes == null || control == null) return;
        int level = Math.round(Math.min(1, Math.max(0, Math.max(notes.p.get(), control.p.get()))) * 16);
        if (level == blurLevel) return;
        blurLevel = level;
        if (level > 0 && effects[level] == null)
            effects[level] = RenderEffect.createBlurEffect(level * dp(2), level * dp(2), Shader.TileMode.CLAMP);
        home.setRenderEffect(level == 0 ? null : (RenderEffect) effects[level]);
    }

    private Anim swap;
    private boolean swapping;
    private void finishSwap() {
        if (!swapping) return;
        int keep = Math.round(swap.get());
        swapping = false;
        (keep == 0 ? control : notes).p.set(0);
        notes.setTranslationX(0);
        control.setTranslationX(0);
    }

    private float slotX(int slot) { return (slot % 4) * root.getWidth() / 4f + (root.getWidth() / 4f - dp(64)) / 2; }
    private float slotY(int slot) { return dp(110) + (slot / 4) * dp(100); }

    private int dotsKey = -1;
    private void place() {
        if (root.getWidth() == 0) return;
        for (Icon i : icons) {
            if (i == dragged) continue;
            float d = i.page - scroll.get();
            i.setTranslationX(slotX(i.slot) + d * root.getWidth() * (1 + (i.slot / 4) * 0.08f));
            i.setTranslationY(slotY(i.slot));
            i.setAlpha(Math.max(0, 1 - Math.abs(d) * 0.5f));
        }
        int key = Math.round(scroll.get()) * 100 + pages;
        if (key == dotsKey) return;
        dotsKey = key;
        StringBuilder s = new StringBuilder();
        for (int p = 0; p < pages; p++) s.append(p == Math.round(scroll.get()) ? "●  " : "○  ");
        dots.setText(s.toString().trim());
    }

    private void addIcon(int color, int slot) {
        Icon icon = new Icon(this);
        icon.color = color;
        icon.slot = slot;
        icon.setBackground(Anim.box(color, dp(18)));
        home.addView(icon, new FrameLayout.LayoutParams((int) dp(64), (int) dp(64)));
        icons.add(icon);
        Anim press = new Anim(0.002f, v -> { icon.setScaleX(v); icon.setScaleY(v); });
        press.set(1);
        float[] down = new float[2];
        float[] last = new float[2];
        int[] edge = {0};
        Runnable flip = new Runnable() {
            public void run() {
                int page = Math.round(scroll.get()) + edge[0];
                if (page == pages && hasOthers(pages - 1)) pages++;
                if (page >= 0 && page < pages) {
                    scroll.to(page, 0.9f, 250, 0);
                    icon.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                icon.postDelayed(this, 700);
            }
        };
        Runnable lift = () -> {
            dragged = icon;
            icon.bringToFront();
            icon.getParent().requestDisallowInterceptTouchEvent(true);
            icon.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            press.to(1.18f, 0.7f, 500, 0);
        };
        icon.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            float x = e.getRawX(), y = e.getRawY();
            if (a == MotionEvent.ACTION_DOWN) {
                down[0] = last[0] = x; down[1] = last[1] = y;
                press.to(0.94f, 0.9f, 900, 0);
                v.postDelayed(lift, 350);
            } else if (a == MotionEvent.ACTION_MOVE) {
                if (dragged == icon) {
                    v.setTranslationX(v.getTranslationX() + x - last[0]);
                    v.setTranslationY(v.getTranslationY() + y - last[1]);
                    float cx = v.getTranslationX() + v.getWidth() / 2f;
                    int side = cx > root.getWidth() - dp(36) ? 1 : cx < dp(36) ? -1 : 0;
                    if (side != edge[0]) {
                        edge[0] = side;
                        v.removeCallbacks(flip);
                        if (side != 0) v.postDelayed(flip, 400);
                    }
                } else if (Math.hypot(x - down[0], y - down[1]) > slop) v.removeCallbacks(lift);
                last[0] = x; last[1] = y;
            } else {
                v.removeCallbacks(lift);
                v.removeCallbacks(flip);
                edge[0] = 0;
                press.to(1, 0.9f, 900, 0);
                if (dragged == icon) drop(icon);
                else if (a == MotionEvent.ACTION_UP && Math.hypot(x - down[0], y - down[1]) <= slop) {
                    remember(color);
                    window.open(icon, color, v.getTranslationX(), v.getTranslationY(), v.getWidth(), v.getHeight());
                }
            }
            return true;
        });
    }

    private boolean hasOthers(int page) {
        for (Icon i : icons) if (i != dragged && i.page == page) return true;
        return false;
    }

    private void drop(Icon icon) {
        int col = (int) ((icon.getTranslationX() + icon.getWidth() / 2f) / (root.getWidth() / 4f));
        int row = Math.round((icon.getTranslationY() - dp(110)) / dp(100));
        int slot = Math.max(0, Math.min(4, row)) * 4 + Math.max(0, Math.min(3, col));
        int page = Math.round(scroll.get());
        for (Icon o : icons) if (o != icon && o.page == page && o.slot == slot) {
            o.page = icon.page;
            o.slot = icon.slot;
        }
        icon.page = page;
        icon.slot = slot;
        scroll.to(page, 0.9f, 300, 0);
        SpringAnimation x = new SpringAnimation(icon, DynamicAnimation.TRANSLATION_X, slotX(slot));
        SpringAnimation y = new SpringAnimation(icon, DynamicAnimation.TRANSLATION_Y, slotY(slot));
        x.getSpring().setDampingRatio(0.75f).setStiffness(450);
        y.getSpring().setDampingRatio(0.75f).setStiffness(450);
        y.addEndListener((an, c, v, vel) -> {
            dragged = null;
            while (pages > 1 && !hasOthers(pages - 1)) pages--;
            scroll.to(Math.min(Math.round(scroll.get()), pages - 1), 0.9f, 300, 0);
            place();
        });
        x.start(); y.start();
    }

    private float x0, y0, start;
    private int mode;
    private VelocityTracker tracker;

    private boolean gesture(MotionEvent e, boolean intercept) {
        if (window.getVisibility() == View.VISIBLE || recents.isOpen() || dragged != null) return false;
        float x = e.getX(), y = e.getY();
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            if (intercept || tracker == null) { x0 = x; y0 = y; mode = 0; tracker = VelocityTracker.obtain(); }
            if (intercept) tracker.addMovement(e);
            return false;
        }
        if (tracker == null) return false;
        tracker.addMovement(e);
        float dx = x - x0, dy = y - y0;
        if (a == MotionEvent.ACTION_MOVE && mode == 0 && Math.hypot(dx, dy) > slop) {
            if (notes.p.get() > 0.5f || control.p.get() > 0.5f) {
                if (swapping && Math.abs(dy) > Math.abs(dx)) finishSwap();
                panel = control.p.get() > 0.5f && !swapping && notes.p.get() < 0.5f ? control : notes;
                if (swapping || Math.abs(dx) > Math.abs(dy)) {
                    if (!swapping && panel.onCard(x0, y0)) mode = 5;
                    else {
                        mode = 6;
                        start = swapping ? swap.get() : panel == control ? 1 : 0;
                        swapping = true;
                        notes.p.set(1);
                        control.p.set(1);
                        swap.set(start);
                    }
                } else {
                    mode = 3;
                    start = panel.p.get();
                }
            } else if (Math.abs(dx) > Math.abs(dy)) {
                mode = 1;
                start = scroll.get();
            } else if (dy > 0) {
                mode = 2;
                panel = x0 < root.getWidth() / 2f ? notes : control;
                start = 0;
            } else mode = 4;
        }
        if (a == MotionEvent.ACTION_MOVE) {
            if (mode == 4 && dy < -dp(60)) recents.open();
            if (mode == 6) {
                float q = start - dx / root.getWidth();
                if (q < 0) q *= 0.25f;
                if (q > 1) q = 1 + (q - 1) * 0.25f;
                swap.set(q);
            }
            if (mode == 1) {
                float s = start - dx / root.getWidth();
                if (s < 0) s *= 0.3f;
                if (s > pages - 1) s = pages - 1 + (s - pages + 1) * 0.3f;
                scroll.set(s);
            }
            if (mode == 2 || mode == 3) {
                float q = Math.max(0, start + dy / dp(300));
                panel.p.set(q > 1 ? 1 + (q - 1) * 0.15f : q);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            tracker.computeCurrentVelocity(1000);
            float vx = tracker.getXVelocity(), vy = tracker.getYVelocity();
            if (mode == 6) {
                int to = vx < -dp(300) ? 1 : vx > dp(300) ? 0 : swap.get() > 0.5f ? 1 : 0;
                swap.to(to, 0.9f, 320, -vx / root.getWidth());
            }
            if (mode == 1) {
                int page = Math.round(scroll.get() - vx / (root.getWidth() * 5f));
                scroll.to(Math.max(0, Math.min(pages - 1, page)), 0.9f, 300, -vx / root.getWidth());
            }
            if (mode == 2 || mode == 3) {
                boolean open = vy > dp(300) || (vy > -dp(300) && panel.p.get() > 0.5f);
                panel.p.to(open ? 1 : 0, 0.85f, 450, vy / dp(300));
            }
            mode = 0;
        }
        return mode != 0 && mode != 5;
    }
}

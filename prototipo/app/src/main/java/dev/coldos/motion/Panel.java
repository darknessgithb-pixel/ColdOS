package dev.coldos.motion;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;

/** Notificaciones o centro de control. */
class Panel extends FrameLayout {
    private static final int OFF = 0x2EFFFFFF, ON = 0xFF2F8CFF;
    final Anim p;
    private final float d = getResources().getDisplayMetrics().density;
    private final FrameLayout box;
    private final int width, cell, gap;

    Panel(Context c, boolean control, Runnable blur) {
        super(c);
        width = getResources().getDisplayMetrics().widthPixels - (int) (32 * d);
        gap = (int) (12 * d);
        cell = (width - 3 * gap) / 4;
        box = new FrameLayout(c);
        LayoutParams bl = new LayoutParams(width, -1, Gravity.CENTER_HORIZONTAL);
        bl.topMargin = (int) (44 * d);
        addView(box, bl);
        header();
        if (control) controls(); else notifications();
        setBackgroundColor(0x66061018);
        setClickable(true);
        setVisibility(INVISIBLE);
        p = new Anim(0.002f, v -> {
            setVisibility(v > 0.002f ? VISIBLE : INVISIBLE);
            setAlpha(Math.max(0, Math.min(1, v * 1.4f)));
            box.setPivotX(control ? width : 0);
            box.setPivotY(0);
            box.setScaleX(0.86f + 0.14f * v);
            box.setScaleY(0.86f + 0.14f * v);
            for (int i = 0; i < box.getChildCount(); i++) {
                View child = box.getChildAt(i);
                int top = ((LayoutParams) child.getLayoutParams()).topMargin;
                child.setTranslationY((v - 1) * (24 * d + top * 0.22f));
            }
            if (v <= 0.002f) restore();
            blur.run();
        });
    }

    private void add(View v, int x, int y, int w, int h) {
        LayoutParams lp = new LayoutParams(w, h);
        lp.leftMargin = x;
        lp.topMargin = y;
        v.setTag(y);
        box.addView(v, lp);
    }

    private TextView text(String s, float size) {
        TextView t = new TextView(getContext());
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private void header() {
        TextClock clock = new TextClock(getContext());
        clock.setFormat12Hour("H:mm");
        clock.setFormat24Hour("H:mm");
        clock.setTextSize(44);
        clock.setTextColor(Color.WHITE);
        add(clock, (int) (4 * d), 0, -2, -2);
        TextClock date = new TextClock(getContext());
        date.setFormat12Hour("EEE d MMM");
        date.setFormat24Hour("EEE d MMM");
        date.setTextColor(0xCCFFFFFF);
        add(date, (int) (6 * d), (int) (60 * d), -2, -2);
    }

    /** Encogerse al pulsar, con muelle. */
    private void squish(View v) {
        Anim s = new Anim(0.002f, k -> { v.setScaleX(k); v.setScaleY(k); });
        s.set(1);
        v.setOnTouchListener((view, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) s.to(0.90f, 0.9f, 900, 0);
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) s.to(1, 0.5f, 500, 0);
            return false;
        });
    }

    private FrameLayout tile(int icon, String label, int x, int y, int w, boolean active) {
        FrameLayout t = new FrameLayout(getContext());
        GradientDrawable bg = Anim.box(active ? ON : OFF, cell / 2f);
        t.setBackground(bg);
        t.setSelected(active);
        int size = (int) (26 * d);
        boolean wide = w > cell;
        LayoutParams il = new LayoutParams(size, size, wide ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        if (wide) il.leftMargin = (int) (22 * d);
        t.addView(new Glyph(getContext(), icon), il);
        if (wide) {
            LayoutParams tl = new LayoutParams(-2, -2, Gravity.CENTER_VERTICAL);
            tl.leftMargin = (int) (60 * d);
            t.addView(text(label, 14), tl);
        }
        t.setContentDescription(label);
        t.setOnClickListener(v -> {
            v.setSelected(!v.isSelected());
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofArgb(bg.getColor().getDefaultColor(), v.isSelected() ? ON : OFF);
            a.addUpdateListener(an -> bg.setColor((int) an.getAnimatedValue()));
            a.setDuration(220).start();
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        });
        squish(t);
        add(t, x, y, w, cell);
        return t;
    }

    private void slider(int icon, int x, int y, float start) {
        int h = cell * 2 + gap;
        FrameLayout s = new FrameLayout(getContext());
        s.setBackground(Anim.box(OFF, cell / 2.6f));
        s.setClipToOutline(true);
        View fill = new View(getContext());
        fill.setBackgroundColor(0xE6DDF1FF);
        s.addView(fill, new LayoutParams(-1, h, Gravity.BOTTOM));
        fill.setTranslationY(h * (1 - start));
        int size = (int) (26 * d);
        LayoutParams il = new LayoutParams(size, size, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        il.bottomMargin = (int) (18 * d);
        Glyph g = new Glyph(getContext(), icon);
        g.setBackground(Anim.box(0x662F8CFF, size));
        s.addView(g, il);
        Anim stretch = new Anim(0.002f, k -> { s.setScaleY(1 + k); s.setScaleX(1 - k * 0.6f); });
        float[] down = new float[2];
        s.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
                down[0] = e.getRawY();
                down[1] = 1 - fill.getTranslationY() / h;
            }
            float level = down[1] + (down[0] - e.getRawY()) / h;
            fill.setTranslationY(h * (1 - Math.max(0, Math.min(1, level))));
            if (a == MotionEvent.ACTION_MOVE) {
                float over = level > 1 ? level - 1 : level < 0 ? -level : 0;
                v.setPivotY(level < 0 ? 0 : h);
                stretch.set(Math.min(0.12f, over * 0.15f));
            }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) stretch.to(0, 0.45f, 500, 0);
            return true;
        });
        add(s, x, y, cell, h);
    }

    private void controls() {
        int top = (int) (96 * d), step = cell + gap, half = cell * 2 + gap;
        tile(0, "Wi-Fi", 0, top, half, true);
        tile(1, "Datos", 0, top + step, half, false);
        TextView media = text("Sin reproducir\n\n◀◀     ▶     ▶▶", 15);
        media.setGravity(Gravity.CENTER);
        media.setBackground(Anim.box(OFF, 30 * d));
        squish(media);
        media.setClickable(true);
        add(media, step * 2, top, half, half);
        slider(8, 0, top + step * 2, 0.65f);
        slider(9, step, top + step * 2, 0.4f);
        String[] names = {"Bluetooth", "Linterna", "No molestar", "Avión", "Rotación", "Batería"};
        for (int i = 0; i < 4; i++)
            tile(i + 2, names[i], step * (2 + i % 2), top + step * (2 + i / 2), cell, i == 0);
        tile(6, names[4], 0, top + step * 4, half, false);
        tile(7, names[5], step * 2, top + step * 4, half, false);
    }

    private void notifications() {
        String[][] items = {{"Mensajes", "¿Quedamos luego?"}, {"Descargas", "app-release.apk completada"},
                            {"Reloj", "Alarma a las 7:00"}, {"Sistema", "Actualización lista"}};
        int[] colors = {0xFF37C871, 0xFF2F8CFF, 0xFFFF9F43, 0xFF8E7BFF};
        int h = (int) (82 * d);
        for (int i = 0; i < items.length; i++) {
            FrameLayout card = new FrameLayout(getContext());
            card.setBackground(Anim.box(0x3DFFFFFF, 28 * d));
            View dot = new View(getContext());
            dot.setBackground(Anim.box(colors[i], 14 * d));
            LayoutParams dl = new LayoutParams((int) (42 * d), (int) (42 * d), Gravity.CENTER_VERTICAL);
            dl.leftMargin = (int) (16 * d);
            card.addView(dot, dl);
            LayoutParams tl = new LayoutParams(-2, -2, Gravity.CENTER_VERTICAL);
            tl.leftMargin = (int) (72 * d);
            card.addView(text(items[i][0] + "\n" + items[i][1], 15), tl);
            swipe(card);
            add(card, 0, (int) (100 * d) + i * (h + (int) (8 * d)), width, h);
        }
    }

    private void swipe(View card) {
        SpringAnimation x = new SpringAnimation(card, DynamicAnimation.TRANSLATION_X, 0);
        x.getSpring().setDampingRatio(0.75f).setStiffness(400);
        x.addEndListener((a, canceled, value, vel) -> {
            if (canceled || Math.abs(value) < width) return;
            card.setVisibility(INVISIBLE);
            int gone = ((LayoutParams) card.getLayoutParams()).topMargin;
            int step = card.getHeight() + (int) (8 * d);
            for (int i = 0; i < box.getChildCount(); i++) {
                View other = box.getChildAt(i);
                LayoutParams lp = (LayoutParams) other.getLayoutParams();
                if (other.getVisibility() != VISIBLE || lp.topMargin <= gone) continue;
                lp.topMargin -= step;
                other.setLayoutParams(lp);
                other.setTranslationY(step);
                new SpringAnimation(other, DynamicAnimation.TRANSLATION_Y, 0).start();
            }
        });
        float[] down = new float[1];
        VelocityTracker[] t = new VelocityTracker[1];
        card.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                x.cancel();
                down[0] = e.getRawX() - v.getTranslationX();
                t[0] = VelocityTracker.obtain();
            }
            MotionEvent raw = MotionEvent.obtain(e);
            raw.setLocation(e.getRawX(), e.getRawY());
            t[0].addMovement(raw);
            raw.recycle();
            if (a == MotionEvent.ACTION_MOVE) v.setTranslationX(e.getRawX() - down[0]);
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                t[0].computeCurrentVelocity(1000);
                float vx = t[0].getXVelocity(), now = v.getTranslationX();
                t[0].recycle();
                boolean out = a == MotionEvent.ACTION_UP && (Math.abs(now) > width * 0.35f || Math.abs(vx) > 900 * d);
                x.setStartVelocity(vx);
                x.animateToFinalPosition(out ? Math.signum(now) * width * 1.3f : 0);
            }
            return true;
        });
    }

    /** Al cerrar, devuelve las notificaciones descartadas para seguir probando. */
    private void restore() {
        for (int i = 0; i < box.getChildCount(); i++) {
            View v = box.getChildAt(i);
            LayoutParams lp = (LayoutParams) v.getLayoutParams();
            if (lp.topMargin != (int) v.getTag() || v.getVisibility() != VISIBLE) {
                lp.topMargin = (int) v.getTag();
                v.setLayoutParams(lp);
                v.setVisibility(VISIBLE);
                v.setTranslationX(0);
            }
        }
    }
}

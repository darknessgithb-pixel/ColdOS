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
    private final java.util.ArrayList<View> cards = new java.util.ArrayList<>();
    private final java.util.ArrayList<Runnable> dismiss = new java.util.ArrayList<>();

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

    private LayoutParams at(int w, int h, int gravity, float l, float t, float r, float b) {
        LayoutParams lp = new LayoutParams(w, h, gravity);
        lp.setMargins((int) (l * d), (int) (t * d), (int) (r * d), (int) (b * d));
        return lp;
    }

    private void tile(int icon, String label, int x, int y, int w, boolean active) {
        boolean wide = w > cell;
        FrameLayout t = new FrameLayout(getContext());
        GradientDrawable bg = Anim.box(!wide && active ? ON : OFF, cell / 2f);
        t.setBackground(bg);
        t.setSelected(active);
        t.setContentDescription(label);
        int size = (int) (26 * d);
        Glyph g = new Glyph(getContext(), icon);
        GradientDrawable color = bg;
        TextView status = null;
        if (wide) {
            FrameLayout badge = new FrameLayout(getContext());
            color = Anim.box(active ? ON : OFF, cell);
            badge.setBackground(color);
            badge.addView(g, new LayoutParams(size, size, Gravity.CENTER));
            int b = cell - (int) (20 * d);
            t.addView(badge, at(b, b, Gravity.CENTER_VERTICAL, 10, 0, 0, 0));
            TextView name = text(label, 14);
            name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            status = text(active ? "Activado" : "Desactivado", 11);
            status.setTextColor(0x99FFFFFF);
            LinearLayout words = new LinearLayout(getContext());
            words.setOrientation(LinearLayout.VERTICAL);
            words.addView(name);
            words.addView(status);
            t.addView(words, at(-2, -2, Gravity.CENTER_VERTICAL, cell / d - 2, 0, 0, 0));
        } else t.addView(g, new LayoutParams(size, size, Gravity.CENTER));
        GradientDrawable target = color;
        TextView state = status;
        Anim pop = new Anim(0.002f, k -> { g.setScaleX(k); g.setScaleY(k); });
        t.setOnClickListener(v -> {
            v.setSelected(!v.isSelected());
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofArgb(
                target.getColor().getDefaultColor(), v.isSelected() ? ON : OFF);
            a.addUpdateListener(an -> target.setColor((int) an.getAnimatedValue()));
            a.setDuration(200).start();
            if (state != null) state.setText(v.isSelected() ? "Activado" : "Desactivado");
            if (icon == 3) try {
                android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager)
                    getContext().getSystemService(Context.CAMERA_SERVICE);
                cm.setTorchMode(cm.getCameraIdList()[0], v.isSelected());
            } catch (Exception e) { v.setSelected(false); }
            pop.set(0.6f);
            pop.to(1, 0.45f, 600, 0);
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        });
        squish(t);
        add(t, x, y, w, cell);
    }

    private void slider(int icon, int x, int y, float start) {
        int h = cell * 2 + gap;
        FrameLayout s = new FrameLayout(getContext());
        s.setBackground(Anim.box(OFF, cell / 2.4f));
        s.setClipToOutline(true);
        View fill = new View(getContext());
        fill.setBackgroundColor(0xF2FFFFFF);
        s.addView(fill, new LayoutParams(-1, h, Gravity.BOTTOM));
        fill.setTranslationY(h * (1 - start));
        int size = (int) (26 * d);
        Glyph g = new Glyph(getContext(), icon);
        s.addView(g, at(size, size, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 0, 0, 18));
        float covered = 34 * d / h;
        g.color(start > covered ? 0xFF1B4F8F : Color.WHITE);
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
            float shown = Math.max(0, Math.min(1, level));
            fill.setTranslationY(h * (1 - shown));
            g.color(shown > covered ? 0xFF1B4F8F : Color.WHITE);
            if (a == MotionEvent.ACTION_MOVE) {
                v.setPivotY(level < 0 ? 0 : h);
                stretch.set(Math.min(0.12f, Math.abs(level - shown) * 0.15f));
            }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) stretch.to(0, 0.45f, 500, 0);
            return true;
        });
        add(s, x, y, cell, h);
    }

    private void media(int x, int y, int side) {
        FrameLayout m = new FrameLayout(getContext());
        m.setBackground(Anim.box(OFF, 34 * d));
        View cover = new View(getContext());
        GradientDrawable art = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF7FE3CF, 0xFF5B6CE8});
        art.setCornerRadius(12 * d);
        cover.setBackground(art);
        m.addView(cover, at((int) (42 * d), (int) (42 * d), Gravity.TOP, 16, 16, 0, 0));
        m.addView(text("Sin reproducir", 13), at(-2, -2, Gravity.TOP, 16, 68, 0, 0));
        int[] kinds = {10, 11, 12};
        int[] sides = {Gravity.LEFT, Gravity.CENTER_HORIZONTAL, Gravity.RIGHT};
        for (int i = 0; i < 3; i++) {
            Glyph g = new Glyph(getContext(), kinds[i]);
            g.setPadding(0, 0, 0, 0);
            if (i == 1) g.setOnClickListener(v -> {
                v.setSelected(!v.isSelected());
                ((Glyph) v).kind(v.isSelected() ? 16 : 11);
            });
            g.setClickable(true);
            squish(g);
            m.addView(g, at((int) (28 * d), (int) (28 * d), Gravity.BOTTOM | sides[i], 20, 0, 20, 16));
        }
        add(m, x, y, side, side);
    }

    private void controls() {
        int top = (int) (96 * d), step = cell + gap, half = cell * 2 + gap;
        int[] actions = {14, 13};
        for (int i = 0; i < 2; i++) {
            Glyph g = new Glyph(getContext(), actions[i]);
            squish(g);
            g.setClickable(true);
            if (i == 1) g.setOnClickListener(v -> getContext().startActivity(
                new android.content.Intent(getContext(), SettingsActivity.class),
                android.app.ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.getWidth(), v.getHeight()).toBundle()));
            add(g, width - (int) ((66 - 40 * i) * d), (int) (24 * d), (int) (24 * d), (int) (24 * d));
        }
        tile(0, "Wi-Fi", 0, top, half, true);
        tile(1, "Datos móviles", 0, top + step, half, false);
        media(step * 2, top, half);
        tile(2, "Bluetooth", 0, top + step * 2, cell, true);
        tile(3, "Linterna", step, top + step * 2, cell, false);
        tile(4, "No molestar", 0, top + step * 3, cell, false);
        tile(5, "Avión", step, top + step * 3, cell, false);
        slider(8, step * 2, top + step * 2, 0.65f);
        slider(9, step * 3, top + step * 2, 0.4f);
        int[] icons = {6, 7, 17, 18};
        String[] names = {"Rotación", "Ahorro de batería", "Ubicación", "Captura"};
        for (int i = 0; i < 4; i++) tile(icons[i], names[i], step * i, top + step * 4, cell, false);
    }

    private void notifications() {
        String[][] items = {{"Mensajes · ahora", "Alex", "¿Quedamos luego?"},
                            {"Descargas · 2 min", "Descarga completada", "app-release.apk"},
                            {"Reloj · 1 h", "Alarma", "Mañana a las 7:00"},
                            {"Sistema · 3 h", "Actualización lista", "Toca para ver los cambios"}};
        int[] colors = {0xFF37C871, 0xFF2F8CFF, 0xFFFF9F43, 0xFF8E7BFF};
        int h = (int) (92 * d), top = (int) (100 * d), step = h + (int) (8 * d);
        for (int i = 0; i < items.length; i++) {
            FrameLayout card = new FrameLayout(getContext());
            card.setBackground(Anim.box(0x3DFFFFFF, 30 * d));
            View dot = new View(getContext());
            dot.setBackground(Anim.box(colors[i], 13 * d));
            card.addView(dot, at((int) (40 * d), (int) (40 * d), Gravity.CENTER_VERTICAL, 16, 0, 0, 0));
            TextView app = text(items[i][0], 11);
            app.setTextColor(0x99FFFFFF);
            card.addView(app, at(-2, -2, Gravity.TOP, 70, 14, 0, 0));
            TextView title = text(items[i][1], 15);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            card.addView(title, at(-2, -2, Gravity.TOP, 70, 32, 0, 0));
            card.addView(text(items[i][2], 13), at(-2, -2, Gravity.TOP, 70, 56, 0, 0));
            swipe(card);
            cards.add(card);
            add(card, 0, top + i * step, width, h);
        }
        TextView clear = text("✕", 20);
        clear.setGravity(Gravity.CENTER);
        clear.setBackground(Anim.box(OFF, 30 * d));
        squish(clear);
        clear.setOnClickListener(v -> {
            for (int i = 0; i < dismiss.size(); i++) v.postDelayed(dismiss.get(i), i * 60L);
        });
        add(clear, (width - (int) (56 * d)) / 2, top + items.length * step + (int) (8 * d), (int) (56 * d), (int) (56 * d));
    }

    /** ¿Empieza el gesto sobre una notificación? */
    boolean onCard(float x, float y) {
        for (View c : cards) {
            float l = box.getLeft() + c.getLeft(), t = box.getTop() + c.getTop();
            if (c.getVisibility() == VISIBLE && x >= l && x <= l + c.getWidth() && y >= t && y <= t + c.getHeight()) return true;
        }
        return false;
    }

    /** Evita un búfer extra en cada fotograma al cambiar la opacidad. */
    @Override public boolean hasOverlappingRendering() { return false; }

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
        dismiss.add(() -> { if (card.getVisibility() == VISIBLE) x.animateToFinalPosition(width * 1.3f); });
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

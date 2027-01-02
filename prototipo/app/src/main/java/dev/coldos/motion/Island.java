package dev.coldos.motion;

import android.content.*;
import android.graphics.*;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

/** Isla al estilo Fluid Cloud: cápsula, tarjeta, burbuja y gestos. */
class Island extends FrameLayout {
    private static final int MUSIC = 31, CALL = 32, TIMER = 23, TORCH = 3, CHARGE = 7, RINGER = 24;
    private static class Act {
        int kind, tint;
        String title, value;
        long until;
    }

    private final ArrayList<Act> acts = new ArrayList<>();
    private final float d = getResources().getDisplayMetrics().density;
    private final int fullW = getResources().getDisplayMetrics().widthPixels - (int) (24 * d);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Anim w, h, split, show, shift, press, glow;
    private final AudioManager audio;
    private final CameraManager camera;
    private final FrameLayout compact;
    private final LinearLayout full, buttons;
    private final Glyph icon, badge, mini;
    private final TextView value, title, big;
    private boolean expanded, wasPlaying, longFired;
    private float x0, y0, bubbleX;
    private int built;
    private String torchId;

    Island(Context c) {
        super(c);
        setWillNotDraw(false);
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        camera = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);

        compact = new FrameLayout(c);
        icon = new Glyph(c, MUSIC);
        compact.addView(icon, lp(20, 20, Gravity.CENTER_VERTICAL, 12, 0, 0));
        value = label(13);
        compact.addView(value, lp(-2, -2, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 14));
        addView(compact, lp(200, 36, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 8, 0));

        full = new LinearLayout(c);
        full.setOrientation(LinearLayout.VERTICAL);
        full.setPadding((int) (22 * d), (int) (18 * d), (int) (22 * d), 0);
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        badge = new Glyph(c, MUSIC);
        head.addView(badge, new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d)));
        title = label(14);
        title.setPadding((int) (12 * d), 0, 0, 0);
        head.addView(title);
        full.addView(head);
        big = label(28);
        big.setPadding(0, (int) (6 * d), 0, (int) (8 * d));
        full.addView(big);
        buttons = new LinearLayout(c);
        buttons.setGravity(Gravity.CENTER);
        full.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
        addView(full, new LayoutParams(fullW, (int) (168 * d), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        full.setTranslationY(8 * d);
        full.setVisibility(INVISIBLE);
        mini = new Glyph(c, MUSIC);
        addView(mini, new LayoutParams((int) (18 * d), (int) (18 * d)));

        w = new Anim(0.5f, v -> frame());
        h = new Anim(0.5f, v -> frame());
        split = new Anim(0.002f, v -> frame());
        show = new Anim(0.002f, v -> frame());
        shift = new Anim(0.5f, v -> frame());
        press = new Anim(0.002f, v -> frame());
        glow = new Anim(0.002f, v -> frame());
        w.set(28 * d);
        h.set(28 * d);
        press.set(1);
    }

    private LayoutParams lp(int width, int height, int gravity, int left, int top, int right) {
        LayoutParams p = new LayoutParams(width < 0 ? width : (int) (width * d), height < 0 ? height : (int) (height * d), gravity);
        p.setMargins((int) (left * d), (int) (top * d), (int) (right * d), 0);
        return p;
    }
    private TextView label(float size) {
        TextView t = new TextView(getContext());
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    // ---------- actividades ----------
    private Act find(int kind) {
        for (Act a : acts) if (a.kind == kind) return a;
        return null;
    }
    private Act add(int kind, int tint, String name, String text, long millis) {
        remove(kind);
        Act a = new Act();
        a.kind = kind;
        a.tint = tint;
        a.title = name;
        a.value = text;
        a.until = millis == 0 ? 0 : SystemClock.elapsedRealtime() + millis;
        acts.add(0, a);
        update();
        return a;
    }
    private void remove(int kind) {
        Act a = find(kind);
        if (a != null) { acts.remove(a); update(); }
    }
    void timer(int seconds) { add(TIMER, 0xFFFF9F0A, "Temporizador", "", seconds * 1000L); refresh(); }
    void call() { add(CALL, 0xFF34C759, "Llamada de prueba", "Alex", 0); }

    private void update() {
        if (acts.isEmpty()) expanded = false;
        boolean any = !acts.isEmpty();
        w.to(!any ? 28 * d : expanded ? fullW : 200 * d, expanded ? 0.74f : 0.82f, 360, 0);
        h.to(!any ? 28 * d : expanded ? 168 * d : 36 * d, expanded ? 0.76f : 0.85f, 400, 0);
        split.to(acts.size() > 1 && !expanded ? 1 : 0, 0.65f, 220, 0);
        show.to(any ? 1 : 0, 0.9f, 400, 0);
        content();
    }

    private void content() {
        if (acts.isEmpty()) return;
        Act a = acts.get(0);
        icon.kind(a.kind);
        icon.color(a.tint);
        badge.kind(a.kind);
        badge.color(a.tint);
        value.setText(a.value);
        value.setTextColor(a.tint);
        title.setText(a.title);
        big.setText(a.value);
        if (acts.size() > 1) {
            mini.kind(acts.get(1).kind);
            mini.color(acts.get(1).tint);
        }
        if (built == a.kind) return;
        built = a.kind;
        buttons.removeAllViews();
        if (a.kind == MUSIC) {
            button("◀◀", 0x33FFFFFF, () -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
            button("▶  ❚❚", 0x33FFFFFF, () -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
            button("▶▶", 0x33FFFFFF, () -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        } else if (a.kind == TIMER) {
            button("+1 min", 0x33FFFFFF, () -> { Act t = find(TIMER); if (t != null) { t.until += 60000; t.title = "Temporizador"; refresh(); } });
            button("Parar", 0xFFFF453A, () -> remove(TIMER));
        } else if (a.kind == CALL) {
            button("Colgar", 0xFFFF453A, () -> remove(CALL));
            button("Aceptar", 0xFF34C759, () -> { Act t = find(CALL); if (t != null) { t.title = "En llamada"; content(); } });
        } else if (a.kind == TORCH) {
            button("Apagar", 0x33FFFFFF, () -> {
                try { camera.setTorchMode(torchId, false); } catch (Exception e) { remove(TORCH); }
            });
        }
    }

    private void button(String text, int color, Runnable tap) {
        TextView b = label(15);
        b.setText(text);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Anim.box(color, 22 * d));
        b.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); tap.run(); });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, (int) (44 * d), 1);
        p.setMargins((int) (5 * d), 0, (int) (5 * d), 0);
        buttons.addView(b, p);
    }

    private void media(int code) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    // ---------- datos reales del móvil ----------
    private void refresh() {
        long now = SystemClock.elapsedRealtime();
        boolean playing = audio.isMusicActive();
        if (playing && !wasPlaying && find(MUSIC) == null) add(MUSIC, 0xFF2FD3C4, "Sonando en tu móvil", "♪", 0);
        wasPlaying = playing;
        Act music = find(MUSIC);
        if (music != null) {
            music.value = playing ? "♪ ♫" : "❚❚";
            music.title = playing ? "Sonando en tu móvil" : "En pausa";
        }
        Act timer = find(TIMER);
        if (timer != null && !timer.title.equals("¡Tiempo!")) {
            long left = Math.max(0, (timer.until - now + 999) / 1000);
            timer.value = String.format("%d:%02d", left / 60, left % 60);
            if (left == 0) {
                timer.title = "¡Tiempo!";
                timer.until = now + 5000;
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                acts.remove(timer);
                acts.add(0, timer);
                expanded = true;
                update();
            }
        }
        for (Act a : new ArrayList<>(acts))
            if (a.until != 0 && now >= a.until && (a.kind != TIMER || a.title.equals("¡Tiempo!"))) remove(a.kind);
        content();
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); postDelayed(this, 500); }
    };
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_POWER_CONNECTED.equals(i.getAction())) {
                BatteryManager b = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
                add(CHARGE, 0xFF34C759, "Cargando", b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " %", 3500);
            } else if (!isInitialStickyBroadcast()) {
                int mode = audio.getRingerMode();
                add(RINGER, 0xFFFF375F, "Modo de sonido",
                    mode == AudioManager.RINGER_MODE_SILENT ? "Silencio" : mode == AudioManager.RINGER_MODE_VIBRATE ? "Vibración" : "Sonido", 2500);
            }
        }
    };
    private final CameraManager.TorchCallback torch = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean on) {
            if (on) {
                torchId = id;
                add(TORCH, 0xFFFFD60A, "Linterna encendida", "On", 0);
            } else if (id.equals(torchId)) remove(TORCH);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter f = new IntentFilter(Intent.ACTION_POWER_CONNECTED);
        f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        getContext().registerReceiver(receiver, f);
        camera.registerTorchCallback(torch, getHandler());
        post(tick);
    }
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        getContext().unregisterReceiver(receiver);
        camera.unregisterTorchCallback(torch);
        super.onDetachedFromWindow();
    }

    // ---------- dibujo ----------
    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    private void frame() {
        if (glow == null) return;
        float k = clamp((h.get() - 36 * d) / (132 * d));
        float visible = clamp(show.get()), s = split.get();
        float cw = w.get() * press.get(), ch = h.get() * press.get();
        float cx = fullW / 2f + 12 * d + shift.get() - s * 22 * d, top = 8 * d, r = 18 * d;
        rect.set(cx - cw / 2, top, cx + cw / 2, top + ch);
        bubbleX = rect.right - r + s * (2 * r + 8 * d);

        compact.setTranslationX(shift.get() - s * 22 * d);
        compact.setScaleX(Math.min(1, cw / (200 * d)));
        compact.setAlpha(visible * clamp(1 - k * 3));
        float alpha = clamp((k - 0.5f) * 2);
        full.setVisibility(alpha > 0 ? VISIBLE : INVISIBLE);
        full.setAlpha(alpha);
        full.setPivotX(fullW / 2f);
        full.setPivotY(0);
        full.setScaleX(Math.min(1.04f, cw / fullW));
        full.setScaleY(Math.min(1.04f, cw / fullW));
        full.setTranslationX(shift.get());
        mini.setTranslationX(bubbleX - 9 * d);
        mini.setTranslationY(top + r - 9 * d);
        mini.setAlpha(clamp((s - 0.5f) * 2));
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        int a = (int) (255 * clamp(show.get()));
        if (a == 0) return;
        float s = split.get(), top = rect.top, r = 18 * d, radius = Math.min(rect.height() / 2, 40 * d);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(a, 4, 5, 8));
        c.drawRoundRect(rect, radius, radius, paint);
        if (s > 0.02f) {
            c.drawCircle(bubbleX, top + r, r, paint);
            float pinch = clamp(1 - s / 0.9f);
            if (pinch > 0) {
                Path neck = new Path();
                float mid = (rect.right + bubbleX - r) / 2;
                neck.moveTo(rect.right - r, top);
                neck.quadTo(mid, top + r * (1 - pinch), bubbleX, top);
                neck.lineTo(bubbleX, top + 2 * r);
                neck.quadTo(mid, top + r * (1 + pinch), rect.right - r, top + 2 * r);
                neck.close();
                c.drawPath(neck, paint);
            }
        }
        float light = clamp(glow.get());
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth((1 + light * 4) * d);
        paint.setColor(Color.argb((int) ((40 + light * 50) * clamp(show.get())), 160, 220, 255));
        c.drawRoundRect(rect, radius, radius, paint);
    }

    // ---------- gestos ----------
    private boolean hitBubble(float x, float y) {
        return split.get() > 0.5f && Math.hypot(x - bubbleX, y - rect.top - 18 * d) < 26 * d;
    }
    private boolean hit(float x, float y) {
        return !acts.isEmpty() && (hitBubble(x, y)
            || x > rect.left - 8 * d && x < rect.right + 8 * d && y < rect.bottom + 10 * d);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && hit(e.getX(), e.getY()))
            getParent().requestDisallowInterceptTouchEvent(true);
        return false;
    }

    private final Runnable hold = () -> {
        longFired = true;
        expanded = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        update();
    };

    private void rotate() {
        if (acts.size() > 1) acts.add(acts.remove(0));
        w.set(w.get() * 0.8f);
        update();
    }
    private void dismiss() {
        if (!acts.isEmpty()) acts.remove(0);
        expanded = false;
        update();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY(), dx = x - x0, dy = y - y0;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            if (!hit(x, y)) {
                if (expanded) { expanded = false; update(); }
                return false;
            }
            x0 = x;
            y0 = y;
            longFired = false;
            press.to(0.94f, 0.9f, 900, 0);
            glow.to(1, 1, 600, 0);
            postDelayed(hold, 330);
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (Math.hypot(dx, dy) > 8 * d) {
                removeCallbacks(hold);
                if (Math.abs(dx) > Math.abs(dy)) shift.set(dx * 0.45f);
                else h.set((expanded ? 168 : 36) * d + Math.max(-14 * d, Math.min(44 * d, dy * 0.35f)));
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(hold);
            press.to(1, 0.5f, 500, 0);
            glow.to(0, 1, 120, 0);
            shift.to(0, 0.6f, 350, 0);
            if (a == MotionEvent.ACTION_UP && !longFired) {
                if (Math.abs(dx) > 45 * d && Math.abs(dx) > Math.abs(dy)) {
                    if (acts.size() > 1) rotate();
                    else dismiss();
                } else if (dy > 24 * d) expanded = true;
                else if (dy < -20 * d) {
                    if (expanded) expanded = false;
                    else dismiss();
                } else if (Math.hypot(dx, dy) < 10 * d) {
                    if (hitBubble(x, y)) rotate();
                    else expanded = !expanded;
                }
            }
            update();
        }
        return true;
    }
}

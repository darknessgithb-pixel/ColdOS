package dev.coldos.motion;

import android.content.*;
import android.graphics.*;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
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
        long until, total;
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
        compact.addView(icon, lp(22, 22, Gravity.CENTER_VERTICAL, 11, 0, 0));
        value = label(15);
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

        swap = new Anim(0.002f, v -> frame());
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
        pop(1);
        update();
        return a;
    }
    private void remove(int kind) {
        Act a = find(kind);
        if (a != null) { acts.remove(a); update(); }
    }
    void timer(int seconds) { add(TIMER, 0xFFFF9F0A, "Temporizador", "", seconds * 1000L).total = seconds * 1000L; refresh(); }
    void call() { add(CALL, 0xFF34C759, "Llamada de prueba", "Alex", 0); }

    private void update() {
        if (acts.isEmpty()) expanded = false;
        boolean any = !acts.isEmpty();
        // Al abrir manda el ancho; al cerrar, la altura.
        w.to(!any ? 24 * d : expanded ? fullW : 200 * d, expanded ? 0.68f : 0.76f, expanded ? 420 : 300, 0);
        h.to(!any ? 24 * d : expanded ? 168 * d : 36 * d, expanded ? 0.74f : 0.82f, expanded ? 280 : 460, 0);
        split.to(acts.size() > 1 && !expanded ? 1 : 0, 0.62f, 170, 0);
        show.to(any ? 1 : 0, 1, any ? 700 : 220, 0);
        content();
    }

    private void pop(int direction) {
        swap.set(direction);
        swap.to(0, 0.72f, 260, 0);
    }

    private void content() {
        if (acts.isEmpty()) return;
        Act a = acts.get(0);
        icon.kind(a.kind);
        icon.color(a.tint);
        badge.kind(a.kind);
        badge.color(a.tint);
        value.setText(a.kind == MUSIC ? "" : a.value);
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
        Anim squish = new Anim(0.002f, k -> { b.setScaleX(k); b.setScaleY(k); });
        squish.set(1);
        b.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) squish.to(0.86f, 0.9f, 1200, 0);
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) squish.to(1, 0.4f, 500, 0);
            return false;
        });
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

    private final Anim swap;
    private final Path shape = new Path();
    private final Paint shine = new Paint(), live = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix move = new Matrix();
    private final Object[] blurs = new Object[9];
    private RadialGradient spot;
    private final Rect clip = new Rect();
    private final Paint ghostPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap ghost;
    private int ghostDir;

    /** Desenfoque mientras el contenido entra o sale. */
    private void blur(View v, float amount) {
        if (Build.VERSION.SDK_INT < 31) return;
        int level = Math.round(clamp(amount) * 8);
        if (level > 0 && blurs[level] == null)
            blurs[level] = RenderEffect.createBlurEffect(level * 2 * d, level * 2 * d, Shader.TileMode.DECAL);
        v.setRenderEffect(level == 0 ? null : (RenderEffect) blurs[level]);
    }

    private void frame() {
        if (swap == null || glow == null) return;
        float k = clamp((h.get() - 36 * d) / (132 * d)), visible = clamp(show.get());
        float sp = split.get(), pull = shift.get(), out = swap.get(), gone = clamp(Math.abs(out));
        // Gelatina: al estirar de lado se alarga y se aplasta.
        float cw = w.get() * press.get() + Math.abs(pull) * 0.35f;
        float ch = h.get() * press.get() - Math.abs(pull) * 0.06f;
        float cx = fullW / 2f + 12 * d + pull - sp * 23 * d, top = 8 * d, r = 18 * d;
        rect.set(cx - cw / 2, top, cx + cw / 2, top + ch);
        bubbleX = rect.right - r + sp * (2 * r + 10 * d);

        float small = Math.max(0.5f, Math.min(1.15f, w.get() * press.get() / (200 * d)));
        compact.setTranslationX(pull - sp * 23 * d + out * 60 * d);
        compact.setScaleX(small);
        compact.setScaleY(small);
        compact.setAlpha(visible * clamp(1 - k * 1.7f) * (1 - gone * 0.6f));
        blur(compact, Math.max(k * 1.2f, gone * 0.5f));

        float alpha = clamp(k * 2.2f - 0.1f);
        full.setVisibility(alpha > 0 ? VISIBLE : INVISIBLE);
        full.setAlpha(alpha * (1 - gone * 0.8f));
        full.setPivotX(fullW / 2f);
        full.setPivotY(0);
        float big = Math.max(0.6f, Math.min(1.03f, cw / fullW));
        full.setScaleX(big);
        full.setScaleY(big);
        float slide = pull + out * fullW * 0.6f;
        full.setTranslationX(slide);
        blur(full, Math.max((1 - k) * 0.5f, gone * 0.4f));
        // El contenido nunca se sale de la tarjeta.
        float half = fullW / 2f, edge = 12 * d + slide + half;
        clip.set((int) ((rect.left - edge) / big + half), 0, (int) ((rect.right - edge) / big + half),
            (int) ((rect.bottom - 8 * d) / big));
        full.setClipBounds(clip);
        for (int i = 0; i < full.getChildCount(); i++) {
            View child = full.getChildAt(i);
            child.setTranslationY((1 - k) * (10 + 8 * i) * d);
            child.setAlpha(clamp(k * 2.4f - 0.2f - i * 0.1f));
        }
        mini.setTranslationX(bubbleX - 9 * d);
        mini.setTranslationY(top + r - 9 * d);
        mini.setAlpha(clamp((sp - 0.6f) * 2.5f));
        mini.setScaleX(clamp(sp));
        mini.setScaleY(clamp(sp));
        invalidate();
    }

    /** Puente líquido entre la cápsula y la burbuja. */
    private void neck(float ax, float bx, float cy, float r) {
        float dist = bx - ax;
        if (dist >= 2 * r + 8 * d) return;
        float hl = r * 1.5f * clamp((dist - 1.5f * r) / (0.9f * r));
        float cos = 0.65f * r, sin = 0.76f * r, tx = 0.76f * hl, ty = 0.65f * hl;
        shape.moveTo(ax + cos, cy - sin);
        shape.cubicTo(ax + cos + tx, cy - sin + ty, bx - cos - tx, cy - sin + ty, bx - cos, cy - sin);
        shape.lineTo(bx - cos, cy + sin);
        shape.cubicTo(bx - cos - tx, cy + sin - ty, ax + cos + tx, cy + sin - ty, ax + cos, cy + sin);
        shape.close();
    }

    @Override protected void onDraw(Canvas c) {
        float visible = clamp(show.get());
        if (visible == 0) return;
        float r = 18 * d, cy = rect.top + r, radius = Math.min(rect.height() / 2, 42 * d);
        shape.reset();
        shape.addRoundRect(rect, radius, radius, Path.Direction.CW);
        if (split.get() > 0.02f) {
            shape.addCircle(bubbleX, cy, r, Path.Direction.CW);
            neck(rect.right - r, bubbleX, cy, r);
        }
        int fill = Color.argb((int) (255 * visible), 4, 5, 8);
        float light = clamp(glow.get());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        paint.setShadowLayer(16 * d, 0, 7 * d, Color.argb((int) (130 * visible), 0, 0, 0));
        c.drawPath(shape, paint);
        paint.clearShadowLayer();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth((2 + light * 3) * d);
        paint.setColor(Color.argb((int) ((55 + light * 70) * visible), 150, 215, 255));
        c.drawPath(shape, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        c.drawPath(shape, paint);
        if (light > 0.01f) {
            if (spot == null) {
                spot = new RadialGradient(0, 0, 90 * d, 0x559BE7FF, 0x009BE7FF, Shader.TileMode.CLAMP);
                shine.setShader(spot);
            }
            move.setTranslate(touchX, touchY);
            spot.setLocalMatrix(move);
            shine.setAlpha((int) (255 * light));
            c.save();
            c.clipPath(shape);
            c.drawPaint(shine);
            c.restore();
        }
        if (ghost != null) {
            float out = swap.get();
            if (Math.abs(out) < 0.03f) ghost = null;
            else {
                ghostPaint.setAlpha((int) (255 * clamp(Math.abs(out))));
                c.save();
                c.clipPath(shape);
                c.drawBitmap(ghost, 12 * d + shift.get() + (out - ghostDir) * fullW * 0.6f, 8 * d, ghostPaint);
                c.restore();
            }
        }
        live(c);
    }

    /** Ecualizador de la música y anillo del temporizador. */
    private void live(Canvas c) {
        float alpha = compact.getAlpha();
        if (acts.isEmpty() || alpha < 0.02f) return;
        Act a = acts.get(0);
        live.setColor(a.tint);
        live.setAlpha((int) (255 * alpha));
        live.setStrokeCap(Paint.Cap.ROUND);
        float scale = compact.getScaleX(), mid = fullW / 2f + 12 * d + compact.getTranslationX();
        float y = 8 * d + 18 * d, now = (SystemClock.uptimeMillis() % 100000) / 1000f;
        if (a.kind == MUSIC) {
            live.setStrokeWidth(3 * d);
            for (int i = 0; i < 4; i++) {
                float x = mid + (62 + i * 6) * d * scale;
                float len = wasPlaying ? (2 + 5.5f * Math.abs((float) Math.sin(now * (4.3f + i * 1.3f) + i))) * d : 2 * d;
                c.drawLine(x, y - len, x, y + len, live);
            }
            if (wasPlaying) postInvalidateOnAnimation();
        } else if (a.kind == TIMER && a.total > 0) {
            float left = clamp((a.until - SystemClock.elapsedRealtime()) / (float) a.total);
            float x = mid - 78 * d * scale, size = 13.5f * d;
            live.setStyle(Paint.Style.STROKE);
            live.setStrokeWidth(2.5f * d);
            c.drawArc(x - size, y - size, x + size, y + size, -90, 360 * left, false, live);
            live.setStyle(Paint.Style.FILL);
            postInvalidateOnAnimation();
        }
    }

    // ---------- gestos ----------
    private float touchX, touchY, startOpen;
    private int mode;
    private VelocityTracker tracker;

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

    private void rotate(int direction) {
        if (expanded && full.getWidth() > 0) {
            ghost = Bitmap.createBitmap(full.getWidth(), full.getHeight(), Bitmap.Config.ARGB_8888);
            full.draw(new Canvas(ghost));
            ghostDir = direction;
        }
        if (acts.size() > 1) acts.add(acts.remove(0));
        pop(direction);
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        update();
    }
    private void dismiss() {
        if (!acts.isEmpty()) acts.remove(0);
        expanded = false;
        if (!acts.isEmpty()) pop(1);
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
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
            x0 = touchX = x;
            y0 = touchY = y;
            mode = 0;
            longFired = false;
            startOpen = clamp((h.get() - 36 * d) / (132 * d));
            tracker = VelocityTracker.obtain();
            tracker.addMovement(e);
            press.to(0.93f, 0.9f, 900, 0);
            glow.to(1, 1, 600, 0);
            postDelayed(hold, 320);
            return true;
        }
        if (tracker == null) return true;
        tracker.addMovement(e);
        touchX = x;
        touchY = y;
        if (a == MotionEvent.ACTION_MOVE) {
            if (mode == 0 && Math.hypot(dx, dy) > 8 * d) {
                removeCallbacks(hold);
                mode = Math.abs(dx) > Math.abs(dy) ? 1 : 2;
            }
            if (mode == 1) shift.set(dx / (1 + Math.abs(dx) / (150 * d)));
            if (mode == 2) {
                // La forma sigue al dedo punto por punto.
                float p = startOpen + dy / (130 * d);
                if (p < 0) p *= 0.2f;
                if (p > 1) p = 1 + (p - 1) * 0.15f;
                w.set(200 * d + (fullW - 200 * d) * Math.max(p, -0.1f));
                h.set(36 * d + 132 * d * p);
            }
            invalidate();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(hold);
            tracker.computeCurrentVelocity(1000);
            float vx = tracker.getXVelocity(), vy = tracker.getYVelocity();
            tracker.recycle();
            tracker = null;
            press.to(1, 0.45f, 450, 0);
            glow.to(0, 1, 90, 0);
            if (mode == 1) {
                if (a == MotionEvent.ACTION_UP && (Math.abs(dx) > 45 * d || Math.abs(vx) > 700 * d)) {
                    if (acts.size() > 1) rotate(dx > 0 ? -1 : 1);
                    else dismiss();
                }
                shift.to(0, 0.48f, 320, vx * 0.35f);
            } else if (mode == 2) {
                float p = startOpen + dy / (130 * d);
                boolean openIt = vy > 500 * d || vy > -500 * d && p > 0.45f;
                if (!openIt && startOpen < 0.1f && dy < -18 * d) dismiss();
                else {
                    expanded = openIt;
                    w.to(openIt ? fullW : 200 * d, 0.7f, 360, vy * (fullW - 200 * d) / (130 * d));
                    h.to(openIt ? 168 * d : 36 * d, 0.74f, 300, vy);
                }
            } else if (a == MotionEvent.ACTION_UP && !longFired) {
                if (hitBubble(x, y)) rotate(1);
                else expanded = !expanded;
            }
            update();
        }
        return true;
    }
}

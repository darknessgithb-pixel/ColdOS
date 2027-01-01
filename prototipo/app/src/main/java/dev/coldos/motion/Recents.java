package dev.coldos.motion;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;
import java.util.ArrayList;

/** Apps recientes apiladas, la más nueva delante. */
class Recents extends FrameLayout {
    interface Opener { void open(int color, float x, float y, float w, float h); }
    private final ArrayList<View> cards = new ArrayList<>();
    private final ArrayList<Integer> apps;
    private final Anim show, focus;
    private View lifted;
    private boolean closing;
    private float lift;
    Opener opener;

    Recents(Context c, ArrayList<Integer> apps) {
        super(c);
        this.apps = apps;
        setVisibility(INVISIBLE);
        setBackgroundColor(0x9907131F);
        show = new Anim(0.002f, v -> layoutCards());
        focus = new Anim(0.002f, v -> layoutCards());
    }
    @Override public boolean hasOverlappingRendering() { return false; }
    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    boolean isOpen() { return getVisibility() == VISIBLE; }

    void open() {
        removeAllViews(); cards.clear();
        for (int color : apps) {
            View card = new View(getContext());
            card.setBackground(Anim.box(color, dp(28)));
            card.setElevation(dp(12));
            cards.add(card);
        }
        for (int i = cards.size() - 1; i >= 0; i--) {
            LayoutParams lp = new LayoutParams((int) (getWidth() * 0.68f), (int) (getHeight() * 0.62f), Gravity.CENTER);
            addView(cards.get(i), lp);
            cards.get(i).setElevation(dp(30 - i));
        }
        closing = false;
        TextView clear = new TextView(getContext());
        clear.setText(cards.isEmpty() ? "No hay apps recientes" : "✕  Cerrar todo");
        clear.setTextColor(0xFFFFFFFF);
        clear.setPadding((int) dp(24), (int) dp(14), (int) dp(24), (int) dp(14));
        clear.setBackground(Anim.box(0x40FFFFFF, dp(28)));
        clear.setElevation(dp(40));
        LayoutParams bottom = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bottom.bottomMargin = (int) dp(56);
        addView(clear, bottom);
        if (!cards.isEmpty()) clear.setOnClickListener(v -> closeAll());
        focus.set(0); show.set(0);
        setVisibility(VISIBLE);
        show.to(1, 0.82f, 320, 0);
    }
    private void closeAll() {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        apps.clear();
        for (int i = 0; i < cards.size(); i++)
            cards.get(i).animate().translationY(-getHeight()).alpha(0).setStartDelay(i * 35L).setDuration(220);
        postDelayed(() -> { cards.clear(); close(); }, 220 + Math.min(cards.size(), 6) * 35L);
    }

    private void close() { closing = true; show.to(0, 1f, 500, 0); }

    private void layoutCards() {
        float s = show.get();
        if (closing && s <= 0.01f) { setVisibility(INVISIBLE); return; }
        setAlpha(Math.min(1, s));
        for (int i = 0; i < cards.size(); i++) {
            View card = cards.get(i);
            float p = i - focus.get();
            float scale = p >= 0 ? Math.max(0.6f, 1 - p * 0.07f) : 1;
            float x = p >= 0 ? -p * dp(46) : -p * getWidth() * 0.8f;
            card.setTranslationX(x * s);
            card.setTranslationY(card == lifted ? lift : 0);
            card.setScaleX(scale * (1.3f - 0.3f * s));
            card.setScaleY(scale * (1.3f - 0.3f * s));
            card.setAlpha(Math.max(0, Math.min(1, 4 - p)));
        }
    }

    private float x0, y0, f0;
    private int mode;
    private VelocityTracker t;
    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int a = e.getActionMasked();
        int front = Math.max(0, Math.min(cards.size() - 1, Math.round(focus.get())));
        if (a == MotionEvent.ACTION_DOWN) {
            x0 = x; y0 = y; f0 = focus.get(); mode = 0;
            t = VelocityTracker.obtain();
        }
        t.addMovement(e);
        if (a == MotionEvent.ACTION_MOVE) {
            if (mode == 0 && Math.hypot(x - x0, y - y0) > dp(8)) mode = Math.abs(x - x0) > Math.abs(y - y0) ? 1 : 2;
            if (mode == 1) focus.set(f0 + (x - x0) / (getWidth() * 0.6f));
            if (mode == 2 && !cards.isEmpty()) { lifted = cards.get(front); lift = Math.min(0, y - y0); layoutCards(); }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            t.computeCurrentVelocity(1000);
            float vx = t.getXVelocity(), vy = t.getYVelocity();
            t.recycle();
            if (mode == 1) {
                float end = Math.round(focus.get() + vx / (getWidth() * 4f));
                focus.to(Math.max(0, Math.min(cards.size() - 1, end)), 0.85f, 350, vx / (getWidth() * 0.6f));
            } else if (mode == 2 && lifted != null) {
                if (lift < -dp(140) || vy < -dp(900)) {
                    int i = cards.indexOf(lifted);
                    apps.remove(i);
                    View gone = cards.remove(i);
                    gone.animate().translationY(-getHeight()).alpha(0).setDuration(220).withEndAction(() -> removeView(gone));
                    lifted = null;
                    focus.to(Math.max(0, Math.min(cards.size() - 1, i)), 0.85f, 350, 0);
                    layoutCards();
                    if (cards.isEmpty()) close();
                } else {
                    Anim back = new Anim(0.5f, v -> { lift = v; layoutCards(); });
                    back.set(lift);
                    back.to(0, 0.8f, 400, vy);
                }
            } else if (mode == 0 && a == MotionEvent.ACTION_UP) {
                View c = cards.isEmpty() ? null : cards.get(front);
                if (c != null && Math.abs(x - getWidth() / 2f) < c.getWidth() / 2f && Math.abs(y - getHeight() / 2f) < c.getHeight() / 2f) {
                    opener.open(apps.get(front), c.getLeft(), c.getTop(), c.getWidth(), c.getHeight());
                    setVisibility(INVISIBLE);
                } else close();
            }
        }
        return true;
    }
}

package dev.coldos.motion;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;
import java.util.function.Consumer;

/** Un número animado con muelle. */
class Anim {
    private final FloatValueHolder h = new FloatValueHolder();
    private final SpringAnimation a = new SpringAnimation(h);
    private final Consumer<Float> f;
    Anim(float precision, Consumer<Float> f) {
        this.f = f;
        a.setSpring(new SpringForce());
        a.setMinimumVisibleChange(precision);
        a.addUpdateListener((x, v, vel) -> f.accept(v));
    }
    void onEnd(Runnable r) { a.addEndListener((x, canceled, v, vel) -> { if (!canceled) r.run(); }); }
    float get() { return h.getValue(); }
    void set(float v) { a.cancel(); h.setValue(v); f.accept(v); }
    void to(float end, float damping, float stiffness, float velocity) {
        a.getSpring().setDampingRatio(damping).setStiffness(stiffness);
        if (!a.isRunning()) a.setStartVelocity(velocity);
        a.animateToFinalPosition(end);
    }
    static GradientDrawable box(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }
}

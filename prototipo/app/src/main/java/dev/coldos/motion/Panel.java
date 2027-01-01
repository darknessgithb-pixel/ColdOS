package dev.coldos.motion;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.dynamicanimation.animation.*;

/** Notificaciones o centro de control. */
class Panel extends FrameLayout {
    final Anim p;
    Panel(Context c, boolean control, Runnable blur) {
        super(c);
        float d = getResources().getDisplayMetrics().density;
        GridLayout g = new GridLayout(c);
        g.setColumnCount(control ? 2 : 1);
        String[] names = control
            ? new String[]{"Wifi", "Datos", "Bluetooth", "Linterna", "No molestar", "Avión", "Rotación", "Batería"}
            : new String[]{"Mensaje nuevo", "Descarga completada", "Alarma a las 7:00", "Actualización lista"};
        for (String n : names) {
            TextView t = new TextView(c);
            t.setText(n);
            t.setTextColor(Color.WHITE);
            t.setGravity(Gravity.CENTER);
            GradientDrawable bg = Anim.box(0x33FFFFFF, 26 * d);
            t.setBackground(bg);
            if (control) t.setOnClickListener(v -> {
                v.setSelected(!v.isSelected());
                bg.setColor(v.isSelected() ? 0xFF2A7FD4 : 0x33FFFFFF);
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = (int) ((control ? 150 : 320) * d);
            lp.height = (int) ((control ? 78 : 88) * d);
            lp.setMargins((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
            g.addView(t, lp);
        }
        LayoutParams lp = new LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL);
        lp.topMargin = (int) (80 * d);
        addView(g, lp);
        setBackgroundColor(0x8807131F);
        setClickable(true);
        setVisibility(INVISIBLE);
        p = new Anim(0.002f, v -> {
            setVisibility(v > 0.002f ? VISIBLE : INVISIBLE);
            setAlpha(Math.max(0, Math.min(1, v)));
            for (int i = 0; i < g.getChildCount(); i++)
                g.getChildAt(i).setTranslationY((v - 1) * d * (40 + 18 * (control ? i / 2 : i)));
            blur.run();
        });
    }
}

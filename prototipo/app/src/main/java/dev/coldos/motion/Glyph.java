package dev.coldos.motion;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Iconos dibujados a mano en una rejilla de 24x24. */
class Glyph extends View {
    private int kind;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Glyph(Context c, int kind) {
        super(c);
        this.kind = kind;
        p.setColor(Color.WHITE);
        p.setStrokeWidth(1.9f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }
    void kind(int k) { kind = k; invalidate(); }
    void color(int c) { if (p.getColor() != c) { p.setColor(c); invalidate(); } }
    private void solid(Canvas c, float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        path.close();
        p.setStyle(Paint.Style.FILL_AND_STROKE);
        c.drawPath(path, p);
    }
    private void line(Canvas c, float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        p.setStyle(Paint.Style.STROKE);
        c.drawPath(path, p);
    }
    private void ring(Canvas c, float x, float y, float r, float from, float sweep) {
        p.setStyle(Paint.Style.STROKE);
        c.drawArc(x - r, y - r, x + r, y + r, from, sweep, false, p);
    }
    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth() / 24f, getHeight() / 24f);
        switch (kind) {
            case 0: // wifi
                ring(c, 12, 18, 13, 230, 80); ring(c, 12, 18, 8, 230, 80); ring(c, 12, 18, 2, 0, 360); break;
            case 1: // datos
                line(c, 8, 19, 8, 5, 4, 9); line(c, 16, 5, 16, 19, 20, 15); break;
            case 2: // bluetooth
                line(c, 7, 7, 17, 17, 12, 21, 12, 3, 17, 7, 7, 17); break;
            case 3: // linterna
                line(c, 7, 3, 17, 3, 17, 7, 14, 10, 14, 21, 10, 21, 10, 10, 7, 7, 7, 3); break;
            case 4: // no molestar
                ring(c, 12, 12, 9, 0, 360); line(c, 8, 12, 16, 12); break;
            case 5: // avión
                line(c, 12, 3, 13, 10, 21, 15, 13, 14, 13, 19, 16, 21, 8, 21, 11, 19, 11, 14, 3, 15, 11, 10, 12, 3); break;
            case 6: // rotación
                ring(c, 12, 12, 8, 30, 290); line(c, 19, 3, 19, 8, 14, 8); break;
            case 7: // batería
                line(c, 7, 6, 17, 6, 17, 21, 7, 21, 7, 6); line(c, 10, 3, 14, 3); line(c, 12, 10, 10, 14, 14, 14, 12, 18); break;
            case 8: // brillo
                ring(c, 12, 12, 4, 0, 360);
                for (int i = 0; i < 8; i++) { line(c, 12, 2, 12, 4); c.rotate(45, 12, 12); }
                break;
            case 10: solid(c, 12, 12, 19, 7, 19, 17); solid(c, 5, 12, 12, 7, 12, 17); break;
            case 11: solid(c, 8, 5, 19, 12, 8, 19); break;
            case 12: solid(c, 5, 7, 12, 12, 5, 17); solid(c, 12, 7, 19, 12, 12, 17); break;
            case 13: // ajustes
                ring(c, 12, 12, 7, 0, 360); ring(c, 12, 12, 2.5f, 0, 360);
                for (int i = 0; i < 8; i++) { line(c, 12, 2.5f, 12, 5); c.rotate(45, 12, 12); }
                break;
            case 14: line(c, 4, 20, 5, 15, 16, 4, 20, 8, 9, 19, 4, 20); break;
            case 16: line(c, 9, 6, 9, 18); line(c, 15, 6, 15, 18); break;
            case 17: // ubicación
                line(c, 7, 13, 12, 21, 17, 13); ring(c, 12, 9, 6, 145, 250); ring(c, 12, 9, 2, 0, 360); break;
            case 18: // captura
                line(c, 4, 9, 4, 4, 9, 4); line(c, 15, 4, 20, 4, 20, 9); line(c, 20, 15, 20, 20, 15, 20); line(c, 9, 20, 4, 20, 4, 15); break;
            case 19: for (int i = 0; i < 4; i++) ring(c, 8 + 8 * (i % 2), 8 + 8 * (i / 2), 2.5f, 0, 360); break;
            case 20: line(c, 6, 11, 18, 11, 18, 20, 6, 20, 6, 11); ring(c, 12, 9, 4, 180, 180); break;
            case 21: ring(c, 12, 8, 4, 0, 360); ring(c, 12, 21, 7, 180, 180); break;
            case 22: ring(c, 12, 12, 9, 0, 360); line(c, 3, 12, 21, 12); ring(c, 12, 12, 4, 90, 180); ring(c, 12, 12, 4, 270, 180); break;
            case 23: ring(c, 12, 12, 9, 0, 360); line(c, 12, 7, 12, 12, 16, 14); break;
            case 24: line(c, 5, 17, 19, 17, 17, 14, 17, 9, 12, 5, 7, 9, 7, 14, 5, 17); line(c, 10, 20, 14, 20); break;
            case 25: ring(c, 12, 5, 2, 0, 360); line(c, 5, 9, 19, 9); line(c, 8, 21, 12, 14, 16, 21); line(c, 12, 9, 12, 14); break;
            case 26: line(c, 8, 7, 3, 12, 8, 17); line(c, 16, 7, 21, 12, 16, 17); break;
            case 27: line(c, 4, 6, 20, 6, 20, 18, 4, 18, 4, 6); line(c, 4, 13, 20, 13); line(c, 16, 16, 17, 16); break;
            case 28: line(c, 7, 3, 17, 3, 17, 21, 7, 21, 7, 3); line(c, 11, 18, 13, 18); break;
            case 29: line(c, 6, 6, 18, 6, 18, 18, 6, 18, 6, 6); line(c, 10, 10, 14, 10, 14, 14, 10, 14, 10, 10);
                for (int i = 9; i <= 15; i += 6) { line(c, i, 3, i, 6); line(c, i, 18, i, 21); line(c, 3, i, 6, i); line(c, 18, i, 21, i); }
                break;
            case 30: line(c, 3, 8, 21, 8, 21, 16, 3, 16, 3, 8); for (int i = 7; i <= 17; i += 5) { line(c, i, 11, i, 13); line(c, i, 16, i, 19); } break;
            case 31: ring(c, 8, 18, 3, 0, 360); line(c, 11, 18, 11, 4, 19, 7); break;
            case 32: line(c, 6, 4, 9, 4, 11, 9, 9, 11, 13, 15, 15, 13, 20, 15, 20, 18, 18, 20, 12, 18, 6, 12, 4, 6, 6, 4); break;
            default: // volumen
                line(c, 3, 9, 7, 9, 12, 5, 12, 19, 7, 15, 3, 15, 3, 9); ring(c, 12, 12, 5, -45, 90); ring(c, 12, 12, 9, -45, 90);
        }
    }
}

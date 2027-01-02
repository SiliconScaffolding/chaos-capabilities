package live.sentientsystems.comfysound;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 🖼️ Pictures: the little drawings. All of them hold still. */
final class Pictures {
    private Pictures() {}

    /** Loud and quiet moments of a song, as bars. Each step of evening-out brings the SHORT bars up and leaves the
     *  tall ones alone, because that is what the sound does. */
    static final class Bars extends View {
        private static final float[] SONG = {0.30f, 0.95f, 0.22f, 0.70f, 1.00f, 0.18f, 0.55f, 0.88f, 0.26f, 1.00f, 0.40f, 0.20f, 0.92f};
        private static final float[] LIFT = {0f, 0.35f, 0.6f, 0.82f};
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), extra = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int count;
        private int choice = 0;
        Bars(Context c, int count) {
            super(c);
            this.count = count;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        /** bar = the song as it is; lifted = the part that was added */
        void show(int choice, int bar, int lifted) { this.choice = choice; paint.setColor(bar); extra.setColor(lifted); invalidate(); }
        @Override protected void onDraw(Canvas g) {
            float w = getWidth(), h = getHeight(), slot = w / count, bar = slot * 0.62f;
            for (int i = 0; i < count; i++) {
                float was = SONG[i % SONG.length], is = was + (1f - was) * LIFT[choice], x = i * slot + (slot - bar) / 2;
                r.set(x, h * (1 - is), x + bar, h);
                g.drawRoundRect(r, bar / 2, bar / 2, extra);
                r.set(x, h * (1 - was), x + bar, h);
                g.drawRoundRect(r, bar / 2, bar / 2, paint);
            }
        }
    }

    /** The big round on/off button. What it says is always written under it too. */
    static final class Power extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG), sign = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private boolean solid;
        Power(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            sign.setStyle(Paint.Style.STROKE);
            sign.setStrokeCap(Paint.Cap.ROUND);
        }
        void show(boolean solid, int fillColour, int ringColour, int signColour) {
            this.solid = solid; fill.setColor(fillColour); ring.setColor(ringColour); sign.setColor(signColour); invalidate();
        }
        @Override protected void onDraw(Canvas g) {
            float s = Math.min(getWidth(), getHeight()), x = getWidth() / 2f, y = getHeight() / 2f, edge = s * 0.025f;
            ring.setStrokeWidth(edge);
            g.drawCircle(x, y, s / 2 - edge, ring);
            g.drawCircle(x, y, s / 2 - edge * (solid ? 3.4f : 1.4f), fill);
            sign.setStrokeWidth(s * 0.055f);
            float q = s * 0.17f;
            r.set(x - q, y - q + s * 0.015f, x + q, y + q + s * 0.015f);
            g.drawArc(r, -52, 284, false, sign);
            g.drawLine(x, y - s * 0.215f, x, y - s * 0.02f, sign);
        }
    }

    /** Louder, as four dots that fill up. */
    static final class Dots extends View {
        private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG), off = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int filled;
        Dots(Context c) { super(c); off.setStyle(Paint.Style.STROKE); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void show(int filled, int onColour, int offColour) { this.filled = filled; on.setColor(onColour); off.setColor(offColour); invalidate(); }
        @Override protected void onDraw(Canvas g) {
            int n = Leveler.LOUDER_MAX;
            float gap = Math.min(getWidth() / (float) n, getHeight() * 1.9f), r = Math.min(gap * 0.34f, getHeight() * 0.42f), left = (getWidth() - gap * n) / 2 + gap / 2;
            off.setStrokeWidth(r * 0.22f);
            for (int i = 0; i < n; i++) g.drawCircle(left + gap * i, getHeight() / 2f, i < filled ? r : r * 0.88f, i < filled ? on : off);
        }
    }

    /** One stair of the Bold look's Louder: step 0 is the lowest. */
    static final class Stair extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int step;
        Stair(Context c, int step) { super(c); this.step = step; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void colour(int colour) { p.setColor(colour); invalidate(); }
        @Override protected void onDraw(Canvas g) {
            float h = getHeight(), top = h * (0.80f - 0.20f * step), w = Math.min(getWidth(), h * 0.62f), x = (getWidth() - w) / 2;
            r.set(x, top, x + w, h);
            g.drawRoundRect(r, w * 0.28f, w * 0.28f, p);
        }
    }
}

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

    /** 📱 A tiny phone wearing a look: the real shape of the first screen, in the real colours. Two sets of colours =
     *  one half each, for "Same as my phone". */
    static final class Mini extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final android.graphics.Path phone = new android.graphics.Path();
        private final int shape;
        private final Palette left, right;
        private final float dp;
        Mini(Context c, int shape, Palette left, Palette right) {
            super(c);
            this.shape = shape; this.left = left; this.right = right;
            dp = c.getResources().getDisplayMetrics().density;
            line.setStyle(Paint.Style.STROKE);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas g) {
            float w = getWidth(), h = getHeight(), round = shape == Look.TAUPE ? 0 : w * 0.14f;
            r.set(1, 1, w - 1, h - 1);
            phone.reset();
            phone.addRoundRect(r, round, round, android.graphics.Path.Direction.CW);
            g.save();
            g.clipPath(phone);
            one(g, left, w, h);
            if (right != left) { g.clipRect(w / 2, 0, w, h); one(g, right, w, h); }
            g.restore();
            line.setColor(left.edge);
            line.setStrokeWidth(2 * dp);
            g.drawRoundRect(r, round, round, line);
        }
        private void box(Canvas g, int colour, float a, float b, float c, float d, float round) { p.setColor(colour); r.set(a, b, c, d); g.drawRoundRect(r, round, round, p); }
        private void edge(Canvas g, int colour, float round) { line.setColor(colour); line.setStrokeWidth(dp); g.drawRoundRect(r, round, round, line); }
        private void one(Canvas g, Palette c, float w, float h) {
            g.drawColor(c.bg);
            float m = w * 0.1f, gap = w * 0.06f, half = (w - 2 * m - gap) / 2, round = w * 0.07f;
            if (shape == Look.TAUPE) {
                box(g, c.ink, m, h * 0.08f, w * 0.62f, h * 0.11f, 0);              // three lines of words
                box(g, c.ink, m, h * 0.15f, w * 0.38f, h * 0.20f, 0);
                box(g, c.ink, m, h * 0.24f, w * 0.80f, h * 0.27f, 0);
                box(g, c.picked, m, h * 0.33f, w - m, h * 0.45f, 0); edge(g, c.edge, 0);
                place(g, c, m, h * 0.53f, half, h * 0.13f, gap, 0);
                for (int i = 0; i < 2; i++) { box(g, i == 0 ? c.picked : c.control, m, h * (0.74f + i * 0.12f), w - m, h * (0.83f + i * 0.12f), 0); edge(g, c.edge, 0); }
                return;
            }
            if (shape == Look.BOLD) {
                p.setShader(new android.graphics.LinearGradient(0, 0, w, h * 0.5f, c.heroA, c.heroB, android.graphics.Shader.TileMode.CLAMP));
                r.set(0, -round * 2, w, h * 0.5f);
                g.drawRoundRect(r, round * 2, round * 2, p);
                p.setShader(null);
                if (c == Palette.HIGH) edge(g, c.edge, round * 2);
                float[] bars = {0.35f, 1f, 0.5f, 0.8f, 0.3f, 1f, 0.6f};
                float slot = (w - 2 * m) / bars.length, tall = h * 0.17f, base = h * 0.29f;
                for (int i = 0; i < bars.length; i++) box(g, c.heroInk, m + i * slot, base - tall * bars[i], m + (i + 0.62f) * slot, base, slot * 0.3f);
                box(g, c.heroButton, m, h * 0.34f, w - m, h * 0.45f, h * 0.05f);
                place(g, c, m, h * 0.56f, half, h * 0.16f, gap, round);
                float q = (w - 2 * m - gap * 1.5f) / 4;
                for (int i = 0; i < 4; i++) { float x = m + i * (q + gap / 2); box(g, i == 2 ? c.picked : c.control, x, h * 0.78f, x + q, h * 0.92f, round * 0.7f); edge(g, i == 2 ? c.pickedRing : c.edge, round * 0.7f); }
            } else {
                float big = w * 0.25f, y = h * 0.25f;
                p.setColor(c.accent);
                g.drawCircle(w / 2, y, big * 0.84f, p);
                line.setColor(c.accent); line.setStrokeWidth(big * 0.07f);
                g.drawCircle(w / 2, y, big, line);
                line.setColor(c.accentInk); line.setStrokeWidth(big * 0.12f);
                g.drawLine(w / 2, y - big * 0.42f, w / 2, y, line);
                r.set(w / 2 - big * 0.38f, y - big * 0.36f, w / 2 + big * 0.38f, y + big * 0.4f);
                g.drawArc(r, -52, 284, false, line);
                place(g, c, m, h * 0.49f, half, h * 0.12f, gap, round);
                box(g, c.card, m, h * 0.66f, w - m, h * 1.1f, round);
                edge(g, c.edge, round);
                for (int i = 0; i < 2; i++) { float x = m * 1.6f + i * (half - m * 0.6f + gap); box(g, i == 1 ? c.picked : c.control, x, h * 0.72f, x + half - m * 0.6f, h * 0.9f, round * 0.8f); edge(g, i == 1 ? c.pickedRing : c.edge, round * 0.8f); }
            }
        }
        private void place(Canvas g, Palette c, float x, float y, float w, float h, float gap, float round) {
            box(g, c.control, x, y, x + w, y + h, round); edge(g, c.edge, round);
            box(g, c.picked, x + w + gap, y, x + 2 * w + gap, y + h, round); edge(g, c.pickedRing, round);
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

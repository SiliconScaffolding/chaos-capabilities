package live.sentientsystems.comfysound;

/**
 * 🎛️ Mix: every number the phone's sound effect is set to at one moment, and how to get from one Mix to the next
 * without a jump. Plain maths, no Android, so the tests can hold it to its promises.
 */
public final class Mix {
    /** How fast loudness may change, in dB per second. Up is slow (never a surprise); down is quick (relief, now). */
    public static final float UP_DB_PER_S = 1.5f, DOWN_DB_PER_S = 12f;

    public final float liftDb, bassThresholdDb, bassRatio, thresholdDb, ratio, ceilingDb, attackMs, releaseMs;

    Mix(float lift, float bassT, float bassR, float t, float r, float ceiling, float attack, float release) {
        liftDb = lift; bassThresholdDb = bassT; bassRatio = bassR; thresholdDb = t; ratio = r;
        ceilingDb = ceiling; attackMs = attack; releaseMs = release;
    }

    /** What the settings ask for. shiftDb (0 or negative) is how far the phone's volume already turned the sound down. */
    public static Mix wanted(boolean oldSound, boolean levelerOn, int strength, Route route, float ceilingDb, int louder, float shiftDb) {
        int more = Leveler.clampLouder(louder);
        float give = more * Leveler.CEILING_PER_LOUDER_STEP_DB;
        if (oldSound) {
            float t = Leveler.Old.thresholdDb(strength, route) + shiftDb;
            return new Mix((levelerOn ? Leveler.Old.makeupDb(strength, route) : 0f) + more,
                    t, levelerOn ? Leveler.Old.bassRatio(strength) : 1f, t, levelerOn ? Leveler.Old.ratio(strength) : 1f,
                    Leveler.Old.clampCeiling(ceilingDb) - give + shiftDb, Leveler.Old.ATTACK_MS, Leveler.Old.RELEASE_MS);
        }
        float t = Leveler.thresholdDb(strength) + shiftDb, r = levelerOn ? Leveler.ratio(strength) : 1f;
        return new Mix((levelerOn ? Leveler.liftDb(strength) : 0f) + more, t, r, t, r,
                Leveler.clampCeiling(ceilingDb) - give + shiftDb, Leveler.ATTACK_MS, Leveler.RELEASE_MS);
    }

    /** The same mix with nothing lifted and nothing squeezed: the phone's own sound, behind the ceiling.
     *  Every fresh start begins here, because this is what the person was hearing a moment ago. */
    public Mix resting() { return new Mix(0f, bassThresholdDb, 1f, thresholdDb, 1f, ceilingDb, attackMs, releaseMs); }

    /** How much a steady sound at this level is turned up (+) or down (-), before the ceiling. */
    public float gainDb(float inDb) { return liftDb - Math.max(0f, inDb - thresholdDb) * (1f - 1f / ratio); }
    private float bassGainDb(float inDb) { return liftDb - Math.max(0f, inDb - bassThresholdDb) * (1f - 1f / bassRatio); }

    /** What comes out for a steady sound. The ceiling is 10 to 1, not a perfect wall, and this says so. */
    public float steadyOutDb(float inDb) {
        float x = inDb + gainDb(inDb);
        return x <= ceilingDb ? x : ceilingDb + (x - ceilingDb) / Leveler.LIMITER_RATIO;
    }

    /** How long the way from here to there should take, so nothing rises faster than UP or falls faster than DOWN. */
    public float secondsTo(Mix to) {
        float up = to.ceilingDb - ceilingDb, down = -up;
        for (float in = -90f; in <= 0f; in += 1f) {
            float a = to.gainDb(in) - gainDb(in), b = to.bassGainDb(in) - bassGainDb(in);
            up = Math.max(up, Math.max(a, b));
            down = Math.max(down, -Math.min(a, b));
        }
        return Math.max(up / UP_DB_PER_S, down / DOWN_DB_PER_S);
    }

    /** part 0 = here, 1 = there. Blends the GAIN in dB, so the loudness itself moves in a straight line. */
    public Mix towards(Mix to, float part) {
        if (part >= 1f) return to;
        float p = Math.max(0f, part), bs = blend(slope(bassRatio), slope(to.bassRatio), p), ms = blend(slope(ratio), slope(to.ratio), p);
        return new Mix(blend(liftDb, to.liftDb, p),
                line(bassThresholdDb, bassRatio, to.bassThresholdDb, to.bassRatio, p), 1f / (1f - bs),
                line(thresholdDb, ratio, to.thresholdDb, to.ratio, p), 1f / (1f - ms),
                blend(ceilingDb, to.ceilingDb, p), to.attackMs, to.releaseMs);
    }

    private static float slope(float ratio) { return 1f - 1f / ratio; }
    private static float blend(float a, float b, float p) { return a + (b - a) * p; }
    /** The threshold that keeps the blended gain straight: blend (threshold x slope), then divide by the blended slope. */
    private static float line(float t1, float r1, float t2, float r2, float p) {
        float s = blend(slope(r1), slope(r2), p);
        return s < 0.0001f ? t2 : blend(t1 * slope(r1), t2 * slope(r2), p) / s;
    }
}

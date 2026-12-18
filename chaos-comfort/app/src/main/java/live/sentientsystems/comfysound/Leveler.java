package live.sentientsystems.comfysound;

/**
 * 🎚️ Leveler: the numbers behind "make the quiet video and the SCREAMING ad land about the same".
 *
 * PLAIN WORDS: a compressor turns loud things down. The louder the sound is above a line
 * (the "threshold"), the more it gets turned down (the "ratio"). Then everything is nudged
 * back up a little (the "make-up") so quiet voices are easier to hear. After that comes the
 * CEILING: a strong limiter that loud sounds are pressed against.
 *
 * Three strengths, because "how much evening-out" is taste:
 *   0 = Gentle   1 = Medium   2 = Strong
 *
 * dBFS, the unit used here: 0 is the loudest a phone can play at the current volume step;
 * -20 is quite a bit quieter; -60 is nearly silent.
 *
 * No Android imports in here on purpose: plain maths, so plain tests can check it.
 */
public final class Leveler {
    private Leveler() {}

    public static final int GENTLE = 0, MEDIUM = 1, STRONG = 2;

    private static final float[] THRESHOLD_DB = {-30f, -35f, -40f};
    private static final float[] RATIO        = {2f, 3f, 5f};

    /** The make-up is never more than this, so the leveler cannot turn into a volume booster. */
    /**
     * 🥁 The most the leveler may lift everything (was 12). SAce simulated the v0.1 chain on 40 s
     * of real music (2026-12-18 11:20): +11.7 dB of lift threw every drum hit at the ceiling
     * faster than it could catch it, ~5.5 clips a second, and that crunch is what Ren heard as
     * "slightly tinny". With the same clip: lift 8 → 27 clipped samples, 6 → 1, 5 → 0, and a
     * song 20 dB quieter still ends up only 9 dB apart (the squeeze does the evening-out; the
     * lift only sets overall loudness, which the volume buttons already do).
     */
    public static final float MAX_MAKEUP_DB = 5f;

    /** The ceiling can be set between these. Default sits well under full scale. */
    public static final float CEILING_MIN_DB = -24f, CEILING_MAX_DB = -1f, CEILING_DEFAULT_DB = -6f;

    private static int clampStrength(int s) { return Math.max(GENTLE, Math.min(STRONG, s)); }

    public static float thresholdDb(int strength) { return THRESHOLD_DB[clampStrength(strength)]; }
    public static float ratio(int strength)       { return RATIO[clampStrength(strength)]; }

    /** 🎸 Where the bass band ends (Hz). Below this, the leveler squeezes half as hard. */
    public static final float BASS_EDGE_HZ = 200f;

    /**
     * 🎸 The bass band's squeeze: halfway between "no squeeze" (1) and the main ratio.
     * Why (Ren, 2026-12-18 11:19, through the phone speaker: "slightly tinny... maybe the
     * compression is weird?"): with ONE band for everything, kick drums and bass lines carry
     * most of the energy, so they trip the leveler for the whole sound and get pressed hardest,
     * and less bass reads as tinny. A gentler bass band keeps the body of the sound.
     */
    public static float bassRatio(int strength)   { return 1f + (ratio(strength) - 1f) * 0.5f; }

    /** How much everything is lifted after squeezing: half of what the squeeze took off the very loudest sound. */
    public static float makeupDb(int strength) {
        float t = thresholdDb(strength), r = ratio(strength);
        return Math.min(MAX_MAKEUP_DB, (-t) * (1f - 1f / r) * 0.5f);
    }

    public static float clampCeiling(float ceilingDb) {
        return Math.max(CEILING_MIN_DB, Math.min(CEILING_MAX_DB, ceilingDb));
    }

    /**
     * What comes out for a steady sound that goes in at inDb, in the ideal case.
     * (Real limiters let very fast spikes poke a little past the ceiling for an instant;
     * this is the steady answer, and it is what the tests hold us to.)
     */
    public static float steadyOutDb(float inDb, int strength, float ceilingDb) {
        float t = thresholdDb(strength), r = ratio(strength);
        float squeezed = inDb <= t ? inDb : t + (inDb - t) / r;
        return Math.min(clampCeiling(ceilingDb), squeezed + makeupDb(strength));
    }
}

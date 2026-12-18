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

    /**
     * 📢 The SPEAKER's thresholds: higher, so loud songs are pulled down less (Ren 2026-12-18 11:42,
     * phone speaker: "way way too quiet" to bounce around the house). Simulated on the same 40 s clip
     * with the 5 dB lift: at -25 a loud song stays as loud as with no Comfort at all (-16.6 vs -16.0
     * RMS), a song 12 dB quieter comes up 5 dB, and nothing clips (peak -0.2). Raising the LIFT
     * instead brought the crunch back at every ceiling (8 dB: 98+ clipped samples), so the loudness
     * comes from squeezing less, not from lifting more. Strong stays a bit lower: more even, quieter.
     */
    private static final float[] SPEAKER_THRESHOLD_DB = {-25f, -25f, -30f};
    public static final float SPEAKER_CEILING_DEFAULT_DB = -1f;

    public static float thresholdDb(int strength, Route route) {
        return route == Route.SPEAKER ? SPEAKER_THRESHOLD_DB[clampStrength(strength)] : thresholdDb(strength);
    }
    public static float defaultCeilingDb(Route route) {
        return route == Route.SPEAKER ? SPEAKER_CEILING_DEFAULT_DB : CEILING_DEFAULT_DB;
    }
    public static float makeupDb(int strength, Route route) {
        float t = thresholdDb(strength, route), r = ratio(strength);
        return Math.min(MAX_MAKEUP_DB, (-t) * (1f - 1f / r) * 0.5f);
    }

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

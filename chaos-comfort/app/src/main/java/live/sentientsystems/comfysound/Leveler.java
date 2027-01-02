package live.sentientsystems.comfysound;

/**
 * 🎚️ Leveler: the numbers behind "make the quiet video and the SCREAMING ad land about the same".
 *
 * PLAIN WORDS: the leveler LIFTS quiet things, and lifts less and less as the sound gets louder, until at
 * LOUD_POINT_DB it lifts nothing. So quiet things come up and a loud song stays as loud as the phone plays it.
 * After that comes the CEILING: a strong limiter that loud sounds are pressed against.
 *
 * 🔊 WHY 0.8 CHANGED THIS (2027-01-01: too quiet, with the volume buttons already at the top): up to 0.7 the leveler pulled loud
 * sound down and gave back at most 5 dB. Run through Android's own compressor (docs/sim_2027-01-01), Medium for the
 * ears made an ordinary streamed song 5.9 dB quieter than with Comfort off, and normal speech 3.1 dB quieter.
 * For somebody already at full volume there is no button left to get that back.
 *
 * 🥁 WHY IT DOESN'T CRUNCH: 0.1 lifted 11.7 dB and sounded "slightly tinny". The December notes blame clipped drum
 * hits, from a model that watched PEAKS. Android's real compressor watches AVERAGE energy in 5 ms steps, and in it
 * 0.1 barely clips. What 0.8 does about drum hits: it takes hold in 3 ms and lets go slowly (2.5 s), so the lift is
 * already gone when the next hit lands, instead of pumping between hits. That slow letting-go also keeps the punch.
 *
 * Three strengths, because "how much evening-out" is taste:  0 = Gentle   1 = Medium   2 = Strong
 *
 * dBFS, the unit used here: 0 is the loudest a phone can play at the current volume step; -20 is quite a bit
 * quieter; -60 is nearly silent. These are AVERAGE (RMS) levels; drum hits poke 6 to 10 dB above them.
 *
 * No Android imports in here on purpose: plain maths, so plain tests can check it.
 */
public final class Leveler {
    private Leveler() {}

    public static final int GENTLE = 0, MEDIUM = 1, STRONG = 2;
    static int clampStrength(int s) { return Math.max(GENTLE, Math.min(STRONG, s)); }

    /** 🎸 Where the bass band ends (Hz). Bass is measured on its own, so a kick drum can't pull the voices down. */
    public static final float BASS_EDGE_HZ = 200f;
    /** A soft "knee", so the squeeze eases in. */
    public static final float KNEE_DB = 6f;
    /** The ceiling's own squeeze: 10 to 1, close to a wall. */
    public static final float LIMITER_RATIO = 10f;

    // ------------------------------------------------------------------ 0.8: never quieter than off

    /** Where the lift has shrunk to nothing. Everything quieter than this comes out at least as loud as it went in.
     *  Very loud modern songs sit right around here; only a steadier, louder blare (a test tone) is pulled down. */
    public static final float LOUD_POINT_DB = -7f;
    private static final float[] LIFT_DB = {8f, 12f, 13f};
    private static final float[] RATIO   = {2f, 2f, 2.5f};
    public static final float ATTACK_MS = 3f, RELEASE_MS = 2500f;

    /** The most the leveler itself may lift anything, and only quiet things ever get all of it. */
    public static final float MAX_LIFT_DB = 13f;

    public static float liftDb(int strength) { return Math.min(MAX_LIFT_DB, LIFT_DB[clampStrength(strength)]); }
    public static float ratio(int strength)  { return RATIO[clampStrength(strength)]; }
    /** Worked out, not chosen: the line that makes the lift run out exactly at LOUD_POINT_DB. */
    public static float thresholdDb(int strength) { return LOUD_POINT_DB - liftDb(strength) / (1f - 1f / ratio(strength)); }

    /**
     * ➕ "Louder": for somebody who has run out of volume buttons. Steps of 1 dB, 0 to 4, on top of everything above.
     * WHY 4 IS THE END: measured on a streamed song, steps 1 to 4 add 1.0, 1.8, 2.4 and 2.8 dB. Steps 5 and 6 would add
     * 0.1 each: the phone's own full scale is the wall, and past 4 a person would get distortion instead of loudness.
     */
    public static final int LOUDER_MAX = 4;
    public static int clampLouder(int steps) { return Math.max(0, Math.min(LOUDER_MAX, steps)); }
    /** Each Louder step also lowers the ceiling a little, so louder is never looser. */
    public static final float CEILING_PER_LOUDER_STEP_DB = 0.25f;

    /** The ceiling can be set between these. -6 is now the top (it was -1): the ceiling measures average energy, so at
     *  -1 it did nothing at all, and hits went over the phone's full scale uncaught. */
    public static final float CEILING_MIN_DB = -24f, CEILING_MAX_DB = -6f;
    public static float clampCeiling(float db) { return Math.max(CEILING_MIN_DB, Math.min(CEILING_MAX_DB, db)); }

    // ------------------------------------------------------------------ 0.7, kept whole

    /**
     * 🕰️ The sound as it was in 0.7. An update must never blast anybody, so a phone that had 0.7 keeps exactly this
     * until the person taps "Use the louder sound" (MainActivity). Numbers unchanged on purpose.
     */
    static final class Old {
        private static final float[] EARS = {-30f, -35f, -40f}, SPEAKER = {-25f, -25f, -30f}, RATIO = {2f, 3f, 5f};
        static final float MAX_MAKEUP_DB = 5f, CEILING_MAX_DB = -1f, ATTACK_MS = 50f, RELEASE_MS = 500f;
        static float thresholdDb(int st, Route r) { return (r == Route.SPEAKER ? SPEAKER : EARS)[clampStrength(st)]; }
        static float ratio(int st) { return RATIO[clampStrength(st)]; }
        static float bassRatio(int st) { return 1f + (ratio(st) - 1f) * 0.5f; }
        static float makeupDb(int st, Route r) { return Math.min(MAX_MAKEUP_DB, -thresholdDb(st, r) * (1f - 1f / ratio(st)) * 0.5f); }
        static float defaultCeilingDb(Route r) { return r == Route.SPEAKER ? -1f : -6f; }
        static float clampCeiling(float db) { return Math.max(CEILING_MIN_DB, Math.min(CEILING_MAX_DB, db)); }
    }
}

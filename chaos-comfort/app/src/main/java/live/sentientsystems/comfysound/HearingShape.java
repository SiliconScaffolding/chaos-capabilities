package live.sentientsystems.comfysound;

/**
 * 👂 HearingShape: turns the numbers from a hearing chart into "turn these pitches up a bit".
 *
 * PLAIN WORDS: a hearing chart (audiogram) says, for each pitch, how much quieter a sound can
 * get before that ear stops noticing it. Bigger number = that pitch needs more help.
 * This class turns those numbers into a gentle tone shape for the phone's own sound.
 *
 * ⚠️ WHAT THIS IS NOT: it is not a hearing aid and it does not treat anything. It only
 * reshapes the PHONE'S media sound (music, videos, calls through the media path), never
 * the room. Earbuds are not calibrated, so this is a comfort setting, not a prescription.
 *
 * THE RULE (old and simple, called the "half-gain rule"): boost each pitch by about half
 * of its chart number. THEN two safety steps that are the whole point of this class:
 *   1. SHAPE, NOT LOUDER: we subtract the smallest boost from all of them. So the pitch that
 *      needs the least help gets zero, and the others are raised only relative to it.
 *      Overall loudness stays the job of the volume buttons and the ceiling.
 *   2. A CAP: no pitch is ever raised by more than maxBoostDb.
 *
 * No Android imports in here on purpose: plain maths, so plain tests can check it.
 */
public final class HearingShape {
    private HearingShape() {}

    /** The six pitches on a standard hearing chart, low to high, in Hz. */
    public static final int[] FREQS = {250, 500, 1000, 2000, 4000, 8000};

    /** Chart numbers outside this range are typos, not ears. */
    public static final int MIN_CHART = -10, MAX_CHART = 120;

    /** The most any pitch may ever be boosted, whatever the settings say. */
    public static final float ABSOLUTE_MAX_BOOST_DB = 20f;

    /**
     * Where each band ENDS (Android wants the top edge of each band, not its middle).
     * Each edge sits halfway, musically, between two chart pitches; the last band runs to the top.
     */
    public static float[] bandTopEdgesHz() {
        float[] edges = new float[FREQS.length];
        for (int i = 0; i < FREQS.length - 1; i++) {
            edges[i] = (float) Math.sqrt((double) FREQS[i] * FREQS[i + 1]);
        }
        edges[FREQS.length - 1] = 20000f;
        return edges;
    }

    /**
     * @param chart      six chart numbers for ONE ear (dB HL at 250..8000 Hz)
     * @param maxBoostDb the user's own cap (we never go above ABSOLUTE_MAX_BOOST_DB anyway)
     * @return six boosts in dB, each between 0 and the cap; all zero for a flat chart
     */
    public static float[] boostsDb(int[] chart, float maxBoostDb) {
        if (chart == null || chart.length != FREQS.length) {
            throw new IllegalArgumentException("a chart needs exactly " + FREQS.length + " numbers");
        }
        float cap = Math.max(0f, Math.min(maxBoostDb, ABSOLUTE_MAX_BOOST_DB));
        float[] half = new float[FREQS.length];
        float smallest = Float.MAX_VALUE;
        for (int i = 0; i < FREQS.length; i++) {
            int n = Math.max(MIN_CHART, Math.min(MAX_CHART, chart[i]));
            half[i] = Math.max(0, n) * 0.5f;          // better-than-average hearing gets no boost and no cut
            smallest = Math.min(smallest, half[i]);
        }
        float[] out = new float[FREQS.length];
        for (int i = 0; i < FREQS.length; i++) {
            out[i] = Math.min(cap, half[i] - smallest);
        }
        return out;
    }
}

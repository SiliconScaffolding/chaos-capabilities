package live.sentientsystems.comfysound;

import android.media.audiofx.DynamicsProcessing;

/**
 * 🔧 SoundEngine: the one place that actually touches the phone's sound.
 *
 * It uses Android's own built-in effect, DynamicsProcessing (in every phone since Android 9).
 * We attach it to "session 0", which means "everything this phone plays", not one app.
 *
 * The sound passes through three stations, in this order:
 *   1. TONE SHAPE   (the hearing-chart boosts, separately for the left and the right ear)
 *   2. LEVELER      (squeeze loud things, lift quiet things)
 *   3. CEILING      (a strong limiter; it is ALWAYS switched on while the engine is on,
 *                    even if both of the others are off. That is deliberate: anything that
 *                    can make sound louder must sit behind a ceiling.)
 *
 * 🧩 Honest unknowns, written down so nobody trusts this further than it has been tested:
 *   - Some phones refuse session 0 for some effects. If this phone refuses, apply() returns the
 *     reason as text and changes nothing.
 *   - Whether the effect still applies when sound goes to Bluetooth HEARING AIDS (ASHA / LE Audio)
 *     is NOT known. That is the first thing to test on a real phone with real aids.
 */
public final class SoundEngine {
    private static final int LEFT = 0, RIGHT = 1, CHANNELS = 2;
    private static final int BANDS = HearingShape.FREQS.length;

    private DynamicsProcessing dp;

    /** @return null when it worked, or a plain sentence saying why it did not. */
    public synchronized String apply(Settings s) {
        try {
            if (!s.on) { release(); return null; }
            if (dp == null) {
                DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        CHANNELS,
                        true, BANDS,     // station 1: tone shape, six bands
                        true, 1,         // station 2: leveler, one band (the whole sound together)
                        false, 0,        // no second tone station
                        true             // station 3: the ceiling
                ).build();
                dp = new DynamicsProcessing(0, 0, cfg);   // priority 0, session 0 = the whole phone
            }

            // --- station 1: tone shape, per ear ---
            float[] edges = HearingShape.bandTopEdgesHz();
            for (int ear = 0; ear < CHANNELS; ear++) {
                float[] boost = HearingShape.boostsDb(s.chart[ear], s.maxBoostDb);
                DynamicsProcessing.Eq eq = new DynamicsProcessing.Eq(true, s.shapeOn, BANDS);
                for (int i = 0; i < BANDS; i++) {
                    eq.setBand(i, new DynamicsProcessing.EqBand(true, edges[i], s.shapeOn ? boost[i] : 0f));
                }
                dp.setPreEqByChannelIndex(ear, eq);
            }

            // --- station 2: leveler ---
            DynamicsProcessing.Mbc mbc = new DynamicsProcessing.Mbc(true, s.levelerOn, 1);
            mbc.setBand(0, new DynamicsProcessing.MbcBand(
                    true,
                    20000f,                          // this one band covers every pitch
                    20f,                             // attack: how fast it reacts to a loud sound (ms)
                    300f,                            // release: how slowly it lets go again (ms)
                    Leveler.ratio(s.strength),
                    Leveler.thresholdDb(s.strength),
                    6f,                              // a soft "knee", so the squeeze eases in
                    -90f, 1f,                        // no noise gate, no expander
                    0f,
                    s.levelerOn ? Leveler.makeupDb(s.strength) : 0f));
            dp.setMbcAllChannelsTo(mbc);

            // --- station 3: the ceiling. Always on. ---
            dp.setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(
                    true, true,
                    0,                               // both ears linked: the ceiling moves them together
                    1f,                              // attack 1 ms: as fast as this effect allows
                    60f,                             // release 60 ms
                    10f,                             // ratio 10 to 1: close to a wall
                    Leveler.clampCeiling(s.ceilingDb),
                    0f));

            dp.setEnabled(true);
            return dp.getEnabled() ? null : "The phone accepted the settings but did not switch the effect on.";
        } catch (Throwable t) {
            release();
            String why = t.getMessage();
            return "This phone would not let Chaos Comfort shape its sound"
                    + (why == null || why.isEmpty() ? "." : " (" + why + ").");
        }
    }

    public synchronized boolean isRunning() {
        try { return dp != null && dp.getEnabled(); } catch (Throwable t) { return false; }
    }

    /** Lets go of the phone's sound completely. After this, the phone sounds exactly as before. */
    public synchronized void release() {
        if (dp != null) {
            try { dp.setEnabled(false); } catch (Throwable ignored) {}
            try { dp.release(); } catch (Throwable ignored) {}
            dp = null;
        }
    }
}

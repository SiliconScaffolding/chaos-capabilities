package live.sentientsystems.comfysound;

import android.media.audiofx.DynamicsProcessing;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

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

    /**
     * 🥇 How hard we ask for the phone's sound. A whole-phone effect can only be CONTROLLED by one
     * app at a time; whoever asks with the higher number wins, and the loser goes quiet with no
     * error at all. v0.1 asked with 0, the lowest there is, so anything else that opened the same
     * kind of effect (a music app's equaliser, the phone's own sound features) took it away. And
     * losing control takes the CEILING with it, so this is a safety number, not a nicety.
     * (Ren's first real test, 2026-12-18 11:14: it worked, then stopped after a few verses.)
     */
    private static final int PRIORITY = 1000;

    /** Told when the phone takes the effect away, so SoundService can put it back. */
    public interface Watcher { void lost(String why); }
    private Watcher watcher;
    public synchronized void setWatcher(Watcher w) { watcher = w; }

    private DynamicsProcessing dp;
    /** Whether the effect was BUILT with the tone-shape stage. That stage is only in the sound's
     *  path while the chart is on (v0.1 left six 0 dB filters in the path even when off; Ren
     *  2026-12-18 11:19 heard "slightly tinny"), so switching the chart rebuilds the effect. */
    private boolean builtWithShape = false;

    /** 🎚️ What the effect is set to this moment, and where it is going. Loudness always walks there, never jumps. */
    private Mix now, from, target;
    private long walkStarted;
    private float walkSeconds;
    private Route route;
    private static final long STEP_MS = 100;   // at 1.5 dB a second that is 0.15 dB a step: too small to hear as steps
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable step = this::step;

    /** @return null when it worked, or a plain sentence saying why it did not. */
    public synchronized String apply(Settings s) { return apply(s, false); }

    /**
     * @param takeHoldAgain ask the phone for the effect afresh even if it looks fine (a new output may have come up
     *                      without it). The new hold is taken BEFORE the old one is let go, so there is no gap.
     */
    public synchronized String apply(Settings s, boolean takeHoldAgain) {
        try {
            if (!s.on) { release(); return null; }
            Mix wanted = s.mix();
            boolean alive = isRunning(), sameRoute = route == s.route;
            // A fresh start, or a different place for the sound to go (speaker <-> ears), begins from the phone's own
            // sound: the speaker's Louder must never arrive in somebody's ears.
            if (now == null || !alive || !sameRoute) now = wanted.resting();
            route = s.route;
            DynamicsProcessing old = null;
            if (dp != null && (!alive || takeHoldAgain || builtWithShape != s.shapeOn)) { old = dp; unhook(old); dp = null; }
            if (dp == null) {
                builtWithShape = s.shapeOn;
                DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        CHANNELS,
                        s.shapeOn, BANDS, // station 1: tone shape, six bands, ONLY when the chart is on
                        true, 2,         // station 2: leveler, two bands (bass, and everything above it)
                        false, 0,        // no second tone station
                        true             // station 3: the ceiling
                ).setMbcAllChannelsTo(leveler(now)).setLimiterAllChannelsTo(ceiling(now)).build();
                try {
                    dp = new DynamicsProcessing(PRIORITY, 0, cfg);   // session 0 = the whole phone
                } finally {
                    if (old != null) try { old.release(); } catch (Throwable ignored) {}
                }
                // 👂 hear it when control or the on-switch is taken away (these arrive on the main thread)
                dp.setControlStatusListener((effect, granted) -> {
                    if (!granted) tell("another app took control of the phone's sound effect");
                });
                dp.setEnableStatusListener((effect, enabled) -> {
                    if (!enabled) tell("the phone switched the sound effect off");
                });
            }

            // --- station 1: tone shape, per ear (not in the path at all when the chart is off) ---
            float[] edges = HearingShape.bandTopEdgesHz();
            for (int ear = 0; ear < CHANNELS && s.shapeOn; ear++) {
                float[] boost = HearingShape.boostsDb(s.chart[ear], s.maxBoostDb);
                DynamicsProcessing.Eq eq = new DynamicsProcessing.Eq(true, true, BANDS);
                for (int i = 0; i < BANDS; i++) eq.setBand(i, new DynamicsProcessing.EqBand(true, edges[i], boost[i]));
                dp.setPreEqByChannelIndex(ear, eq);
            }

            // --- stations 2 and 3: start walking from what is playing now to what was asked for ---
            send(now);
            walkTo(wanted);
            // 🔎 one line that says every setting in use, so "adb logcat -s ChaosComfort" can answer "what is it set to?"
            Log.i("ChaosComfort", "settings: " + s.route + (s.oldSound ? ", sound as in 0.7" : ", 0.8 sound") + ", leveler "
                    + (s.levelerOn ? new String[]{"Gentle", "Medium", "Strong"}[Leveler.clampStrength(s.strength)] : "off")
                    + ", ceiling " + s.ceilingDb + ", louder " + s.louder() + ", chart " + (s.shapeOn ? "on" : "off")
                    + ", volume shift " + s.volumeShiftDb + "; " + walkSeconds + " s to get there");

            dp.setEnabled(true);
            if (!dp.hasControl()) return "Another app is controlling the phone's sound effect right now.";
            return dp.getEnabled() ? null : "The phone accepted the settings but did not switch the effect on.";
        } catch (Throwable t) {
            release();
            String why = t.getMessage();
            return "This phone would not let Chaos Comfort shape its sound"
                    + (why == null || why.isEmpty() ? "." : " (" + why + ").");
        }
    }

    private void walkTo(Mix wanted) {
        from = now; target = wanted;
        walkSeconds = from.secondsTo(target);
        walkStarted = SystemClock.elapsedRealtime();
        main.removeCallbacks(step);
        main.postDelayed(step, STEP_MS);
    }

    private synchronized void step() {
        if (dp == null || target == null) return;
        float part = walkSeconds <= 0f ? 1f : (SystemClock.elapsedRealtime() - walkStarted) / 1000f / walkSeconds;
        try {
            now = from.towards(target, part);
            send(now);
            if (part < 1f) main.postDelayed(step, STEP_MS);
            else Log.i("ChaosComfort", "sound settled: " + route + ", lift " + now.liftDb + ", ceiling " + now.ceilingDb);
        } catch (Throwable t) {
            // the watchdog in SoundService notices within seconds and takes hold again
            Log.w("ChaosComfort", "could not take a loudness step: " + t);
        }
    }

    private void send(Mix m) {
        dp.setMbcAllChannelsTo(leveler(m));
        dp.setLimiterAllChannelsTo(ceiling(m));
    }

    /** Station 2. It stays in the path with the leveler switched off (no squeeze), because Louder lives here,
     *  in FRONT of the ceiling. The ceiling's own "post gain" would come after it, so that is always 0. */
    private static DynamicsProcessing.Mbc leveler(Mix m) {
        DynamicsProcessing.Mbc mbc = new DynamicsProcessing.Mbc(true, true, 2);
        mbc.setBand(0, band(Leveler.BASS_EDGE_HZ, m.bassRatio, m.bassThresholdDb, m));
        mbc.setBand(1, band(20000f, m.ratio, m.thresholdDb, m));
        return mbc;
    }

    private static DynamicsProcessing.MbcBand band(float topHz, float ratio, float thresholdDb, Mix m) {
        return new DynamicsProcessing.MbcBand(
                true,
                topHz,                           // this band covers every pitch up to here
                m.attackMs, m.releaseMs,         // how fast it takes hold, how slowly it lets go
                ratio,
                thresholdDb,
                Leveler.KNEE_DB,
                -90f, 1f,                        // no noise gate, no expander
                0f,
                m.liftDb);
    }

    /** Station 3: the ceiling. Always on. */
    private static DynamicsProcessing.Limiter ceiling(Mix m) {
        return new DynamicsProcessing.Limiter(
                true, true,
                0,                               // both ears linked: the ceiling moves them together
                1f,                              // attack 1 ms: as fast as this effect allows
                150f,                            // release 150 ms (60 ms rippled INSIDE bass notes: a
                                                 // 40 Hz note lasts 25 ms a cycle; 2026-12-18)
                Leveler.LIMITER_RATIO,
                m.ceilingDb,
                0f);                             // nothing may be turned up after the ceiling
    }

    /** Where the engine thinks the sound is going (null before the first start). */
    public synchronized Route route() { return route; }

    /** True only when the effect is on AND still ours: "enabled" alone kept saying Working after
     *  another app had quietly taken control (v0.1). */
    public synchronized boolean isRunning() {
        try { return dp != null && dp.getEnabled() && dp.hasControl(); } catch (Throwable t) { return false; }
    }

    private void tell(String why) {
        Watcher w;
        synchronized (this) { w = watcher; }
        if (w != null) w.lost(why);
    }

    /** Lets go of the phone's sound completely. After this, the phone sounds exactly as before. */
    public synchronized void release() {
        main.removeCallbacks(step);
        now = from = target = null;
        if (dp != null) {
            unhook(dp);
            try { dp.setEnabled(false); } catch (Throwable ignored) {}
            try { dp.release(); } catch (Throwable ignored) {}
            dp = null;
        }
    }

    /** Stop listening FIRST: letting go ourselves is not "the phone took it away", and hearing it that way would
     *  make putting it back loop forever. */
    private static void unhook(DynamicsProcessing d) {
        try { d.setControlStatusListener(null); } catch (Throwable ignored) {}
        try { d.setEnableStatusListener(null); } catch (Throwable ignored) {}
    }
}

package live.sentientsystems.comfysound;

import static org.junit.Assert.*;
import org.junit.Test;

/**
 * 🧪 The safety promises of this app, as tests that can fail.
 * If one of these goes red, the app is not allowed out of the house.
 */
public class ComfyMathsTest {

    // ---------- the hearing-chart tone shape ----------

    @Test public void a_flat_chart_changes_nothing() {
        for (int level : new int[]{0, 20, 40, 80}) {
            float[] b = HearingShape.boostsDb(new int[]{level, level, level, level, level, level}, 20f);
            for (float x : b) assertEquals("flat chart at " + level, 0f, x, 0.0001f);
        }
    }

    @Test public void the_pitch_that_needs_least_help_gets_zero() {
        float[] b = HearingShape.boostsDb(new int[]{10, 10, 20, 40, 60, 70}, 20f);
        assertEquals(0f, b[0], 0.0001f);
        assertEquals(0f, b[1], 0.0001f);
        assertEquals(5f, b[2], 0.0001f);     // half of (20 - 10)
        assertEquals(15f, b[3], 0.0001f);    // half of (40 - 10)
        assertEquals(20f, b[4], 0.0001f);    // half of (60 - 10) is 25, capped at 20
        assertEquals(20f, b[5], 0.0001f);
    }

    @Test public void no_boost_ever_passes_the_cap_or_goes_below_zero() {
        int[][] charts = {
            {0, 0, 0, 0, 0, 120}, {120, 0, 120, 0, 120, 0}, {-10, -10, 0, 5, 999, -999}, {30, 35, 45, 60, 75, 90}};
        for (float cap : new float[]{0f, 6f, 12f, 20f, 500f}) {
            for (int[] c : charts) {
                for (float x : HearingShape.boostsDb(c, cap)) {
                    assertTrue("boost " + x + " under zero", x >= 0f);
                    assertTrue("boost " + x + " over cap " + cap, x <= Math.min(cap, HearingShape.ABSOLUTE_MAX_BOOST_DB) + 0.0001f);
                }
            }
        }
    }

    @Test public void a_cap_of_zero_means_no_change_at_all() {
        for (float x : HearingShape.boostsDb(new int[]{0, 10, 30, 50, 70, 90}, 0f)) assertEquals(0f, x, 0.0001f);
    }

    @Test public void better_than_average_hearing_is_never_cut_or_boosted() {
        for (float x : HearingShape.boostsDb(new int[]{-10, -5, -10, -5, -10, -5}, 20f)) assertEquals(0f, x, 0.0001f);
    }

    @Test(expected = IllegalArgumentException.class)
    public void a_chart_with_the_wrong_number_of_pitches_is_refused() {
        HearingShape.boostsDb(new int[]{10, 20, 30}, 12f);
    }

    @Test public void band_edges_rise_and_sit_between_the_chart_pitches() {
        float[] e = HearingShape.bandTopEdgesHz();
        assertEquals(HearingShape.FREQS.length, e.length);
        for (int i = 0; i < e.length - 1; i++) {
            assertTrue(e[i] > HearingShape.FREQS[i]);
            assertTrue(e[i] < HearingShape.FREQS[i + 1]);
            assertTrue(e[i] < e[i + 1]);
        }
        assertEquals(20000f, e[e.length - 1], 0.0001f);
    }

    // ---------- the leveler and the ceiling ----------
    //
    // 📜 CHANGED IN 0.8, and why. These tests used to promise "the lift is never more than 5 dB" and "the ceiling goes up
    // to -1". Both promises were kept, and together they made the app turn loud sound DOWN by 6 to 17 dB, which is no
    // safety at all for somebody whose volume is already at the top. The new promises are: never quieter than off (up to
    // the loud point), a firm end to every lift, no lift left over for sound that is already loud, everything behind the
    // ceiling, and no change faster than a fixed speed.

    private static final Route[] ROUTES = {Route.EARS, Route.SPEAKER};
    private static Mix mix(int strength, Route r, float ceiling, int louder, float shift) {
        return Mix.wanted(false, true, strength, r, ceiling, louder, shift);
    }

    @Test public void steady_sound_up_to_the_loud_point_is_never_quieter_than_with_comfort_off() {
        for (Route r : ROUTES) for (int st = 0; st <= 2; st++) for (int more = 0; more <= Leveler.LOUDER_MAX; more++) {
            Mix m = mix(st, r, Leveler.CEILING_MAX_DB, more, 0f);
            for (float in = -90f; in <= Leveler.LOUD_POINT_DB; in += 0.25f)
                assertTrue(r + " strength " + st + " louder " + more + " in " + in + " out " + m.steadyOutDb(in),
                        m.steadyOutDb(in) >= in - 0.001f);
        }
    }

    @Test public void zero_point_seven_would_fail_that_promise() {   // proof the test above can go red
        Mix old = Mix.wanted(true, true, Leveler.MEDIUM, Route.EARS, -6f, 0, 0f);
        assertTrue(old.steadyOutDb(-14f) < -14f - 5f);
    }

    @Test public void quiet_things_still_come_up_and_more_with_a_stronger_setting() {
        float lastGap = 40f;
        for (int st = 0; st <= 2; st++) {
            Mix m = mix(st, Route.EARS, Leveler.CEILING_MAX_DB, 0, 0f);
            assertTrue(m.steadyOutDb(-50f) >= -50f + 8f - 0.001f);
            float gap = m.steadyOutDb(-10f) - m.steadyOutDb(-50f);
            assertTrue("strength " + st + " gap " + gap, gap < lastGap);
            lastGap = gap;
        }
    }

    @Test public void every_lift_has_a_firm_end_and_is_used_up_by_the_loud_point() {
        for (int st = -3; st <= 9; st++) for (Route r : ROUTES) for (int more : new int[]{-5, 0, 4, 99}) {
            Mix m = mix(st, r, Leveler.CEILING_MAX_DB, more, 0f);
            assertTrue(m.liftDb >= 0f && m.liftDb <= Leveler.MAX_LIFT_DB + Leveler.LOUDER_MAX + 0.001f);
            assertEquals("only Louder is left for loud sound", Leveler.clampLouder(more), m.gainDb(Leveler.LOUD_POINT_DB), 0.001f);
        }
    }

    @Test public void nothing_steady_comes_out_more_than_a_decibel_over_the_ceiling() {
        for (boolean old : new boolean[]{false, true}) for (Route r : ROUTES) for (int st = 0; st <= 2; st++)
            for (int more = 0; more <= Leveler.LOUDER_MAX; more++)
                for (float c = Leveler.CEILING_MIN_DB; c <= Leveler.CEILING_MAX_DB; c += 1f)
                    for (float in = -90f; in <= 0f; in += 0.5f) {
                        float over = Mix.wanted(old, true, st, r, c, more, 0f).steadyOutDb(in) - c;
                        // the ceiling is 10 to 1, not a wall: the further below full scale it is set, the more can lean on it
                        assertTrue("over by " + over + " at ceiling " + c, over <= Math.max(1f, (-c + Leveler.LOUDER_MAX) / 10f));
                    }
    }

    @Test public void louder_goes_through_the_ceiling_and_never_loosens_it() {
        for (Route r : ROUTES) for (int st = 0; st <= 2; st++) {
            Mix before = mix(st, r, Leveler.CEILING_MAX_DB, 0, 0f);
            for (int more = 1; more <= Leveler.LOUDER_MAX; more++) {
                Mix m = mix(st, r, Leveler.CEILING_MAX_DB, more, 0f);
                assertTrue("ceiling", m.ceilingDb < before.ceilingDb);
                assertEquals("one step is one decibel", before.liftDb + 1f, m.liftDb, 0.001f);
                assertEquals("and it is heard", before.steadyOutDb(-25f) + 1f, m.steadyOutDb(-25f), 0.001f);
                for (float in = -60f; in <= 0f; in += 1f)   // against the ceiling there is nothing left to add
                    assertTrue("louder never makes anything noticeably quieter", m.steadyOutDb(in) > before.steadyOutDb(in) - 0.2f);
                before = m;
            }
        }
    }

    @Test public void louder_works_with_the_leveler_off_too() {
        assertEquals(-17f, Mix.wanted(false, false, 1, Route.EARS, -6f, 3, 0f).steadyOutDb(-20f), 0.001f);
        assertEquals(-20f, Mix.wanted(false, false, 1, Route.EARS, -6f, 0, 0f).steadyOutDb(-20f), 0.001f);
    }

    @Test public void a_ceiling_setting_outside_the_range_is_pulled_back_in() {
        assertEquals(Leveler.CEILING_MAX_DB, Leveler.clampCeiling(+12f), 0f);
        assertEquals("0.7's speaker setting", Leveler.CEILING_MAX_DB, mix(1, Route.SPEAKER, -1f, 0, 0f).ceilingDb, 0f);
        assertEquals(Leveler.CEILING_MIN_DB, Leveler.clampCeiling(-80f), 0f);
    }

    @Test public void louder_in_is_never_quieter_out() {
        for (int st = 0; st <= 2; st++) for (int more = 0; more <= Leveler.LOUDER_MAX; more++) {
            Mix m = mix(st, Route.EARS, Leveler.CEILING_MAX_DB, more, 0f);
            for (float in = -90f; in < 0f; in += 0.25f) assertTrue(m.steadyOutDb(in + 0.25f) >= m.steadyOutDb(in) - 0.0001f);
        }
    }

    @Test public void turned_down_volume_keeps_the_promise_against_the_turned_down_sound() {
        for (float shift : new float[]{-6f, -18f, -30f}) {
            Mix full = mix(1, Route.EARS, -6f, 2, 0f), low = mix(1, Route.EARS, -6f, 2, shift);
            for (float in = -60f; in <= 0f; in += 1f)
                assertEquals("same shape, just lower", full.steadyOutDb(in) + shift, low.steadyOutDb(in + shift), 0.001f);
        }
    }

    // ---------- an update, a setting or a new route never jumps ----------

    @Test public void after_an_update_it_still_sounds_exactly_like_zero_point_seven() {
        // 0.7's own numbers, written out by hand: threshold, main ratio, lift, ceiling
        float[][] ears = {{-30, 2, 5, -6}, {-35, 3, 5, -6}, {-40, 5, 5, -6}}, speaker = {{-25, 2, 5, -1}, {-25, 3, 5, -1}, {-30, 5, 5, -1}};
        for (Route r : ROUTES) for (int st = 0; st <= 2; st++) {
            float[] want = (r == Route.EARS ? ears : speaker)[st];
            Mix m = Mix.wanted(true, true, st, r, want[3], 0, 0f);
            assertArrayEquals(want, new float[]{m.thresholdDb, m.ratio, m.liftDb, m.ceilingDb}, 0.001f);
            assertEquals(50f, m.attackMs, 0f); assertEquals(500f, m.releaseMs, 0f);
            assertEquals(1f + (m.ratio - 1f) / 2f, m.bassRatio, 0.001f);
        }
    }

    @Test public void every_walk_between_two_sounds_is_slow_going_up_and_lands_exactly() {
        java.util.List<Mix> all = new java.util.ArrayList<>();
        for (Route r : ROUTES) for (int st = 0; st <= 2; st++) for (int more : new int[]{0, 4}) for (float shift : new float[]{0f, -18f}) {
            all.add(mix(st, r, -6f, more, shift));
            all.add(Mix.wanted(false, false, st, r, -12f, more, shift));
            all.add(Mix.wanted(true, true, st, r, -1f, more, shift));
        }
        int n = all.size();
        for (int i = 0; i < n; i++) all.add(all.get(i).resting());
        for (Mix a : all) for (Mix b : all) {
            float s = a.secondsTo(b), step = s / 50f;
            for (float in = -60f; in <= 0f; in += 5f) {
                float last = a.steadyOutDb(in);
                for (int k = 1; k <= 50; k++) {
                    Mix m = a.towards(b, k / 50f);
                    float out = m.steadyOutDb(in);
                    // gain and ceiling may both be rising, never together faster than the sum of the two speeds
                    assertTrue("rose " + (out - last) + " in " + step + " s", out - last <= 2f * Mix.UP_DB_PER_S * step + 0.01f);
                    last = out;
                }
                assertEquals(b.steadyOutDb(in), last, 0.001f);
            }
        }
    }

    @Test public void the_update_button_takes_several_seconds() {
        Mix before = Mix.wanted(true, true, Leveler.MEDIUM, Route.EARS, -6f, 0, 0f);
        assertTrue(before.secondsTo(mix(Leveler.MEDIUM, Route.EARS, -6f, 0, 0f)) > 5f);
    }

    @Test public void a_fresh_start_begins_with_the_phones_own_sound() {
        Mix m = mix(2, Route.EARS, -6f, 4, 0f).resting();
        for (float in = -60f; in <= -8f; in += 1f) assertEquals(in, m.steadyOutDb(in), 0.001f);
    }

    @Test public void the_volume_shift_only_ever_squeezes_more_and_is_bounded() {
        assertEquals("full volume: no shift", 0f, Volume.clampShift(0f), 0f);
        assertEquals("never a POSITIVE shift (that would loosen the ceiling)", 0f, Volume.clampShift(3f), 0f);
        assertEquals("volume 0 reports minus infinity: bounded", Volume.MAX_SHIFT_DB, Volume.clampShift(Float.NEGATIVE_INFINITY), 0f);
        assertEquals("a nonsense reading: no shift", 0f, Volume.clampShift(Float.NaN), 0f);
        assertEquals(-18f, Volume.clampShift(-18f), 0f);
    }
}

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

    @Test public void nothing_steady_ever_comes_out_above_the_ceiling() {
        for (int strength = 0; strength <= 2; strength++) {
            for (float ceiling = Leveler.CEILING_MIN_DB; ceiling <= Leveler.CEILING_MAX_DB; ceiling += 1f) {
                for (float in = -90f; in <= 0f; in += 0.5f) {
                    float out = Leveler.steadyOutDb(in, strength, ceiling);
                    assertTrue("in " + in + " strength " + strength + " ceiling " + ceiling + " gave " + out,
                            out <= ceiling + 0.0001f);
                }
            }
        }
    }

    @Test public void a_ceiling_setting_outside_the_range_is_pulled_back_in() {
        assertEquals(Leveler.CEILING_MAX_DB, Leveler.clampCeiling(0f), 0.0001f);
        assertEquals(Leveler.CEILING_MAX_DB, Leveler.clampCeiling(+12f), 0.0001f);
        assertEquals(Leveler.CEILING_MIN_DB, Leveler.clampCeiling(-80f), 0.0001f);
        // and the steady output respects the pulled-in value, not the wild one
        assertTrue(Leveler.steadyOutDb(0f, Leveler.GENTLE, +12f) <= Leveler.CEILING_MAX_DB + 0.0001f);
    }

    @Test public void louder_in_is_never_quieter_out() {
        for (int strength = 0; strength <= 2; strength++) {
            float last = -999f;
            for (float in = -90f; in <= 0f; in += 0.25f) {
                float out = Leveler.steadyOutDb(in, strength, Leveler.CEILING_MAX_DB);
                assertTrue(out >= last - 0.0001f);
                last = out;
            }
        }
    }

    @Test public void stronger_settings_squeeze_the_gap_between_quiet_and_loud_more() {
        float gapBefore = 0f - (-50f);
        float lastGap = gapBefore;
        for (int strength = 0; strength <= 2; strength++) {
            float gap = Leveler.steadyOutDb(0f, strength, Leveler.CEILING_MAX_DB)
                      - Leveler.steadyOutDb(-50f, strength, Leveler.CEILING_MAX_DB);
            assertTrue("strength " + strength + " gap " + gap, gap < lastGap);
            lastGap = gap;
        }
    }

    @Test public void the_lift_for_quiet_sounds_is_capped() {
        for (int strength = -3; strength <= 9; strength++) {
            assertTrue(Leveler.makeupDb(strength) <= Leveler.MAX_MAKEUP_DB + 0.0001f);
            assertTrue(Leveler.makeupDb(strength) >= 0f);
        }
    }

    @Test public void the_bass_band_is_squeezed_less_but_never_turned_into_an_expander() {
        for (int st = Leveler.GENTLE; st <= Leveler.STRONG; st++) {
            float bass = Leveler.bassRatio(st), main = Leveler.ratio(st);
            assertTrue("bass squeezes no harder than the rest", bass <= main);
            assertTrue("a ratio under 1 would make loud bass LOUDER", bass >= 1f);
        }
    }

    @Test public void the_speaker_squeezes_less_but_lifts_no_more_than_the_cap() {
        for (int st = Leveler.GENTLE; st <= Leveler.STRONG; st++) {
            assertTrue("speaker threshold is at or above the ears'",
                    Leveler.thresholdDb(st, Route.SPEAKER) >= Leveler.thresholdDb(st, Route.EARS));
            assertTrue("the lift never passes the cap, on any route",
                    Leveler.makeupDb(st, Route.SPEAKER) <= Leveler.MAX_MAKEUP_DB
                    && Leveler.makeupDb(st, Route.EARS) <= Leveler.MAX_MAKEUP_DB);
        }
        assertEquals("ears keep the stricter ceiling", Leveler.CEILING_DEFAULT_DB, Leveler.defaultCeilingDb(Route.EARS), 0f);
    }

    @Test public void the_volume_shift_only_ever_squeezes_more_and_is_bounded() {
        assertEquals("full volume: no shift", 0f, Volume.clampShift(0f), 0f);
        assertEquals("never a POSITIVE shift (that would loosen the ceiling)", 0f, Volume.clampShift(3f), 0f);
        assertEquals("volume 0 reports minus infinity: bounded", Volume.MAX_SHIFT_DB, Volume.clampShift(Float.NEGATIVE_INFINITY), 0f);
        assertEquals("a nonsense reading: no shift", 0f, Volume.clampShift(Float.NaN), 0f);
        assertEquals(-18f, Volume.clampShift(-18f), 0f);
    }
}

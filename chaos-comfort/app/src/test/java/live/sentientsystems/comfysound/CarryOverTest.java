package live.sentientsystems.comfysound;

import static org.junit.Assert.*;
import android.content.SharedPreferences;
import java.util.*;
import org.junit.Test;

/** 🧳 What somebody set up in 0.8 is exactly what they have in 0.9. These key names are 0.8's, typed out on purpose:
 *  if somebody renames one, this goes red instead of a person's sound changing. */
public class CarryOverTest {

    private static Shelf from08() {
        Shelf p = new Shelf();
        p.all.put("oldSound", false); p.all.put("on", true); p.all.put("maxBoostDb", 9f);
        p.all.put("louder", 2); p.all.put("spk_louder", 4);
        p.all.put("levelerOn", true); p.all.put("strength", 2); p.all.put("ceilingDb", -10f); p.all.put("shapeOn", true);
        p.all.put("spk_levelerOn", false); p.all.put("spk_strength", 0); p.all.put("spk_ceilingDb", -6f); p.all.put("spk_shapeOn", false);
        for (int e = 0; e < 2; e++) for (int i = 0; i < 6; i++) p.all.put("chart_" + e + "_" + i, 10 * e + 5 * i);
        return p;
    }
    private static void same(Mix a, Mix b) {
        float[] x = {a.liftDb, a.bassThresholdDb, a.bassRatio, a.thresholdDb, a.ratio, a.ceilingDb, a.attackMs, a.releaseMs};
        float[] y = {b.liftDb, b.bassThresholdDb, b.bassRatio, b.thresholdDb, b.ratio, b.ceilingDb, b.attackMs, b.releaseMs};
        assertArrayEquals(x, y, 0f);
    }

    @Test public void everySettingFrom08IsStillThere() {
        Settings ears = Settings.read(from08(), Route.EARS, 0f), speaker = Settings.read(from08(), Route.SPEAKER, 0f);
        assertTrue(ears.on); assertFalse(ears.oldSound);
        assertTrue(ears.levelerOn); assertEquals(Leveler.STRONG, ears.strength); assertEquals(-10f, ears.ceilingDb, 0f);
        assertTrue(ears.shapeOn); assertEquals(9f, ears.maxBoostDb, 0f); assertEquals(2, ears.louder());
        assertFalse(speaker.levelerOn); assertEquals(Leveler.GENTLE, speaker.strength); assertFalse(speaker.shapeOn); assertEquals(4, speaker.louder());
        assertEquals(35, ears.chart[1][5]);
        // the numbers that reach the phone's effect, worked out from 0.8's rules by hand
        same(new Mix(15f, Leveler.thresholdDb(2), 2.5f, Leveler.thresholdDb(2), 2.5f, -10.5f, 3f, 2500f), ears.mix());
        same(new Mix(4f, Leveler.thresholdDb(0), 1f, Leveler.thresholdDb(0), 1f, -7f, 3f, 2500f), speaker.mix());
    }

    @Test public void thePicturesShowWhatWasChosen() {
        assertEquals(3, Words.evenChoice(Settings.read(from08(), Route.EARS, 0f)));
        assertEquals(0, Words.evenChoice(Settings.read(from08(), Route.SPEAKER, 0f)));
    }

    @Test public void readingAndSavingAgainChangesNothing() {
        for (Route r : Route.values()) {
            Shelf p = from08();
            Map<String, Object> before = new HashMap<>(p.all);
            Settings.read(p, r, 0f).write(p);
            assertEquals(before, p.all);
        }
    }

    @Test public void changingOnePlaceLeavesTheOtherAlone() {
        Shelf p = from08();
        Mix ears = Settings.read(p, Route.EARS, 0f).mix();
        Settings s = Settings.read(p, Route.SPEAKER, 0f);
        Words.chooseEven(s, 2); s.ceilingDb = -12f; s.louderSpeaker = 1;
        s.write(p);
        same(ears, Settings.read(p, Route.EARS, 0f).mix());
        assertEquals(2, Words.evenChoice(Settings.read(p, Route.SPEAKER, 0f)));
    }

    @Test public void aPhoneStillOnTheOldSoundStaysOnIt() {
        Shelf p = new Shelf();                      // 0.7 knew nothing about oldSound or louder
        p.all.put("on", true); p.all.put("strength", 1);
        assertTrue(Settings.read(p, Route.EARS, 0f).oldSound);
        assertFalse(Settings.read(new Shelf(), Route.EARS, 0f).oldSound);   // and a brand-new phone is not "updated"
    }

    @Test public void offKeepsTheStrengthForNextTime() {
        Settings s = new Settings();
        Words.chooseEven(s, 3); Words.chooseEven(s, 0);
        assertFalse(s.levelerOn); assertEquals(Leveler.STRONG, s.strength);
    }

    @Test public void theBigWordNeverClaimsMoreThanIsTrue() {
        for (boolean on : new boolean[]{true, false}) for (boolean running : new boolean[]{true, false})
            for (boolean waited : new boolean[]{true, false}) for (String problem : new String[]{null, "No."}) {
                Words w = Words.now(on, running, waited, problem, false, true);
                if (w.big.equals("On")) assertTrue(on && running && problem == null);
                if (problem != null) assertEquals("No.", w.sentence);
            }
        assertEquals(Words.STUCK, Words.now(true, false, true, null, false, true).state);
    }

    /** A pretend version of the little file Android keeps settings in. */
    private static final class Shelf implements SharedPreferences, SharedPreferences.Editor {
        final Map<String, Object> all = new HashMap<>();
        @SuppressWarnings("unchecked") private <T> T get(String k, T d) { return all.containsKey(k) ? (T) all.get(k) : d; }
        public Map<String, ?> getAll() { return all; }
        public String getString(String k, String d) { return get(k, d); }
        public Set<String> getStringSet(String k, Set<String> d) { return get(k, d); }
        public int getInt(String k, int d) { return get(k, d); }
        public long getLong(String k, long d) { return get(k, d); }
        public float getFloat(String k, float d) { return get(k, d); }
        public boolean getBoolean(String k, boolean d) { return get(k, d); }
        public boolean contains(String k) { return all.containsKey(k); }
        public Editor edit() { return this; }
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        private Editor put(String k, Object v) { all.put(k, v); return this; }
        public Editor putString(String k, String v) { return put(k, v); }
        public Editor putStringSet(String k, Set<String> v) { return put(k, v); }
        public Editor putInt(String k, int v) { return put(k, v); }
        public Editor putLong(String k, long v) { return put(k, v); }
        public Editor putFloat(String k, float v) { return put(k, v); }
        public Editor putBoolean(String k, boolean v) { return put(k, v); }
        public Editor remove(String k) { all.remove(k); return this; }
        public Editor clear() { all.clear(); return this; }
        public boolean commit() { return true; }
        public void apply() {}
    }
}

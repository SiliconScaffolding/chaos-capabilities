package live.sentientsystems.comfysound;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 🗒️ Settings: what the person chose, remembered on this phone only.
 * Nothing here ever leaves the phone. There is no account and no network permission in this app.
 */
public final class Settings {
    private static final String FILE = "comfy_sound";

    public boolean on = false;                 // the big switch
    public boolean levelerOn = true;           // even out loud and quiet
    public int strength = Leveler.MEDIUM;
    public float ceilingDb = Leveler.CEILING_DEFAULT_DB;
    public boolean shapeOn = false;            // the hearing-chart tone shape
    public float maxBoostDb = 12f;
    /** chart[0] = left ear, chart[1] = right ear; six numbers each (250..8000 Hz). */
    public int[][] chart = new int[2][HearingShape.FREQS.length];

    public static Settings load(Context c) {
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        Settings s = new Settings();
        s.on = p.getBoolean("on", false);
        s.levelerOn = p.getBoolean("levelerOn", true);
        s.strength = p.getInt("strength", Leveler.MEDIUM);
        s.ceilingDb = Leveler.clampCeiling(p.getFloat("ceilingDb", Leveler.CEILING_DEFAULT_DB));
        s.shapeOn = p.getBoolean("shapeOn", false);
        s.maxBoostDb = Math.max(0f, Math.min(HearingShape.ABSOLUTE_MAX_BOOST_DB, p.getFloat("maxBoostDb", 12f)));
        for (int ear = 0; ear < 2; ear++) {
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                s.chart[ear][i] = p.getInt("chart_" + ear + "_" + i, 0);
            }
        }
        return s;
    }

    public void save(Context c) {
        SharedPreferences.Editor e = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit();
        e.putBoolean("on", on).putBoolean("levelerOn", levelerOn).putInt("strength", strength)
         .putFloat("ceilingDb", ceilingDb).putBoolean("shapeOn", shapeOn).putFloat("maxBoostDb", maxBoostDb);
        for (int ear = 0; ear < 2; ear++) {
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                e.putInt("chart_" + ear + "_" + i, chart[ear][i]);
            }
        }
        e.apply();
    }
}

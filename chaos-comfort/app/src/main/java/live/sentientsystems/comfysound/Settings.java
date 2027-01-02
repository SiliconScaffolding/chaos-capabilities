package live.sentientsystems.comfysound;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 🗒️ Settings: what the person chose, remembered on this phone only.
 * Nothing here ever leaves the phone. There is no account and no network permission in this app.
 *
 * 📢🎧 Two sets (Ren, 2026-12-18 11:43: "headset vs. speaker is the way to go"): the leveler,
 * its strength, the ceiling and the chart switch are kept SEPARATELY for the phone's speaker and
 * for things you wear (Route.java). load() gives the set for wherever the sound is going now.
 * The ears set keeps the original key names, so nothing chosen before 0.4 is lost; the speaker
 * set's keys start with "spk_". The big switch, the chart numbers and the boost cap are shared.
 */
public final class Settings {
    private static final String FILE = "comfy_sound";

    public Route route = Route.EARS;           // which set these are (decided at load)
    /** 🔉 not stored: how far the phone's volume already turned the sound down (Volume.java) */
    public float volumeShiftDb = 0f;
    public boolean on = false;                 // the big switch
    public boolean levelerOn = true;           // even out loud and quiet
    public int strength = Leveler.MEDIUM;
    public float ceilingDb = Leveler.CEILING_MAX_DB;
    /** ➕ Louder steps (0 to 4), one number per route, both always loaded so the screen can show both. */
    public int louderEars = 0, louderSpeaker = 0;
    public int louder() { return route == Route.SPEAKER ? louderSpeaker : louderEars; }
    /** 🕰️ true on a phone that was updated from 0.7 and has not tapped "Use the louder sound" yet (Leveler.Old). */
    public boolean oldSound = false;
    public boolean shapeOn = false;            // the hearing-chart tone shape
    public float maxBoostDb = 12f;
    /** chart[0] = left ear, chart[1] = right ear; six numbers each (250..8000 Hz). */
    public int[][] chart = new int[2][HearingShape.FREQS.length];

    /** The settings for wherever the sound is going right now: what the sound effect uses. */
    public static Settings load(Context c) { return load(c, Route.now(c)); }

    /** The settings for one place, in use or not: what the screen uses when you look at the other one. */
    public static Settings load(Context c, Route route) {
        return read(c.getSharedPreferences(FILE, Context.MODE_PRIVATE), route, Volume.shiftDb(c, route));
    }

    /** Has anybody ever changed anything on this phone? (false = brand new) */
    public static boolean usedBefore(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE).contains("on"); }

    static Settings read(SharedPreferences p, Route route, float volumeShiftDb) {
        Settings s = new Settings();
        s.route = route;
        s.volumeShiftDb = volumeShiftDb;
        s.on = p.getBoolean("on", false);
        s.levelerOn = p.getBoolean(s.key("levelerOn"), true);
        s.strength = p.getInt(s.key("strength"), Leveler.MEDIUM);
        s.ceilingDb = Leveler.Old.clampCeiling(p.getFloat(s.key("ceilingDb"), Leveler.Old.defaultCeilingDb(s.route)));
        s.louderEars = Leveler.clampLouder(p.getInt("louder", 0));
        s.louderSpeaker = Leveler.clampLouder(p.getInt("spk_louder", 0));
        // "on" is written by every version the first time anything is changed, so a phone that has it and has never
        // heard of oldSound came from an earlier version: keep its sound until the person says otherwise
        s.oldSound = p.getBoolean("oldSound", p.contains("on"));
        s.shapeOn = BuildConfig.CHART && p.getBoolean(s.key("shapeOn"), false);
        s.maxBoostDb = Math.max(0f, Math.min(HearingShape.ABSOLUTE_MAX_BOOST_DB, p.getFloat("maxBoostDb", 12f)));
        for (int ear = 0; ear < 2; ear++) {
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                s.chart[ear][i] = p.getInt("chart_" + ear + "_" + i, 0);
            }
        }
        return s;
    }

    /** The numbers these settings ask the phone's sound effect for. */
    public Mix mix() { return Mix.wanted(oldSound, levelerOn, strength, route, ceilingDb, louder(), volumeShiftDb); }

    /** The stored name of a per-route setting: the ears set keeps the original names. */
    private String key(String name) { return route == Route.SPEAKER ? "spk_" + name : name; }

    public void save(Context c) { write(c.getSharedPreferences(FILE, Context.MODE_PRIVATE)); }

    void write(SharedPreferences p) {
        SharedPreferences.Editor e = p.edit();
        e.putBoolean("oldSound", oldSound).putInt("louder", louderEars).putInt("spk_louder", louderSpeaker);
        e.putBoolean("on", on).putFloat("maxBoostDb", maxBoostDb)
         .putBoolean(key("levelerOn"), levelerOn).putInt(key("strength"), strength)
         .putFloat(key("ceilingDb"), ceilingDb);
        if (BuildConfig.CHART) e.putBoolean(key("shapeOn"), shapeOn);   // the chart-less build leaves that choice as it was
        for (int ear = 0; ear < 2; ear++) {
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                e.putInt("chart_" + ear + "_" + i, chart[ear][i]);
            }
        }
        e.apply();
    }
}

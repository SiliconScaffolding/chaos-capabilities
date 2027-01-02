package live.sentientsystems.comfysound;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

/**
 * 📢🎧 Route: where the phone's sound is going right now, in the two kinds that need different
 * settings.
 *
 * Ren, 2026-12-18 11:43, after 0.3 really ran on the phone speaker: "it way over lowers the volume
 * so you can't use it to bounce around the house with the speaker going", and the decision:
 * "headset vs. speaker [settings] is the way to go." The speaker is the fill-the-room case, at
 * arm's length or across a room; earbuds and hearing aids sit IN the ear, where the gentle ceiling
 * matters most. So each kind keeps its own settings, and the right ones apply by themselves when
 * the sound moves (SoundService re-applies on every route change).
 *
 * The rule: ask the phone where its sound is REALLY going (Android 13 and up). Until 0.7 this only asked "is anything
 * you wear connected?", so a call put on speakerphone while hearing aids were connected got the EARS settings, the
 * quieter ones, on the speaker. Older phones can't answer that question, so they keep the old rule: anything worn is
 * connected means EARS. When in doubt it says EARS.
 */
public enum Route {
    SPEAKER("📢 the phone's speaker"),
    EARS("🎧 earbuds and hearing aids");

    /** What the screen calls it. */
    public final String words;

    Route(String words) { this.words = words; }

    public static Route now(Context c) {
        try {
            for (int type : typesInUse(c)) if (isWorn(type)) return EARS;
            return SPEAKER;
        } catch (Throwable t) {
            return EARS;   // can't tell: take the safer side
        }
    }

    /** The kinds of output the phone's sound is going to. During a call Android moves ordinary sound to wherever the
     *  call is, and this follows it. */
    private static List<Integer> typesInUse(Context c) {
        AudioManager am = c.getSystemService(AudioManager.class);
        List<Integer> types = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33) {
            for (AudioDeviceInfo d : am.getAudioDevicesForAttributes(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())) types.add(d.getType());
        }
        if (types.isEmpty()) for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) types.add(d.getType());
        return types;
    }

    /** The device type music goes to among the worn outputs, or TYPE_BUILTIN_SPEAKER if none
     *  (Volume.java). A Bluetooth aid shows up TWICE, as SCO (calls) and A2DP (music).
     *  SCO is only picked if nothing else is there. */
    public static int wornType(Context c) {
        int fallback = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
        try {
            for (int t : typesInUse(c)) {
                if (!isWorn(t)) continue;
                if (t == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) { fallback = t; continue; }
                return t;
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private static boolean isWorn(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case AudioDeviceInfo.TYPE_BLE_HEADSET:
            case AudioDeviceInfo.TYPE_BLE_SPEAKER:      // LE Audio hearing aids can report as this
            case AudioDeviceInfo.TYPE_BLE_BROADCAST:    // Auracast
            case AudioDeviceInfo.TYPE_HEARING_AID:      // ASHA hearing aids
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
                return true;
            default:
                return false;
        }
    }
}

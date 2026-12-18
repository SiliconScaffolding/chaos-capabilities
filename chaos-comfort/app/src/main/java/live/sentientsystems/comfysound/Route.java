package live.sentientsystems.comfysound;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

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
 * The rule, kept simple on purpose: if anything you wear is connected (Bluetooth, hearing aids,
 * a wired or USB headset), the sound is going to your EARS; otherwise it's the SPEAKER. When in
 * doubt it says EARS, because that is the side with the stricter ceiling.
 */
public enum Route {
    SPEAKER("📢 the phone's speaker"),
    EARS("🎧 earbuds and hearing aids");

    /** What the screen calls it. */
    public final String words;

    Route(String words) { this.words = words; }

    public static Route now(Context c) {
        try {
            AudioManager am = c.getSystemService(AudioManager.class);
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                if (isWorn(d.getType())) return EARS;
            }
            return SPEAKER;
        } catch (Throwable t) {
            return EARS;   // can't tell: take the safer side
        }
    }

    /** The device type music goes to among the worn outputs, or TYPE_BUILTIN_SPEAKER if none
     *  (Volume.java). A Bluetooth aid shows up TWICE, as SCO (calls) and A2DP (music): Ren's
     *  Phonaks were "7:R-Phonak 8:R-Phonak". SCO is only picked if nothing else is there. */
    public static int wornType(Context c) {
        int fallback = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
        try {
            AudioManager am = c.getSystemService(AudioManager.class);
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int t = d.getType();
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

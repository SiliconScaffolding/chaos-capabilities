package live.sentientsystems.comfysound;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

/**
 * 🔉 Volume: how far the phone's own volume has already turned the sound down BEFORE it reaches
 * Chaos Comfort, so the leveler can measure against the real song, not the turned-down copy.
 *
 * Why (2026-12-18): on Ren's Phonak hearing aids "the quiet vs. loud is still pretty big". The
 * phone's sound system (dumpsys media.audio_flinger, read-only) showed the music track at -18 dB
 * port volume on the Bluetooth (A2DP) output, applied before our effect: the leveler saw every song
 * 18 dB quieter, its threshold acted 18 dB too high, and it barely squeezed. Ren (11:52): "it needs
 * to be able to adjust even with volume down", with no calibration step. Simulated on 40 s of music:
 * at -18 dB the leveling went from 10.7 dB apart (barely anything) back to 5.4, the same as at full
 * volume, with zero clipping.
 *
 * ONLY where the evidence says volume comes first: classic Bluetooth, wired and USB headsets. The
 * phone SPEAKER's track showed 0 dB port volume (its volume is applied later, in the hardware), and
 * LE Audio hearing aids set volume inside the aid, so shifting there would squeeze twice. If this
 * guess is ever wrong, the effect is a squeeze that is too strong: quieter, never louder. At full volume the
 * shift is 0, so it can't cost anything there.
 */
public final class Volume {
    private Volume() {}

    /** Never shift more than this, whatever the phone says (volume 0 reports minus infinity). */
    public static final float MAX_SHIFT_DB = -30f;

    /** dB to move the leveler's threshold and the ceiling by: 0 or negative. */
    public static float shiftDb(Context c, Route route) {
        if (route != Route.EARS) return 0f;
        try {
            AudioManager am = c.getSystemService(AudioManager.class);
            int type = Route.wornType(c);
            if (!comesFirst(type)) return 0f;
            int index = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            float db = am.getStreamVolumeDb(AudioManager.STREAM_MUSIC, index, type);
            return clampShift(db);
        } catch (Throwable t) {
            return 0f;   // can't tell: no shift, exactly 0.4's behaviour
        }
    }

    /** Pure maths, tested: a real number between MAX_SHIFT_DB and 0. */
    public static float clampShift(float db) {
        if (Float.isNaN(db) || db > 0f) return 0f;
        return Math.max(MAX_SHIFT_DB, db);
    }

    /** Outputs where the phone turns the volume down in software, before the effect. */
    static boolean comesFirst(int deviceType) {
        switch (deviceType) {
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
                return true;
            default:
                return false;
        }
    }
}

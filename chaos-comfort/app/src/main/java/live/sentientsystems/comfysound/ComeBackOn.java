package live.sentientsystems.comfysound;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 🔁 ComeBackOn: if the switch says on, it stays on through an UPDATE and a phone RESTART.
 *
 * Why (2026-12-18): installing 0.2 over a running 0.1 killed the service, the saved switch still
 * said on, and nothing started it again, so Ren's hearing-aid test ran with no ceiling and got
 * blasted. Android lets an app start its notification-service right after its own update
 * (MY_PACKAGE_REPLACED) and after the phone starts (BOOT_COMPLETED); both land here.
 */
public final class ComeBackOn extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        StayOff.sortOutConsent(c);
        if (!Settings.load(c).on) return;
        Log.i("ChaosComfort", "coming back on after " + i.getAction());
        try {
            SoundService.requestApply(c);
        } catch (Throwable t) {
            // the phone refused a background start: the screen will start it the next time it opens
            Log.e("ChaosComfort", "could not come back on by itself: " + t);
        }
    }
}

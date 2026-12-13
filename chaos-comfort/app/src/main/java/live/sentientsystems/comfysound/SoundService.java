package live.sentientsystems.comfysound;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * 🔔 SoundService: keeps the sound shaping alive after the app's screen is closed.
 *
 * Android only lets an app keep working in the background if it shows a notification saying so.
 * That is this notification. It has one button, "Turn off", so the effect can be stopped from
 * the lock screen without opening anything.
 *
 * The last result (worked, or the reason it did not) is kept in `lastProblem` so the screen can
 * show it in plain words. A silent failure is the one thing this app must never have.
 */
public final class SoundService extends Service {
    public static final String ACTION_APPLY = "live.sentientsystems.comfysound.APPLY";
    public static final String ACTION_OFF   = "live.sentientsystems.comfysound.OFF";
    /** Broadcast (inside this app only) whenever the state changes, so the screen can redraw. */
    public static final String ACTION_STATE = "live.sentientsystems.comfysound.STATE";

    private static final String CHANNEL = "comfy_sound_running";
    private static final int NOTE_ID = 1;

    private static final SoundEngine ENGINE = new SoundEngine();
    private static volatile String lastProblem = null;

    public static boolean isRunning() { return ENGINE.isRunning(); }
    public static String lastProblem() { return lastProblem; }

    /** The one way anything else in the app asks for a change. */
    public static void requestApply(Context c) {
        Intent i = new Intent(c, SoundService.class).setAction(ACTION_APPLY);
        if (Settings.load(c).on) c.startForegroundService(i); else c.startService(i);
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_APPLY : intent.getAction();
        Settings s = Settings.load(this);
        if (ACTION_OFF.equals(action)) { s.on = false; s.save(this); }

        if (!s.on) {
            ENGINE.release();
            lastProblem = null;
            tellTheScreen();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        showRunningNote();
        lastProblem = ENGINE.apply(s);
        if (lastProblem != null) {
            // It did not take. Do not pretend: switch ourselves off and say why on the screen.
            s.on = false; s.save(this);
            tellTheScreen();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }
        tellTheScreen();
        return START_STICKY;   // if Android clears us out, come back with the same settings
    }

    @Override public void onDestroy() {
        ENGINE.release();
        tellTheScreen();
        super.onDestroy();
    }

    private void tellTheScreen() {
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
    }

    private void showRunningNote() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Chaos Comfort is on",
                    NotificationManager.IMPORTANCE_LOW);   // LOW = no sound, no buzz, no pop-up
            ch.setDescription("Shows while Chaos Comfort is shaping this phone's sound.");
            nm.createNotificationChannel(ch);
        }
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent off = PendingIntent.getService(this, 1,
                new Intent(this, SoundService.class).setAction(ACTION_OFF), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_note)
                .setContentTitle("Chaos Comfort is on")
                .setContentText("Tap to change it. The ceiling is on.")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Turn off", off).build())
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTE_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTE_ID, n);
        }
    }
}

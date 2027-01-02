package live.sentientsystems.comfysound;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.database.ContentObserver;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaRouter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

/**
 * 🔔 SoundService: keeps the sound shaping alive after the app's screen is closed.
 *
 * Android only lets an app keep working in the background if it shows a notification saying so.
 * That is this notification. It has one button, "Turn off", so the effect can be stopped from
 * the lock screen without opening anything.
 *
 * The last result (worked, or the reason it did not) is kept in `lastProblem` so the screen can
 * show it in plain words. A silent failure is the one thing this app must never have.
 *
 * 🐕 STAYING ON (Ren's first real test, 2026-12-18 11:14: it worked, then stopped after a few
 * verses). Two ways it can stop, and both are watched now:
 *   1. the phone takes the EFFECT away (another app asks for it harder, or the sound route
 *      changes, e.g. hearing aids connecting) while this service keeps running: a watchdog checks
 *      every 15 s and a route listener checks on every change, and both put it back;
 *   2. the phone kills the whole APP to save battery: the screen offers a one-tap exemption, and
 *      START_STICKY brings us back with the same settings if it happens anyway.
 * Every one of these events is written to the phone's log under the tag "ChaosComfort", so the
 * next time it stops, `adb logcat -s ChaosComfort` says which of the two it was.
 */
public final class SoundService extends Service {
    public static final String ACTION_APPLY = "live.sentientsystems.comfysound.APPLY";
    /** From the widget's own "Turn on": the person asked, so the saved switch goes on too. */
    public static final String ACTION_ON    = "live.sentientsystems.comfysound.ON";
    public static final String ACTION_OFF   = "live.sentientsystems.comfysound.OFF";
    /** Broadcast (inside this app only) whenever the state changes, so the screen can redraw. */
    public static final String ACTION_STATE = "live.sentientsystems.comfysound.STATE";

    private static final String CHANNEL = "comfy_sound_running";
    private static final int NOTE_ID = 1;

    private static final String TAG = "ChaosComfort";
    private static final long WATCH_EVERY_MS = 15_000;
    private static final long ROUTE_SETTLE_MS = 1_500;   // let a new route finish connecting first

    private static final SoundEngine ENGINE = new SoundEngine();
    private static volatile String lastProblem = null;
    private static volatile int putBack = 0;   // times we re-attached since the service started

    public static boolean isRunning() { return ENGINE.isRunning(); }
    private static volatile boolean alive = false;
    /** Is this service up at all, working or still trying? (isRunning = the sound effect is really on) */
    public static boolean isAlive() { return alive; }
    public static String lastProblem() { return lastProblem; }
    /** How many times the phone took the effect away and we put it back (shown on the screen). */
    public static int putBackCount() { return putBack; }

    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean watching = false;
    private long routesSince = 0;

    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            if (!Settings.load(SoundService.this).on) return;
            ComfortWidget.checkOnMeSoon(SoundService.this);
            if (!ENGINE.isRunning()) putItBack("watchdog: the effect was not working");
            else followTheSound("watchdog");
            main.postDelayed(this, WATCH_EVERY_MS);
        }
    };
    /** 🎧📢 If the sound now goes somewhere else, switch to that place's settings AT ONCE, starting from the phone's own
     *  sound. Plugging in, a call going to speakerphone and picking another output all end up here. */
    private void followTheSound(String why) {
        Settings s = Settings.load(this);
        if (!s.on || ENGINE.route() == null || s.route == ENGINE.route()) return;
        Log.i(TAG, "the sound moved to " + s.route + " (" + why + ")");
        if (ENGINE.apply(s) == null) appliedShift = s.volumeShiftDb;
        tellTheScreen();
    }
    private final Runnable moved = () -> followTheSound("call or output change");
    private final MediaRouter.SimpleCallback outputs = new MediaRouter.SimpleCallback() {
        @Override public void onRouteSelected(MediaRouter r, int type, MediaRouter.RouteInfo info) { main.post(moved); }
    };
    // Android 12 and up: a call starting, ending, or moving to speakerphone (kept as Object for older phones)
    private Object callMode, callDevice;

    private final Runnable routeChanged = () -> {
        // a new output can come up without our effect on it, so re-attach even if it looks fine
        if (Settings.load(this).on) putItBack("the sound route changed");
    };
    // 🔉 the volume buttons: the leveler's threshold follows the phone's volume (Volume.java), so a
    // volume change re-applies the settings in place (no let-go, so no gap in the ceiling)
    private float appliedShift = 0f;
    private final Runnable volumeChanged = () -> {
        Settings s = Settings.load(this);
        if (!s.on || Math.abs(s.volumeShiftDb - appliedShift) < 0.5f) return;
        String problem = ENGINE.apply(s);
        Log.i(TAG, "volume shift " + appliedShift + " -> " + s.volumeShiftDb + " dB"
                + (problem == null ? "" : " (could not apply: " + problem + ")"));
        if (problem == null) appliedShift = s.volumeShiftDb;
    };
    private final ContentObserver volumes = new ContentObserver(main) {
        @Override public void onChange(boolean selfChange) {
            main.removeCallbacks(volumeChanged);
            main.postDelayed(volumeChanged, 300);   // a held volume button fires many times
        }
    };

    private final AudioDeviceCallback routes = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] d) { routeEvent("added", d); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] d) { routeEvent("removed", d); }
    };

    @Override public void onCreate() {
        super.onCreate();
        alive = true;
        Log.i(TAG, "service created (pid " + android.os.Process.myPid() + ")");
        ENGINE.setWatcher(why -> main.post(() -> {
            Log.w(TAG, "effect lost: " + why);
            if (Settings.load(this).on) putItBack(why);
        }));
    }

    /** The one way anything else in the app asks for a change. */
    public static void requestApply(Context c) {
        Intent i = new Intent(c, SoundService.class).setAction(ACTION_APPLY);
        if (Settings.load(c).on) c.startForegroundService(i); else c.startService(i);
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) Log.w(TAG, "restarted by Android after the app was cleared out (START_STICKY)");
        String action = intent == null ? ACTION_APPLY : intent.getAction();
        Settings s = Settings.load(this);
        if (ACTION_OFF.equals(action)) { Log.i(TAG, "turned off from the notification"); s.on = false; s.save(this); }
        if (ACTION_ON.equals(action)) { Log.i(TAG, "turned on from the widget"); s.on = true; s.save(this); }

        if (!s.on) {
            stopWatching();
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
        startWatching();
        tellTheScreen();
        return START_STICKY;   // if Android clears us out, come back with the same settings
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        Log.i(TAG, "the app was swiped away from recents; the service carries on");
        super.onTaskRemoved(rootIntent);
    }

    /** the phone went from light to dark or back: the widget may be wearing the phone's choice */
    @Override public void onConfigurationChanged(android.content.res.Configuration now) { super.onConfigurationChanged(now); ComfortWidget.refresh(this); }

    @Override public void onDestroy() {
        Log.w(TAG, "service destroyed");
        alive = false;
        stopWatching();
        ENGINE.release();
        tellTheScreen();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ staying on

    private void startWatching() {
        if (watching) return;
        watching = true;
        main.postDelayed(watchdog, WATCH_EVERY_MS);
        routesSince = System.currentTimeMillis();
        getSystemService(AudioManager.class).registerAudioDeviceCallback(routes, main);
        appliedShift = Settings.load(this).volumeShiftDb;
        getSystemService(MediaRouter.class).addCallback(MediaRouter.ROUTE_TYPE_LIVE_AUDIO, outputs);
        if (Build.VERSION.SDK_INT >= 31) {
            AudioManager am = getSystemService(AudioManager.class);
            AudioManager.OnModeChangedListener m = mode -> moved.run();
            AudioManager.OnCommunicationDeviceChangedListener d = device -> moved.run();
            am.addOnModeChangedListener(getMainExecutor(), m);
            am.addOnCommunicationDeviceChangedListener(getMainExecutor(), d);
            callMode = m; callDevice = d;
        }
        getContentResolver().registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, volumes);
        Log.i(TAG, "watching; route " + Settings.load(this).route + ", volume shift " + appliedShift + " dB");
    }

    private void stopWatching() {
        if (!watching) return;
        watching = false;
        main.removeCallbacks(watchdog);
        main.removeCallbacks(routeChanged);
        main.removeCallbacks(volumeChanged);
        main.removeCallbacks(moved);
        try { getSystemService(MediaRouter.class).removeCallback(outputs); } catch (Throwable ignored) {}
        if (Build.VERSION.SDK_INT >= 31 && callMode != null) {
            AudioManager am = getSystemService(AudioManager.class);
            am.removeOnModeChangedListener((AudioManager.OnModeChangedListener) callMode);
            am.removeOnCommunicationDeviceChangedListener((AudioManager.OnCommunicationDeviceChangedListener) callDevice);
            callMode = callDevice = null;
        }
        try { getSystemService(AudioManager.class).unregisterAudioDeviceCallback(routes); } catch (Throwable ignored) {}
        try { getContentResolver().unregisterContentObserver(volumes); } catch (Throwable ignored) {}
    }

    private void routeEvent(String what, AudioDeviceInfo[] devices) {
        // registering reports every device that already exists as "added": that is not a change
        if (System.currentTimeMillis() - routesSince < 2_000) return;
        boolean output = false;
        StringBuilder names = new StringBuilder();
        for (AudioDeviceInfo d : devices) {
            if (!d.isSink()) continue;
            output = true;
            names.append(' ').append(d.getType()).append(':').append(d.getProductName());
        }
        if (!output) return;
        Log.i(TAG, "sound output " + what + ":" + names);
        main.post(moved);                                  // the right settings now
        main.removeCallbacks(routeChanged);
        main.postDelayed(routeChanged, ROUTE_SETTLE_MS);   // and a fresh hold once it has settled
    }

    /** Take hold again (the new hold first, then let go of the old one). If the phone says no, keep the honest "Not working" on screen
     *  and keep trying on the next watchdog tick, instead of switching off for good. */
    private void putItBack(String why) {
        Settings s = Settings.load(this);
        if (!s.on) return;
        String problem = ENGINE.apply(s, true);
        putBack++;
        if (problem == null) {
            appliedShift = s.volumeShiftDb;
            Log.i(TAG, "put back (" + why + "), " + putBack + " time(s) so far; route " + s.route
                    + ", volume shift " + s.volumeShiftDb + " dB");
            lastProblem = null;
        } else {
            Log.e(TAG, "could not put it back (" + why + "): " + problem);
            lastProblem = problem + " Trying again every few seconds.";
        }
        showRunningNote();
        tellTheScreen();
    }

    private void tellTheScreen() {
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
        ComfortWidget.refresh(this);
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
                .setContentText(lastProblem == null ? "Tap to change it. The sound limit is on."
                        : "Not working right now: trying again.")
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

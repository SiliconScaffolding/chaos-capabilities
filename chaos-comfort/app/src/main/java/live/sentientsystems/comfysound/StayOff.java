package live.sentientsystems.comfysound;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.service.notification.NotificationListenerService;
import java.text.DateFormat;
import java.util.*;

/**
 * 🛑▶️ StayOff: if it was quiet before you talked, it stays quiet after.
 *
 * Android only lets an app see and pause other players if it has "notification access", so that is the one switch
 * a person has to turn on. This class never looks at a notification: there is no onNotificationPosted in it, and the
 * manifest asks Android (12 and up) not to hand it any.
 * It also hears WHEN a microphone is in use (yes or no), never what is said; this app has no microphone permission.
 */
public final class StayOff extends NotificationListenerService {
    static final String FILE = "stay_off";
    private static final String TAG = "ChaosComfort";
    /** 📦 Apps that show video by themselves. We cannot see inside them, but we can say "it just updated, check your switch." */
    static final Map<String, String> VIDEO_APPS = Map.of("com.facebook.katana", "Facebook", "com.instagram.android", "Instagram",
            "com.zhiliaoapp.musically", "TikTok", "com.twitter.android", "X", "com.google.android.youtube", "YouTube", "com.reddit.frontpage", "Reddit");

    private final Bouncer bouncer = new Bouncer();
    private final Handler hands = new Handler(Looper.getMainLooper());
    private final Map<MediaSession.Token, Watched> watching = new HashMap<>();
    private AudioManager audio;
    private MediaSessionManager sessions;
    private Object onCall;   // AudioManager.OnModeChangedListener, only on Android 12 and up
    private boolean running, micOpen, inCall, devicesSettled;

    private static long now() { return SystemClock.elapsedRealtime(); }
    private SharedPreferences prefs() { return getSharedPreferences(FILE, MODE_PRIVATE); }
    static boolean allowed(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm.isNotificationListenerAccessGranted(new ComponentName(c, StayOff.class));
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, MODE_PRIVATE); }

    /** 🤝 The person read what this looks at and said yes IN THE APP (PageActivity's "Before you turn on Stay off"), and
     *  Android's switch is on. Both, or nothing is watched at all. */
    static boolean ready(Context c) { return allowed(c) && prefs(c).getBoolean("agreed", false); }

    /** Somebody who already had Stay off working before 0.9 said yes back then, so it keeps working for them. A brand-new
     *  install starts at "not yet". Decided once, the first time any part of the app runs. */
    static void sortOutConsent(Context c) {
        if (prefs(c).contains("agreed")) return;
        boolean updated = false;
        try {
            android.content.pm.PackageInfo i = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            updated = i.lastUpdateTime > i.firstInstallTime;
        } catch (Exception ignored) {}
        prefs(c).edit().putBoolean("agreed", updated && allowed(c)).commit();   // commit: ready() may be asked right after
    }

    /** The yes, from the button. If Android's switch was already on, start now. */
    static void agree(Context c) {
        prefs(c).edit().putBoolean("agreed", true).putBoolean("on", true).commit();
        StayOff s = connected;
        if (s != null) s.begin();
    }
    private static StayOff connected;

    private final MediaSessionManager.OnActiveSessionsChangedListener onSessions = this::watch;
    private final AudioManager.AudioRecordingCallback onMic = new AudioManager.AudioRecordingCallback() {
        @Override public void onRecordingConfigChanged(List<AudioRecordingConfiguration> c) { micOpen = c != null && !c.isEmpty(); talk(); }
    };
    /** 🔊 Another sound began (a message read aloud, a ringtone). Android says only that there is one and what kind, never whose or what. */
    private final AudioManager.AudioPlaybackCallback onSound = new AudioManager.AudioPlaybackCallback() {
        private List<AudioPlaybackConfiguration> before = new ArrayList<>();
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> c) {
            List<AudioPlaybackConfiguration> sounds = c == null ? new ArrayList<>() : new ArrayList<>(c);
            for (AudioPlaybackConfiguration s : sounds) if (!before.contains(s)) { bouncer.soundStarted(now()); break; }
            before = sounds;
        }
    };
    private final AudioDeviceCallback onDevice = new AudioDeviceCallback() {
        // Android calls this once at the start with everything already plugged in; that first list is not news.
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
            if (devicesSettled) for (AudioDeviceInfo d : added) if (d.isSink()) { bouncer.deviceConnected(now()); return; }
        }
    };
    private final BroadcastReceiver onUpdate = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String name = i.getData() == null ? null : VIDEO_APPS.get(i.getData().getSchemeSpecificPart());
            if (name != null && prefs().getBoolean("updates", true)) tell(name.hashCode(), name + " just updated", "Check that autoplay is still OFF before you scroll.");
        }
    };

    private void talk() { if (micOpen || inCall) bouncer.talkingStarted(now()); else bouncer.talkingEnded(now()); }

    @Override public void onListenerConnected() {
        connected = this;
        sortOutConsent(this);
        begin();
    }

    private void begin() {
        if (running || !prefs().getBoolean("agreed", false)) return;
        running = true;
        audio = getSystemService(AudioManager.class);
        sessions = getSystemService(MediaSessionManager.class);
        ComponentName me = new ComponentName(this, StayOff.class);
        sessions.addOnActiveSessionsChangedListener(onSessions, me, hands);
        watch(sessions.getActiveSessions(me));
        audio.registerAudioRecordingCallback(onMic, hands);
        audio.registerAudioPlaybackCallback(onSound, hands);
        if (Build.VERSION.SDK_INT >= 31) {
            AudioManager.OnModeChangedListener l = m -> { inCall = m != AudioManager.MODE_NORMAL; talk(); };
            audio.addOnModeChangedListener(getMainExecutor(), l);
            onCall = l;
        }
        audio.registerAudioDeviceCallback(onDevice, hands);
        hands.postDelayed(() -> devicesSettled = true, 1_500);
        IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(onUpdate, f, Context.RECEIVER_NOT_EXPORTED); else registerReceiver(onUpdate, f);
        android.util.Log.i(TAG, "StayOff: on guard");
    }
    @Override public void onListenerDisconnected() { connected = null; stopWatching(); }
    @Override public void onDestroy() { connected = null; stopWatching(); super.onDestroy(); }

    private void stopWatching() {
        if (!running) return;
        running = false; devicesSettled = false;
        sessions.removeOnActiveSessionsChangedListener(onSessions);
        audio.unregisterAudioRecordingCallback(onMic);
        audio.unregisterAudioPlaybackCallback(onSound);
        if (Build.VERSION.SDK_INT >= 31 && onCall != null) audio.removeOnModeChangedListener((AudioManager.OnModeChangedListener) onCall);
        audio.unregisterAudioDeviceCallback(onDevice);
        unregisterReceiver(onUpdate);
        for (Watched w : watching.values()) w.player.unregisterCallback(w);
        watching.clear();
    }

    private void watch(List<MediaController> list) {
        Set<MediaSession.Token> live = new HashSet<>();
        if (list != null) for (MediaController c : list) live.add(c.getSessionToken());
        for (Iterator<Watched> it = watching.values().iterator(); it.hasNext(); ) {
            Watched w = it.next();
            if (!live.contains(w.player.getSessionToken())) { w.player.unregisterCallback(w); bouncer.stopped(w.player.getPackageName(), now()); it.remove(); }
        }
        if (list != null) for (MediaController c : list) if (!watching.containsKey(c.getSessionToken())) {
            Watched w = new Watched(c);
            c.registerCallback(w, hands);
            watching.put(c.getSessionToken(), w);
            w.onPlaybackStateChanged(c.getPlaybackState());
        }
    }

    private final class Watched extends MediaController.Callback {
        final MediaController player;
        private boolean was = false;
        Watched(MediaController c) { player = c; }
        @Override public void onPlaybackStateChanged(PlaybackState s) {
            boolean on = s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING);
            if (on == was) return;
            was = on;
            String app = player.getPackageName();
            if (!on) bouncer.stopped(app, now());
            else if (prefs().getBoolean("on", true) && bouncer.startedShouldPause(app, now())) { player.getTransportControls().pause(); note(app); }
        }
    }

    /** 🧾 The receipts: what tried to start by itself, and when. Kept on this phone only. */
    private void note(String app) {
        String name = app;
        try { name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(app, 0)).toString(); } catch (Exception ignored) {}
        String line = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date()) + "  " + name;
        String[] old = prefs().getString("log", "").split("\n");
        StringBuilder all = new StringBuilder(line);
        for (int i = 0; i < Math.min(9, old.length); i++) if (!old[i].isEmpty()) all.append('\n').append(old[i]);
        prefs().edit().putString("log", all.toString()).putInt("count", prefs().getInt("count", 0) + 1).apply();
        android.util.Log.i(TAG, "StayOff: paused " + app);
    }

    private void tell(int id, String title, String words) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("updates", "Video apps that just updated", NotificationManager.IMPORTANCE_DEFAULT));
        nm.notify(id, new Notification.Builder(this, "updates").setSmallIcon(R.drawable.ic_note).setContentTitle(title).setContentText(words).setAutoCancel(true).build());
    }
}

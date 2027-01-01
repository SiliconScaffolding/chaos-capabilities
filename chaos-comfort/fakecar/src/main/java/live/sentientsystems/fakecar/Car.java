package live.sentientsystems.fakecar;
import android.app.Activity; import android.content.Intent; import android.media.*; import android.media.session.*; import android.os.*; import android.util.Log; import java.util.*;
/** 🚗 Does what the car does. adb: am start -n live.sentientsystems.fakecar/.Car --es do "play" | "stop" | "talk" | "send" (send = close the mic, then music starts itself).
 *  Or a whole drive with exact timing: --es do drive --ei n 1..7 (see drive() below). Every drive ends with a log line "RESULT". */
public class Car extends Activity {
    private MediaSession music; private AudioRecord mic; private final Handler h = new Handler(Looper.getMainLooper());
    private AudioTrack song;            // real (quiet hum) sound under the pretend music, because real music makes sound too
    private boolean isPlaying;
    /** 👀 What ANY ordinary app is shown about other apps' sounds. We log it to see whether "the same sound" is recognisable next time. */
    private final AudioManager.AudioPlaybackCallback seen = new AudioManager.AudioPlaybackCallback() {
        private List<AudioPlaybackConfiguration> before = new ArrayList<>();
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> c) {
            StringBuilder s = new StringBuilder();
            for (AudioPlaybackConfiguration p : c) s.append(before.contains(p) ? " same:" : " NEW:").append(p.getAudioAttributes().getUsage()).append('#').append(p.hashCode());
            before = new ArrayList<>(c); Log.i("FakeCar", "android shows" + (c.isEmpty() ? " nothing" : s));
        }
    };
    @Override protected void onDestroy() { getSystemService(AudioManager.class).unregisterAudioPlaybackCallback(seen); super.onDestroy(); }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getSystemService(AudioManager.class).registerAudioPlaybackCallback(seen, h); music = new MediaSession(this, "fake music");
        music.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { set(true, "asked to play"); }
            @Override public void onPause() { set(false, "PAUSED BY SOMEONE ELSE"); } });
        music.setActive(true); set(false, "start"); go(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); go(i); }
    private void go(Intent i) {
        String d = i.getStringExtra("do"); if (d == null) return;
        switch (d) {
            case "drive": drive(i.getIntExtra("n", 1)); break;
            case "play": set(true, "person pressed play"); break;
            case "stop": set(false, "person pressed pause"); break;
            case "talk": openMic(); break;
            case "send": closeMic(); at(400, () -> set(true, "CAR STARTED IT BY ITSELF"));
        }
    }
    private void openMic() { int n = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                mic = new AudioRecord(MediaRecorder.AudioSource.MIC, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, n); mic.startRecording(); Log.i("FakeCar", "mic open"); }
    private void closeMic() { if (mic != null) { mic.stop(); mic.release(); mic = null; } Log.i("FakeCar", "mic closed"); }
    private void at(long ms, Runnable r) { h.postDelayed(r, ms); }

    /** 🛣️ One whole drive. 1 = message read as assistant speech, 2 = message read as plain media, 3 = quiet all along, 4 = a person paused it,
     *  5 = message then the mic twice, 6 = like 1 but the message starts 0.2 s BEFORE the music pauses, 7 = like 4 but the pause button makes its tap click. */
    private void drive(int n) {
        Log.i("FakeCar", "DRIVE " + n);
        long t = 1_000;                                                     // when the (first) microphone opens
        if (n != 3) { set(true, "person pressed play"); t = n == 4 || n == 7 ? 14_000 : 9_200; }
        if (n == 1 || n == 2 || n == 5) { at(4_000, () -> set(false, "paused for a message")); at(4_200, () -> speak(n == 2 ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_ASSISTANT)); }
        if (n == 6) { at(4_000, () -> speak(AudioAttributes.USAGE_ASSISTANT)); at(4_200, () -> set(false, "paused for a message")); }
        if (n == 4 || n == 7) at(4_000, () -> { if (n == 7) getSystemService(AudioManager.class).playSoundEffect(AudioManager.FX_KEY_CLICK, 1f); set(false, "person pressed pause"); });
        at(t, this::openMic); at(t += 3_000, this::closeMic);
        if (n == 5) { at(t += 1_000, this::openMic); at(t += 3_000, this::closeMic); }
        at(t += 400, () -> set(true, "CAR STARTED IT BY ITSELF"));
        at(t += 2_000, () -> { Log.i("FakeCar", "RESULT drive " + n + ": music is " + (isPlaying ? "PLAYING" : "PAUSED")); set(false, "drive over"); });
    }

    /** 🗣️ Three seconds of sound standing in for a message read aloud. */
    private void speak(int usage) { Log.i("FakeCar", "message starts, usage " + usage); AudioTrack v = hum(usage, 300); v.play(); at(3_000, () -> { v.stop(); v.release(); Log.i("FakeCar", "message ends"); }); }

    /** One second of a soft tone, looped until stopped. */
    private static AudioTrack hum(int usage, int hz) {
        short[] wave = new short[16_000]; for (int k = 0; k < wave.length; k++) wave[k] = (short) (2_000 * Math.sin(2 * Math.PI * hz * k / 16_000));
        AudioTrack a = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(usage).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(16_000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(wave.length * 2).build();
        a.write(wave, 0, wave.length); a.setLoopPoints(0, wave.length, -1); return a;
    }
    private void set(boolean on, String why) {
        Log.i("FakeCar", (on ? "PLAYING: " : "quiet: ") + why);
        isPlaying = on; if (song == null) song = hum(AudioAttributes.USAGE_MEDIA, 200); if (on) song.play(); else song.pause();
        music.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE).setState(on ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, 0, 1f).build());
    }
}

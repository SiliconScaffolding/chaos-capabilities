package live.sentientsystems.fakecar;
import android.app.Activity; import android.content.Intent; import android.media.*; import android.media.session.*; import android.os.*; import android.util.Log;
/** 🚗 Does what the car does. adb: am start -n live.sentientsystems.fakecar/.Car --es do "play" | "stop" | "talk" | "send" (send = close the mic, then music starts itself). */
public class Car extends Activity {
    private MediaSession music; private AudioRecord mic; private final Handler h = new Handler(Looper.getMainLooper());
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); music = new MediaSession(this, "fake music");
        music.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { set(true, "asked to play"); }
            @Override public void onPause() { set(false, "PAUSED BY SOMEONE ELSE"); } });
        music.setActive(true); set(false, "start"); go(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); go(i); }
    private void go(Intent i) {
        String d = i.getStringExtra("do"); if (d == null) return;
        switch (d) {
            case "play": set(true, "person pressed play"); break;
            case "stop": set(false, "person pressed pause"); break;
            case "talk": int n = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                mic = new AudioRecord(MediaRecorder.AudioSource.MIC, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, n); mic.startRecording(); Log.i("FakeCar", "mic open"); break;
            case "send": if (mic != null) { mic.stop(); mic.release(); mic = null; } Log.i("FakeCar", "mic closed"); h.postDelayed(() -> set(true, "CAR STARTED IT BY ITSELF"), 400);
        }
    }
    private void set(boolean on, String why) {
        Log.i("FakeCar", (on ? "PLAYING: " : "quiet: ") + why);
        music.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE).setState(on ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, 0, 1f).build());
    }
}

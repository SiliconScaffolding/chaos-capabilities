package live.sentientsystems.comfysound;

import java.util.*;

/**
 * 🛑 The bouncer: decides whether something that just started playing was asked for.
 * No Android in here at all, so every rule can be tested. Times are in milliseconds.
 *
 * Ren, 2026-12-30, about Android Auto starting music after speech-to-text: "it decides you're done
 * and you would like your music back on. And no, I the fuck would not."
 *
 * THE RULE: if it was quiet before the microphone, the call, or the car, it stays quiet after.
 * And the person always wins: press play again a moment after a catch and it is let through.
 */
public final class Bouncer {
    static final long AFTER_TALKING = 8_000;   // how long after talking or a call we stay suspicious
    static final long AFTER_CAR = 20_000;      // how long after a car or speaker connects
    static final long LONG_TALK = 60_000;      // a microphone left open longer than this is not "just talking"
    static final long STUBBORN = 2_500;        // a restart this soon after a catch is the car trying again, not a person
    static final int MAX_CATCHES = 4;          // never fight forever

    private final Set<String> playing = new HashSet<>();
    private Set<String> playingBefore = new HashSet<>();
    private final Map<String, Long> lastCatch = new HashMap<>();
    private final Map<String, Integer> catches = new HashMap<>();
    private boolean talking = false;
    private long talkingSince = 0, watchUntil = 0;

    private void remember() { playingBefore = new HashSet<>(playing); catches.clear(); lastCatch.clear(); }

    /** The microphone opened, or a call began. Whoever is playing right now is allowed to come back afterwards. */
    public void talkingStarted(long now) {
        if (talking) return;
        remember(); talking = true; talkingSince = now;
    }

    public void talkingEnded(long now) {
        if (!talking) return;
        talking = false; watchUntil = Math.max(watchUntil, now + AFTER_TALKING);
    }

    /** A car, headset or speaker just connected. */
    public void deviceConnected(long now) {
        if (now >= watchUntil && !talking) remember();
        watchUntil = Math.max(watchUntil, now + AFTER_CAR);
    }

    public void stopped(String app) { playing.remove(app); }

    /** Something began to play. True means nobody asked for this: pause it. */
    public boolean startedShouldPause(String app, long now) {
        boolean suspicious = (now < watchUntil || (talking && now - talkingSince < LONG_TALK))
                && !playingBefore.contains(app) && !playing.contains(app);
        int n = catches.getOrDefault(app, 0);
        boolean carTryingAgain = lastCatch.containsKey(app) && now - lastCatch.get(app) < STUBBORN;
        if (suspicious && (n == 0 || carTryingAgain) && n < MAX_CATCHES) {
            catches.put(app, n + 1); lastCatch.put(app, now);
            return true;
        }
        playing.add(app);
        return false;
    }
}

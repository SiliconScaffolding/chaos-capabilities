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
 *
 * Ren, 2026-12-31, at a red light: "if I have music running and I have something come through that I need to
 * use voice for, it doesn't turn my music back on even if it had been running." The car pauses the music to
 * READ the message, and opens the microphone after, so at microphone time it looked quiet. Now a player that
 * another sound or the microphone cut off is remembered as INTERRUPTED, and may come back. A player that
 * stopped with no other sound beside it was stopped by a person, and may not.
 */
public final class Bouncer {
    static final long AFTER_TALKING = 8_000;   // how long after talking or a call we stay suspicious
    static final long AFTER_CAR = 20_000;      // how long after a car or speaker connects
    static final long LONG_TALK = 60_000;      // a microphone left open longer than this is not "just talking"
    static final long STUBBORN = 2_500;        // a restart this soon after a catch is the car trying again, not a person
    static final int MAX_CATCHES = 4;          // never fight forever

    static final long TOGETHER = 1_500;        // a stop and a new sound this close belong to each other
    static final long FORGET = 300_000;        // an interruption this old no longer excuses anything

    private final Set<String> playing = new HashSet<>();
    private final Map<String, Long> mayReturn = new HashMap<>();    // interrupted, not stopped by a person
    private final Map<String, Long> stoppedAt = new HashMap<>();
    private final Map<String, Long> lastCatch = new HashMap<>();
    private final Map<String, Integer> catches = new HashMap<>();
    private boolean talking = false;
    private long talkingSince = 0, watchUntil = 0, lastSound = -TOGETHER - 1;

    private static boolean near(long then, long now) { return now - then <= TOGETHER; }
    private void interruptionNow(long now) {
        for (String app : playing) mayReturn.put(app, now);
        for (Map.Entry<String, Long> e : stoppedAt.entrySet()) if (near(e.getValue(), now)) mayReturn.put(e.getKey(), now);
    }

    /** The microphone opened, or a call began. Whoever is playing, or was just cut off, may come back afterwards. */
    public void talkingStarted(long now) {
        if (talking) return;
        mayReturn.values().removeIf(t -> now - t > FORGET);
        interruptionNow(now); catches.clear(); lastCatch.clear();
        talking = true; talkingSince = now;
    }

    public void talkingEnded(long now) {
        if (!talking) return;
        talking = false; watchUntil = Math.max(watchUntil, now + AFTER_TALKING);
        mayReturn.replaceAll((app, t) -> now);   // a long call does not use up the music's turn
    }

    /** Some new sound began: a message read aloud, a ringtone, a direction. Whoever stopped right beside it was cut off by it. */
    public void soundStarted(long now) {
        lastSound = now;
        for (Map.Entry<String, Long> e : stoppedAt.entrySet()) if (near(e.getValue(), now)) mayReturn.put(e.getKey(), now);
    }

    /** A car, headset or speaker just connected. */
    public void deviceConnected(long now) {
        if (now >= watchUntil && !talking) { interruptionNow(now); catches.clear(); lastCatch.clear(); }
        watchUntil = Math.max(watchUntil, now + AFTER_CAR);
    }

    public void stopped(String app, long now) {
        if (!playing.remove(app)) return;        // one we paused ourselves: nobody was listening to it
        stoppedAt.put(app, now);
        if (talking || near(lastSound, now)) mayReturn.put(app, now); else mayReturn.remove(app);
    }

    /** Something began to play. True means nobody asked for this: pause it. */
    public boolean startedShouldPause(String app, long now) {
        boolean suspicious = (now < watchUntil || (talking && now - talkingSince < LONG_TALK))
                && !playing.contains(app) && !(mayReturn.containsKey(app) && (talking || now - mayReturn.get(app) <= FORGET));
        int n = catches.getOrDefault(app, 0);
        boolean carTryingAgain = lastCatch.containsKey(app) && now - lastCatch.get(app) < STUBBORN;
        if (suspicious && (n == 0 || carTryingAgain) && n < MAX_CATCHES) {
            catches.put(app, n + 1); lastCatch.put(app, now);
            return true;
        }
        playing.add(app); mayReturn.remove(app);
        return false;
    }
}

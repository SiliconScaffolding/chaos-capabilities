package live.sentientsystems.comfysound;

/**
 * 💬 Words: the big word and the sentence under the button. Plain Java, so the tests can hold them to the one rule that
 * matters most here: it may only say "On" while the effect is REALLY running.
 */
public final class Words {
    public static final int OFF = 0, WORKING = 1, STARTING = 2, STUCK = 3, REFUSED = 4;
    public final int state;
    public final String big, sentence, button;

    private Words(int state, String big, String sentence, String button) {
        this.state = state; this.big = big; this.sentence = sentence; this.button = button;
    }

    /** @param waited true once it has had a few seconds to start and still is not running */
    public static Words now(boolean on, boolean running, boolean waited, String problem, boolean oldSound, boolean evenOut) {
        if (problem != null) return new Words(REFUSED, "Not working", problem, on ? "Turn off" : "Try again");
        if (!on) return new Words(OFF, "Off", "Your phone sounds the way it always does.", "Turn on");
        if (!running && waited) return new Words(STUCK, "Not running", "It should be on, and it isn't. Tap to start it.", "Start it");
        if (!running) return new Words(STARTING, "Starting…", "One moment.", "Turn off");
        if (oldSound) return new Words(WORKING, "On", "It sounds the way it did before the update.", "Turn off");
        return new Words(WORKING, "On", evenOut ? "Bringing quiet sound up, and holding loud sound under a limit."
                : "Holding loud sound under a limit. Evening out is off.", "Turn off");
    }

    public static final String[] EVEN = {"Off", "A little", "Medium", "A lot"};
    /** 0 = off, 1 to 3 = Gentle, Medium, Strong: the same three strengths 0.8 had, with plainer names. */
    public static int evenChoice(Settings s) { return s.levelerOn ? Leveler.clampStrength(s.strength) + 1 : 0; }
    public static void chooseEven(Settings s, int choice) {
        s.levelerOn = choice > 0;
        if (choice > 0) s.strength = Leveler.clampStrength(choice - 1);   // "Off" keeps the strength for next time
    }

    public static String louder(int steps) {
        return steps == 0 ? "No extra" : steps + " of " + Leveler.LOUDER_MAX + (steps == Leveler.LOUDER_MAX ? ", the most" : "");
    }
}

package live.sentientsystems.comfysound;

import static org.junit.Assert.*;
import org.junit.Test;

/** 🎨 Can you read it, and can you find it? Measured for every set of colours, both looks (WCAG: words 4.5, edges 3). */
public class PaletteTest {
    private static final Palette[] ALL = {Palette.SOFT_DARK, Palette.SOFT_LIGHT, Palette.BOLD_DARK, Palette.BOLD_LIGHT, Palette.HIGH};
    private static final String[] NAMES = {"soft dark", "soft light", "bold dark", "bold light", "high contrast"};

    private static void atLeast(double want, String what, int a, int b) {
        double got = Palette.contrast(a, b);
        assertTrue(what + " is " + got + ", needs " + want, got >= want);
    }

    @Test public void theRulerItselfWorks() {
        assertEquals(21.0, Palette.contrast(0xFF000000, 0xFFFFFFFF), 0.01);
        assertEquals(1.0, Palette.contrast(0xFF777777, 0xFF777777), 0.001);
        assertEquals(4.48, Palette.contrast(0xFF777777, 0xFFFFFFFF), 0.01);   // the famous grey that just fails
    }

    @Test public void wordsCanBeRead() {
        for (int i = 0; i < ALL.length; i++) {
            Palette p = ALL[i]; String n = NAMES[i] + ": ";
            for (int behind : new int[]{p.bg, p.card, p.control}) atLeast(7, n + "words", p.ink, behind);
            for (int behind : new int[]{p.bg, p.card}) {
                atLeast(4.5, n + "quiet words", p.soft, behind);
                atLeast(4.5, n + "good", p.good, behind);
                atLeast(4.5, n + "warn", p.warn, behind);
                atLeast(4.5, n + "accent words", p.accent, behind);
            }
            atLeast(4.5, n + "button words", p.accentInk, p.accent);
            atLeast(4.5, n + "picked words", p.pickedInk, p.picked);
            for (int h : new int[]{p.heroA, p.heroB, Screen.mix(p.heroA, p.heroB, 0.5f)}) atLeast(4.5, n + "panel words", p.heroInk, h);
            atLeast(4.5, n + "panel button", p.heroButtonInk, p.heroButton);
        }
    }

    @Test public void thingsToPressCanBeFound() {
        for (int i = 0; i < ALL.length; i++) {
            Palette p = ALL[i]; String n = NAMES[i] + ": ";
            for (int behind : new int[]{p.bg, p.card}) {
                atLeast(3, n + "edge", p.edge, behind);
                atLeast(3, n + "ring of the picked one", p.pickedRing, behind);
            }
            atLeast(3, n + "panel button against panel", p.heroButton, p.heroA);
            atLeast(3, n + "panel button against panel", p.heroButton, p.heroB);
        }
    }

    @Test public void highContrastReallyIs() {
        atLeast(15, "high contrast words", Palette.HIGH.ink, Palette.HIGH.bg);
        atLeast(15, "high contrast quiet words", Palette.HIGH.soft, Palette.HIGH.card);
    }
}

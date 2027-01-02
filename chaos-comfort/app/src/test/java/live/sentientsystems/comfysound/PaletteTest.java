package live.sentientsystems.comfysound;

import static org.junit.Assert.*;
import org.junit.Test;

/** 🎨 Can you read it, and can you find it? Measured for every set of colours, both looks (WCAG: words 4.5, edges 3). */
public class PaletteTest {
    private static final Palette[] ALL = {Palette.SOFT_DARK, Palette.SOFT_LIGHT, Palette.BOLD_DARK, Palette.BOLD_LIGHT, Palette.HIGH, Palette.TAUPE_LIGHT, Palette.TAUPE_DARK};
    private static final String[] NAMES = {"soft dark", "soft light", "bold dark", "bold light", "high contrast", "taupe light", "taupe dark"};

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

    /** 🟫 Taupe's colours belong to the shared theme library (see Palette), so this writes down what each pair measures. */
    @Test public void taupeMeasured() {
        for (Palette p : new Palette[]{Palette.TAUPE_LIGHT, Palette.TAUPE_DARK}) {
            Object[][] pairs = {
                    {"words on the page", p.ink, p.bg, 4.5}, {"words on a card", p.ink, p.card, 4.5}, {"words on a button", p.ink, p.control, 4.5},
                    {"words in a number box", p.ink, p.field, 4.5}, {"quiet words on the page", p.soft, p.bg, 4.5}, {"quiet words on a card", p.soft, p.card, 4.5},
                    {"quiet words on a button", p.soft, p.control, 4.5}, {"words on the chosen one / switch knob", p.pickedInk, p.picked, 4.5},
                    {"good news on the page", p.good, p.bg, 4.5}, {"good news on a card", p.good, p.card, 4.5}, {"needs-you words on the page", p.warn, p.bg, 4.5},
                    {"strong border on the page", p.edge, p.bg, 3.0}, {"strong border on a card", p.edge, p.card, 3.0},
                    {"chosen one on the page", p.picked, p.bg, 3.0}, {"chosen one next to an ordinary button", p.picked, p.control, 3.0},
                    {"focus ring on the page", p.focus, p.bg, 3.0}, {"focus ring on a card", p.focus, p.card, 3.0}, {"focus ring against a button", p.focus, p.control, 3.0},
                    {"strong border against its own button (shown, not required)", p.edge, p.control, 0.0}};
            for (Object[] x : pairs) System.out.printf("TAUPE %s  %-60s %.2f%n", p.light ? "light" : "dark ", x[0], Palette.contrast((int) x[1], (int) x[2]));
            for (Object[] x : pairs) atLeast((double) x[3], "taupe " + x[0], (int) x[1], (int) x[2]);
        }
    }

    /** 🏠 The widget, in every look and every state. */
    @Test public void widgetCanBeReadAndFound() {
        for (int i = 0; i < ALL.length; i++) for (boolean bold : new boolean[]{true, false}) for (int state = 0; state <= Words.REFUSED; state++) {
            if (bold != (ALL[i] == Palette.BOLD_DARK || ALL[i] == Palette.BOLD_LIGHT) && ALL[i] != Palette.HIGH) continue;
            WidgetColours w = new WidgetColours(ALL[i], bold, state);
            String n = "widget, " + NAMES[i] + ": ";
            for (int behind : new int[]{w.back, w.fade, Screen.mix(w.back, w.fade, 0.5f)}) {
                atLeast(4.5, n + "words", w.ink, behind);
                atLeast(4.5, n + "quiet words", w.soft, behind);
                atLeast(4.5, n + "the big word", w.state, behind);
                atLeast(3, n + "button edge", w.edge, behind);
                atLeast(3, n + "chosen button", w.pickedEdge, behind);
                if (bold) atLeast(4.5, n + "button words on the panel", w.faceInk, behind);
            }
            if (!bold) atLeast(4.5, n + "button words", w.faceInk, w.face);
            atLeast(4.5, n + "chosen words", w.pickedInk, w.picked);
        }
    }

    /** 🪟 the see-through widget over the worst wallpapers: pure white (and black, and two loud ones), at every step. */
    @Test public void glassCanBeReadOverAnyWallpaper() {
        for (Palette p : new Palette[]{Palette.BOLD_DARK, Palette.SOFT_DARK, Palette.TAUPE_DARK, Palette.HIGH}) for (int step = 1; step <= 4; step++) {
            WidgetColours w = new WidgetColours(p, step);
            double worst = 21;
            for (int paper : new int[]{0xFFFFFFFF, 0xFF000000, 0xFFFFE000, 0xFF00FFD0}) for (int panel : new int[]{w.back, w.fade}) {
                int behind = Screen.mix(paper, panel, Glass.PANEL[step] / 255f);          // the panel over the wallpaper
                int glass = Screen.mix(behind, w.face, Glass.BUTTON[step] / 255f);        // a button or patch over that
                worst = Math.min(worst, Palette.contrast(w.ink, glass));
            }
            System.out.printf("GLASS %s step %d: words at least %.2f%n", p == Palette.BOLD_DARK ? "bold " : p == Palette.SOFT_DARK ? "soft " : p == Palette.TAUPE_DARK ? "taupe" : "high ", step, worst);
            assertTrue("glass step " + step + " is " + worst, worst >= 4.5);
            atLeast(4.5, "chosen words on glass", w.pickedInk, w.picked);
        }
    }

    @Test public void highContrastReallyIs() {
        atLeast(15, "high contrast words", Palette.HIGH.ink, Palette.HIGH.bg);
        atLeast(15, "high contrast quiet words", Palette.HIGH.soft, Palette.HIGH.card);
    }
}

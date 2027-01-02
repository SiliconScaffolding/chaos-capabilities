package live.sentientsystems.comfysound;

import android.content.Context;

/**
 * 🪟 How see-through the home-screen widget is (Ren, 2027-01-01: widgets on a real phone are "really, really bright").
 * Five steps, with the same names and the same fading as the Table app's widget, so a stack of ours matches.
 *
 * "Solid" is the look exactly as chosen. From the first step on it is always DARK glass, also for a light look: pale
 * glass over a dark photo would take the words with it. Words that sit straight on the panel get a dark patch of their
 * own, because at the last step there is no panel. The chosen "Even it out" never fades, so you can always find it.
 * Plain numbers; PaletteTest measures the words over a white wallpaper, which is the worst one there is.
 */
final class Glass {
    private Glass() {}
    static final String[] NAMES = {"Solid", "A little see-through", "Half", "Mostly clear", "Clear"};
    /** how solid each thing is at each step, 0 to 255: the panel, and the buttons and patches */
    static final int[] PANEL = {255, 190, 128, 64, 0}, BUTTON = {255, 230, 204, 178, 153};
    /** the glass itself gets darker as it gets clearer. Purple is the Table widget's; brown is for Taupe. */
    private static final int[] PURPLE = {0, 0x52398F, 0x452E7C, 0x2C1B57, 0x1A0F30}, BROWN = {0, 0x3A2C1F, 0x2E2117, 0x241A11, 0x1E150E};

    static int step(Context c) { return clamp(Look.prefs(c).getInt("widgetGlass", 0)); }
    static void set(Context c, int step) {
        Look.prefs(c).edit().putInt("widgetGlass", clamp(step)).apply();
        ComfortWidget.refresh(c);
    }
    static int clamp(int step) { return Math.max(0, Math.min(4, step)); }

    static int colour(Palette dark, int step) {
        if (dark == Palette.HIGH) return 0xFF000000;
        return 0xFF000000 | (dark == Palette.TAUPE_DARK ? BROWN : PURPLE)[clamp(step)];
    }
}

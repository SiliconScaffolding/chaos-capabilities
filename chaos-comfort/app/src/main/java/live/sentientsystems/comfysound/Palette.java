package live.sentientsystems.comfysound;

/**
 * 🎨 Palette: every colour the screens use, as plain numbers, so a plain test can measure the contrast
 * (PaletteTest). Names say what a colour is FOR, the same way our shared theme library (chaos-themes) does.
 *
 * Where they come from: SOFT dark is Nova's Lavender Sky (designed by Nova, OpenAI GPT); SOFT light is Ren's
 * Lavender Garden; BOLD dark is Ace's room. A few shades were moved so that every pair passes here.
 */
public final class Palette {
    /** page, cards on it, words, quieter words, edges you must be able to find */
    public final int bg, card, ink, soft, edge;
    /** something you can press; the same thing once it is picked */
    public final int control, picked, pickedInk, pickedRing;
    /** the main colour, and words on top of it */
    public final int accent, accentInk;
    /** "working" and "something needs you" */
    public final int good, warn;
    /** the top panel of the Bold look: from, to, words, its button, words on that button */
    public final int heroA, heroB, heroInk, heroButton, heroButtonInk;
    /** decorative lines; the thick ring around whatever a keyboard or switch device is on; the inside of a number box */
    public final int line, focus, field;
    public final boolean light;

    private Palette(boolean light, int... c) {
        this.light = light;
        bg = o(c[0]); card = o(c[1]); ink = o(c[2]); soft = o(c[3]); edge = o(c[4]);
        control = o(c[5]); picked = o(c[6]); pickedInk = o(c[7]); pickedRing = o(c[8]);
        accent = o(c[9]); accentInk = o(c[10]); good = o(c[11]); warn = o(c[12]);
        heroA = o(c[13]); heroB = o(c[14]); heroInk = o(c[15]); heroButton = o(c[16]); heroButtonInk = o(c[17]);
        line = c.length > 18 ? o(c[18]) : Screen.mix(edge, card, 0.65f);
        focus = c.length > 19 ? o(c[19]) : pickedRing;
        field = c.length > 20 ? o(c[20]) : control;
    }
    private static int o(int rgb) { return 0xFF000000 | rgb; }

    public static final Palette SOFT_DARK = new Palette(false,
            0x171221, 0x241B32, 0xFFF5E9, 0xD2BFDC, 0x9A80AA,
            0x30243F, 0x4F3766, 0xFFF6EF, 0xCBB4FF,
            0xCBB4FF, 0x171221, 0x9FE0C3, 0xF5D28A,
            0x3A2853, 0x3A2853, 0xFFF5E9, 0xCBB4FF, 0x171221);
    public static final Palette SOFT_LIGHT = new Palette(true,
            0xF3F0FF, 0xFFFFFF, 0x2E1F4F, 0x5B4A85, 0x8567C7,
            0xF3EEFF, 0xDDD1FE, 0x35196F, 0x6D28D9,
            0x6D28D9, 0xFFFFFF, 0x0F6A33, 0x8A3E05,
            0xE3D9FF, 0xE3D9FF, 0x2E1F4F, 0x6D28D9, 0xFFFFFF);
    public static final Palette BOLD_DARK = new Palette(false,
            0x0D0A14, 0x1C1030, 0xF1ECFF, 0xC3B5EE, 0x8061C4,
            0x271847, 0x0E5C63, 0xFFFFFF, 0x5EE6E0,
            0x5EE6E0, 0x071B1E, 0x5EE6E0, 0xFFC857,
            0x4C1D95, 0x9D1F74, 0xFFFFFF, 0xFFFFFF, 0x3B1178);
    public static final Palette BOLD_LIGHT = new Palette(true,
            0xFFFBF7, 0xFFFFFF, 0x24123F, 0x5A4A75, 0x8466B8,
            0xF7F1FF, 0xC9F3EE, 0x0A3F45, 0x0B7A78,
            0x0B6E6C, 0xFFFFFF, 0x0B6E6C, 0x8A3E05,
            0x5B21B6, 0xA3227A, 0xFFFFFF, 0xFFFFFF, 0x3B1178);
    /** One high-contrast set for both looks: black, white and yellow, with a white edge around everything. */
    public static final Palette HIGH = new Palette(false,
            0x000000, 0x000000, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF,
            0x000000, 0xFFEB3B, 0x000000, 0xFFFFFF,
            0xFFEB3B, 0x000000, 0x7CFFB2, 0xFFC857,
            0x000000, 0x000000, 0xFFFFFF, 0xFFEB3B, 0x000000,
            0xFFFFFF, 0xFF80FF, 0x000000);

    /**
     * 🟫 TAUPE. The colours live in our shared theme library, not here. To carry a later change over, copy the values again:
     *   light: chaos-themes rooms/taupe.json       last changed in commit a98a95e (library read at e1113e2, 2027-01-01)
     *   dark:  chaos-themes rooms/taupe-dark.json  last changed in commit e1113e2
     * Which room colour fills which slot, in order:
     *   bg, surface, ink, inkMuted, fieldBorder / control, accent, accentInk, accent / accent, accentInk, success, warning /
     *   (the Bold panel's five, unused in Taupe: bg, bg, ink, accent, accentInk) / border, focusRing, field
     * The chosen one wears accent + accentInk, not the room's "pressed": in the light room "pressed" is nearly the same as
     * an ordinary button, and in Taupe the chosen one has to be plainly inverted. (In the dark room they are the same colour.)
     */
    public static final Palette TAUPE_LIGHT = new Palette(true,
            0xE7E3D9, 0xF2EFE8, 0x39342D, 0x574F44, 0x937C53,
            0xDBD4C7, 0x5D564B, 0xFFFFFF, 0x5D564B,
            0x5D564B, 0xFFFFFF, 0x125E32, 0x7F3803,
            0xE7E3D9, 0xE7E3D9, 0x39342D, 0x5D564B, 0xFFFFFF,
            0x937C53, 0x5D564B, 0xFBF9F4);
    public static final Palette TAUPE_DARK = new Palette(false,
            0x1E150E, 0x2A1E14, 0xECDCC6, 0xCDBCA6, 0xA48A6F,
            0x3A2C1F, 0xE2C49C, 0x1E150E, 0xE2C49C,
            0xE2C49C, 0x1E150E, 0xA9CF9F, 0xF0C070,
            0x1E150E, 0x1E150E, 0xECDCC6, 0xE2C49C, 0x1E150E,
            0xA48A6F, 0xF2C88F, 0x2B2017);

    /** How far apart two colours are, 1 to 21 (the formula from the web accessibility rules, WCAG). */
    public static double contrast(int a, int b) {
        double x = bright(a), y = bright(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }
    private static double bright(int c) { return 0.2126 * part(c >> 16) + 0.7152 * part(c >> 8) + 0.0722 * part(c); }
    private static double part(int v) {
        double s = (v & 255) / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}

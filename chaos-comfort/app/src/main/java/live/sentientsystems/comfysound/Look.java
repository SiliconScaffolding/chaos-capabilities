package live.sentientsystems.comfysound;

import android.app.UiModeManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;

/**
 * 👗 Look: how the app is dressed. Kept in its own little file on the phone ("screen"), well away from the sound
 * settings, so nothing in here can ever change what anybody hears.
 */
public final class Look {
    private Look() {}
    private static final String FILE = "screen";

    /** The shapes of the app. SOFT: a round button and calm cards. BOLD: a colourful panel and big pictures.
     *  TAUPE (Ren, 2027-01-01: "for those who don't like fun (or need things not round with emoji)"): square, plain, still.
     *  Same features in all three, never fewer. */
    public static final int SOFT = 0, BOLD = 1, TAUPE = 2;
    /** 👈 What people see until they choose (Ren, 2027-01-01: "What if we have soft and bold as options with light and dark?") */
    public static final int FIRST = BOLD;

    public static final int LIKE_PHONE = 0, LIGHT = 1, DARK = 2, HIGH_CONTRAST = 3;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }
    public static int shape(Context c) { return prefs(c).getInt("shape", FIRST); }
    public static int colours(Context c) { return prefs(c).getInt("colours", LIKE_PHONE); }

    public static Palette palette(Context c) { return palette(c, shape(c), colours(c)); }

    /** The colours any choice WOULD give, so the little pictures can show it before it is picked. */
    static Palette palette(Context c, int shape, int want) {
        if (want == HIGH_CONTRAST || (want == LIKE_PHONE && phoneWantsContrast(c))) return Palette.HIGH;
        boolean dark = want == DARK || (want == LIKE_PHONE
                && (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        if (shape == TAUPE) return dark ? Palette.TAUPE_DARK : Palette.TAUPE_LIGHT;
        if (shape == BOLD) return dark ? Palette.BOLD_DARK : Palette.BOLD_LIGHT;
        return dark ? Palette.SOFT_DARK : Palette.SOFT_LIGHT;
    }

    /** Android 14 and up have a contrast setting. Its top step gets our high-contrast colours without asking twice. */
    private static boolean phoneWantsContrast(Context c) {
        if (Build.VERSION.SDK_INT < 34) return false;
        UiModeManager m = c.getSystemService(UiModeManager.class);
        return m != null && m.getContrast() >= 0.9f;
    }

    /** Changes whenever the screen has to be drawn again in different clothes. */
    static String fingerprint(Context c) { return shape(c) + "/" + System.identityHashCode(palette(c)); }
}

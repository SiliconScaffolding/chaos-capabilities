package live.sentientsystems.comfysound;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 🧱 Screen: what every screen of the app is made from. Built in code, no layout files and no extra libraries.
 *
 * Accessibility choices, on purpose:
 *   - everything you can press is at least 56dp tall, and grows with the phone's font size
 *   - nothing moves, nothing flashes, nothing plays a sound by itself (so there is no motion to switch off)
 *   - colour is never the ONLY signal: a picked thing also gets a tick, a ring, and words a screen reader says
 *   - at very large font sizes, things that sit side by side go under each other instead of being squeezed
 */
abstract class Screen extends Activity {
    protected Palette c;
    private String wearing;
    /** Things that re-read the saved settings and the REAL state, and put them on the screen. */
    protected final List<Runnable> refreshers = new ArrayList<>();
    /** true while the screen is being filled in, so that doesn't count as somebody changing something */
    protected boolean loading = false;

    protected abstract void build(LinearLayout page);
    /** The colour behind the clock at the top. */
    protected int topColour() { return c.bg; }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        c = Look.palette(this);
        wearing = Look.fingerprint(this);
        LinearLayout page = column();
        build(page);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.addView(page);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(c.bg);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        View strip = new View(this);
        strip.setBackgroundColor(topColour());
        root.addView(strip, new FrameLayout.LayoutParams(-1, 0));
        setContentView(root);

        // the phone's own bars: our colours behind them, and icons you can see on those colours
        boolean darkIcons = Palette.contrast(topColour(), 0xFF000000) > Palette.contrast(topColour(), 0xFFFFFFFF);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, all) -> {
                Insets i = all.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                scroll.setPadding(i.left, i.top, i.right, i.bottom);
                strip.getLayoutParams().height = i.top;
                strip.requestLayout();
                return WindowInsets.CONSUMED;
            });
            WindowInsetsController bars = getWindow().getInsetsController();
            int top = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS, bottom = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (bars != null) bars.setSystemBarsAppearance((darkIcons ? top : 0) | (c.light ? bottom : 0), top | bottom);
        } else {
            root.setSystemUiVisibility((darkIcons ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0) | (c.light ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        }
        getWindow().setStatusBarColor(topColour());
        getWindow().setNavigationBarColor(c.bg);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!wearing.equals(Look.fingerprint(this))) { recreate(); return; }
        refresh();
    }

    protected void refresh() {
        loading = true;
        for (Runnable r : refreshers) r.run();
        loading = false;
    }

    // ------------------------------------------------------------------ sizes

    protected int dp(float n) { return (int) (n * getResources().getDisplayMetrics().density + 0.5f); }
    /** Big letters or a narrow screen: put things under each other instead of beside each other. */
    protected boolean roomy(int widthNeededDp) {
        float font = Math.max(1f, getResources().getConfiguration().fontScale);
        return getResources().getConfiguration().screenWidthDp >= widthNeededDp * font;
    }
    /** Space at the sides: 20dp on a phone, more on a tablet so lines never get too long to read. */
    protected int side() { return dp(Math.max(20, (getResources().getConfiguration().screenWidthDp - 600) / 2f)); }

    // ------------------------------------------------------------------ words and boxes

    protected LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    protected LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    protected static LinearLayout.LayoutParams wide() { return new LinearLayout.LayoutParams(-1, -2); }
    protected static LinearLayout.LayoutParams share() { return new LinearLayout.LayoutParams(0, -2, 1f); }
    protected LinearLayout.LayoutParams below(int gapDp) { LinearLayout.LayoutParams p = wide(); p.topMargin = dp(gapDp); return p; }

    protected TextView text(String words, float sp, int colour, boolean bold) {
        TextView t = new TextView(this);
        t.setText(words);
        t.setTextSize(sp);
        t.setTextColor(colour);
        t.setLineSpacing(0, 1.15f);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return t;
    }
    protected TextView heading(String words, float sp) {
        TextView t = text(words, sp, c.ink, true);
        t.setAccessibilityHeading(true);
        return t;
    }

    protected GradientDrawable box(int fill, float radiusDp, int line, float lineDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (lineDp > 0) g.setStroke(dp(lineDp), line);
        return g;
    }
    /** The same box, with the phone's ordinary soft touch ripple. */
    protected Drawable pressable(GradientDrawable face, int ink) {
        return new RippleDrawable(ColorStateList.valueOf((ink & 0xFFFFFF) | 0x33000000), face, null);
    }

    protected LinearLayout card() {
        LinearLayout l = column();
        l.setPadding(dp(18), dp(16), dp(18), dp(18));
        l.setBackground(box(c.card, 26, c == Palette.HIGH ? c.edge : mix(c.edge, c.card, 0.65f), c == Palette.HIGH ? 2 : 1));
        return l;
    }
    /** A quiet decorative line colour: part of the way from a to b. */
    static int mix(int a, int b, float p) {
        int r = 0xFF;
        for (int s = 16; s >= 0; s -= 8) r = (r << 8) | (int) (((a >> s) & 255) * (1 - p) + ((b >> s) & 255) * p);
        return r;
    }

    /** In the song pictures: the part that was brought up. */
    protected int lifted(boolean picked) {
        if (c == Palette.HIGH) return picked ? 0xFF6B5B00 : c.accent;
        return c.light ? (picked ? c.pickedRing : c.accent) : c.good;
    }

    protected ImageView icon(int id, int colour, int sizeDp) {
        ImageView v = new ImageView(this);
        v.setImageResource(id);
        v.setImageTintList(ColorStateList.valueOf(colour));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    // ------------------------------------------------------------------ things you press

    protected Button pill(String words, int fill, int ink, int line, Runnable go) {
        Button b = new Button(this);
        b.setText(words);
        b.setTextSize(18);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        b.setTextColor(ink);
        b.setMinHeight(dp(56));
        b.setPadding(dp(22), dp(12), dp(22), dp(12));
        b.setStateListAnimator(null);
        b.setBackground(pressable(box(fill, 28, line, line == fill ? 0 : 2), ink));
        b.setOnClickListener(v -> go.run());
        return b;
    }
    protected Button mainButton(String words, Runnable go) { return pill(words, c.accent, c.accentInk, c.accent, go); }
    protected Button quietButton(String words, Runnable go) { return pill(words, c.control, c.ink, c.edge, go); }

    /** A round button with a picture in it and words for a screen reader. */
    protected ImageView round(int iconId, String says, int fill, int ink, int line, Runnable go) {
        ImageView v = icon(iconId, ink, 56);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        v.setContentDescription(says);
        v.setPadding(dp(15), dp(15), dp(15), dp(15));
        v.setBackground(pressable(box(fill, 28, line, line == fill ? 0 : 2), ink));
        v.setOnClickListener(x -> go.run());
        v.setFocusable(true);
        speakAs(v, Button.class, null);
        return v;
    }

    /** Tells a screen reader what kind of thing this is, and (for choices) whether it is picked. */
    protected static void speakAs(View v, Class<?> kind, java.util.function.BooleanSupplier picked) {
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo n) {
                super.onInitializeAccessibilityNodeInfo(host, n);
                n.setClassName(kind.getName());
                if (picked != null) { n.setCheckable(true); n.setChecked(picked.getAsBoolean()); }
            }
        });
    }

    /** One of several choices, only one at a time: a picture, a word, and a tick when it is the one. */
    protected final class Choice extends LinearLayout {
        final ImageView tick;
        final List<TextView> words = new ArrayList<>();
        final List<ImageView> icons = new ArrayList<>();
        final float radius;
        boolean picked = false;
        Runnable onPaint = () -> {};
        Choice(float radius, String says, Runnable pick) {
            super(Screen.this);
            this.radius = radius;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setMinimumHeight(dp(56));
            setPadding(dp(10), dp(12), dp(10), dp(12));
            setFocusable(true);
            setContentDescription(says);
            setOnClickListener(v -> pick.run());
            speakAs(this, RadioButton.class, () -> picked);
            tick = icon(R.drawable.ic_check, c.pickedInk, 24);
        }
        Choice with(View v) {
            v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if (v instanceof TextView) words.add((TextView) v);
            if (v instanceof ImageView && v != tick) icons.add((ImageView) v);
            addView(v);
            return this;
        }
        void show(boolean nowPicked) {
            boolean news = picked != nowPicked;
            picked = nowPicked;
            int ink = picked ? c.pickedInk : c.ink;
            for (TextView t : words) t.setTextColor(ink);
            for (ImageView i : icons) i.setImageTintList(ColorStateList.valueOf(ink));
            tick.setVisibility(picked ? VISIBLE : INVISIBLE);
            setBackground(pressable(box(picked ? c.picked : c.control, radius, picked ? c.pickedRing : c.edge, picked ? 3 : 1), ink));
            onPaint.run();
            if (news) sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
        }
    }

    protected Switch toggle(String words) {
        Switch sw = new Switch(this);
        sw.setText(words);
        sw.setTextSize(19);
        sw.setTextColor(c.ink);
        sw.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        sw.setMinHeight(dp(56));
        sw.setSwitchPadding(dp(12));
        // drawn bigger than Android's own: filled when on, an empty outline when off, so it isn't only the colour that changes
        sw.setTrackDrawable(onOff(track(c.accent, c.accent), track(c.control, c.edge)));
        sw.setThumbDrawable(onOff(thumb(c.accentInk), thumb(c.soft)));
        sw.setThumbTintList(null);
        sw.setTrackTintList(null);
        return sw;
    }
    private static Drawable onOff(Drawable on, Drawable off) {
        android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
        d.addState(new int[]{android.R.attr.state_checked}, on);
        d.addState(new int[]{}, off);
        return d;
    }
    private Drawable track(int fill, int line) { GradientDrawable g = box(fill, 18, line, 2); g.setSize(dp(64), dp(36)); return g; }
    private Drawable thumb(int colour) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(colour);
        g.setStroke(dp(14), 0);          // a see-through edge keeps the knob smaller than its track
        g.setSize(dp(36), dp(36));
        return g;
    }

    /** A row that opens another page. */
    protected View door(int iconId, String title, String about, Runnable go) {
        LinearLayout r = row();
        r.setMinimumHeight(dp(72));
        r.setPadding(dp(16), dp(12), dp(16), dp(12));
        r.setBackground(pressable(box(c.card, 24, c == Palette.HIGH ? c.edge : mix(c.edge, c.card, 0.65f), c == Palette.HIGH ? 2 : 1), c.ink));
        r.setFocusable(true);
        r.setContentDescription(title + ". " + about);
        r.setOnClickListener(v -> go.run());
        speakAs(r, Button.class, null);
        r.addView(icon(iconId, c.accent, 28));
        LinearLayout words = column();
        words.setPadding(dp(16), 0, dp(8), 0);
        words.addView(text(title, 19, c.ink, true));
        words.addView(text(about, 16, c.soft, false));
        words.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        r.addView(words, share());
        return r;
    }

    /** ✏️ The one way a screen changes a sound setting: read it fresh, change it, save it, ask the service to apply it.
     *  (Fresh, because the notification's "Turn off" may have changed something since this screen was drawn.) */
    protected void change(Route where, java.util.function.Consumer<Settings> edit) {
        if (loading) return;
        Settings s = Settings.load(this, where);
        edit.accept(s);
        s.save(this);
        SoundService.requestApply(this);
        refresh();
    }
}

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
    /** 🟫 wearing Taupe: square corners, no pictures, no gradients, no ripple, the phone's ordinary font */
    protected boolean plain;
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
        plain = Look.shape(this) == Look.TAUPE;
        LinearLayout page = column();
        build(page);

        ScrollView scroll = new ScrollView(this);
        scroll.setId(R.id.scroll);   // an id, so the place you scrolled to survives a change of look
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(true);
        if (plain) scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);   // no stretchy bounce at the ends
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
        if (bold) t.setTypeface(strong());
        return t;
    }
    private Typeface strong() { return plain ? Typeface.DEFAULT_BOLD : Typeface.create("sans-serif-medium", Typeface.BOLD); }
    protected TextView heading(String words, float sp) {
        TextView t = text(words, sp, c.ink, true);
        t.setAccessibilityHeading(true);
        return t;
    }

    protected GradientDrawable box(int fill, float radiusDp, int line, float lineDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(plain ? 0 : dp(radiusDp));
        if (lineDp > 0) g.setStroke(dp(lineDp), line);
        return g;
    }
    /** The same box, with the phone's ordinary soft touch ripple. */
    protected Drawable pressable(GradientDrawable face, int ink) {
        if (plain) return ringed(face);
        return new RippleDrawable(ColorStateList.valueOf((ink & 0xFFFFFF) | 0x33000000), face, null);
    }

    /** Taupe: no ripple. A thick ring while it is focused or held down, and nothing in between. */
    protected Drawable ringed(Drawable face) {
        android.graphics.drawable.LayerDrawable with = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{face, box(0, 0, c.focus, 5), box(0, 0, c.bg, 2)});
        with.setLayerInset(2, dp(5), dp(5), dp(5), dp(5));   // a thin gap inside the ring, so it shows on the chosen one too
        android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
        d.addState(new int[]{android.R.attr.state_focused}, with);
        d.addState(new int[]{android.R.attr.state_pressed}, with);
        d.addState(new int[]{}, face);
        return d;
    }

    protected LinearLayout card() {
        LinearLayout l = column();
        l.setPadding(dp(18), dp(16), dp(18), dp(18));
        l.setBackground(box(c.card, 26, c.line, c == Palette.HIGH ? 2 : 1));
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
        b.setTypeface(strong());
        b.setTextColor(ink);
        b.setMinHeight(dp(56));
        b.setPadding(dp(22), dp(12), dp(22), dp(12));
        b.setStateListAnimator(null);
        b.setBackground(pressable(box(fill, 28, plain ? c.edge : line, line == fill && !plain ? 0 : 2), ink));
        b.setOnClickListener(v -> go.run());
        return b;
    }
    protected Button mainButton(String words, Runnable go) { return plain ? quietButton(words, go) : pill(words, c.accent, c.accentInk, c.accent, go); }
    protected Button quietButton(String words, Runnable go) { return pill(words, c.control, c.ink, c.edge, go); }

    /** A round button with a picture in it and words for a screen reader. In Taupe: a square one with the words on it. */
    protected View round(int iconId, String word, String says, int fill, int ink, int line, Runnable go) {
        if (plain) { Button b = quietButton(word, go); b.setContentDescription(says); b.setLayoutParams(new LinearLayout.LayoutParams(-2, -2)); return b; }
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
            setBackground(pressable(box(picked ? c.picked : c.control, radius, picked ? c.pickedRing : c.edge, picked ? 3 : plain ? 2 : 1), ink));
            onPaint.run();
            if (news) sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
        }
    }

    /**
     * 👗 The looks, as little live pictures: Bold, Soft or Taupe, then the colours. Each picture is drawn from the real colours, and
     * the two rows follow each other (pick Dark, and both shapes turn dark). Used by More's Looks page and the first walk.
     * It writes to the "screen" file only and redraws this screen: the sound and its service never hear about it.
     */
    protected void lookPicker(LinearLayout page) {
        int shape = Look.shape(this), colours = Look.colours(this);
        page.addView(heading("Style", 21), below(20));
        Choice[] shapes = new Choice[3];
        int[] order = {Look.BOLD, Look.SOFT, Look.TAUPE};
        String[] names3 = {"Bold", "Soft", "Taupe"}, says = {"Bold: bright panel, big pictures", "Soft: round button, calm cards", "Taupe: square corners, plain words, no pictures"};
        for (int i = 0; i < 3; i++) {
            Palette p = Look.palette(this, order[i], colours);
            shapes[i] = look(names3[i], says[i],
                    new Pictures.Mini(this, order[i], p, p), 72, "shape", order[i], order[i] == shape);
        }
        inRows(page, shapes, 3);
        page.addView(text("Taupe is for people who'd rather we didn't.", 16, c.soft, false), below(8));
        page.addView(heading("Colors", 21), below(20));
        String[] names = {"Same as my phone", "Light", "Dark", "High contrast"};
        Choice[] all = new Choice[4];
        for (int i = 0; i < 4; i++) {
            Palette p = Look.palette(this, shape, i == Look.LIKE_PHONE ? Look.LIGHT : i), q = i == Look.LIKE_PHONE ? Look.palette(this, shape, Look.DARK) : p;
            all[i] = look(names[i], names[i], new Pictures.Mini(this, shape, p, q), 56, "colours", i, i == colours);
        }
        inRows(page, all, 2);
    }
    private Choice look(String name, String says, View picture, int wideDp, String key, int value, boolean picked) {
        Choice one = new Choice(22, says, () -> {
            if (Look.prefs(this).getInt(key, key.equals("shape") ? Look.FIRST : Look.LIKE_PHONE) == value && Look.prefs(this).contains(key)) return;
            boolean redraw = !picked;
            Look.prefs(this).edit().putInt(key, value).apply();
            ComfortWidget.refresh(this);   // it wears the same look
            if (redraw) recreate();
        });
        picture.setLayoutParams(new LinearLayout.LayoutParams(dp(wideDp), dp(wideDp * 1.5f)));
        TextView t = text(name, 17, c.ink, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, 0);
        one.with(picture).with(t).with(one.tick);
        refreshers.add(() -> one.show(picked));
        return one;
    }
    private void inRows(LinearLayout page, Choice[] all, int perRow) {
        LinearLayout line = null;
        int across = roomy(perRow == 3 ? 340 : 300) ? perRow : 1;
        for (int i = 0; i < all.length; i++) {
            if (i % across == 0) { line = row(); line.setBaselineAligned(false); page.addView(line, below(10)); }
            LinearLayout.LayoutParams lp = share();
            if (across > 1) lp.height = -1;
            if (i % across > 0) lp.leftMargin = dp(10);
            line.addView(all[i], lp);
        }
    }

    protected Switch toggle(String words) {
        Switch sw = new Switch(this) {
            @Override public void setChecked(boolean on) { super.setChecked(on); if (plain) jumpDrawablesToCurrentState(); }   // no sliding knob
        };
        sw.setText(words);
        sw.setTextSize(19);
        sw.setTextColor(c.ink);
        sw.setTypeface(strong());
        sw.setMinHeight(dp(56));
        sw.setSwitchPadding(dp(12));
        // drawn bigger than Android's own: filled when on, an empty outline when off, so it isn't only the colour that changes
        sw.setTrackDrawable(onOff(track(c.accent, c.accent), track(c.control, c.edge)));
        sw.setThumbDrawable(onOff(thumb(c.accentInk), thumb(c.soft)));
        sw.setThumbTintList(null);
        sw.setTrackTintList(null);
        if (plain) { sw.setBackground(ringed(box(0, 0, 0, 0))); sw.setPadding(dp(12), dp(8), dp(12), dp(8)); }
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
        g.setShape(plain ? GradientDrawable.RECTANGLE : GradientDrawable.OVAL);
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
        r.setBackground(pressable(plain ? box(c.control, 0, c.edge, 2) : box(c.card, 24, c.line, c == Palette.HIGH ? 2 : 1), c.ink));
        r.setFocusable(true);
        r.setContentDescription(title + ". " + about);
        r.setOnClickListener(v -> go.run());
        speakAs(r, Button.class, null);
        if (!plain) r.addView(icon(iconId, c.accent, 28));
        LinearLayout words = column();
        words.setPadding(plain ? 0 : dp(16), 0, dp(8), 0);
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

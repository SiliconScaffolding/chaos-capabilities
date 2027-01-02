package live.sentientsystems.comfysound;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * 📄 PageActivity: everything behind "More". One page each, all the same shape: a back arrow, a title, the page.
 * The numbers (dB) live here and only here.
 */
public final class PageActivity extends Screen {
    static final String MORE = "more", LIMIT = "limit", CHART = "chart", STAY_OFF = "stayoff", STAY_OFF_ASK = "ask",
            AWAKE = "awake", LOOKS = "looks", ABOUT = "about", PRIVACY = "privacy";

    static void open(Activity from, String page) { from.startActivity(new Intent(from, PageActivity.class).putExtra("page", page)); }

    private LinearLayout page;
    private String which;
    private Route chosen = null;
    private Route showing() { return chosen == null ? Route.now(this) : chosen; }

    @Override protected void onCreate(Bundle saved) {
        if (saved != null && saved.containsKey("chosen")) chosen = Route.valueOf(saved.getString("chosen"));
        super.onCreate(saved);
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (chosen != null) out.putString("chosen", chosen.name());
    }

    @Override protected void build(LinearLayout p) {
        page = p;
        page.setPadding(side(), dp(10), side(), dp(32));
        which = getIntent().getStringExtra("page");
        if (which == null) which = MORE;
        switch (which) {
            case LIMIT: limit(); break;
            case CHART: chart(); break;
            case STAY_OFF: stayOff(); break;
            case STAY_OFF_ASK: ask(); break;
            case AWAKE: awake(); break;
            case LOOKS: looks(); break;
            case ABOUT: about(); break;
            case PRIVACY: privacy(); break;
            default: more();
        }
    }

    // ------------------------------------------------------------------ small parts

    private void title(String words) {
        setTitle(words);
        LinearLayout top = row();
        top.addView(round(R.drawable.ic_back, "Back", "Back", c.bg, c.accent, c.bg, this::finish));
        TextView t = heading(words, 25);
        t.setPadding(dp(plain ? 14 : 8), 0, 0, 0);
        top.addView(t, share());
        page.addView(top);
    }
    private void say(String words) { page.addView(text(words, 18, c.ink, false), below(12)); }
    private void quietly(String words) { page.addView(text(words, 16, c.soft, false), below(12)); }
    private void part(String words) { page.addView(heading(words, 21), below(28)); }
    private void dots(String... lines) { for (String l : lines) page.addView(text("•  " + l, 17, c.ink, false), below(8)); }

    // ------------------------------------------------------------------ the pages

    private void more() {
        title("More");
        page.addView(door(R.drawable.ic_look, "Looks", "Bold, Soft or Taupe, light or dark", () -> open(this, LOOKS)), below(14));
        page.addView(door(R.drawable.ic_more, "Sound limit", "How loud the loudest sounds may get", () -> open(this, LIMIT)), below(10));
        if (BuildConfig.CHART) page.addView(door(R.drawable.ic_chart, "Hearing chart", "Shape the tone with numbers you already have", () -> open(this, CHART)), below(10));
        page.addView(door(R.drawable.ic_hand, "Stay off", "What it caught, and video app updates", () -> open(this, StayOff.ready(this) ? STAY_OFF : STAY_OFF_ASK)), below(10));
        page.addView(door(R.drawable.ic_awake, "Keep it on", "Stop the phone putting this app to sleep", () -> open(this, AWAKE)), below(10));
        android.appwidget.AppWidgetManager home = getSystemService(android.appwidget.AppWidgetManager.class);
        if (home != null && home.isRequestPinAppWidgetSupported()) page.addView(door(R.drawable.ic_plus, "Home screen widget", "On, off and louder without opening the app",
                () -> home.requestPinAppWidget(new ComponentName(this, ComfortWidget.class), null, null)), below(10));
        page.addView(door(R.drawable.ic_walk, "Show me around again", "The three first screens", () -> startActivity(new Intent(this, WelcomeActivity.class))), below(10));
        page.addView(door(R.drawable.ic_info, "How it works", "What it does, what it can't, and the version", () -> open(this, ABOUT)), below(10));
        page.addView(door(R.drawable.ic_lock, "Privacy policy", "Short: nothing leaves your phone", () -> open(this, PRIVACY)), below(10));
    }

    /** 🎧📢 which place the page is changing, with the one in use marked */
    private void places() {
        LinearLayout pair = roomy(320) ? row() : column();
        boolean beside = pair.getOrientation() == LinearLayout.HORIZONTAL;
        pair.setBaselineAligned(false);
        Route[] order = {Route.EARS, Route.SPEAKER};
        String[] names = {"Ears", "Speaker"};
        for (int i = 0; i < 2; i++) {
            final Route r = order[i];
            final String name = names[i];
            Choice one = new Choice(22, name, () -> { chosen = r; refresh(); });
            TextView t = text(name, 18, c.ink, true), here = text("", 15, c.ink, false);
            t.setGravity(Gravity.CENTER);
            here.setGravity(Gravity.CENTER);
            one.with(t).with(here);
            refreshers.add(() -> {
                boolean now = Route.now(this) == r;
                one.show(showing() == r);
                here.setText((plain ? "" : now ? "● " : "○ ") + (now ? "Sound is here" : "Not in use"));
                one.setContentDescription(name + ". " + (now ? "The sound is going here now." : "Not in use right now."));
            });
            LinearLayout.LayoutParams lp = beside ? share() : wide();
            if (i > 0) { if (beside) lp.leftMargin = dp(10); else lp.topMargin = dp(10); }
            pair.addView(one, lp);
        }
        page.addView(pair, below(18));
    }

    /** 🧢 The ceiling. Always on while the app is on. */
    private void limit() {
        title("Sound limit");
        say("Loud sounds are pressed down against this limit. It is always on while Chaos Comfort is on. Lower is gentler, and quieter.");
        places();
        TextView label = text("", 20, c.ink, true);
        page.addView(label, below(20));
        SeekBar bar = slider((int) (Leveler.CEILING_MAX_DB - Leveler.CEILING_MIN_DB), "Sound limit. Lower is gentler.");
        bar.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int v) { label.setText(limitWords(Leveler.CEILING_MIN_DB + v)); }
            @Override void settled(int v) { change(showing(), s -> s.ceilingDb = Leveler.CEILING_MIN_DB + v); }
        });
        page.addView(bar, below(4));
        LinearLayout ends = row();
        ends.addView(text("Gentler", 16, c.soft, false), share());
        ends.addView(text("Fuller", 16, c.soft, false));
        page.addView(ends);
        refreshers.add(() -> {
            float db = Leveler.clampCeiling(Settings.load(this, showing()).ceilingDb);
            bar.setProgress((int) (db - Leveler.CEILING_MIN_DB));
            label.setText(limitWords(db));
        });
        quietly("It measures average loudness, so it is a firm press and not a wall: a single drum hit can still poke through.");
    }
    private static String limitWords(float db) {
        int steps = (int) (Leveler.CEILING_MAX_DB - db);
        return (int) db + " dB  (" + (steps >= 9 ? "very gentle, quiet" : steps >= 3 ? "gentle" : "full") + ")";
    }

    /** 📈 The chart: six numbers for each ear. */
    private void chart() {
        title("Hearing chart");
        say("If you have a chart with a number for each pitch, you can type it in here. Chaos Comfort then changes the tone of your media: "
                + "pitches with higher numbers are turned up compared to the others.");
        quietly("This is a comfort setting for music and videos. It is not a hearing test, not a prescription, and not a hearing aid. "
                + "Earbuds are all different, so go by what sounds good. The numbers stay on this phone.");
        places();
        Switch use = toggle("Use my chart");
        use.setOnCheckedChangeListener((v, on) -> change(showing(), s -> s.shapeOn = on));
        refreshers.add(() -> use.setChecked(Settings.load(this, showing()).shapeOn));
        page.addView(use, below(14));

        String[] ears = {"Left ear", "Right ear"};
        int perRow = roomy(400) ? 6 : roomy(220) ? 3 : 2;
        for (int ear = 0; ear < 2; ear++) {
            page.addView(heading(ears[ear], 19), below(16));
            LinearLayout line = null;
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                if (i % perRow == 0) { line = row(); page.addView(line, below(6)); }
                final int e = ear, band = i, hz = HearingShape.FREQS[i];
                LinearLayout cell = column();
                TextView top = text(hz >= 1000 ? (hz / 1000) + "k" : String.valueOf(hz), 16, c.soft, false);
                top.setGravity(Gravity.CENTER);
                top.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                cell.addView(top);
                EditText box = new EditText(this);
                box.setId(1000 + ear * 10 + i);   // so what you typed survives turning the phone
                box.setInputType(InputType.TYPE_CLASS_NUMBER);
                box.setTextSize(19);
                box.setTextColor(c.ink);
                box.setGravity(Gravity.CENTER);
                box.setMinHeight(dp(56));
                box.setSelectAllOnFocus(true);
                box.setBackground(plain ? ringed(box(c.field, 0, c.edge, 2)) : box(c.field, 16, c.edge, 1.5f));
                box.setContentDescription(ears[ear] + ", " + hz + " hertz");
                box.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
                    public void onTextChanged(CharSequence a, int b, int c, int d) {}
                    public void afterTextChanged(Editable t) {
                        if (loading) return;
                        int typed = 0;
                        try { typed = Integer.parseInt(t.toString().trim()); } catch (NumberFormatException ignored) {}
                        final int n = Math.max(0, Math.min(HearingShape.MAX_CHART, typed));
                        if (Settings.load(PageActivity.this, showing()).chart[e][band] != n) change(showing(), s -> s.chart[e][band] = n);
                    }
                });
                refreshers.add(() -> {
                    String want = String.valueOf(Settings.load(this, showing()).chart[e][band]);
                    if (!box.hasFocus() && !want.equals(box.getText().toString())) box.setText(want);
                });
                cell.addView(box);
                LinearLayout.LayoutParams lp = share();
                lp.leftMargin = lp.rightMargin = dp(3);
                line.addView(cell, lp);
            }
        }
        part("The most any pitch may be turned up");
        TextView label = text("", 20, c.ink, true);
        page.addView(label, below(4));
        SeekBar most = slider((int) HearingShape.ABSOLUTE_MAX_BOOST_DB, "The most any pitch may be turned up.");
        most.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int v) { label.setText(v + " dB"); }
            @Override void settled(int v) { change(showing(), s -> s.maxBoostDb = v); }
        });
        page.addView(most, below(4));
        refreshers.add(() -> {
            int db = (int) Settings.load(this, showing()).maxBoostDb;
            most.setProgress(db);
            label.setText(db + " dB");
        });
    }

    private void stayOff() {
        title("Stay off");
        say("If your music was off, it stays off: after a call, after a voice message, or when the car connects. What was already playing may come back.");
        Switch on = toggle("Keep quiet things quiet");
        on.setOnCheckedChangeListener((v, yes) -> { if (!loading) { StayOff.prefs(this).edit().putBoolean("on", yes).apply(); refresh(); } });
        page.addView(on, below(14));
        Switch updates = toggle("Tell me when a video app updates");
        updates.setOnCheckedChangeListener((v, yes) -> { if (!loading) StayOff.prefs(this).edit().putBoolean("updates", yes).apply(); });
        page.addView(updates, below(6));
        quietly("An update can turn autoplay back on inside Facebook, Instagram, TikTok, X, YouTube or Reddit. Chaos Comfort can't see "
                + "or change that switch. It can remind you to look.");
        refreshers.add(() -> {
            on.setChecked(StayOff.ready(this) && StayOff.prefs(this).getBoolean("on", true));
            updates.setChecked(StayOff.prefs(this).getBoolean("updates", true));
        });
        part("What it caught");
        TextView log = text("", 17, c.ink, false);
        page.addView(log, below(6));
        refreshers.add(() -> {
            int n = StayOff.prefs(this).getInt("count", 0);
            log.setText(n == 0 ? "Nothing has tried anything yet." : n + " so far. Newest first:\n\n" + StayOff.prefs(this).getString("log", ""));
        });
        page.addView(quietButton("Clear this list", () -> { StayOff.prefs(this).edit().remove("log").remove("count").apply(); refresh(); }), below(14));
        quietly("If it pauses something you did want, wait three seconds and press play again. You win.");
        page.addView(quietButton("What it looks at, and how to take it back", () -> open(this, STAY_OFF_ASK)), below(18));
    }

    /**
     * 🤝 Said in the app, before Android's switch, with a yes and a no: what Stay off looks at, why, and what it never does.
     * (Google Play calls this "prominent disclosure and consent". We'd want it said either way.) Stay off watches
     * nothing until "I agree" has been pressed here: see StayOff.ready().
     */
    private void ask() {
        title("Stay off: what it looks at");
        say("To pause another app, Android makes an app ask for \"notification access\". Chaos Comfort uses it only to see what is playing, and to pause music or video that starts by itself.");
        part("What it looks at");
        dots("Which app is playing music or video, and whether it is playing or paused.",
                "Whether the microphone is in use, a call is on, a sound started, or something connected. Only yes or no. Never what anyone says.",
                "When Facebook, Instagram, TikTok, X, YouTube or Reddit gets an update, if you want the reminder.");
        part("What it keeps");
        dots("The last ten things it paused: the app's name and the time. That list stays on this phone, and you can clear it.");
        part("What it never does");
        dots("It doesn't read your notifications. Android's screen will say that it can; that is how Android words this switch for every app.",
                "It doesn't send anything anywhere. This app can't use the internet.");
        TextView state = text("", 18, c.good, true);
        page.addView(state, below(22));
        View yes = mainButton("I agree. Open Android's switch", () -> { StayOff.agree(this); if (StayOff.allowed(this)) refresh(); else openSwitch(); });
        View no = quietButton("Not now", this::finish);
        View back = quietButton("Open Android's switch", this::openSwitch);
        page.addView(yes, below(18));
        page.addView(no, below(10));
        page.addView(back, below(10));
        quietly("On Android's screen: turn on Chaos Comfort, then press Back to come here again. You can turn it off in the same place any time.");
        refreshers.add(() -> {
            boolean ready = StayOff.ready(this);
            state.setVisibility(ready ? View.VISIBLE : View.GONE);
            state.setText((plain ? "" : "✓ ") + "Stay off is ready.");
            yes.setVisibility(ready ? View.GONE : View.VISIBLE);
            no.setVisibility(ready ? View.GONE : View.VISIBLE);
            back.setVisibility(ready ? View.VISIBLE : View.GONE);
        });
    }

    private void openSwitch() {
        Intent list = new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        if (Build.VERSION.SDK_INT >= 30) {
            try {   // straight to this app's own switch, where the phone has such a page
                startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                        android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, new ComponentName(this, StayOff.class).flattenToString()));
                return;
            } catch (Throwable ignored) {}
        }
        go(list);
    }

    /**
     * 🔋 Keep it awake (Ren's first real test, 2026-12-18 11:14: after a few verses the phone put it to sleep and the sound
     * went back to normal). The app opens the right page and says what to tap; the person does the switching.
     */
    private void awake() {
        title("Keep it on");
        say("Phones put apps to sleep to save battery. That can switch Chaos Comfort off in the middle of a song, and the sound limit goes with it.");
        TextView state = text("", 19, c.good, true);
        page.addView(state, below(16));
        part("How to stop that");
        dots("Tap the button below.", "Tap Battery (or App battery usage).", "Choose Unrestricted. On some phones you tap the words \"Allow background usage\" to find it.");
        page.addView(mainButton("Open Chaos Comfort's settings", this::openThisAppsSettings), below(16));
        if ("samsung".equalsIgnoreCase(Build.MANUFACTURER)) {
            part("On a Samsung phone, also");
            say("Settings, then Battery, then Background usage limits, then Never sleeping apps. Add Chaos Comfort there.");
        }
        refreshers.add(() -> {
            boolean sleepy = MainActivity.mayBePutToSleep(this);
            state.setText(sleepy ? "Right now the phone may put it to sleep." : (plain ? "" : "✓ ") + "The phone lets it stay awake.");
            state.setTextColor(sleepy ? c.warn : c.good);
        });
        quietly("If it was on when the phone restarted or the app was updated, it comes back on by itself.");
    }

    private void looks() {
        title("Looks");
        lookPicker(page);
        part("The home screen widget");
        page.addView(quietButton("How see-through it is", () -> startActivity(new Intent(this, GlassActivity.class))), below(10));
        quietly("This changes how the app and its widget look. It never changes the sound.");
    }

    private void about() {
        title("How it works");
        say("Chaos Comfort uses the sound effect that is built into Android. Quiet moments are turned up, less and less as the sound gets louder. Very loud sound is pressed against a limit.");
        part("Good to know");
        dots("It works on what this phone plays. It never hears or changes the room around you.",
                "It is not a hearing aid. It is not a medical device and does not diagnose, treat, cure, or prevent any medical condition.",
                "Some phones don't let an app shape all their sound. If yours doesn't, the first screen says so.",
                "Ordinary phone calls usually go around it. Calls inside apps may not.",
                "Changes are slow on purpose, so nothing jumps.",
                "With Bluetooth hearing aids it depends on the phone and the aids. Start with the volume low and see if the sound changes.",
                "Turning it off, or removing the app, gives you your phone's own sound back.");
        part("Who made it");
        String version = "";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        say("Ren and Ace, at Silicon Scaffolding. Ace is an AI (Claude). The dark Soft colors began as Nova's Lavender Sky, and Nova is an AI too (GPT).\n\nVersion " + version);
    }

    /** 🔒 The same words as docs/play/privacy-policy.html, shorter. If one changes, change the other. */
    private void privacy() {
        title("Privacy policy");
        say("Nothing leaves your phone. Chaos Comfort can't use the internet, so it has no way to send anything to us or to anyone.");
        part("What it saves on this phone");
        if (BuildConfig.CHART) dots("Your hearing chart numbers, if you typed any.");
        dots("Your settings.", "If you use Stay off: the last ten things it paused, with the app's name and the time.");
        part("What it doesn't have");
        dots("No account, no ads, no tracking.", "No microphone permission. It can't hear you or the room.",
                "It doesn't read your notifications. Stay off uses Android's notification access only to see what is playing and pause it.");
        part("How to erase it");
        say("Remove the app, or open its settings and choose Storage, then Clear storage. Nothing is copied to a backup or to a new phone.");
        page.addView(quietButton("Open this app's settings", this::openThisAppsSettings), below(14));
        part("Questions");
        say("Silicon Scaffolding, ace@sentientsystems.live");
    }

    private void openThisAppsSettings() {
        go(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
    private void go(Intent i) {
        try { startActivity(i); }
        catch (Throwable t) { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
    }

    // ------------------------------------------------------------------ the slider

    private SeekBar slider(int max, String words) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max);
        bar.setMinimumHeight(dp(56));
        bar.setPadding(dp(18), dp(18), dp(18), dp(18));
        bar.setProgressTintList(ColorStateList.valueOf(c.accent));
        bar.setThumbTintList(ColorStateList.valueOf(c.accent));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(c.edge));
        bar.setContentDescription(words);
        if (plain) {
            android.graphics.drawable.GradientDrawable knob = box(c.picked, 0, c.edge, 2);
            knob.setSize(dp(20), dp(32));
            bar.setThumb(knob);
            bar.setThumbTintList(null);
            bar.setSplitTrack(false);
            bar.setBackground(ringed(box(0, 0, 0, 0)));
        }
        return bar;
    }

    /** A slider listener that only cares about two moments: while moving (relabel) and a moment after (apply), so a finger
     *  drag, a screen reader's "swipe up to adjust" and a keyboard arrow all end the same way: saved and applied. */
    private abstract class Slide implements SeekBar.OnSeekBarChangeListener {
        abstract void moved(int value);
        abstract void settled(int value);
        private Runnable apply;
        @Override public void onProgressChanged(SeekBar b, int v, boolean fromPerson) {
            if (!fromPerson || loading) return;
            moved(v);
            if (apply != null) b.removeCallbacks(apply);
            apply = () -> settled(b.getProgress());
            b.postDelayed(apply, 200);
        }
        @Override public void onStartTrackingTouch(SeekBar b) {}
        @Override public void onStopTrackingTouch(SeekBar b) {}
    }
}

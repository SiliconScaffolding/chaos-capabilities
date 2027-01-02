package live.sentientsystems.comfysound;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * 📱 MainActivity: the one screen.
 *
 * Built in code (no layout files) so everything a person can see is in this one file.
 * Accessibility choices, on purpose:
 *   - big text and big touch targets (48dp or more) everywhere
 *   - dark background, high contrast, no colour used as the ONLY signal (every state also has words)
 *   - nothing moves, nothing flashes, nothing plays a sound by itself
 *   - every control has words a screen reader can say
 *   - the status line always says, in a sentence, whether the effect is really on
 */
public final class MainActivity extends Activity {
    private static final int TEAL = Color.rgb(0x2D, 0xD4, 0xBF), PURPLE = Color.rgb(0xC4, 0xB5, 0xFD);
    private static final int BG = Color.rgb(0x10, 0x12, 0x18), INK = Color.rgb(0xF2, 0xF2, 0xF5), SOFT = Color.rgb(0xB8, 0xBC, 0xC8);

    private Settings s;
    private TextView status, ceilingLabel, boostLabel, routeLine;
    private LinearLayout awakeBox;   // 🔋 "keep it awake": only shown while the phone may still put us to sleep
    private Switch master, leveler, shape;
    private Switch stayOff, updates;
    private TextView stayOffStatus, stayOffLog;
    private Button stayOffDoor;
    private LinearLayout newSoundBox;   // 🕰️ after an update: "it sounds like before; tap for louder"
    private TextView louderEars, louderSpeaker, louderHint;
    private Button[] strengthButtons = new Button[3];
    private boolean loading = false;   // true while we are filling the screen in, so that does not count as a change

    private final BroadcastReceiver stateChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { s = Settings.load(MainActivity.this); fill(); }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        s = Settings.load(this);
        setContentView(build());
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(SoundService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stateChanged, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(stateChanged, f);
        s = Settings.load(this);
        // 🔁 "on" must MEAN on. Installing an update kills the running service, but the saved
        // switch still says on, so v0.1/v0.2 showed ON while nothing was shaping the sound: no
        // ceiling. Ren's hearing-aid test got blasted at 11:3x on 2026-12-18 that way (SAce found
        // it: no service, no ChaosComfort log since the 11:24 install). Whenever this screen
        // opens, a switch that says on starts the service if it isn't running.
        if (s.on && !SoundService.isRunning()) SoundService.requestApply(this);
        fill();
    }

    @Override protected void onPause() { unregisterReceiver(stateChanged); super.onPause(); }

    // ------------------------------------------------------------------ the screen

    private View build() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(BG);
        int pad = dp(20);
        col.setPadding(pad, pad, pad, pad * 2);

        col.addView(text("Chaos Comfort", 28, INK, true));
        col.addView(text("Makes this phone's own sound easier on your ears. It works on what the phone plays, "
                + "never on the room around you. It is not a hearing aid and does not treat anything.", 16, SOFT, false));

        // 🏷️ the switch is just its NAME: "Chaos Comfort is on" read like a status line, so with the
        // service dead Ren saw "it says it's on?!" (2026-12-18 11:34). Whether it is really working
        // is the status line's job, and only the status line says it.
        master = toggle("Chaos Comfort", "Turns everything below on or off.");
        col.addView(master);
        status = text("", 18, TEAL, true);
        status.setPadding(0, dp(8), 0, dp(16));
        status.setMinHeight(dp(48));
        // a "Not running" status is also the button that fixes it
        status.setOnClickListener(v -> { if (s.on && !SoundService.isRunning()) SoundService.requestApply(this); });
        col.addView(status);
        col.addView(newSoundCard());
        col.addView(awakeRow());
        col.addView(louderRows());
        // 📢🎧 which set of settings the sliders below are changing (Route.java)
        routeLine = text("", 17, PURPLE, true);
        routeLine.setPadding(0, 0, 0, dp(12));
        col.addView(routeLine);

        col.addView(stayOffRows());

        // ---- the ceiling: first, because it is the safety part
        col.addView(heading("The ceiling"));
        col.addView(text("Loud sounds are pressed against this limit. It is always on while Chaos Comfort is on. "
                + "Lower is gentler, and quieter.", 16, SOFT, false));
        ceilingLabel = text("", 18, INK, true);
        col.addView(ceilingLabel);
        SeekBar ceiling = slider((int) (Leveler.CEILING_MAX_DB - Leveler.CEILING_MIN_DB),
                "Ceiling. Lower is gentler.");
        ceiling.setTag("ceiling");
        col.addView(ceiling);
        ceiling.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int v) { s.ceilingDb = Leveler.CEILING_MIN_DB + v; labelCeiling(); }
        });

        // ---- the leveler
        col.addView(heading("Even out loud and quiet"));
        leveler = toggle("Even things out", "Quiet things come up close to the loud ones, so you are "
                + "not riding the volume buttons.");
        col.addView(leveler);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"Gentle", "Medium", "Strong"};
        for (int i = 0; i < 3; i++) {
            final int which = i;
            Button b = new Button(this);
            b.setText(names[i]);
            b.setTextSize(17);
            b.setMinHeight(dp(56));
            b.setAllCaps(false);
            b.setOnClickListener(v -> { s.strength = which; changed(); });
            row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            strengthButtons[i] = b;
        }
        col.addView(row);

        // ---- the hearing chart
        col.addView(heading("Shape the tone to your hearing"));
        shape = toggle("Use my hearing chart", "Turns up the pitches your chart says you hear less well. "
                + "It changes the tone, not the overall loudness.");
        col.addView(shape);
        col.addView(text("Type the numbers from your hearing chart (audiogram), one for each pitch and ear. "
                + "No chart? Leave them at 0. Earbuds are not calibrated, so treat this as a comfort setting.", 16, SOFT, false));
        col.addView(chartGrid());
        boostLabel = text("", 18, INK, true);
        col.addView(boostLabel);
        SeekBar boost = slider((int) HearingShape.ABSOLUTE_MAX_BOOST_DB, "The most any pitch may be turned up.");
        boost.setTag("boost");
        col.addView(boost);
        boost.setOnSeekBarChangeListener(new Slide() {
            @Override void moved(int v) { s.maxBoostDb = v; labelBoost(); }
        });

        col.addView(text("Not tested yet: whether this reaches Bluetooth hearing aids. If the sound in your "
                + "hearing aids does not change, that is the phone, not you.", 15, SOFT, false));

        master.setOnCheckedChangeListener((v, on) -> { if (!loading) { s.on = on; changed(); } });
        leveler.setOnCheckedChangeListener((v, on) -> { if (!loading) { s.levelerOn = on; changed(); } });
        shape.setOnCheckedChangeListener((v, on) -> { if (!loading) { s.shapeOn = on; changed(); } });

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        scroll.addView(col);
        return scroll;
    }

    /**
     * 🔋 Keep Chaos Comfort awake (Ren's first real test, 2026-12-18 11:14: after a few verses the
     * phone put it to sleep and the sound went back to normal). Two steps, because Samsung has two
     * switches: Android's own battery exemption (one tap, the phone asks you to confirm), and
     * Samsung's "Never sleeping apps" list, which no app is allowed to open for you, so the words
     * say where it is and the button gets you as close as an app can.
     */
    private View awakeRow() {
        awakeBox = new LinearLayout(this);
        awakeBox.setOrientation(LinearLayout.VERTICAL);
        awakeBox.setPadding(0, 0, 0, dp(16));
        awakeBox.addView(heading("Keep it on"));
        awakeBox.addView(text("Phones put apps to sleep to save battery, and that switches Chaos Comfort off "
                + "in the middle of a song. One tap lets it stay awake.", 16, SOFT, false));
        Button awake = new Button(this);
        awake.setText("Let Chaos Comfort stay awake");
        awake.setTextSize(17);
        awake.setMinHeight(dp(56));
        awake.setAllCaps(false);
        awake.setOnClickListener(v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Throwable t) {
                openThisAppsSettings();
            }
        });
        awakeBox.addView(awake);
        if ("samsung".equalsIgnoreCase(Build.MANUFACTURER)) {
            awakeBox.addView(text("On a Samsung phone, also: Settings, then Battery, then Background usage limits, "
                    + "then Never sleeping apps, and add Chaos Comfort. (Or this app's settings, then Battery, "
                    + "then Unrestricted.)", 16, SOFT, false));
            Button settings = new Button(this);
            settings.setText("Open Chaos Comfort's settings");
            settings.setTextSize(17);
            settings.setMinHeight(dp(56));
            settings.setAllCaps(false);
            settings.setOnClickListener(v -> openThisAppsSettings());
            awakeBox.addView(settings);
        }
        return awakeBox;
    }

    /** 🕰️ Only on a phone updated from 0.7 or older. Nothing gets louder until this is tapped, and then it rises slowly. */
    private View newSoundCard() {
        newSoundBox = new LinearLayout(this);
        newSoundBox.setOrientation(LinearLayout.VERTICAL);
        newSoundBox.addView(heading("Too quiet?"));
        newSoundBox.addView(text("The old settings made loud sound quieter than your phone plays it. The new ones don't. "
                + "Right now it still sounds the way it did before the update. Tap when you're ready: it gets louder slowly, "
                + "over several seconds.", 16, SOFT, false));
        Button b = bigButton("Use the louder sound");
        b.setOnClickListener(v -> { s.oldSound = false; changed(); });
        newSoundBox.addView(b);
        return newSoundBox;
    }

    /** ➕ Louder: one row for the ears, one for the speaker. Plain buttons, small steps, a firm end. */
    private View louderRows() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(heading("Louder"));
        box.addView(text("For when the volume buttons have run out. Ears and speaker each keep their own.", 16, SOFT, false));
        louderEars = text("", 18, INK, true);
        louderSpeaker = text("", 18, INK, true);
        box.addView(louderEars);
        box.addView(louderButtons("earbuds and hearing aids", true));
        box.addView(louderSpeaker);
        box.addView(louderButtons("the phone's speaker", false));
        louderHint = text("", 16, INK, false);
        box.addView(louderHint);
        box.addView(text("Louder for longer is harder on ears. Use the lowest step that works. Songs that are already very "
                + "loud can't go much higher, and the top steps can sound a little rough on loud voices.", 16, SOFT, false));
        return box;
    }

    private View louderButtons(String where, boolean ears) {
        LinearLayout row = new LinearLayout(this);
        for (int by : new int[]{-1, 1}) {
            Button b = bigButton(by < 0 ? "−  Quieter" : "+  Louder");
            b.setContentDescription((by < 0 ? "Quieter in " : "Louder in ") + where);
            b.setOnClickListener(v -> {
                if (ears) s.louderEars = Leveler.clampLouder(s.louderEars + by);
                else s.louderSpeaker = Leveler.clampLouder(s.louderSpeaker + by);
                changed();
            });
            row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private Button bigButton(String words) {
        Button b = new Button(this);
        b.setText(words);
        b.setTextSize(17);
        b.setMinHeight(dp(56));
        b.setAllCaps(false);
        return b;
    }

    /** 🛑▶️ Stay off (Ren, 2026-12-30): music and video that were off stay off. Works even when the sound switch above is off. */
    private View stayOffRows() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(heading("Stay off"));
        box.addView(text("Cars and phones like to start your music when you finish talking or a call ends. "
                + "If it was quiet before, this keeps it quiet after.", 16, SOFT, false));
        stayOffStatus = text("", 18, TEAL, true);
        box.addView(stayOffStatus);
        stayOffDoor = new Button(this);
        stayOffDoor.setText("Open the switch it needs");
        stayOffDoor.setTextSize(17);
        stayOffDoor.setMinHeight(dp(56));
        stayOffDoor.setAllCaps(false);
        stayOffDoor.setOnClickListener(v -> startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        box.addView(stayOffDoor);
        android.content.SharedPreferences p = getSharedPreferences(StayOff.FILE, MODE_PRIVATE);
        stayOff = toggle("Don't start my music for me", "Pauses anything that starts by itself after you talk, after a call, or when a car connects.");
        updates = toggle("Tell me when a video app updates", "Updates can turn autoplay back on. This reminds you to check.");
        stayOff.setOnCheckedChangeListener((v, on) -> { if (!loading) { p.edit().putBoolean("on", on).apply(); fill(); } });
        updates.setOnCheckedChangeListener((v, on) -> { if (!loading) p.edit().putBoolean("updates", on).apply(); });
        box.addView(stayOff);
        box.addView(updates);
        stayOffLog = text("", 16, SOFT, false);
        box.addView(stayOffLog);
        return box;
    }

    private void openThisAppsSettings() {
        startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private boolean mayBePutToSleep() {
        PowerManager pm = getSystemService(PowerManager.class);
        return pm == null || !pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    /** Two rows (left ear, right ear) of six number boxes, with the pitch written above each. */
    private View chartGrid() {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        String[] ears = {"Left ear", "Right ear"};
        for (int ear = 0; ear < 2; ear++) {
            grid.addView(text(ears[ear], 17, PURPLE, true));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                final int e = ear, band = i;
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                int hz = HearingShape.FREQS[i];
                String pitch = hz >= 1000 ? (hz / 1000) + "k" : String.valueOf(hz);
                TextView top = text(pitch, 14, SOFT, false);
                top.setGravity(Gravity.CENTER);
                cell.addView(top);
                EditText box = new EditText(this);
                box.setInputType(InputType.TYPE_CLASS_NUMBER);
                box.setTextSize(18);
                box.setTextColor(INK);
                box.setGravity(Gravity.CENTER);
                box.setMinHeight(dp(52));
                box.setSelectAllOnFocus(true);
                box.setContentDescription(ears[ear] + ", " + hz + " hertz, chart number");
                box.setTag("chart_" + ear + "_" + i);
                box.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
                    public void onTextChanged(CharSequence a, int b, int c, int d) {}
                    public void afterTextChanged(Editable t) {
                        if (loading) return;
                        int n = 0;
                        try { n = Integer.parseInt(t.toString().trim()); } catch (NumberFormatException ignored) {}
                        n = Math.max(0, Math.min(HearingShape.MAX_CHART, n));
                        if (s.chart[e][band] != n) { s.chart[e][band] = n; changed(); }
                    }
                });
                cell.addView(box);
                row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            grid.addView(row);
        }
        return grid;
    }

    // ------------------------------------------------------------------ keeping the screen and the truth in step

    /** Something was changed by the person: remember it and ask the service to apply it. */
    private void changed() {
        s.save(this);
        SoundService.requestApply(this);
        fill();
    }

    /** Put the saved settings and the REAL state onto the screen. */
    private void fill() {
        loading = true;
        master.setChecked(s.on);
        leveler.setChecked(s.levelerOn);
        shape.setChecked(s.shapeOn);
        android.content.SharedPreferences p = getSharedPreferences(StayOff.FILE, MODE_PRIVATE);
        boolean may = StayOff.allowed(this), wants = p.getBoolean("on", true);
        stayOff.setChecked(wants);
        updates.setChecked(p.getBoolean("updates", true));
        stayOffDoor.setVisibility(may ? View.GONE : View.VISIBLE);
        stayOffStatus.setTextColor(may && wants ? TEAL : SOFT);
        stayOffStatus.setText(!may ? "Not working yet. Android calls the switch \"notification access.\" It lets this app pause "
                + "other apps. Your notifications are never read, and this app cannot use the internet."
                : wants ? "On guard." : "Off. Things may start by themselves.");
        int caught = p.getInt("count", 0);
        stayOffLog.setText(caught == 0 ? "Nothing has tried anything yet."
                : "Caught " + caught + " so far. Newest first:\n" + p.getString("log", "")
                + "\nIf it pauses something you did want, wait three seconds and press play again. You win.");
        for (int i = 0; i < 3; i++) {
            boolean picked = s.strength == i;
            strengthButtons[i].setTypeface(null, picked ? Typeface.BOLD : Typeface.NORMAL);
            strengthButtons[i].setText((picked ? "✓ " : "") + new String[]{"Gentle", "Medium", "Strong"}[i]);
            strengthButtons[i].setContentDescription(new String[]{"Gentle", "Medium", "Strong"}[i]
                    + (picked ? ", chosen" : ""));
        }
        View root = getWindow().getDecorView();
        ((SeekBar) root.findViewWithTag("ceiling")).setProgress((int) (Leveler.clampCeiling(s.ceilingDb) - Leveler.CEILING_MIN_DB));
        ((SeekBar) root.findViewWithTag("boost")).setProgress((int) s.maxBoostDb);
        for (int ear = 0; ear < 2; ear++) {
            for (int i = 0; i < HearingShape.FREQS.length; i++) {
                EditText box = root.findViewWithTag("chart_" + ear + "_" + i);
                String want = String.valueOf(s.chart[ear][i]);
                if (!box.hasFocus() && !want.equals(box.getText().toString())) box.setText(want);
            }
        }
        labelCeiling();
        labelBoost();
        newSoundBox.setVisibility(s.oldSound ? View.VISIBLE : View.GONE);
        louderEars.setText("🎧 Ears: " + louderWords(s.louderEars));
        louderSpeaker.setText("📢 Speaker: " + louderWords(s.louderSpeaker));
        boolean low = s.ceilingDb < Leveler.CEILING_MAX_DB;
        louderHint.setVisibility(low ? View.VISIBLE : View.GONE);
        louderHint.setText("Your ceiling is set to " + (int) s.ceilingDb + " dB, and that holds loud sound down too. "
                + "Slide the ceiling (further down) to the right for more.");
        String problem = SoundService.lastProblem();
        if (problem != null) {
            status.setTextColor(Color.rgb(0xFF, 0xB4, 0x54));
            status.setText("Not working: " + problem);
        } else if (s.on && SoundService.isRunning()) {
            status.setTextColor(TEAL);
            int n = SoundService.putBackCount();
            status.setText("Working. The ceiling is on." + (n == 0 ? ""
                    : " (The phone took it away " + (n == 1 ? "once" : n + " times") + "; it was put back.)"));
        } else if (s.on) {
            // ⏱️ "Starting…" may only last a moment. If it is still not running 3 s later, say so
            // plainly and make the line a button: the status never claims more than is true.
            status.setTextColor(SOFT);
            status.setText("Starting…");
            status.removeCallbacks(notStarted);
            status.postDelayed(notStarted, 3_000);
        } else {
            status.setTextColor(SOFT);
            status.setText("Off. The phone sounds the way it always does.");
        }
        routeLine.setText("Sound is going to " + s.route.words + ". The settings below are for that, "
                + (s.route == Route.SPEAKER ? "and earbuds and hearing aids keep their own."
                                            : "and the phone's speaker keeps its own."));
        // 🔋 shown until Android's exemption is given; once it is, the whole row steps out of the way
        awakeBox.setVisibility(mayBePutToSleep() ? View.VISIBLE : View.GONE);
        loading = false;
    }

    private final Runnable notStarted = () -> {
        if (s != null && s.on && !SoundService.isRunning() && SoundService.lastProblem() == null) {
            status.setTextColor(Color.rgb(0xFF, 0xB4, 0x54));
            status.setText("Not running. Tap here to start it.");
        }
    };

    private static String louderWords(int steps) {
        return steps == 0 ? "0, no extra" : steps + " of " + Leveler.LOUDER_MAX + (steps == Leveler.LOUDER_MAX ? " (the most)" : "");
    }

    private void labelCeiling() {
        int db = (int) Leveler.clampCeiling(s.ceilingDb), steps = (int) Leveler.CEILING_MAX_DB - db;
        ceilingLabel.setText("Ceiling: " + db + " dB"
                + (steps >= 9 ? "  (very gentle, quiet)" : steps >= 3 ? "  (gentle)" : "  (near full)"));
    }

    private void labelBoost() {
        boostLabel.setText("Turn any pitch up by at most " + (int) s.maxBoostDb + " dB");
    }

    // ------------------------------------------------------------------ small helpers

    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density + 0.5f); }

    private TextView text(String words, int sp, int colour, boolean bold) {
        TextView t = new TextView(this);
        t.setText(words);
        t.setTextSize(sp);
        t.setTextColor(colour);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private TextView heading(String words) {
        TextView t = text(words, 22, PURPLE, true);
        t.setPadding(0, dp(28), 0, dp(4));
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }

    private Switch toggle(String words, String whatItDoes) {
        Switch sw = new Switch(this);
        sw.setText(words);
        sw.setTextSize(19);
        sw.setTextColor(INK);
        sw.setMinHeight(dp(60));
        sw.setContentDescription(words + ". " + whatItDoes);
        return sw;
    }

    private SeekBar slider(int max, String words) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max);
        bar.setMinimumHeight(dp(56));
        bar.setPadding(dp(16), dp(16), dp(16), dp(16));
        bar.setContentDescription(words);
        return bar;
    }

    /** A slider listener that only cares about two moments: while moving (relabel) and on release (apply). */
    private abstract class Slide implements SeekBar.OnSeekBarChangeListener {
        abstract void moved(int value);
        // Applied a moment after the last movement, so a finger drag, a screen reader's
        // "swipe up to adjust" and a keyboard arrow all end the same way: saved and applied.
        private final Runnable apply = () -> { if (!loading) changed(); };
        @Override public void onProgressChanged(SeekBar b, int v, boolean fromPerson) {
            if (!fromPerson || loading) return;
            moved(v);
            b.removeCallbacks(apply);
            b.postDelayed(apply, 200);
        }
        @Override public void onStartTrackingTouch(SeekBar b) {}
        @Override public void onStopTrackingTouch(SeekBar b) {}
    }
}

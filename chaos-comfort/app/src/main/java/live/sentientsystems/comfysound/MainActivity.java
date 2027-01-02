package live.sentientsystems.comfysound;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * 📱 MainActivity: the first screen. One big on/off, in plain words; then ears or speaker; then "even it out",
 * "louder" and "stay off". Everything with a number in it lives behind More (PageActivity).
 *
 * It can be dressed three ways (Look.java). All are made of the same parts and say the same words:
 *   SOFT: a big round button and calm cards         BOLD: a colourful panel, a big picture of the song, stairs
 *   TAUPE: Soft's order, in square boxes and plain words (the "plain" parts of Screen.java)
 */
public final class MainActivity extends Screen {
    /** Which place's settings are on the screen. null = follow the sound (the usual case). */
    private Route chosen = null;
    private Route inUse = Route.EARS;
    private boolean waited = false;
    private Words words;
    private final Handler hands = new Handler(Looper.getMainLooper());
    private final Runnable notStarted = () -> { waited = true; refresh(); };
    private final Runnable look = this::refresh;

    private final BroadcastReceiver stateChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context x, Intent i) { refresh(); }
    };
    /** 🎧 earbuds came or went while this screen is open (the service only watches while it is on) */
    private final AudioDeviceCallback outputs = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] d) { soon(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] d) { soon(); }
        private void soon() { hands.postDelayed(look, 300); hands.postDelayed(look, 1_800); }
    };

    private boolean bold() { return Look.shape(this) == Look.BOLD; }
    private Route showing() { return chosen == null ? inUse : chosen; }
    private Settings settings() { return Settings.load(this, showing()); }

    @Override protected int topColour() { return bold() ? c.heroA : c.bg; }

    @Override protected void onCreate(Bundle saved) {
        StayOff.sortOutConsent(this);
        if (saved != null && saved.containsKey("chosen")) chosen = Route.valueOf(saved.getString("chosen"));
        super.onCreate(saved);
        // 👋 the short walk is for somebody new. Anybody who already used 0.8 goes straight to their own settings.
        if (saved == null && !Look.prefs(this).getBoolean("walked", false)) {
            if (Settings.usedBefore(this)) Look.prefs(this).edit().putBoolean("walked", true).apply();
            else startActivity(new Intent(this, WelcomeActivity.class));
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (chosen != null) out.putString("chosen", chosen.name());
    }

    // (before Android 13 there is no "not exported" flag; the worst another app could do is make this screen redraw)
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override protected void onResume() {
        IntentFilter f = new IntentFilter(SoundService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stateChanged, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(stateChanged, f);
        getSystemService(AudioManager.class).registerAudioDeviceCallback(outputs, hands);
        // 🔁 "on" must MEAN on. Installing an update kills the running service, but the saved
        // switch still says on, so v0.1/v0.2 showed ON while nothing was shaping the sound: no
        // ceiling. Ren's hearing-aid test got blasted at 11:3x on 2026-12-18 that way (SAce found
        // it: no service, no ChaosComfort log since the 11:24 install). Whenever this screen
        // opens, a switch that says on starts the service if it isn't running.
        if (Settings.load(this).on && !SoundService.isRunning()) SoundService.requestApply(this);
        super.onResume();
    }

    @Override protected void onPause() {
        unregisterReceiver(stateChanged);
        getSystemService(AudioManager.class).unregisterAudioDeviceCallback(outputs);
        hands.removeCallbacksAndMessages(null);
        super.onPause();
    }

    /** Look at the REAL state first, then let every part of the screen draw itself from that. */
    @Override protected void refresh() {
        inUse = Route.now(this);
        Settings s = Settings.load(this);
        boolean running = SoundService.isRunning();
        if (running || !s.on) { waited = false; hands.removeCallbacks(notStarted); }
        words = Words.now(s.on, running, waited, SoundService.lastProblem(), s.oldSound, s.levelerOn);
        if (words.state == Words.STARTING) { hands.removeCallbacks(notStarted); hands.postDelayed(notStarted, 3_000); }
        super.refresh();
    }

    // ------------------------------------------------------------------ the big button

    private void press() {
        Settings s = Settings.load(this);
        if (words != null && words.state == Words.STUCK) { waited = false; SoundService.requestApply(this); refresh(); return; }
        boolean on = !s.on;
        android.util.Log.i("ChaosComfort", "turned " + (on ? "on" : "off") + " by the big button");
        change(inUse, x -> x.on = on);
        // the "it's on" note needs Android's permission (Android 13 and up). Asked once, at the moment it means something.
        if (on && Build.VERSION.SDK_INT >= 33 && !Look.prefs(this).getBoolean("askedNote", false)
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Look.prefs(this).edit().putBoolean("askedNote", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private int stateColour() { return words.state == Words.WORKING ? c.good : words.state >= Words.STUCK ? c.warn : c.soft; }

    // ------------------------------------------------------------------ the two looks

    @Override protected void build(LinearLayout page) { if (bold()) buildBold(page); else buildSoft(page); }

    private void buildSoft(LinearLayout page) {
        page.setPadding(side(), dp(10), side(), dp(28));
        LinearLayout top = row();
        top.addView(heading("Chaos Comfort", 22), share());
        top.addView(round(R.drawable.ic_more, "More", "More settings", c.bg, c.accent, c.bg, this::more));
        page.addView(top);

        Pictures.Power power = new Pictures.Power(this);
        power.setFocusable(true);
        power.setOnClickListener(v -> press());
        speakAs(power, Button.class, null);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(172), dp(172));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        size.topMargin = dp(6);
        if (!plain) page.addView(power, size);
        TextView big = text("", 34, c.ink, true), sentence = text("", 18, c.soft, false);
        big.setGravity(Gravity.CENTER);
        sentence.setGravity(Gravity.CENTER);
        sentence.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        page.addView(big, below(10));
        page.addView(sentence, below(2));
        Button flat = quietButton("", this::press);
        if (plain) {
            big.setGravity(Gravity.START);
            sentence.setGravity(Gravity.START);
            flat.setTextSize(23);
            flat.setMinHeight(dp(88));
            page.addView(flat, below(14));
        }
        refreshers.add(() -> {
            boolean on = words.state == Words.WORKING;
            flat.setText(words.button);
            flat.setContentDescription("Chaos Comfort: " + words.big + ". " + words.button);
            flat.setTextColor(on ? c.pickedInk : c.ink);
            flat.setBackground(pressable(box(on ? c.picked : c.control, 0, c.edge, 2), c.ink));
            power.show(on, on ? c.accent : c.control, on ? c.accent : words.state >= Words.STUCK ? c.warn : c.edge, on ? c.accentInk : c.ink);
            power.setContentDescription("Chaos Comfort: " + words.big + ". " + words.button);
            big.setText(words.big);
            big.setTextColor(on || words.state >= Words.STUCK ? stateColour() : c.ink);
            sentence.setText(words.sentence);
        });

        page.addView(louderSoundCard(), below(18));
        page.addView(awakeCard(), below(18));
        page.addView(places(false), below(18));

        LinearLayout even = card();
        even.addView(heading("Even it out", 21));
        even.addView(text("Brings the quiet song up next to the loud one.", 16, c.soft, false));
        even.addView(evenChoices(roomy(340) ? 2 : 1, 44, 5), below(12));
        page.addView(even, below(14));

        LinearLayout louder = card();
        louder.addView(heading("Louder", 21));
        louder.addView(text("For when the volume buttons run out.", 16, c.soft, false));
        boolean stacked = plain && !roomy(360);
        LinearLayout r = stacked ? column() : row();
        r.addView(round(R.drawable.ic_minus, "Quieter", "Quieter", c.control, c.ink, c.edge, () -> louder(-1)));
        LinearLayout middle = column();
        Pictures.Dots dots = new Pictures.Dots(this);
        TextView count = text("", 17, c.ink, true);
        count.setGravity(Gravity.CENTER);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (!plain) middle.addView(dots, new LinearLayout.LayoutParams(-1, dp(26)));
        middle.addView(count, below(4));
        r.addView(middle, stacked ? wide() : share());
        r.addView(round(R.drawable.ic_plus, "Louder", "Louder", c.control, c.ink, c.edge, () -> louder(1)));
        if (stacked) { r.getChildAt(0).setLayoutParams(wide()); r.getChildAt(2).setLayoutParams(below(8)); }
        louder.addView(r, below(12));
        refreshers.add(() -> {
            int n = settings().louder();
            dots.show(n, c.accent, c.edge);
            count.setText(Words.louder(n));
            count.setContentDescription("Louder: " + Words.louder(n));
        });
        louder.addView(louderNotes());
        page.addView(louder, below(14));

        page.addView(stayOffCard(), below(14));
        page.addView(quietButton("More", this::more), below(18));
    }

    private void buildBold(LinearLayout page) {
        // the colourful panel: name, big word, sentence, a picture of the song right now, and one wide button
        LinearLayout hero = column();
        GradientDrawable paint = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c.heroA, c.heroB});
        float round = dp(36);
        paint.setCornerRadii(new float[]{0, 0, 0, 0, round, round, round, round});
        if (c == Palette.HIGH) paint.setStroke(dp(2), c.edge);
        hero.setBackground(paint);
        hero.setPadding(side(), dp(10), side(), dp(24));
        LinearLayout top = row();
        TextView name = text("Chaos Comfort", 20, c.heroInk, true);
        name.setAccessibilityHeading(true);
        top.addView(name, share());
        top.addView(round(R.drawable.ic_more, "More", "More settings", 0, c.heroInk, 0, this::more));
        hero.addView(top);
        TextView big = text("", 46, c.heroInk, true), sentence = text("", 18, c.heroInk, false);
        sentence.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hero.addView(big, below(4));
        hero.addView(sentence, below(2));
        Pictures.Bars song = new Pictures.Bars(this, 13);
        LinearLayout.LayoutParams tall = new LinearLayout.LayoutParams(-1, dp(84));
        tall.topMargin = dp(16);
        hero.addView(song, tall);
        Button power = pill("", c.heroButton, c.heroButtonInk, c.heroButton, this::press);
        power.setTextSize(23);
        power.setMinHeight(dp(72));
        power.setBackground(pressable(box(c.heroButton, 36, 0, 0), c.heroButtonInk));
        hero.addView(power, below(18));
        page.addView(hero);
        refreshers.add(() -> {
            boolean on = words.state == Words.WORKING;
            big.setText(words.big);
            sentence.setText(words.sentence);
            power.setText(words.button);
            power.setContentDescription(words.button + " Chaos Comfort. It is: " + words.big);
            int lifted = c == Palette.HIGH ? c.accent : 0xFF7FF0E6;
            song.show(on ? Words.evenChoice(Settings.load(this, inUse)) : 0, c.heroInk, lifted);
        });

        LinearLayout rest = column();
        rest.setPadding(side(), dp(4), side(), dp(28));
        rest.addView(louderSoundCard(), below(16));
        rest.addView(awakeCard(), below(16));
        rest.addView(heading("Where are you listening?", 21), below(16));
        rest.addView(places(true), below(10));
        rest.addView(heading("Even it out", 21), below(24));
        rest.addView(text("Brings the quiet song up next to the loud one.", 16, c.soft, false));
        rest.addView(evenChoices(roomy(380) ? 4 : roomy(300) ? 2 : 1, 40, 4), below(10));

        rest.addView(heading("Louder", 21), below(24));
        rest.addView(text("For when the volume buttons run out.", 16, c.soft, false));
        LinearLayout stairs = row();
        for (int i = 0; i <= Leveler.LOUDER_MAX; i++) {
            final int step = i;
            Pictures.Stair stair = new Pictures.Stair(this, i);
            Choice one = new Choice(18, "Louder: " + Words.louder(i), () -> change(showing(), s -> setLouder(s, step)));
            one.setPadding(0, dp(8), 0, dp(8));
            stair.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
            one.with(stair);
            TextView n = text(i == 0 ? "0" : "+" + i, 17, c.ink, true);
            n.setGravity(Gravity.CENTER);
            one.with(n);
            refreshers.add(() -> {
                int now = settings().louder();
                one.show(now == step);
                stair.colour(step <= now ? (now == step ? c.pickedInk : c.accent) : mix(c.edge, c.control, 0.35f));
            });
            LinearLayout.LayoutParams lp = share();
            if (i > 0) lp.leftMargin = dp(6);
            stairs.addView(one, lp);
        }
        rest.addView(stairs, below(10));
        rest.addView(louderNotes());
        rest.addView(stayOffCard(), below(24));
        rest.addView(quietButton("More", this::more), below(18));
        page.addView(rest);
    }

    // ------------------------------------------------------------------ parts both looks share

    /** 🎧📢 Ears or speaker. The one the sound is going to says so, in words; tapping the other one shows ITS settings. */
    private View places(boolean bigPictures) {
        LinearLayout all = column(), pair = roomy(320) ? row() : column();
        boolean beside = pair.getOrientation() == LinearLayout.HORIZONTAL;
        pair.setBaselineAligned(false);
        Route[] order = {Route.EARS, Route.SPEAKER};
        String[] names = {"Ears", "Speaker"}, whole = {"Earbuds and hearing aids", "The phone's speaker"};
        for (int i = 0; i < 2; i++) {
            final Route r = order[i];
            final String says = whole[i];
            Choice one = new Choice(bigPictures ? 26 : 22, says, () -> { chosen = r == inUse ? null : r; refresh(); });
            TextView name = text(names[i], bigPictures ? 20 : 18, c.ink, true), here = text("", 15, c.ink, false);
            name.setGravity(Gravity.CENTER);
            here.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(bigPictures ? 52 : 30), dp(bigPictures ? 52 : 30));
            android.widget.ImageView art = icon(i == 0 ? R.drawable.ic_ears : R.drawable.ic_speaker, c.ink, bigPictures ? 52 : 30);
            art.setLayoutParams(p);
            if (!plain) one.with(art);
            one.with(name).with(here);
            refreshers.add(() -> {
                one.show(showing() == r);
                here.setText((plain ? "" : inUse == r ? "● " : "○ ") + (inUse == r ? "Sound is here" : "Not in use"));
                one.setContentDescription(says + ". " + (inUse == r ? "The sound is going here now." : "Not in use right now."));
            });
            LinearLayout.LayoutParams lp = beside ? share() : wide();
            lp.height = beside ? -1 : -2;
            if (i > 0) { if (beside) lp.leftMargin = dp(10); else lp.topMargin = dp(10); }
            pair.addView(one, lp);
        }
        all.addView(pair);
        TextView other = text("", 16, c.ink, false);
        refreshers.add(() -> {
            other.setVisibility(showing() == inUse ? View.GONE : View.VISIBLE);
            other.setText(inUse == Route.EARS
                    ? "You are changing the speaker. You'll hear it when the sound goes there."
                    : "You are changing your ears' settings. You'll hear it when the sound goes there.");
        });
        all.addView(other, below(8));
        return all;
    }

    /** Off, a little, medium, a lot: each with a picture of what it does to a song. */
    private View evenChoices(int perRow, int pictureDp, int bars) {
        LinearLayout all = column(), line = null;
        for (int i = 0; i < 4; i++) {
            final int which = i;
            if (i % perRow == 0) { line = row(); line.setBaselineAligned(false); all.addView(line, i == 0 ? wide() : below(10)); }
            Choice one = new Choice(20, "Even it out: " + Words.EVEN[i], () -> change(showing(), s -> Words.chooseEven(s, which)));
            Pictures.Bars art = new Pictures.Bars(this, bars);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(bars * 13), dp(pictureDp));
            p.gravity = Gravity.CENTER_HORIZONTAL;
            art.setLayoutParams(p);
            TextView name = text(Words.EVEN[i], perRow == 4 ? 16 : 18, c.ink, true);
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, dp(8), 0, 0);
            if (perRow == 4) one.setPadding(dp(2), dp(12), dp(2), dp(10));
            if (!plain) one.with(art);
            else {   // just the word, with room for the tick beside it
                one.setOrientation(LinearLayout.HORIZONTAL);
                name.setPadding(dp(24), 0, 0, 0);
                name.setLayoutParams(share());
            }
            one.with(name).with(one.tick);
            one.onPaint = () -> art.show(which, one.picked ? c.pickedInk : c.soft, lifted(one.picked));
            refreshers.add(() -> one.show(Words.evenChoice(settings()) == which));
            LinearLayout.LayoutParams lp = share();
            if (i % perRow > 0) lp.leftMargin = dp(perRow == 4 ? 7 : 10);
            line.addView(one, lp);
        }
        return all;
    }

    private void louder(int by) { change(showing(), s -> setLouder(s, s.louder() + by)); }
    private static void setLouder(Settings s, int steps) {
        if (s.route == Route.SPEAKER) s.louderSpeaker = Leveler.clampLouder(steps); else s.louderEars = Leveler.clampLouder(steps);
    }

    /** ➕ What goes with Louder, whichever way it is drawn: be kind to your ears, and why it may not get much louder. */
    private View louderNotes() {
        LinearLayout all = column();
        all.addView(text("Louder for longer is harder on ears. Use the lowest step that works.", 16, c.soft, false), below(12));
        Button low = quietButton("Your sound limit is turned down. Change it", () -> PageActivity.open(this, PageActivity.LIMIT));
        all.addView(low, below(10));
        refreshers.add(() -> {
            Settings s = settings();
            low.setVisibility(s.ceilingDb < Leveler.CEILING_MAX_DB ? View.VISIBLE : View.GONE);
        });
        return all;
    }

    /** 🕰️ Only on a phone updated from 0.7 or older. Nothing gets louder until this is tapped, and then it rises slowly. */
    private View louderSoundCard() {
        LinearLayout box = card();
        box.addView(heading("Too quiet?", 21));
        box.addView(text("The old settings made loud sound quieter than your phone plays it. The new ones don't. "
                + "Right now it still sounds the way it did before the update. Tap when you're ready: it gets louder slowly, "
                + "over several seconds.", 16, c.soft, false), below(4));
        box.addView(mainButton("Use the louder sound", () -> change(inUse, s -> s.oldSound = false)), below(12));
        refreshers.add(() -> box.setVisibility(Settings.load(this).oldSound ? View.VISIBLE : View.GONE));
        return box;
    }

    /** 🔋 Shown while it is on and the phone may still put it to sleep; once that is settled, it steps out of the way. */
    private View awakeCard() {
        View box = door(R.drawable.ic_awake, "Keep it on", "Your phone may put this to sleep mid-song. Tap to stop that.",
                () -> PageActivity.open(this, PageActivity.AWAKE));
        refreshers.add(() -> box.setVisibility(Settings.load(this).on && mayBePutToSleep(this) ? View.VISIBLE : View.GONE));
        return box;
    }

    static boolean mayBePutToSleep(Context x) {
        PowerManager pm = x.getSystemService(PowerManager.class);
        return pm == null || !pm.isIgnoringBatteryOptimizations(x.getPackageName());
    }

    /** 🛑▶️ Stay off (Ren, 2026-12-30): music and video that were off stay off. Works even when the big switch is off. */
    private View stayOffCard() {
        LinearLayout box = card();
        Switch sw = toggle("Stay off");
        sw.setAccessibilityHeading(true);
        sw.setOnCheckedChangeListener((v, on) -> {
            if (loading) return;
            if (on && !StayOff.ready(this)) { refresh(); PageActivity.open(this, PageActivity.STAY_OFF_ASK); return; }
            StayOff.prefs(this).edit().putBoolean("on", on).apply();
            refresh();
        });
        box.addView(sw);
        box.addView(text("If your music was off, it stays off: after a call, after a voice message, or when the car connects.", 16, c.soft, false));
        TextView state = text("", 17, c.ink, true);
        box.addView(state, below(8));
        refreshers.add(() -> {
            boolean ready = StayOff.ready(this), wants = StayOff.prefs(this).getBoolean("on", true);
            int caught = StayOff.prefs(this).getInt("count", 0);
            sw.setChecked(ready && wants);
            state.setTextColor(ready && wants ? c.good : c.soft);
            state.setText(!ready ? "Needs one Android switch. Turn it on here and we'll walk you through it."
                    : !wants ? "Off. Things may start by themselves."
                    : "On guard." + (caught == 0 ? "" : " Caught " + caught + " so far."));
        });
        return box;
    }

    private void more() { PageActivity.open(this, PageActivity.MORE); }
}

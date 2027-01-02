package live.sentientsystems.comfysound;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * 🏠 ComfortWidget: on, off, quieter, louder (and Even it out, if you make it taller) from the home screen.
 *
 * 🔎 IT MAY ONLY SAY "ON" WHEN IT IS. A widget is a picture the home screen keeps, so it can go stale. So:
 *   - what it says comes from Words.now() and SoundService.isRunning(), never from the saved switch alone;
 *   - the service redraws it on every change, whoever made the change (app, notification, restart, the phone itself);
 *   - while the service lives it keeps pushing a small "check on me" alarm 45 seconds ahead. If the phone kills the
 *     app, nobody pushes it, it goes off, and the widget is drawn again with the truth. It is set the moment "On" is
 *     drawn: an app killed in its first seconds once left "On" standing for minutes (found by killing it, 2027-01-01).
 *
 * 👆 "Turn on" and "Turn off" are two different taps, not one toggle. If the picture were ever out of date, a tap would
 * still do what the button SAID. Turning on goes straight to the service: Android lets a tap on a widget start one, even
 * with the app closed. Everything else comes here.
 *
 * No hearing chart and no numbers from it: anybody can see a home screen.
 */
public final class ComfortWidget extends AppWidgetProvider {
    private static final String OFF = "live.sentientsystems.comfysound.widget.OFF", LOUDER = "live.sentientsystems.comfysound.widget.LOUDER",
            EVEN = "live.sentientsystems.comfysound.widget.EVEN", CHECK = "live.sentientsystems.comfysound.widget.CHECK";
    private static final long CHECK_MS = 45_000;
    private static final int[] EVENS = {R.id.w_even0, R.id.w_even1, R.id.w_even2, R.id.w_even3},
            EVEN_FILLS = {R.id.w_even0_fill, R.id.w_even1_fill, R.id.w_even2_fill, R.id.w_even3_fill},
            EVEN_LINES = {R.id.w_even0_line, R.id.w_even1_line, R.id.w_even2_line, R.id.w_even3_line};

    private static int[] ids(Context c) {
        AppWidgetManager m = c.getSystemService(AppWidgetManager.class);
        return m == null ? new int[0] : m.getAppWidgetIds(new ComponentName(c, ComfortWidget.class));
    }

    /** Draw every copy of the widget again, from the real state. Costs nothing when nobody has one. */
    static void refresh(Context c) {
        try {
            for (int id : ids(c)) draw(c, id);
        } catch (Throwable t) {
            Log.w("ChaosComfort", "could not draw the widget: " + t);   // a picture must never be able to stop the sound
        }
    }

    /** Called by the service every few seconds while it lives. */
    static void checkOnMeSoon(Context c) {
        try {
            if (ids(c).length == 0) return;
            // not exact and never wakes the phone: a dark screen has nobody to mislead
            c.getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + CHECK_MS, tap(c, 90, CHECK, 0));
        } catch (Throwable t) { Log.w("ChaosComfort", "no widget check: " + t); }
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] which) { for (int id : which) draw(c, id); }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle size) { draw(c, id); }

    @Override public void onReceive(Context c, Intent i) {
        String what = i.getAction() == null ? "" : i.getAction();
        switch (what) {
            case OFF: Log.i("ChaosComfort", "turned off from the widget"); change(c, s -> s.on = false); break;
            case LOUDER: change(c, s -> {
                int n = Leveler.clampLouder(s.louder() + Integer.signum(i.getIntExtra("n", 0)));
                if (s.route == Route.SPEAKER) s.louderSpeaker = n; else s.louderEars = n;
            }); break;
            case EVEN: change(c, s -> Words.chooseEven(s, Math.max(0, Math.min(3, i.getIntExtra("n", 0))))); break;
            case CHECK: refresh(c); break;
            default: super.onReceive(c, i);
        }
    }

    /** The same road the app takes: read fresh, change, save, ask the service. The change is for wherever the sound is NOW. */
    private static void change(Context c, java.util.function.Consumer<Settings> edit) {
        Settings s = Settings.load(c);
        edit.accept(s);
        s.save(c);
        try { if (SoundService.isAlive()) SoundService.requestApply(c); }
        catch (Throwable t) { Log.w("ChaosComfort", "the widget could not reach the service: " + t); }
        refresh(c);
    }

    private static PendingIntent tap(Context c, int code, String action, int n) {
        return PendingIntent.getBroadcast(c, code, new Intent(c, ComfortWidget.class).setAction(action).putExtra("n", n),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    // ------------------------------------------------------------------ the picture

    private static void draw(Context c, int id) {
        AppWidgetManager m = c.getSystemService(AppWidgetManager.class);
        RemoteViews v;
        if (Build.VERSION.SDK_INT >= 31) {   // hand over every size; the home screen picks, also while it is being stretched
            Map<SizeF, RemoteViews> sizes = new LinkedHashMap<>();
            sizes.put(new SizeF(200, 40), picture(c, R.layout.widget_row));
            sizes.put(new SizeF(200, 116), picture(c, R.layout.widget_two));
            sizes.put(new SizeF(200, 200), picture(c, R.layout.widget_tall));
            v = new RemoteViews(sizes);
        } else {
            int tall = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
            v = picture(c, tall >= 200 ? R.layout.widget_tall : tall >= 116 ? R.layout.widget_two : R.layout.widget_row);
        }
        m.updateAppWidget(id, v);
        if (SoundService.isRunning()) checkOnMeSoon(c);
    }

    private static RemoteViews picture(Context c, int layout) {
        Settings s = Settings.load(c);
        // waited = true: a widget never says "Starting…", because nothing would come back to correct it
        Words w = Words.now(s.on, SoundService.isRunning(), true, SoundService.lastProblem(), s.oldSound, s.levelerOn);
        Paint p = new Paint(c, new RemoteViews(c.getPackageName(), layout), w.state);
        RemoteViews v = p.v;
        boolean plain = p.shape == Look.TAUPE, tall = layout == R.layout.widget_tall, on = w.state == Words.WORKING;

        v.setImageViewResource(R.id.w_back, plain ? R.drawable.w_back_square : R.drawable.w_back_round);
        v.setImageViewResource(R.id.w_edge, plain ? R.drawable.w_edge_square : R.drawable.w_edge_round);
        p.tint(R.id.w_back, x -> x.back);
        p.tint(R.id.w_edge, x -> x.line);
        for (int id : new int[]{R.id.w_back, R.id.w_fade, R.id.w_edge}) v.setInt(id, "setImageAlpha", Glass.PANEL[p.glass]);
        for (int id : tall ? new int[]{R.id.w_patch1, R.id.w_patch2, R.id.w_patch3} : new int[]{R.id.w_patch1, R.id.w_patch2}) {
            v.setViewVisibility(id, p.glass > 0 ? View.VISIBLE : View.GONE);   // a dark patch behind words that have no button
            v.setImageViewResource(id, plain ? R.drawable.w_fill_square : R.drawable.w_patch_round);
            v.setInt(id, "setImageAlpha", Glass.BUTTON[p.glass]);
            p.tint(id, x -> x.face);
        }
        v.setViewVisibility(R.id.w_fade, p.shape == Look.BOLD ? View.VISIBLE : View.GONE);
        if (p.shape == Look.BOLD) { v.setImageViewResource(R.id.w_fade, R.drawable.w_fade_round); p.tint(R.id.w_fade, x -> x.fade); }

        // the name and the word: opens the app
        p.words(R.id.w_name, "Chaos Comfort", x -> x.soft);
        p.words(R.id.w_state, w.big, x -> x.state);
        v.setContentDescription(R.id.w_open, "Chaos Comfort: " + w.big + ". Open the app");
        PendingIntent open = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.w_open, open);

        // the big button says what it will DO
        boolean turnsOff = s.on && w.state != Words.STUCK;
        p.button(R.id.w_power, R.id.w_power_fill, R.id.w_power_line, w.button, "Chaos Comfort: " + w.big + ". " + w.button, p.glass == 0 && (on || p.shape == Look.BOLD));   // on glass the big button fades with the rest
        // somebody who has never been in the app gets its short walk first ("turn your volume down low")
        boolean known = Settings.usedBefore(c) || Look.prefs(c).getBoolean("walked", false);
        v.setOnClickPendingIntent(R.id.w_power, turnsOff ? tap(c, 2, OFF, 0) : !known ? open
                : PendingIntent.getForegroundService(c, 3, new Intent(c, SoundService.class).setAction(SoundService.ACTION_ON), PendingIntent.FLAG_IMMUTABLE));

        // quieter and louder, for wherever the sound is going
        String where = s.route == Route.SPEAKER ? "Speaker" : "Ears";
        p.words(R.id.w_where, where, x -> x.soft);
        p.words(R.id.w_step, s.louder() == 0 ? "No extra" : s.louder() + " of " + Leveler.LOUDER_MAX, x -> x.ink);
        v.setContentDescription(R.id.w_step, where + ", louder: " + Words.louder(s.louder()));
        p.button(R.id.w_less, R.id.w_less_fill, R.id.w_less_line, tall ? "Quieter" : "−", "Quieter", false);
        p.button(R.id.w_more, R.id.w_more_fill, R.id.w_more_line, tall ? "Louder" : "+", "Louder", false);
        v.setOnClickPendingIntent(R.id.w_less, tap(c, 4, LOUDER, -1));
        v.setOnClickPendingIntent(R.id.w_more, tap(c, 5, LOUDER, 1));

        if (layout != R.layout.widget_row) {
            if (tall) p.words(R.id.w_eventitle, "Even it out", x -> x.soft);
            int chosen = Words.evenChoice(s);
            for (int i = 0; i < 4; i++) {
                boolean it = i == chosen;
                p.button(EVENS[i], EVEN_FILLS[i], EVEN_LINES[i], (it ? "✓ " : "") + Words.EVEN[i], "Even it out: " + Words.EVEN[i] + (it ? ", chosen" : ""), it);
                v.setOnClickPendingIntent(EVENS[i], tap(c, 10 + i, EVEN, i));
            }
        }
        return v;
    }

    /** Puts one look's colours on. "Same as my phone" hands over BOTH sets (Android 12 and up), so the widget turns dark with the phone by itself. */
    private static final class Paint {
        final RemoteViews v;
        final int shape, glass;   // glass: 0 = solid, 4 = clear
        private final WidgetColours day, night;
        Paint(Context c, RemoteViews v, int state) {
            this.v = v;
            shape = Look.shape(c);
            glass = Glass.step(c);
            Palette now = Look.palette(c);
            if (glass > 0) { day = night = new WidgetColours(now == Palette.HIGH ? now : Look.palette(c, shape, Look.DARK), glass); return; }
            boolean both = Look.colours(c) == Look.LIKE_PHONE && now != Palette.HIGH && Build.VERSION.SDK_INT >= 31;
            day = new WidgetColours(both ? Look.palette(c, shape, Look.LIGHT) : now, shape == Look.BOLD, state);
            night = both ? new WidgetColours(Look.palette(c, shape, Look.DARK), shape == Look.BOLD, state) : day;
        }
        private void set(int id, String how, ToIntFunction<WidgetColours> which) {
            if (Build.VERSION.SDK_INT >= 31 && night != day) v.setColorInt(id, how, which.applyAsInt(day), which.applyAsInt(night));
            else v.setInt(id, how, which.applyAsInt(day));
        }
        void tint(int id, ToIntFunction<WidgetColours> which) { set(id, "setColorFilter", which); }
        void words(int id, String words, ToIntFunction<WidgetColours> ink) { v.setTextViewText(id, words); set(id, "setTextColor", ink); }
        void button(int id, int fill, int line, String words, String says, boolean picked) {
            boolean plain = shape == Look.TAUPE;
            v.setImageViewResource(fill, plain ? R.drawable.w_fill_square : R.drawable.w_fill_round);
            v.setImageViewResource(line, plain ? R.drawable.w_line_square : R.drawable.w_line_round);
            // Bold's ordinary buttons are only an outline on the panel
            v.setViewVisibility(fill, picked || shape != Look.BOLD || glass > 0 ? View.VISIBLE : View.GONE);
            v.setInt(fill, "setImageAlpha", picked ? 255 : Glass.BUTTON[glass]);
            // the Table widget's glass: no outline while it is nearly solid, a soft one once it is mostly clear
            boolean hard = plain || day.edge == Palette.HIGH.edge;
            v.setViewVisibility(line, picked || hard || glass == 0 || glass >= 3 ? View.VISIBLE : View.GONE);
            v.setInt(line, "setImageAlpha", picked || hard || glass == 0 ? 255 : 153);
            tint(fill, x -> picked ? x.picked : x.face);
            tint(line, x -> picked ? x.pickedEdge : x.edge);
            words(id, words, x -> picked ? x.pickedInk : x.faceInk);
            v.setContentDescription(id, says);
        }
    }
}

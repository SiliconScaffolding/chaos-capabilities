package live.sentientsystems.comfysound;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 👋 The short walk for somebody new: three screens at most, and every one of them has a Skip. */
public final class WelcomeActivity extends Screen {
    private int step;

    @Override protected void onCreate(Bundle saved) {
        step = getIntent().getIntExtra("step", 0);
        super.onCreate(saved);
    }

    @Override protected void build(LinearLayout page) {
        page.setPadding(side(), dp(16), side(), dp(24));
        LinearLayout top = row();
        top.addView(text((step + 1) + " of 3", 17, c.soft, false), share());
        if (step < 2) top.addView(pill("Skip", c.bg, c.accent, c.bg, this::done), new LinearLayout.LayoutParams(-2, -2));
        else top.setMinimumHeight(dp(56));
        page.addView(top);

        String[] titles = {"One song whispers.\nThe next one screams.", "Pick a look", "Start quiet"};
        String[] words = {
                "Chaos Comfort brings the quiet ones up next to the loud ones, so you can leave the volume buttons alone.\n\n"
                        + "It works on what this phone plays. It never listens to the room, and it can't use the internet. It is not a hearing aid.",
                "You can change this any time, with the button at the top of the first screen.",
                "Turn your phone's volume down low first. Then tap the big button, and bring the volume up until it feels right.\n\n"
                        + "Android will ask if Chaos Comfort may show a notification. That note is how you know it's on, and it has a Turn off button."};
        if (step == 0 && !plain) {
            LinearLayout pictures = column();
            pictures.setPadding(dp(20), dp(20), dp(20), dp(20));
            pictures.setBackground(box(c.card, 28, c == Palette.HIGH ? c.edge : c.card, c == Palette.HIGH ? 2 : 0));
            pictures.addView(text("Before", 16, c.soft, true));
            pictures.addView(bars(0), tall());
            TextView after = text("After", 16, c.soft, true);
            pictures.addView(after, below(18));
            pictures.addView(bars(2), tall());
            page.addView(pictures, below(20));
        } else if (step == 2 && !plain) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(112), dp(112));
            p.gravity = Gravity.CENTER_HORIZONTAL;
            p.topMargin = dp(36);
            page.addView(icon(R.drawable.ic_quiet, c.accent, 112), p);
        }
        page.addView(heading(titles[step], 28), below(28));
        page.addView(text(words[step], 19, c.ink, false), below(10));
        if (step == 1) lookPicker(page);
        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));   // pushes the button to the bottom
        page.addView(mainButton(step == 2 ? "Got it" : "Next", step == 2 ? this::done : this::next), below(28));
    }

    private View bars(int choice) { Pictures.Bars b = new Pictures.Bars(this, 13); b.show(choice, c.soft, lifted(false)); return b; }
    private LinearLayout.LayoutParams tall() { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(72)); p.topMargin = dp(8); return p; }

    /** Each step is its own screen, so the phone's Back goes one step back. */
    private void next() { startActivity(new Intent(this, WelcomeActivity.class).putExtra("step", step + 1)); }
    private void done() {
        Look.prefs(this).edit().putBoolean("walked", true).apply();
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }
}

package live.sentientsystems.comfysound;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 🪟 The see-through picker. The widget's own pencil opens it, and so does Looks in the app. It sits at the bottom and doesn't
 *  dim the screen, so from the home screen you can watch the real widget change with every tap. */
public final class GlassActivity extends Activity {
    private final Button[] steps = new Button[Glass.NAMES.length];
    private Palette c;
    private boolean plain;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // opened by the home screen: whatever happens here, the widget stays
        int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
        c = Look.palette(this);
        plain = Look.shape(this) == Look.TAUPE;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(14), dp(16), dp(16));
        l.setBackground(box(c.card, c.edge, 24, 2));
        TextView t = new TextView(this);
        t.setText("How see-through is the widget?");
        t.setTextColor(c.ink);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(20);
        t.setAccessibilityHeading(true);
        l.addView(t);
        for (int i = 0; i < steps.length; i++) {
            final int n = i;
            steps[i] = button(Glass.NAMES[i], () -> { Glass.set(this, n); mark(); });
            steps[i].setAccessibilityDelegate(new android.view.View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(android.view.View v, AccessibilityNodeInfo node) {
                    super.onInitializeAccessibilityNodeInfo(v, node);
                    node.setClassName(android.widget.RadioButton.class.getName());
                    node.setCheckable(true);
                    node.setChecked(Glass.step(GlassActivity.this) == n);
                }
            });
            l.addView(steps[i]);
        }
        l.addView(button("OK", this::finish));
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.gravity = Gravity.BOTTOM;
        p.width = WindowManager.LayoutParams.MATCH_PARENT;
        p.height = WindowManager.LayoutParams.WRAP_CONTENT;
        p.dimAmount = 0;
        getWindow().setAttributes(p);
        mark();
    }

    private void mark() {
        for (int i = 0; i < steps.length; i++) {
            boolean on = i == Glass.step(this);
            steps[i].setText((on ? "✓ " : "") + Glass.NAMES[i]);
            steps[i].setContentDescription(Glass.NAMES[i]);
            steps[i].setBackground(box(on ? c.picked : c.control, on ? c.pickedRing : c.edge, 18, on ? 3 : 2));
            steps[i].setTextColor(on ? c.pickedInk : c.ink);
        }
    }
    private Button button(String words, Runnable go) {
        Button b = new Button(this);
        b.setText(words);
        b.setAllCaps(false);
        b.setTextColor(c.ink);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(18);
        b.setMinHeight(dp(52));
        b.setStateListAnimator(null);
        b.setBackground(box(c.control, c.edge, 18, 2));
        b.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8);
        b.setLayoutParams(p);
        return b;
    }
    private GradientDrawable box(int fill, int line, int round, int thick) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setStroke(dp(thick), line);
        g.setCornerRadius(plain ? 0 : dp(round));
        return g;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}

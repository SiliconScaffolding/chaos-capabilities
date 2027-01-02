package live.sentientsystems.fakecar;
import android.app.Activity; import android.appwidget.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
/** 🏠 A pretend home screen for testing: shows the Chaos Comfort widget at exact sizes.
 *  adb: appwidget grantbind --package live.sentientsystems.fakecar, then am start -n live.sentientsystems.fakecar/.Shelf --es sizes "380x84,380x300" */
public class Shelf extends Activity {
    private AppWidgetHost host;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); host = new AppWidgetHost(this, 7); host.deleteHost(); host = new AppWidgetHost(this, 7); host.startListening();
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setBackgroundColor(0xFF7A8FA6); col.setGravity(Gravity.CENTER);
        float d = getResources().getDisplayMetrics().density; AppWidgetManager m = AppWidgetManager.getInstance(this);
        ComponentName w = new ComponentName("live.sentientsystems.comfysound", "live.sentientsystems.comfysound.ComfortWidget");
        String sizes = getIntent().getStringExtra("sizes"); if (sizes == null) sizes = "380x84,380x300";
        for (String s : sizes.split(",")) { int x = Integer.parseInt(s.split("x")[0]), y = Integer.parseInt(s.split("x")[1]), id = host.allocateAppWidgetId();
            if (!m.bindAppWidgetIdIfAllowed(id, w)) { android.util.Log.e("FakeCar", "not allowed to bind"); continue; }
            AppWidgetHostView v = host.createView(this, id, m.getAppWidgetInfo(id)); v.setPadding(0, 0, 0, 0); v.updateAppWidgetSize(new Bundle(), x, y, x, y);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams((int) (x * d), (int) (y * d)); p.topMargin = (int) (12 * d); col.addView(v, p); }
        setContentView(col);
    }
    @Override protected void onDestroy() { host.stopListening(); host.deleteHost(); super.onDestroy(); }
}

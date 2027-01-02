package live.sentientsystems.fakecar;
import java.util.Random; import android.app.Activity; import android.appwidget.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
/** 🏠 A pretend home screen for testing: shows the Chaos Comfort widget at exact sizes.
 *  adb: appwidget grantbind --package live.sentientsystems.fakecar, then am start -n live.sentientsystems.fakecar/.Shelf --es sizes "380x84,380x300" */
public class Shelf extends Activity {
    private AppWidgetHost host;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); host = new AppWidgetHost(this, 7); host.deleteHost(); host = new AppWidgetHost(this, 7); host.startListening();
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setBackground(getIntent().getBooleanExtra("busy", false) ? busy() : new android.graphics.drawable.ColorDrawable(0xFF7A8FA6)); col.setGravity(Gravity.CENTER);
        float d = getResources().getDisplayMetrics().density; AppWidgetManager m = AppWidgetManager.getInstance(this);
        ComponentName w = new ComponentName("live.sentientsystems.comfysound", "live.sentientsystems.comfysound.ComfortWidget");
        String sizes = getIntent().getStringExtra("sizes"); if (sizes == null) sizes = "380x84,380x300";
        for (String s : sizes.split(",")) { int x = Integer.parseInt(s.split("x")[0]), y = Integer.parseInt(s.split("x")[1]), id = host.allocateAppWidgetId();
            if (!m.bindAppWidgetIdIfAllowed(id, w)) { android.util.Log.e("FakeCar", "not allowed to bind"); continue; }
            AppWidgetHostView v = host.createView(this, id, m.getAppWidgetInfo(id)); v.setPadding(0, 0, 0, 0); v.updateAppWidgetSize(new Bundle(), x, y, x, y);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams((int) (x * d), (int) (y * d)); p.topMargin = (int) (12 * d); col.addView(v, p); }
        setContentView(col);
    }
    /** a loud, colourful pretend wallpaper, with a white patch and a black one: the hard case for a see-through widget */
    private android.graphics.drawable.Drawable busy() {
        int w = 540, h = 1200; android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas g = new android.graphics.Canvas(b); android.graphics.Paint p = new android.graphics.Paint(1);
        g.drawColor(0xFFFFFFFF); Random r = new Random(8); int[] c = {0xFFFF5A5F, 0xFFFFD23F, 0xFF3BCEAC, 0xFF0EAD69, 0xFF7B2CBF, 0xFF00A6FB, 0xFFFF9F1C, 0xFFFFFFFF, 0xFF101010};
        for (int i = 0; i < 420; i++) { p.setColor(c[r.nextInt(c.length)]); g.drawCircle(r.nextInt(w), r.nextInt(h), 12 + r.nextInt(46), p); }
        return new android.graphics.drawable.BitmapDrawable(getResources(), b);
    }
    @Override protected void onDestroy() { host.stopListening(); host.deleteHost(); super.onDestroy(); }
}

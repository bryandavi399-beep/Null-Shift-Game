package br.mare.overlay;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public final class MainActivity extends Activity {
    private boolean asked;
    private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        asked = state != null && state.getBoolean("asked");
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        page.setPadding(pad,pad,pad,pad);
        page.setBackgroundColor(0xff11232d);
        status = new TextView(this);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        page.addView(status);
        Button start = new Button(this);
        start.setText("Ativar bolinha");
        start.setOnClickListener(v -> activate());
        page.addView(start);
        setContentView(page);
    }
    @Override protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this) || !asked) activate();
        else status.setText("Autorize Maré Client em “Aparecer sobre outros apps”.");
    }
    private void activate() {
        if (!Settings.canDrawOverlays(this)) {
            asked = true;
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:"+getPackageName())));
            } catch (android.content.ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
            return;
        }
        startForegroundService(new Intent(this, OverlayService.class));
        finish();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("asked",asked);
        super.onSaveInstanceState(out);
    }
}

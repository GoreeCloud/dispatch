package com.goreecloud.dispatch.qasource;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A stand-in home screen for the Dispatch widget, with fixed synthetic clipboard texts. Disposable emulators only. */
public final class WidgetActivity extends Activity {
    private static final int[][] SIZES = {{342, 84}, {163, 163}, {163, 68}};
    private AppWidgetHost host;
    private boolean copied;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        host = new AppWidgetHost(this, 77);
        host.deleteHost();
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.setBackgroundColor(Color.rgb(127, 159, 181));
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        float density = getResources().getDisplayMetrics().density;
        for (int[] size : SIZES) {
            Bundle options = new Bundle();
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, size[0]);
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, size[0]);
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, size[1]);
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, size[1]);
            int id = host.allocateAppWidgetId();
            boolean bound = manager.bindAppWidgetIdIfAllowed(id, new ComponentName("com.goreecloud.dispatch", "com.goreecloud.dispatch.PasteWidget"), options);
            FrameLayout frame = new FrameLayout(this);
            if (bound) {
                AppWidgetHostView view = host.createView(this, id, manager.getAppWidgetInfo(id));
                view.setPadding(0, 0, 0, 0);
                frame.addView(view, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            } else {
                TextView failed = new TextView(this);
                failed.setText("Widget not bound");
                frame.addView(failed);
            }
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(Math.round(size[0] * density), Math.round(size[1] * density));
            place.bottomMargin = Math.round(24 * density);
            column.addView(frame, place);
        }
        setContentView(column);
    }

    @Override protected void onStart() { super.onStart(); host.startListening(); }
    @Override protected void onStop() { host.stopListening(); super.onStop(); }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused || copied) return;
        copied = true;
        String text = "qa.LINK".equals(getIntent().getAction()) ? "https://recipes.example.org/autumn/pumpkin-soup" : "synthetic words without a link";
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Synthetic", text));
    }
}

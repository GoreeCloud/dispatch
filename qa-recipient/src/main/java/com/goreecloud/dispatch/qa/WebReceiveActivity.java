package com.goreecloud.dispatch.qa;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

/** Test-only handler, no network or external launch. */
public final class WebReceiveActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView result = new TextView(this);
        result.setPadding(24, 96, 24, 24);
        Intent intent = getIntent();
        boolean ok = Intent.ACTION_VIEW.equals(intent.getAction())
                && ("https://example.com/dispatch-profile-test".equals(intent.getDataString())
                    || "https://recipes.example.org/autumn/pumpkin-soup".equals(intent.getDataString()));
        result.setText(ok ? "PASS synthetic web handoff" : "Unexpected test input");
        setContentView(result);
    }
}

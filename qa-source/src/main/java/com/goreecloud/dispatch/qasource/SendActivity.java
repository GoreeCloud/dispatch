package com.goreecloud.dispatch.qasource;

import android.app.Activity;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.net.Uri;

/** Fixed synthetic test cases only; no external input, other targets or arbitrary URI forwarding. */
public final class SendActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String scenario = getIntent().getAction();
        Uri uri = "qa.SLOW".equals(scenario) ? FixtureProvider.SLOW : FixtureProvider.FIXTURE;
        Intent outgoing;
        if ("qa.SEND".equals(scenario)) {
            outgoing = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri);
        } else if ("qa.VIEW".equals(scenario) || "qa.NO_GRANT".equals(scenario) || "qa.MISMATCH".equals(scenario) || "qa.SLOW".equals(scenario)) {
            outgoing = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "qa.MISMATCH".equals(scenario) ? "image/png" : "text/plain");
        } else { finish(); return; }
        if (!"qa.NO_GRANT".equals(scenario)) {
            outgoing.setClipData(ClipData.newRawUri("Synthetic fixture", uri));
            outgoing.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        outgoing.setComponent(new ComponentName("com.goreecloud.dispatch", "com.goreecloud.dispatch.MainActivity"));
        startActivity(outgoing);
        finish();
    }
}

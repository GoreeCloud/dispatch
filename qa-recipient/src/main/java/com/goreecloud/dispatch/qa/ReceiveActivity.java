package com.goreecloud.dispatch.qa;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.widget.TextView;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Test-only recipient: verifies a single synthetic document and grant scope. */
public final class ReceiveActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView result = new TextView(this);
        result.setPadding(24, 96, 24, 24);
        result.setTextSize(20);
        setContentView(result);
        boolean passed = false;
        Intent intent = getIntent();
        Uri uri = intent.getData();
        int flags = intent.getFlags();
        int forbidden = Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION;
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && "text/plain".equals(intent.getType())
                && uri != null && "content".equals(uri.getScheme())
                && (flags & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0 && (flags & forbidden) == 0
                && intent.getClipData() != null && intent.getClipData().getItemCount() == 1
                && uri.equals(intent.getClipData().getItemAt(0).getUri())
                && checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED
                && checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != PackageManager.PERMISSION_GRANTED
                && getContentResolver().getPersistedUriPermissions().isEmpty()) {
            try (InputStream stream = getContentResolver().openInputStream(uri)) {
                if (stream != null) {
                    byte[] expected = "dispatch synthetic fixture\n".getBytes(StandardCharsets.UTF_8);
                    byte[] data = new byte[expected.length];
                    int offset = 0;
                    while (offset < data.length) {
                        int n = stream.read(data, offset, data.length - offset);
                        if (n <= 0) break;
                        offset += n;
                    }
                    passed = offset == data.length && stream.read() == -1 && java.util.Arrays.equals(expected, data);
                }
            } catch (Exception ignored) { passed = false; }
        }
        result.setText(passed ? "PASS: selected content read; no write or persistent grant" : "FAIL: content or grant check");
    }
}

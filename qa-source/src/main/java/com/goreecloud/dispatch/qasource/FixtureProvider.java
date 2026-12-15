package com.goreecloud.dispatch.qasource;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Test-only provider; exposes exactly one synthetic document through read grants. */
public final class FixtureProvider extends ContentProvider {
    static final Uri FIXTURE = Uri.parse("content://com.goreecloud.dispatch.qasource.fixture/document/synthetic");

    static final Uri SLOW = Uri.parse("content://com.goreecloud.dispatch.qasource.fixture/document/slow-synthetic");

    @Override public boolean onCreate() {
        try (FileOutputStream out = new FileOutputStream(new File(getContext().getFilesDir(), "synthetic.txt"))) {
            out.write("dispatch synthetic fixture\n".getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (IOException e) { return false; }
    }
    @Override public String getType(Uri uri) {
        if (SLOW.equals(uri)) {
            android.os.SystemClock.sleep(9000);
            return "text/plain";
        }
        return FIXTURE.equals(uri) ? "text/plain" : null;
    }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!FIXTURE.equals(uri) || !"r".equals(mode)) throw new FileNotFoundException("Unknown fixture or mode");
        return ParcelFileDescriptor.open(new File(getContext().getFilesDir(), "synthetic.txt"), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
}

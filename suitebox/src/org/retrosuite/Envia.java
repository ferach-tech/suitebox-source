package org.retrosuite;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/** Deixa llegir, només a l'app triada per enviar-li, les notes que són dins de Suitebox. */
public class Envia extends ContentProvider {
    static Uri of(File f) {
        String inside = f.getPath().substring(Suite.docs().getPath().length() + 1);
        return new Uri.Builder().scheme("content").authority("org.retrosuite.envia").path(inside).build();
    }

    private File file(Uri u) throws FileNotFoundException {
        try {
            File f = new File(Suite.docs(), u.getPath()).getCanonicalFile();
            if (f.isFile() && f.getPath().startsWith(Suite.docs().getCanonicalPath() + "/")) return f;
        } catch (IOException e) { }
        throw new FileNotFoundException();
    }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException();
        return ParcelFileDescriptor.open(file(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] columns, String s, String[] a, String order) {
        if (columns == null) columns = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor c = new MatrixCursor(columns);
        try {
            File f = file(u);
            Object[] row = new Object[columns.length];
            for (int i = 0; i < columns.length; i++)
                row[i] = OpenableColumns.DISPLAY_NAME.equals(columns[i]) ? f.getName() : OpenableColumns.SIZE.equals(columns[i]) ? f.length() : null;
            c.addRow(row);
        } catch (FileNotFoundException e) { }
        return c;
    }

    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri u) { return u.getPath().endsWith(".png") ? "image/png" : u.getPath().endsWith(".mp4") ? "video/mp4" : "text/plain"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}

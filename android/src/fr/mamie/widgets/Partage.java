package fr.mamie.widgets;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Prête à l'appareil photo un fichier temporaire privé, pour que les papiers scannés n'aillent pas dans la galerie. */
public class Partage extends ContentProvider {
    static Uri adresse(File f) { return Uri.parse("content://fr.mamie.widgets.scan/" + f.getName()); }
    private File fichier(Uri u) throws FileNotFoundException {
        String n = u.getLastPathSegment();
        if (n == null || !n.matches("scan-\\d+\\.jpg")) throw new FileNotFoundException();
        return new File(new File(getContext().getCacheDir(), "scan"), n);
    }
    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri u) { return "image/jpeg"; }
    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException { return ParcelFileDescriptor.open(fichier(u), ParcelFileDescriptor.parseMode(mode)); }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        try { File f = fichier(u); c.addRow(new Object[]{f.getName(), f.length()}); } catch (FileNotFoundException x) { /* vide */ }
        return c;
    }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}

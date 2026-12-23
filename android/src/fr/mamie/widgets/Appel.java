package fr.mamie.widgets;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.ContactsContract.Data;

/** Reçoit mamie://appel?n=33612345678&v=0 et lance l'appel WhatsApp ; à défaut, ouvre la conversation. */
public class Appel extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) appelle();
        else if (b == null) requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, 1);
    }
    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { appelle(); }

    private void appelle() {
        Uri u = getIntent().getData();
        String n = u == null || u.getQueryParameter("n") == null ? "" : u.getQueryParameter("n").replaceAll("\\D", "");
        if (n.length() < 8) { finish(); return; }
        String type = "vnd.android.cursor.item/vnd.com.whatsapp." + ("1".equals(u.getQueryParameter("v")) ? "video" : "voip") + ".call";
        long id = -1;
        try { id = ligne(n, type); } catch (RuntimeException x) { /* autorisation refusée : repli */ }
        boolean ok = id >= 0 && lance(new Intent(Intent.ACTION_VIEW).setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, id), type).setPackage("com.whatsapp"));
        if (!ok) lance(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + n)));
        finish();
    }
    private boolean lance(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (RuntimeException x) { return false; }
    }
    /** WhatsApp ajoute à chaque contact une ligne « appel vocal » et une ligne « appel vidéo ». */
    private long ligne(String n, String type) {
        String[] col = {Data._ID};
        try (Cursor c = getContentResolver().query(Data.CONTENT_URI, col, Data.MIMETYPE + "=? AND " + Data.DATA1 + " LIKE ?", new String[]{type, n + "@%"}, null)) {
            if (c != null && c.moveToFirst()) return c.getLong(0);
        }
        Uri cherche = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode("+" + n));
        try (Cursor c = getContentResolver().query(cherche, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            while (c != null && c.moveToNext())
                try (Cursor d = getContentResolver().query(Data.CONTENT_URI, col, Data.MIMETYPE + "=? AND " + Data.CONTACT_ID + "=?", new String[]{type, c.getString(0)}, null)) {
                    // Contact avec plusieurs numéros WhatsApp : on ne devine pas lequel appeler
                    if (d != null && d.getCount() == 1 && d.moveToFirst()) return d.getLong(0);
                }
        }
        return -1;
    }
}

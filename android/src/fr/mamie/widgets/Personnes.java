package fr.mamie.widgets;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Data;
import java.io.*;
import java.util.*;
import org.json.*;

/** Les personnes à appeler, gardées dans l'appareil, et le lancement des appels. */
final class Personnes {
    static final String[] DROITS = {Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE};
    static final String WA = "com.whatsapp", TYPE = "vnd.android.cursor.item/vnd.com.whatsapp.";

    static class Personne {
        String nom = "", mode = "voix", jid = "", tel = "", photo = "";
        String detail() { return mode.equals("tel") ? "Téléphone normal" : mode.equals("video") ? "WhatsApp, vidéo" : "WhatsApp, voix"; }
    }
    /** Une ligne du carnet d'adresses : jid vide = pas sur WhatsApp. */
    static class Contact {
        String nom, jid = "", tel = "", photo = "";
        @Override public String toString() { return nom + (tel.isEmpty() ? "" : "\n" + tel) + (jid.isEmpty() ? "" : "  (WhatsApp)"); }
    }

    static boolean droits(Context c) {
        for (String d : DROITS) if (c.checkSelfPermission(d) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }
    static boolean telephone(Context c) { return c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY); }

    static List<Personne> lit(Context c) {
        List<Personne> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(c.getSharedPreferences("appels", 0).getString("liste", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i); Personne p = new Personne();
                p.nom = o.optString("nom"); p.mode = o.optString("mode"); p.jid = o.optString("jid"); p.tel = o.optString("tel"); p.photo = o.optString("photo");
                l.add(p);
            }
        } catch (JSONException x) { /* liste illisible : on repart de zéro */ }
        return l;
    }
    static void ecrit(Context c, List<Personne> l) {
        JSONArray a = new JSONArray();
        try {
            for (Personne p : l) a.put(new JSONObject().put("nom", p.nom).put("mode", p.mode).put("jid", p.jid).put("tel", p.tel).put("photo", p.photo));
        } catch (JSONException x) { return; }
        c.getSharedPreferences("appels", 0).edit().putString("liste", a.toString()).commit();
    }

    static String chiffres(String s) { return s == null ? "" : s.replaceAll("@.*", "").replaceAll("\\D", ""); }
    /** Les 9 derniers chiffres suffisent à reconnaître 06 12... et +33 6 12... */
    static String fin(String s) { String d = chiffres(s); return d.length() > 9 ? d.substring(d.length() - 9) : d; }

    static List<Contact> carnet(Context c) {
        Map<String, Contact> m = new LinkedHashMap<>();
        try (Cursor q = c.getContentResolver().query(Phone.CONTENT_URI, new String[]{Phone.DISPLAY_NAME, Phone.NUMBER, Phone.PHOTO_URI}, null, null, null)) {
            while (q != null && q.moveToNext()) {
                Contact k = new Contact(); k.nom = q.getString(0); k.tel = q.getString(1); k.photo = q.getString(2) == null ? "" : q.getString(2);
                if (k.nom != null && k.tel != null) m.putIfAbsent(k.nom + fin(k.tel), k);
            }
        }
        // WhatsApp ajoute lui-même une ligne « appel » à chaque contact qui l'utilise
        try (Cursor q = c.getContentResolver().query(Data.CONTENT_URI, new String[]{Data.DISPLAY_NAME, Data.DATA1, Data.PHOTO_URI}, Data.MIMETYPE + "=?", new String[]{TYPE + "voip.call"}, null)) {
            while (q != null && q.moveToNext()) {
                String nom = q.getString(0), jid = q.getString(1);
                if (nom == null || jid == null) continue;
                Contact k = m.get(nom + fin(jid));
                if (k == null) { k = new Contact(); k.nom = nom; k.photo = q.getString(2) == null ? "" : q.getString(2); m.put(nom + fin(jid), k); }
                k.jid = jid;
            }
        }
        List<Contact> l = new ArrayList<>(m.values());
        java.text.Collator t = java.text.Collator.getInstance(Locale.FRENCH);
        l.sort((a, b) -> t.compare(a.nom, b.nom));
        return l;
    }

    /** Lance l'appel tout de suite. Rend null si c'est parti, sinon la raison. */
    static String appelle(Context c, Personne p) {
        try {
            if (p.mode.equals("tel")) {
                c.startActivity(new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", p.tel, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return null;
            }
            String type = TYPE + (p.mode.equals("video") ? "video" : "voip") + ".call";
            long id = -1;
            try (Cursor q = c.getContentResolver().query(Data.CONTENT_URI, new String[]{Data._ID}, Data.MIMETYPE + "=? AND " + Data.DATA1 + "=?", new String[]{type, p.jid}, null)) {
                if (q != null && q.moveToFirst()) id = q.getLong(0);
            }
            if (id < 0) return "WhatsApp ne trouve plus ce contact";
            c.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, id), type).setPackage(WA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return null;
        } catch (ActivityNotFoundException x) { return p.mode.equals("tel") ? "pas de téléphone sur cet appareil" : "WhatsApp n'accepte pas l'appel direct";
        } catch (SecurityException x) { return "appel non autorisé";
        } catch (RuntimeException x) { return x.getClass().getSimpleName(); }
    }
    /** Secours : la conversation, directement dans WhatsApp, jamais dans Chrome. */
    static boolean conversation(Context c, Personne p) {
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=" + chiffres(p.jid))).setPackage(WA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (RuntimeException x) { return false; }
    }

    private static Bitmap ouvre(Context c, Uri u) throws IOException {
        if (Build.VERSION.SDK_INT >= 28) try {
            // Respecte l'orientation et lit aussi les photos HEIC
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(), u), (d, i, s) -> {
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int m = Math.min(i.getSize().getWidth(), i.getSize().getHeight());
                if (m > 512) d.setTargetSize(Math.round(i.getSize().getWidth() * 512f / m), Math.round(i.getSize().getHeight() * 512f / m));
            });
        } catch (IOException | RuntimeException x) { /* on essaie la méthode simple */ }
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
        try (InputStream f = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(f, null, o); }
        o.inSampleSize = Math.max(1, Integer.highestOneBit(Math.max(1, Math.min(o.outWidth, o.outHeight) / 512))); o.inJustDecodeBounds = false;
        try (InputStream f = c.getContentResolver().openInputStream(u)) { return BitmapFactory.decodeStream(f, null, o); }
    }
    /** Copie une photo en carré de 512 pixels dans l'appli. Rend son chemin, ou "" si elle ne s'ouvre pas. */
    static String copie(Context c, Uri u) {
        try {
            Bitmap b = ouvre(c, u);
            if (b == null) return "";
            int k = Math.min(b.getWidth(), b.getHeight());
            Bitmap r = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
            int x = (b.getWidth() - k) / 2, y = (b.getHeight() - k) / 3;
            new Canvas(r).drawBitmap(b, new Rect(x, y, x + k, y + k), new Rect(0, 0, 512, 512), new Paint(Paint.FILTER_BITMAP_FLAG));
            File f = new File(c.getFilesDir(), "visage-" + System.nanoTime() + ".jpg");
            try (OutputStream o = new FileOutputStream(f)) { r.compress(Bitmap.CompressFormat.JPEG, 88, o); }
            return f.getPath();
        } catch (IOException | RuntimeException x) { return ""; }
    }
}

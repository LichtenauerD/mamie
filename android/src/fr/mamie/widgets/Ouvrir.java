package fr.mamie.widgets;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** Relais des widgets : ouvre l'écran voulu dans l'appli. Chrome ne sert qu'en dernier secours. */
public class Ouvrir extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = getIntent().getData();
        String e = u == null ? "" : u.getSchemeSpecificPart();
        boolean ok = e.equals("galerie") ? galerie() : e.equals("appeler") ? lance(new Intent(this, Appeler.class)) : lance(new Intent(this, Page.class).setData(Uri.parse("mamie-ecran:" + e))) || page(e);
        if (!ok) Toast.makeText(this, "Impossible d'ouvrir. Demandez à Dorian.", Toast.LENGTH_LONG).show();
        finish();
    }
    private boolean lance(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (RuntimeException x) { return false; }
    }
    private boolean galerie() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.miui.gallery");
        return i != null && lance(i) || lance(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY));
    }
    private boolean page(String ecran) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.adresse) + "#" + ecran)).addCategory(Intent.CATEGORY_BROWSABLE);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(i, PackageManager.MATCH_ALL))
            if (r.activityInfo.packageName.startsWith("org.chromium.webapk") && lance(new Intent(i).setPackage(r.activityInfo.packageName))) return true;
        return lance(new Intent(i).setPackage("com.android.chrome")) || lance(i);
    }
}

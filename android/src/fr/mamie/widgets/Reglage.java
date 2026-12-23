package fr.mamie.widgets;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Écran pour Dorian : autorisation des contacts, puis pose des widgets un par un. */
public class Reglage extends Activity {
    private Button contacts;
    private final int nuit = 0xff1d0b36, lavande = 0xffdcc8ff;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        l.setPadding(p, 2 * p, p, 2 * p);
        texte(l, "Widgets de mamie", 32);
        texte(l, "1. Autoriser les contacts, pour lancer les appels WhatsApp.", 20);
        contacts = bouton(l, "Autoriser les contacts", () -> requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, 1));
        texte(l, "2. Ajouter les widgets. Si rien ne se passe : appui long sur l'écran d'accueil, Widgets, puis « Widgets Mamie ».", 20);
        Object[][] w = {{"Appeler", Widgets.Appeler.class}, {"Mon bus", Widgets.Bus.class}, {"Mon courrier", Widgets.Courrier.class}, {"Tri photos", Widgets.Photos.class}, {"Galerie", Widgets.Galerie.class}};
        for (Object[] x : w) bouton(l, "Ajouter « " + x[0] + " »", () -> {
            AppWidgetManager m = getSystemService(AppWidgetManager.class);
            if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, (Class<?>) x[1]), null, null))
                Toast.makeText(this, "Appui long sur l'écran d'accueil, puis Widgets.", Toast.LENGTH_LONG).show();
        });
        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(nuit);
        s.addView(l);
        setContentView(s);
    }
    @Override protected void onResume() {
        super.onResume();
        boolean ok = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        contacts.setText(ok ? "Contacts autorisés" : "Autoriser les contacts");
        contacts.setEnabled(!ok);
    }
    private void texte(LinearLayout l, String t, int taille) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(taille); v.setTextColor(0xffffffff); v.setPadding(0, 24, 0, 24);
        l.addView(v);
    }
    private Button bouton(LinearLayout l, String t, Runnable r) {
        Button v = new Button(this);
        v.setText(t); v.setAllCaps(false); v.setTextSize(22); v.setTextColor(nuit);
        v.setBackgroundTintList(android.content.res.ColorStateList.valueOf(lavande));
        v.setMinHeight((int) (68 * getResources().getDisplayMetrics().density));
        v.setOnClickListener(x -> r.run());
        l.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }
}

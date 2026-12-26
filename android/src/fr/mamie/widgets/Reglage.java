package fr.mamie.widgets;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Écran pour Dorian : autorisation des contacts, puis pose des widgets un par un. */
public class Reglage extends Activity {
    private Button contacts;
    private final int nuit = 0xff5a1fb0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        l.setPadding(p, 2 * p, p, 2 * p);
        texte(l, "Widgets de mamie", 32);
        texte(l, "1. Autoriser les contacts et les appels.", 20);
        contacts = bouton(l, "Autoriser", () -> requestPermissions(Personnes.DROITS, 1));
        texte(l, "2. Choisir les visages de l'écran Appeler.", 20);
        bouton(l, "Choisir les personnes", () -> startActivity(new android.content.Intent(this, Choix.class)));
        texte(l, "3. Ajouter les widgets. Si rien ne se passe : appui long sur l'écran d'accueil, Widgets, puis « Widgets Mamie ».", 20);
        Object[][] w = {{"Appeler", Widgets.Appeler.class}, {"Mon bus", Widgets.Bus.class}, {"Scan", Widgets.Courrier.class}, {"Collages", Widgets.Photos.class}, {"Galerie", Widgets.Galerie.class}};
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
        boolean ok = Personnes.droits(this);
        contacts.setText(ok ? "Contacts et appels autorisés" : "Autoriser");
        contacts.setEnabled(!ok);
    }
    /** Bouton violet à contour blanc : aucun fond plus foncé que ce violet. */
    static android.graphics.drawable.Drawable contour(android.content.Context c) {
        float d = c.getResources().getDisplayMetrics().density;
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xff5a1fb0); g.setStroke(Math.round(3 * d), 0xffffffff); g.setCornerRadius(18 * d);
        return new android.graphics.drawable.InsetDrawable(g, 0, Math.round(5 * d), 0, Math.round(5 * d));
    }
    private void texte(LinearLayout l, String t, int taille) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(taille); v.setTextColor(0xffffffff); v.setPadding(0, 24, 0, 24);
        l.addView(v);
    }
    private Button bouton(LinearLayout l, String t, Runnable r) {
        Button v = new Button(this);
        v.setText(t); v.setAllCaps(false); v.setTextSize(22); v.setTextColor(0xffffffff);
        v.setBackground(contour(this)); v.setStateListAnimator(null);
        v.setMinHeight((int) (78 * getResources().getDisplayMetrics().density));
        v.setOnClickListener(x -> r.run());
        l.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }
}

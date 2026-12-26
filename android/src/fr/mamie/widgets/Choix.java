package fr.mamie.widgets;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

/** Écran pour Dorian : qui apparaît dans « Appeler », avec quelle photo et quel type d'appel. */
public class Choix extends Activity {
    private List<Personnes.Personne> liste;
    private List<Personnes.Contact> carnet = new ArrayList<>();
    private LinearLayout choisis;
    private ListView vue;
    private TextView info;
    private EditText cherche;
    private int photoDe = -1;

    private static class Ecoute implements TextWatcher {
        private final Choix e;
        Ecoute(Choix e) { this.e = e; }
        public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
        public void onTextChanged(CharSequence s, int a, int c, int d) { e.filtre(); }
        public void afterTextChanged(Editable s) { }
    }
    private static class Lignes extends ArrayAdapter<Personnes.Contact> {
        Lignes(android.content.Context c, List<Personnes.Contact> l) { super(c, android.R.layout.simple_list_item_1, l); }
        @Override public View getView(int i, View v, ViewGroup p) { TextView t = (TextView) super.getView(i, v, p); t.setTextColor(Color.WHITE); t.setTextSize(20); return t; }
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView texte(String t, int taille, int couleur) {
        TextView v = new TextView(this); v.setText(t); v.setTextSize(taille); v.setTextColor(couleur); v.setPadding(dp(4), dp(10), dp(4), dp(10)); return v;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) photoDe = b.getInt("photoDe", -1);
        liste = Personnes.lit(this);
        LinearLayout tete = new LinearLayout(this); tete.setOrientation(LinearLayout.VERTICAL);
        tete.addView(texte("Personnes à appeler", 28, Color.WHITE));
        choisis = new LinearLayout(this); choisis.setOrientation(LinearLayout.VERTICAL); tete.addView(choisis);
        Button fini = new Button(this); fini.setText("Terminé"); fini.setAllCaps(false); fini.setTextSize(22); fini.setTextColor(Color.WHITE); fini.setBackground(Reglage.contour(this)); fini.setMinHeight(dp(74)); fini.setOnClickListener(v -> finish()); tete.addView(fini);
        tete.addView(texte("Ajouter depuis les contacts", 22, Color.WHITE));
        info = texte("", 17, Appeler.LAVANDE); tete.addView(info);
        cherche = new EditText(this); cherche.setHint("Chercher un nom"); cherche.setTextSize(22); cherche.setSingleLine(); cherche.setTextColor(Color.WHITE); cherche.setHintTextColor(0xffe6dbff); tete.addView(cherche);
        vue = new ListView(this); vue.setBackgroundColor(Appeler.NUIT); vue.setPadding(dp(18), dp(24), dp(18), dp(24)); vue.setClipToPadding(false); vue.setFitsSystemWindows(true);
        vue.addHeaderView(tete, null, false); vue.setItemsCanFocus(true);
        vue.setOnItemClickListener((p, v, i, id) -> { Object o = p.getItemAtPosition(i); if (o instanceof Personnes.Contact) mode((Personnes.Contact) o); });
        cherche.addTextChangedListener(new Ecoute(this));
        setContentView(vue);
        charge(); dessine();
        if (!Personnes.droits(this) && b == null) requestPermissions(Personnes.DROITS, 1);
    }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("photoDe", photoDe); }
    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { charge(); }

    private void charge() {
        int wa = 0;
        try { carnet = Personnes.carnet(this); } catch (SecurityException x) { carnet = new ArrayList<>(); }
        for (Personnes.Contact k : carnet) if (!k.jid.isEmpty()) wa++;
        info.setText(!Personnes.droits(this) ? "Autorisez les contacts et les appels dans les paramètres de l'appli."
            : wa == 0 ? "Aucun contact WhatsApp trouvé. Ouvrez WhatsApp, autorisez-lui les contacts, puis revenez ici."
            : wa + " contacts utilisent WhatsApp.");
        filtre();
    }
    private void filtre() {
        String q = simple(cherche.getText().toString());
        List<Personnes.Contact> l = new ArrayList<>();
        for (Personnes.Contact k : carnet) if (simple(k.nom).contains(q)) l.add(k);
        vue.setAdapter(new Lignes(this, l));
        if (cherche.hasFocus()) cherche.requestFocus();
    }
    private static String simple(String s) { return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.FRENCH).trim(); }

    private void mode(Personnes.Contact k) {
        List<String> noms = new ArrayList<>(), modes = new ArrayList<>();
        if (!k.jid.isEmpty()) { noms.add("Appel WhatsApp, voix"); modes.add("voix"); noms.add("Appel WhatsApp, vidéo"); modes.add("video"); }
        if (!k.tel.isEmpty() && Personnes.telephone(this)) { noms.add("Appel téléphone normal"); modes.add("tel"); }
        if (noms.isEmpty()) { Toast.makeText(this, k.nom + " n'est pas sur WhatsApp.", Toast.LENGTH_LONG).show(); return; }
        new AlertDialog.Builder(this).setTitle(k.nom).setItems(noms.toArray(new String[0]), (d, i) -> {
            Personnes.Personne p = new Personnes.Personne();
            p.nom = k.nom; p.jid = k.jid; p.tel = k.tel; p.mode = modes.get(i);
            if (!k.photo.isEmpty()) p.photo = Personnes.copie(this, Uri.parse(k.photo));
            liste.add(p); enregistre(); vue.setSelection(0);
        }).show();
    }
    private void enregistre() { Personnes.ecrit(this, liste); dessine(); }

    private void dessine() {
        choisis.removeAllViews();
        for (int i = 0; i < liste.size(); i++) {
            final int n = i; Personnes.Personne p = liste.get(i);
            Button b = new Button(this); b.setAllCaps(false); b.setTextSize(20); b.setTextColor(Color.WHITE); b.setBackground(Reglage.contour(this)); b.setPadding(dp(18), dp(14), dp(18), dp(14)); b.setText(p.nom + "\n" + p.detail() + (p.photo.isEmpty() ? ", sans photo" : "")); b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            b.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(p.nom).setItems(new String[]{"Choisir une photo", "Changer le nom affiché", "Mettre en premier", "Retirer"}, (d, k) -> {
                if (k == 0) { photoDe = n; try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 7); } catch (RuntimeException x) { photoDe = -1; } }
                else if (k == 1) nom(p);
                else if (k == 2) { liste.remove(p); liste.add(0, p); enregistre(); }
                else { if (!p.photo.isEmpty()) new File(p.photo).delete(); liste.remove(p); enregistre(); }
            }).show());
            choisis.addView(b);
        }
    }
    private void nom(Personnes.Personne p) {
        EditText e = new EditText(this); e.setText(p.nom); e.setSingleLine(); e.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this).setTitle("Nom affiché").setView(e).setPositiveButton("OK", (d, w) -> { String t = e.getText().toString().trim(); if (!t.isEmpty()) { p.nom = t; enregistre(); } }).setNegativeButton("Annuler", null).show();
    }
    @Override protected void onActivityResult(int q, int r, Intent i) {
        if (q != 7 || r != RESULT_OK || i == null || i.getData() == null || photoDe < 0 || photoDe >= liste.size()) return;
        Personnes.Personne p = liste.get(photoDe); String f = Personnes.copie(this, i.getData());
        if (f.isEmpty()) { Toast.makeText(this, "Cette photo ne s'ouvre pas.", Toast.LENGTH_LONG).show(); return; }
        if (!p.photo.isEmpty()) new File(p.photo).delete();
        p.photo = f; photoDe = -1; enregistre();
    }
}

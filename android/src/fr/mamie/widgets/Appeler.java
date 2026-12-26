package fr.mamie.widgets;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.List;

/** L'écran de mamie : de grands visages. Un seul toucher lance l'appel. */
public class Appeler extends Activity {
    static final int NUIT = 0xff5a1fb0, LAVANDE = 0xffdcc8ff, VIOLET = 0xff5a1fb0;
    private Typeface gras;
    private long dernier = -10000;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gras = getResources().getFont(R.font.titre);
        getWindow().setStatusBarColor(NUIT); getWindow().setNavigationBarColor(NUIT);
        if (b == null && !Personnes.droits(this)) requestPermissions(Personnes.DROITS, 1);
    }
    @Override protected void onResume() { super.onResume(); dessine(); }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void dessine() {
        List<Personnes.Personne> l = Personnes.lit(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(12), dp(16), dp(12), dp(16));
        TextView t = new TextView(this);
        t.setText(l.isEmpty() ? "Personne pour l'instant" : "Qui appeler ?"); t.setTextSize(34); t.setTypeface(gras); t.setTextColor(Color.WHITE); t.setPadding(dp(6), 0, 0, dp(12));
        page.addView(t);
        int large = getResources().getConfiguration().screenWidthDp, col = l.size() <= 1 && large < 600 ? 1 : Math.max(2, Math.min(4, large / 260));
        LinearLayout rang = null;
        for (int i = 0; i < l.size(); i++) {
            if (i % col == 0) { rang = new LinearLayout(this); page.addView(rang, new LinearLayout.LayoutParams(-1, -2)); }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(dp(6), dp(6), dp(6), dp(6));
            rang.addView(carte(l.get(i), (dp(large) - dp(24)) / col - dp(12)), p);
        }
        for (int i = l.size(); i % col != 0; i++) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 1, 1); p.setMargins(dp(6), 0, dp(6), 0); rang.addView(new View(this), p); }
        TextView m = new TextView(this);
        m.setText(l.isEmpty() ? "Choisir les personnes" : "Modifier la liste"); m.setGravity(Gravity.CENTER); m.setTextSize(l.isEmpty() ? 26 : 18); m.setTextColor(Color.WHITE); m.setTypeface(gras); m.setPadding(0, dp(24), 0, dp(24));
        m.setOnClickListener(v -> startActivity(new Intent(this, Choix.class)));
        page.addView(m, new LinearLayout.LayoutParams(-1, -2));
        ScrollView s = new ScrollView(this); s.setBackgroundColor(NUIT); s.setFillViewport(true); s.setFitsSystemWindows(true); s.addView(page);
        setContentView(s);
    }

    private View carte(Personnes.Personne p, int cote) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setClipToOutline(true); c.setContentDescription("Appeler " + p.nom);
        GradientDrawable f = new GradientDrawable(); f.setColor(VIOLET); f.setStroke(dp(4), Color.WHITE); f.setCornerRadius(dp(22)); c.setPadding(dp(4), dp(4), dp(4), 0); c.setBackground(f);
        Bitmap b = p.photo.isEmpty() ? null : BitmapFactory.decodeFile(p.photo);
        View v;
        if (b != null) { ImageView i = new ImageView(this); i.setImageBitmap(b); i.setScaleType(ImageView.ScaleType.CENTER_CROP); v = i; }
        else { TextView i = new TextView(this); i.setText(p.nom.isEmpty() ? "?" : p.nom.substring(0, 1).toUpperCase()); i.setGravity(Gravity.CENTER); i.setTextSize(90); i.setTypeface(gras); i.setTextColor(VIOLET); i.setBackgroundColor(Color.WHITE); v = i; }
        c.addView(v, new LinearLayout.LayoutParams(-1, Math.min(cote, dp(340))));
        TextView n = new TextView(this);
        n.setText(p.nom); n.setGravity(Gravity.CENTER); n.setTextSize(28); n.setTypeface(gras); n.setTextColor(Color.WHITE); n.setPadding(dp(8), dp(10), dp(8), dp(14));
        c.addView(n, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(x -> lance(p));
        return c;
    }

    private void lance(Personnes.Personne p) {
        if (SystemClock.elapsedRealtime() - dernier < 4000) return; // double toucher
        dernier = SystemClock.elapsedRealtime();
        if (!Personnes.droits(this)) requestPermissions(Personnes.DROITS, 1);
        String e = Personnes.appelle(this, p);
        if (e == null) { Toast.makeText(this, "Appel de " + p.nom + "…", Toast.LENGTH_LONG).show(); return; }
        dernier = -10000;
        AlertDialog.Builder d = new AlertDialog.Builder(this).setTitle("L'appel n'est pas parti").setMessage("Pour Dorian : " + e + ".").setPositiveButton("Fermer", null);
        if (!p.mode.equals("tel")) d.setNeutralButton("Ouvrir WhatsApp", (x, w) -> Personnes.conversation(this, p));
        d.show();
    }
}

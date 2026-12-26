package fr.mamie.widgets;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import java.io.*;
import java.util.*;

/** La page (bus, scan, photos) en plein écran, sans Chrome. */
public class Page extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> attente;
    private File cliche;
    private TextToSpeech voix;
    private boolean voixPrete;
    private String aDire;

    private String ecran(Intent i) { Uri u = i == null ? null : i.getData(); return u == null || !"mamie-ecran".equals(u.getScheme()) ? "accueil" : u.getSchemeSpecificPart().replaceAll("[^a-z]", ""); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Appeler.NUIT); getWindow().setNavigationBarColor(Appeler.NUIT);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // le tri des photos ne doit pas s'arrêter
        web = new WebView(this);
        web.setBackgroundColor(Appeler.NUIT); web.setFitsSystemWindows(true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setTextZoom(100); s.setAllowFileAccess(false);
        web.addJavascriptInterface(new Pont(this), "MamieNatif");
        web.setWebViewClient(new Navigation(this));
        web.setWebChromeClient(new Fichiers(this));
        android.widget.FrameLayout f = new android.widget.FrameLayout(this);
        f.setBackgroundColor(Appeler.NUIT); f.setFitsSystemWindows(true); f.addView(web, new ViewGroup.LayoutParams(-1, -1));
        setContentView(f);
        voix = new TextToSpeech(getApplicationContext(), e -> runOnUiThread(() -> {
            if (e != TextToSpeech.SUCCESS || voix == null) return;
            voix.setLanguage(Locale.FRANCE); voix.setSpeechRate(.9f); voixPrete = true;
            if (aDire != null) { dit(aDire); aDire = null; }
        }));
        web.loadUrl(getString(R.string.adresse) + "#" + ecran(getIntent()));
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i); setIntent(i);
        // Pas de changement d'écran si un tri de photos est en cours : la page s'en occupe
        web.evaluateJavascript("location.replace('#" + ecran(i) + "')", null);
    }
    @Override protected void onPause() { super.onPause(); if (voix != null) voix.stop(); }
    @Override protected void onDestroy() {
        if (voix != null) { voix.shutdown(); voix = null; }
        if (attente != null) { attente.onReceiveValue(null); attente = null; }
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    void dit(String t) {
        if (voix == null) return;
        if (!voixPrete) { aDire = t; return; }
        voix.stop();
        // Android limite la longueur d'un message : on découpe par phrases
        int max = TextToSpeech.getMaxSpeechInputLength() - 100;
        while (!t.isEmpty()) {
            String m = t.length() <= max ? t : t.substring(0, max); int p = t.length() <= max ? m.length() : Math.max(m.lastIndexOf(". ") + 1, 1);
            voix.speak(t.substring(0, p), TextToSpeech.QUEUE_ADD, null, "m" + p); t = t.substring(p).trim();
        }
    }
    void silence() { aDire = null; if (voix != null) voix.stop(); }

    /** Ce que la page peut demander à Android. */
    static class Pont {
        private final Page p;
        Pont(Page p) { this.p = p; }
        @JavascriptInterface public void parle(String t) { p.runOnUiThread(() -> p.dit(t == null ? "" : t)); }
        @JavascriptInterface public void tais() { p.runOnUiThread(p::silence); }
        /** Enregistre une image dans l'album « Collages » de la galerie. */
        @JavascriptInterface public boolean enregistre(String nom, String base64) { return p.range(nom, base64); }
    }
    boolean range(String nom, String base64) {
        if (Build.VERSION.SDK_INT < 29) return false;
        ContentResolver r = getContentResolver(); Uri u = null;
        try {
            byte[] o = Base64.decode(base64, Base64.DEFAULT);
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, nom.replaceAll("[^A-Za-z0-9._-]", "")); v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Collages"); v.put(MediaStore.Images.Media.IS_PENDING, 1);
            u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (u == null) return false;
            try (OutputStream f = r.openOutputStream(u)) { if (f == null) throw new IOException(); f.write(o); }
            v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0); r.update(u, v, null, null);
            return true;
        } catch (IOException | RuntimeException x) {
            if (u != null) try { r.delete(u, null, null); } catch (RuntimeException y) { /* rien à nettoyer */ }
            return false;
        }
    }

    static class Navigation extends WebViewClient {
        private final Page p;
        Navigation(Page p) { this.p = p; }
        @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest q) {
            String u = q.getUrl().toString();
            if (u.startsWith("intent://appeler")) { p.startActivity(new Intent(p, Appeler.class)); return true; }
            if (u.startsWith(p.getString(R.string.adresse)) && !u.endsWith(".apk")) return false;
            String s = q.getUrl().getScheme();
            if ("https".equals(s) || "tel".equals(s)) try { p.startActivity(new Intent("tel".equals(s) ? Intent.ACTION_DIAL : Intent.ACTION_VIEW, q.getUrl())); } catch (RuntimeException x) { /* aucune appli */ }
            return true;
        }
        @Override public void onReceivedError(WebView w, WebResourceRequest q, WebResourceError e) {
            if (!q.isForMainFrame()) return;
            String h = "<body style='background:#5a1fb0;color:#fff;font:700 34px sans-serif;padding:24px'><p>Il faut internet pour ouvrir cette page.</p><a href='" + p.getString(R.string.adresse) + "' style='display:block;background:#dcc8ff;color:#5a1fb0;padding:28px;border-radius:18px;text-align:center;text-decoration:none'>Réessayer</a>";
            w.loadDataWithBaseURL(null, h, "text/html", "utf-8", null);
        }
        @Override public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail d) { p.recreate(); return true; } // mémoire pleine : on rouvre au lieu de planter
    }

    static class Fichiers extends WebChromeClient {
        private final Page p;
        Fichiers(Page p) { this.p = p; }
        @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> c, FileChooserParams q) {
            if (p.attente != null) p.attente.onReceiveValue(null);
            p.attente = c;
            if (p.choisit(q.isCaptureEnabled(), q.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE)) return true;
            p.attente = null; return false;
        }
    }
    boolean choisit(boolean photo, boolean plusieurs) {
        cliche = null;
        if (photo) try {
            File f = new File(getCacheDir(), "scan"); f.mkdirs();
            File[] vieux = f.listFiles(); if (vieux != null) for (File v : vieux) v.delete(); // aucun papier gardé
            cliche = new File(f, "scan-" + System.currentTimeMillis() + ".jpg");
            Uri u = Partage.adresse(cliche);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, u).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(ClipData.newRawUri("", u));
            startActivityForResult(i, 2); return true;
        } catch (RuntimeException x) { cliche = null; /* pas d'appareil photo : on choisit une image */ }
        if (Build.VERSION.SDK_INT >= 33) try {
            Intent i = new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*");
            if (plusieurs) i.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, MediaStore.getPickImagesMaxLimit());
            startActivityForResult(i, 1); return true;
        } catch (RuntimeException x) { /* sélecteur absent */ }
        try {
            startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, plusieurs), 1); return true;
        } catch (RuntimeException x) { return false; }
    }
    @Override protected void onActivityResult(int q, int r, Intent i) {
        if (attente == null) return;
        List<Uri> l = new ArrayList<>();
        if (r == RESULT_OK && q == 2 && cliche != null && cliche.length() > 0) l.add(Partage.adresse(cliche));
        if (r == RESULT_OK && q == 1 && i != null) {
            ClipData c = i.getClipData();
            if (c != null) for (int k = 0; k < c.getItemCount(); k++) { if (c.getItemAt(k).getUri() != null) l.add(c.getItemAt(k).getUri()); }
            else if (i.getData() != null) l.add(i.getData());
        }
        attente.onReceiveValue(l.isEmpty() ? null : l.toArray(new Uri[0])); attente = null;
    }
}

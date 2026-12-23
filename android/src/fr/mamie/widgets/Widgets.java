package fr.mamie.widgets;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.widget.RemoteViews;

/** Un widget par tâche : un seul grand bouton qui ouvre l'écran voulu. */
public abstract class Widgets extends AppWidgetProvider {
    abstract int mise();
    abstract String ecran();

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, vue(c));
    }
    RemoteViews vue(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), mise());
        Intent i = new Intent(c, Ouvrir.class).setData(Uri.parse("mamie-ecran:" + ecran())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.bouton, PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
    public static class Appeler extends Widgets { int mise() { return R.layout.w_appeler; } String ecran() { return "appeler"; } }
    public static class Bus extends Widgets { int mise() { return R.layout.w_bus; } String ecran() { return "bus"; } }
    public static class Courrier extends Widgets { int mise() { return R.layout.w_courrier; } String ecran() { return "courrier"; } }
    public static class Photos extends Widgets { int mise() { return R.layout.w_photos; } String ecran() { return "photos"; } }
    public static class Galerie extends Widgets { int mise() { return R.layout.w_galerie; } String ecran() { return "galerie"; } }
}

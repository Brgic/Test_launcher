package ch.lumen.tvlauncher;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.util.DisplayMetrics;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/** Lädt installierte Apps und verwaltet Favoriten und Kachelstil. */
final class AppRepo {
    private static final String K_FAVS = "favorites";
    private static final String K_STYLE = "tile_style";
    private static final String K_NAME = "name_";   // + Schlüssel der Kachel
    private static final String K_HIDDEN = "hidden_apps";

    static final int STYLE_TEXT = 0;    // nur App-Name auf Glas (Standard)
    static final int STYLE_CALM = 1;    // Glas mit gedämpftem Icon
    static final int STYLE_COLOR = 2;   // offizielle TV-Banner
    static final String[] STYLE_NAMES = {"Nur Text", "Dezent", "Farbig"};

    private final Context ctx;
    private final SharedPreferences sp;

    AppRepo(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE);
    }

    /** Eigener Name der Kachel oder null. */
    String getCustomName(String key) {
        return sp.getString(K_NAME + key, null);
    }

    /** null oder leer = wieder den Original-Namen verwenden. */
    void setCustomName(String key, String name) {
        if (name == null || name.trim().isEmpty()) sp.edit().remove(K_NAME + key).apply();
        else sp.edit().putString(K_NAME + key, name.trim()).apply();
    }

    void applyCustomName(AppEntry e) {
        String n = getCustomName(e.key);
        e.label = n != null ? n : e.originalLabel;
    }

    int getStyle() {
        int s = sp.getInt(K_STYLE, STYLE_TEXT);
        return s < 0 || s > 2 ? STYLE_TEXT : s;
    }

    void setStyle(int style) {
        sp.edit().putInt(K_STYLE, style).apply();
    }

    // ------------------------------------------------------------ Ausgeblendete Apps

    /** Paketnamen der ausgeblendeten Kacheln. Eine hidden.txt per ADB wird einmalig übernommen. */
    java.util.Set<String> getHidden() {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        for (String k : sp.getString(K_HIDDEN, "").split("\n")) if (!k.trim().isEmpty()) out.add(k.trim());
        try {
            java.io.File dir = ctx.getExternalFilesDir(null);
            java.io.File f = dir == null ? null : new java.io.File(dir, "hidden.txt");
            if (f != null && f.isFile() && f.length() < 8192) {
                try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (!line.isEmpty() && !line.startsWith("#")) out.add(line);
                    }
                }
                saveHidden(out);
                f.renameTo(new java.io.File(dir, "hidden.applied"));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private void saveHidden(java.util.Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String k : set) sb.append(k).append('\n');
        sp.edit().putString(K_HIDDEN, sb.toString()).commit();
    }

    void setHidden(String key, boolean hidden) {
        java.util.Set<String> set = getHidden();
        if (hidden) set.add(key);
        else set.remove(key);
        saveHidden(set);
    }

    void clearHidden() {
        sp.edit().remove(K_HIDDEN).commit();
    }

    /** Hintergrund-Thread. Alle Apps alphabetisch, Einstellungen am Ende. */
    List<AppEntry> loadAll(Dims d) {
        int style = getStyle();
        PackageManager pm = ctx.getPackageManager();
        LinkedHashMap<String, AppEntry> map = new LinkedHashMap<>();
        collect(pm, Intent.CATEGORY_LEANBACK_LAUNCHER, true, map, d, style);
        collect(pm, Intent.CATEGORY_LAUNCHER, false, map, d, style);

        java.util.Set<String> hidden = getHidden();
        for (String h : hidden) map.remove(h);
        List<AppEntry> apps = new ArrayList<>(map.values());
        for (AppEntry e : apps) applyCustomName(e);
        final Collator col = Collator.getInstance();
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return col.compare(a.label, b.label);
            }
        });

        AppEntry settings = new AppEntry(AppEntry.SETTINGS_KEY, ctx.getString(R.string.settings),
                new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), true);
        if (style != STYLE_TEXT) {
            Images.renderGlass(settings, ctx.getResources().getDrawable(R.drawable.ic_settings, null),
                    d.renderW, d.renderH, d.renderR);
        }
        applyCustomName(settings);
        apps.add(settings);
        return apps;
    }

    private void collect(PackageManager pm, String category, boolean tv,
                         LinkedHashMap<String, AppEntry> map, Dims d, int style) {
        List<ResolveInfo> list = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(category), 0);
        String self = ctx.getPackageName();
        for (ResolveInfo ri : list) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null || self.equals(ai.packageName) || map.containsKey(ai.packageName)) continue;
            try {
                Intent launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setClassName(ai.packageName, ai.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                AppEntry e = new AppEntry(ai.packageName, ri.loadLabel(pm).toString(), launch, tv);
                if (style == STYLE_TEXT) {
                    // keine Bilder: die Kachel zeigt nur den Namen (spart Zeit und Speicher)
                } else if (style == STYLE_CALM) {
                    Images.renderCalm(e, loadIcon(pm, ai), d.renderW, d.renderH, d.renderR);
                } else {
                    Drawable banner = ai.loadBanner(pm);
                    Images.render(e, banner, banner == null ? loadIcon(pm, ai) : null,
                            d.renderW, d.renderH, d.renderR);
                }
                map.put(e.key, e);
            } catch (Throwable ignored) {
                // Eine fehlerhafte App soll den Launcher nicht stoppen
            }
        }
    }

    /** Icon in hoher Auflösung, damit es auf großen Kacheln scharf bleibt. */
    private static Drawable loadIcon(PackageManager pm, ActivityInfo ai) {
        int res = ai.getIconResource();
        if (res != 0) {
            try {
                Resources r = pm.getResourcesForApplication(ai.applicationInfo);
                Drawable d = r.getDrawableForDensity(res, DisplayMetrics.DENSITY_XXXHIGH, null);
                if (d != null) return d.mutate();
            } catch (Exception ignored) {
            }
        }
        return ai.loadIcon(pm).mutate();
    }

    /**
     * null = noch nie gespeichert. Liegt per ADB eine favorites.txt (ein Paketname pro Zeile)
     * im App-Ordner, wird sie einmalig übernommen und danach in favorites.applied umbenannt.
     */
    List<String> getFavoriteKeys() {
        try {
            java.io.File dir = ctx.getExternalFilesDir(null);
            java.io.File f = dir == null ? null : new java.io.File(dir, "favorites.txt");
            if (f != null && f.isFile() && f.length() < 8192) {
                StringBuilder sb = new StringBuilder();
                try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (!line.isEmpty() && !line.startsWith("#")) sb.append(line).append('\n');
                    }
                }
                sp.edit().putString(K_FAVS, sb.toString()).commit();
                f.renameTo(new java.io.File(dir, "favorites.applied"));
            }
        } catch (Throwable ignored) {
        }
        String s = sp.getString(K_FAVS, null);
        if (s == null) return null;
        List<String> out = new ArrayList<>();
        for (String k : s.split("\n")) if (!k.isEmpty()) out.add(k);
        return out;
    }

    void saveFavorites(List<AppEntry> favs) {
        StringBuilder sb = new StringBuilder();
        for (AppEntry e : favs) sb.append(e.key).append('\n');
        sp.edit().putString(K_FAVS, sb.toString()).apply();
    }
}

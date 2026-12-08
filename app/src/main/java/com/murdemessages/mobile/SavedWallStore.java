package com.murdemessages.mobile;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Small local library so an invited wall can be found again after the app is closed. */
public final class SavedWallStore {
    private static final String PREFS = "mur_mobile_preferences";
    private static final String KEY = "saved_walls";

    public static final class WallLink {
        public final String url;
        public final String title;
        public final long addedAt;

        WallLink(String url, String title, long addedAt) {
            this.url = url;
            this.title = title;
            this.addedAt = addedAt;
        }
    }

    private SavedWallStore() {}

    public static List<WallLink> list(Context context) {
        List<WallLink> walls = new ArrayList<>();
        String raw = prefs(context).getString(KEY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) continue;
                String url = item.optString("url", "");
                if (url.isEmpty()) continue;
                walls.add(new WallLink(url, item.optString("title", titleFor(url)), item.optLong("addedAt", 0)));
            }
        } catch (Exception ignored) {
        }
        return walls;
    }

    public static boolean add(Context context, String url, String title) {
        if (!isWallUrl(url)) return false;
        List<WallLink> walls = list(context);
        List<WallLink> updated = new ArrayList<>();
        updated.add(new WallLink(url, title == null || title.trim().isEmpty() ? titleFor(url) : title.trim(), System.currentTimeMillis()));
        for (WallLink wall : walls) if (!wall.url.equals(url)) updated.add(wall);
        JSONArray array = new JSONArray();
        for (WallLink wall : updated) {
            JSONObject item = new JSONObject();
            try {
                item.put("url", wall.url);
                item.put("title", wall.title);
                item.put("addedAt", wall.addedAt);
                array.put(item);
            } catch (Exception ignored) {
            }
        }
        prefs(context).edit().putString(KEY, array.toString()).apply();
        return true;
    }

    public static void remove(Context context, String url) {
        List<WallLink> walls = list(context);
        JSONArray array = new JSONArray();
        for (WallLink wall : walls) {
            if (wall.url.equals(url)) continue;
            JSONObject item = new JSONObject();
            try {
                item.put("url", wall.url);
                item.put("title", wall.title);
                item.put("addedAt", wall.addedAt);
                array.put(item);
            } catch (Exception ignored) {
            }
        }
        prefs(context).edit().putString(KEY, array.toString()).apply();
    }

    public static boolean isWallUrl(String value) {
        try {
            Uri uri = Uri.parse(value);
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && (uri.getHost().equalsIgnoreCase("mur-message.vercel.app") || uri.getHost().endsWith(".vercel.app"));
        } catch (Exception ignored) {
            return false;
        }
    }

    public static String titleFor(String url) {
        try {
            Uri uri = Uri.parse(url);
            String path = uri.getPath();
            if (path != null) {
                String[] parts = path.split("/");
                for (int i = parts.length - 1; i >= 0; i--) if (!parts[i].isEmpty()) return parts[i].replace('-', ' ');
            }
        } catch (Exception ignored) {
        }
        return "Mur invité";
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}

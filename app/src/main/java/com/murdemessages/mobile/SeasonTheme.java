package com.murdemessages.mobile;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.Calendar;

public final class SeasonTheme {
    public final String key;
    public final String title;
    public final String decoration;
    public final int background;
    public final int surface;
    public final int accent;
    public final int text;

    private SeasonTheme(String key, String title, String decoration, String background, String surface, String accent, String text) {
        this.key = key;
        this.title = title;
        this.decoration = decoration;
        this.background = Color.parseColor(background);
        this.surface = Color.parseColor(surface);
        this.accent = Color.parseColor(accent);
        this.text = Color.parseColor(text);
    }

    public static SeasonTheme byKey(String key) {
        if ("noel".equals(key)) return new SeasonTheme(key, "Noël enchanté", "🎄  ✨  🎅  ❄️", "#0B3D2E", "#135C43", "#E7B84B", "#FFF8E7");
        if ("paques".equals(key)) return new SeasonTheme(key, "Pâques fleuries", "🐣  🌷  🐰  🌼", "#FFF4D6", "#FFFDF4", "#D27A55", "#3C2C24");
        if ("rose".equals(key)) return new SeasonTheme(key, "Octobre rose", "🎀  🌸  💗  ✨", "#FFF0F6", "#FFFFFF", "#D84C88", "#51263C");
        if ("bleu".equals(key)) return new SeasonTheme(key, "Novembre bleu", "💙  🌌  🔷  ✨", "#EAF4FF", "#FFFFFF", "#246BCE", "#162A47");
        if ("hiver".equals(key)) return new SeasonTheme(key, "Hiver lumineux", "❄️  ☕  🧣  ✨", "#EAF2FF", "#FFFFFF", "#527CA8", "#1B2B3A");
        if ("ete".equals(key)) return new SeasonTheme(key, "Été solaire", "☀️  🌴  🌊  🍉", "#FFF4C7", "#FFFFFF", "#E27634", "#44321A");
        if ("printemps".equals(key)) return new SeasonTheme(key, "Printemps", "🌱  🌸  🦋  🌼", "#EAF8ED", "#FFFFFF", "#4B9B66", "#233B2B");
        if ("automne".equals(key)) return new SeasonTheme(key, "Automne chaleureux", "🍂  🍁  ☕  🧡", "#FFF0DE", "#FFFFFF", "#C76232", "#4A291D");
        return new SeasonTheme("classique", "Mur lumineux", "💬  ✨  🤍", "#F4F1ED", "#FFFFFF", "#725B45", "#2C2824");
    }

    public static SeasonTheme automatic() {
        Calendar now = Calendar.getInstance();
        int month = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);
        if (month == 12) return byKey("noel");
        if (month == 10 && day >= 15) return byKey("rose");
        if (month == 11) return byKey("bleu");
        if (month == 6 || month == 7 || month == 8) return byKey("ete");
        if (month == 3 || month == 4 || month == 5) return byKey("printemps");
        if (month == 9 || month == 10) return byKey("automne");
        return byKey("hiver");
    }

    public static SeasonTheme load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("mur_mobile_preferences", Context.MODE_PRIVATE);
        String override = prefs.getString("theme", "auto");
        return "auto".equals(override) ? automatic() : byKey(override);
    }

    public static String nextKey(Context context) {
        String current = context.getSharedPreferences("mur_mobile_preferences", Context.MODE_PRIVATE)
                .getString("theme", "auto");
        String[] keys = {"auto", "classique", "noel", "paques", "rose", "bleu", "hiver", "printemps", "ete", "automne"};
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(current)) return keys[(i + 1) % keys.length];
        return "auto";
    }
}

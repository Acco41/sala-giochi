package com.salagiochi;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;
import java.util.Locale;

/** Player preferences, plus where each game keeps its saves. */
final class Settings {
    static boolean sound = true, anim = true;
    static int table, back, lang;

    static SharedPreferences main(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }

    /** One file per game, so autosaving a move never rewrites the other games. */
    static SharedPreferences game(Context c, String tile) { return c.getSharedPreferences("game_" + tile, Context.MODE_PRIVATE); }

    /** Counted at the start, so a solitaire abandoned when stuck still lowers the win rate. */
    static void started(Context c, String tile) {
        SharedPreferences p = game(c, tile);
        SharedPreferences.Editor e = p.edit().putInt("played", p.getInt("played", 0) + 1);
        if (p.contains("auto")) e.putInt("streak", 0);
        e.apply();
    }

    /** result is Game.result(): 1 won, 2 lost, 3 draw. */
    static void finished(Context c, String tile, int result) {
        SharedPreferences p = game(c, tile);
        String key = result == 1 ? "won" : result == 2 ? "lost" : "draw";
        SharedPreferences.Editor e = p.edit().putInt(key, p.getInt(key, 0) + 1);
        if (result == 1) {
            int streak = p.getInt("streak", 0) + 1;
            e.putInt("streak", streak).putInt("best", Math.max(streak, p.getInt("best", 0)));
        } else if (result == 2) e.putInt("streak", 0);
        e.apply();
    }

    static Room room(Context c) { return Room.parse(main(c).getString("room", null)); }

    static void saveRoom(Context c, Room room) { main(c).edit().putString("room", room.dump()).apply(); }

    static void award(Context c, int stars) {
        Room room = room(c);
        room.stars += stars;
        saveRoom(c, room);
    }

    /** Today's quests, new ones if the date has changed since the last look. */
    static Quests quests(Context c) {
        Calendar now = Calendar.getInstance();
        Quests q = Quests.parse(main(c).getString("quests", null), now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR));
        saveQuests(c, q);
        return q;
    }

    static void saveQuests(Context c, Quests q) { main(c).edit().putString("quests", q.dump()).apply(); }

    /** Records progress and pays any quest it finishes. Returns the stars paid. */
    static int quest(Context c, int what, int tile) {
        Quests q = quests(c);
        int stars = q.report(what, tile);
        saveQuests(c, q);
        if (stars > 0) award(c, stars);
        return stars;
    }

    static String stats(Context c, String tile) {
        SharedPreferences p = game(c, tile);
        int won = p.getInt("won", 0), lost = p.getInt("lost", 0), draw = p.getInt("draw", 0);
        int played = Math.max(p.getInt("played", 0), won + lost + draw); // games already running when stats arrived
        if (played == 0) return Game.t("Not played yet", "Mai giocata");
        String s = Game.t("Played ", "Partite ") + played + "   " + Game.t("Won ", "Vinte ") + won + " (" + won * 100 / played + "%)";
        if (lost > 0) s += "   " + Game.t("Lost ", "Perse ") + lost;
        if (draw > 0) s += "   " + Game.t("Drawn ", "Pareggi ") + draw;
        return s + "\n" + Game.t("Current streak ", "Serie attuale ") + p.getInt("streak", 0) + "   " + Game.t("Best streak ", "Serie migliore ") + p.getInt("best", 0);
    }

    static void load(Context c) {
        SharedPreferences p = main(c);
        sound = p.getBoolean("sound", true);
        anim = p.getBoolean("anim", true);
        table = p.getInt("table", 0);
        back = p.getInt("back", 0);
        lang = p.getInt("lang", 0);
        Game.IT = lang == 1 || (lang == 0 && Locale.getDefault().getLanguage().equals("it"));
    }

    static void save(Context c) {
        main(c).edit().putBoolean("sound", sound).putBoolean("anim", anim).putInt("table", table).putInt("back", back).putInt("lang", lang).apply();
        load(c);
    }
}

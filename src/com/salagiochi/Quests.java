package com.salagiochi;

import java.util.Arrays;

/** Three quests a day. The first earns 1 star, the second 2 and the third 3, and each asks for more play. No Android imports. */
final class Quests {
    static final int MOVES = 0, WINS = 1, VARIETY = 2, STAGES = 3, KINDS = 4, COUNT = 3;
    /** The goal of each kind in each slot. Zero means the kind is not offered in that slot. */
    static final int[][] TARGET = {{15, 40, 80}, {0, 1, 2}, {2, 3, 0}, {1, 2, 3}};

    final int day;
    final int[] kind = new int[COUNT];
    /** Index into Game.TILES for MOVES, otherwise -1. */
    final int[] tile = new int[COUNT];
    /** How far each quest has come. For VARIETY, one bit per game played. */
    final int[] done = new int[COUNT];

    Quests(int day) {
        this.day = day;
        Arrays.fill(kind, -1);
        for (int i = 0; i < COUNT; i++) roll(i);
    }

    /** Replaces a quest with a different one of the same reward. */
    void roll(int i) {
        for (;;) {
            int k = Game.rnd.nextInt(KINDS), t = k == MOVES ? Game.rnd.nextInt(Game.TILES.length) : -1;
            if (TARGET[k][i] == 0 || taken(k, t)) continue;
            kind[i] = k;
            tile[i] = t;
            done[i] = 0;
            return;
        }
    }

    private boolean taken(int k, int t) {
        for (int i = 0; i < COUNT; i++) if (kind[i] == k && tile[i] == t) return true;
        return false;
    }

    int stars(int i) { return i + 1; }

    int target(int i) { return TARGET[kind[i]][i]; }

    int count(int i) { return kind[i] == VARIETY ? Integer.bitCount(done[i]) : done[i]; }

    boolean complete(int i) { return count(i) >= target(i); }

    int completed() {
        int n = 0;
        for (int i = 0; i < COUNT; i++) if (complete(i)) n++;
        return n;
    }

    /** Records one MOVES, WINS or STAGES event. Returns the stars of any quest this finished. */
    int report(int what, int t) {
        int stars = 0;
        for (int i = 0; i < COUNT; i++) {
            if (complete(i)) continue;
            if (what == MOVES && kind[i] == VARIETY) done[i] |= 1 << t;
            else if (what == kind[i] && (what != MOVES || tile[i] == t)) done[i]++;
            else continue;
            if (complete(i)) stars += stars(i);
        }
        return stars;
    }

    String text(int i) {
        int n = target(i);
        switch (kind[i]) {
            case MOVES: return Game.t("Make " + n + " moves in ", "Fai " + n + " mosse a ") + Game.title(Game.TILES[tile[i]]);
            case WINS: return n == 1 ? Game.t("Win a game of any kind", "Vinci una partita a un gioco qualsiasi") : Game.t("Win " + n + " games of any kind", "Vinci " + n + " partite a giochi qualsiasi");
            case VARIETY: return Game.t("Play " + n + " different games", "Gioca a " + n + " giochi diversi");
            default: return Game.t("Pass " + n + (n == 1 ? " stage of " : " stages of "), "Supera " + n + (n == 1 ? " livello di " : " livelli di ")) + Game.title("fila");
        }
    }

    String dump() {
        StringBuilder b = new StringBuilder().append(day);
        for (int i = 0; i < COUNT; i++) b.append(',').append(kind[i]).append(',').append(tile[i]).append(',').append(done[i]);
        return b.toString();
    }

    /** A save from another day, or a damaged one, gives today's new quests. */
    static Quests parse(String s, int today) {
        if (s == null) return new Quests(today);
        try {
            String[] p = s.split(",");
            if (Integer.parseInt(p[0]) != today) return new Quests(today);
            Quests q = new Quests(today);
            for (int i = 0; i < COUNT; i++) {
                q.kind[i] = Integer.parseInt(p[1 + i * 3]);
                q.tile[i] = Integer.parseInt(p[2 + i * 3]);
                q.done[i] = Integer.parseInt(p[3 + i * 3]);
                q.text(i); // throws on a kind or game that does not exist
            }
            return q;
        } catch (RuntimeException e) {
            return new Quests(today);
        }
    }
}

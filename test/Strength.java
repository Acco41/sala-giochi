package com.salagiochi;

import java.util.Arrays;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Measures whether higher levels really play better. Not run by build.ps1, because it is slow.
 * Both sides are played by the computer code: seat 0 is played by swapping the two sides of
 * the table, calling aiStep, and swapping back.
 */
final class Strength {
    static void swap(Game.Pile a, Game.Pile b) {
        int[] t = Arrays.copyOf(a.c, a.n);
        a.n = 0;
        for (int i = 0; i < b.n; i++) a.add(b.c[i]);
        b.n = 0;
        for (int c : t) b.add(c);
    }

    static void swap(int[] v, int i) {
        int t = v[i];
        v[i] = v[i + 1];
        v[i + 1] = t;
    }

    static void mirror(Game g) {
        int[] v = g.v;
        if (g instanceof Briscola) {
            Briscola b = (Briscola) g;
            swap(b.hand, b.aiHand);
            swap(b.myPlay, b.aiPlay);
            swap(v, Briscola.SCORE);
            v[Briscola.LEADER] ^= 1;
        } else if (g instanceof Scala) {
            Scala s = (Scala) g;
            swap(s.hand, s.aiHand);
            for (int i = 0; i < 8; i++) swap(s.myMelds[i], s.aiMelds[i]);
            swap(v, Scala.OPEN);
            swap(v, Scala.TOTAL);
            v[Scala.TURN] ^= 1;
            v[Scala.DEALER] ^= 1;
        } else if (g instanceof Canasta) {
            Canasta c = (Canasta) g;
            swap(c.hand, c.aiHand);
            for (int i = 0; i < Canasta.SLOTS; i++) swap(c.melds[0][i], c.melds[1][i]);
            swap(v, Canasta.OPEN);
            swap(v, Canasta.TOTAL);
            v[Canasta.TURN] ^= 1;
            v[Canasta.DEALER] ^= 1;
        } else {
            Burraco b = (Burraco) g;
            swap(b.hands[0], b.hands[1]);
            swap(b.poz[0], b.poz[1]);
            for (int i = 0; i < Burraco.SLOTS; i++) swap(b.melds[0][i], b.melds[1][i]);
            swap(v, Burraco.POZ);
            swap(v, Burraco.TOTAL);
            v[Burraco.TURN] ^= 1;
            v[Burraco.DEALER] ^= 1;
        }
    }

    /** Plays one game. Returns result(), or 0 if it never finished. */
    static int play(Game g, int seat0, int seat1) {
        for (int guard = 0; guard < 30000 && g.result() == 0; guard++) {
            g.level = seat1;
            if (g.aiStep()) continue;
            if (g.result() != 0) break;
            mirror(g);
            g.level = seat0;
            boolean did = g.aiStep();
            mirror(g);
            if (!did) return 0;
        }
        return g.result();
    }

    /** Second command line argument: run only games whose name contains this. */
    static String only = "";

    static void duel(String name, Supplier<Game> make, int games) {
        if (!name.contains(only)) return;
        for (int[] pair : new int[][]{{0, 1}, {1, 2}, {0, 2}}) {
            double high = 0;
            int unfinished = 0;
            for (int n = 0; n < games; n++) {
                // Seat 0 starts more often, so each level takes both seats equally.
                boolean highFirst = n % 2 == 0;
                int r = play(make.get(), highFirst ? pair[1] : pair[0], highFirst ? pair[0] : pair[1]);
                if (r == 0) unfinished++;
                else if (r == 3) high += .5;
                else if ((r == 1) == highFirst) high++;
            }
            System.out.printf("%-10s level %d beats level %d: %5.1f%%  unfinished %d of %d%n", name, pair[1], pair[0],
                    100 * high / Math.max(1, games - unfinished), unfinished, games);
        }
    }

    /** Seat 0 plays at one level against three computers at another. An even game is 25%. */
    static double hearts(int seat0, int others, int games) {
        int won = 0;
        for (int n = 0; n < games; n++) {
            Hearts h = new Hearts();
            for (int guard = 0; guard < 30000 && h.result() == 0; guard++) {
                if (h.v[Hearts.PHASE] == 0) {
                    Integer[] order = new Integer[h.h[0].n];
                    for (int i = 0; i < order.length; i++) order[i] = i;
                    h.level = seat0;
                    Arrays.sort(order, (x, y) -> h.passScore(h.h[0], h.h[0].c[y]) - h.passScore(h.h[0], h.h[0].c[x]));
                    h.level = others;
                    for (int i = 0; i < 3; i++) h.tap(h.h[0], order[i]);
                    continue;
                }
                h.level = others;
                if (h.aiStep()) continue;
                if (h.result() != 0) break;
                h.level = seat0;
                h.tap(h.h[0], h.aiChoice(0));
            }
            if (h.result() == 1) won++;
        }
        return 100.0 * won / games;
    }

    public static void main(String[] a) {
        int scale = a.length > 0 ? Integer.parseInt(a[0]) : 1;
        if (a.length > 1) only = a[1];
        Game.rnd = new Random(21);
        duel("briscola", Briscola::new, 20000 * scale);
        duel("scala", Scala::new, 400 * scale);
        duel("canasta", Canasta::new, 400 * scale);
        duel("burraco", () -> new Burraco(2), 400 * scale);
        if ("hearts".contains(only)) for (int[] p : new int[][]{{1, 0}, {1, 1}, {1, 2}, {2, 1}, {2, 0}, {0, 2}})
            System.out.printf("hearts     level %d against three level %d: wins %5.1f%%%n", p[0], p[1], hearts(p[0], p[1], 3000 * scale));
    }
}

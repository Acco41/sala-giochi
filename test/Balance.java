package com.salagiochi;

import java.util.ArrayList;
import java.util.Random;

/** Measures how often a simple player passes each Match Three stage on the first try. Not run by build.ps1. */
final class Balance {
    /** Picks the possible swap that clears the most goal tiles at once, or a random one. */
    static int[] choose(Fila f) {
        ArrayList<int[]> all = new ArrayList<>();
        int best = -1;
        for (int i = 0; i < f.cell.length; i++)
            for (int j : new int[]{i % Fila.ACROSS < Fila.ACROSS - 1 ? i + 1 : -1, i / Fila.ACROSS < Fila.DOWN - 1 ? i + Fila.ACROSS : -1}) {
                if (j < 0) continue;
                if (f.crown(i) || f.crown(j)) { // a crown is worth using as soon as it would clear a goal
                    int kind = f.kind(f.crown(i) ? j : i), value = 0;
                    for (int k = 0; k < f.cell.length; k++) {
                        if (f.kind(k) != kind) continue;
                        value++;
                        for (int g = 0; g < 2; g++) if (f.goal[g].n > 0 && (f.goal[g].c[0] & Fila.KIND_BITS) == kind && f.v[Fila.NEED + g] > 0) value += 10;
                    }
                    if (value > best) {
                        best = value;
                        all.clear();
                    }
                    if (value == best) all.add(new int[]{i, j});
                    continue;
                }
                f.exchange(i, j);
                int score = 0;
                boolean[] hit = f.matches();
                for (int k = 0; k < hit.length; k++) {
                    if (!hit[k]) continue;
                    score += 1;
                    for (int g = 0; g < 2; g++) if (f.goal[g].n > 0 && (f.goal[g].c[0] & Fila.KIND_BITS) == f.kind(k) && f.v[Fila.NEED + g] > 0) score += 10;
                }
                f.exchange(i, j);
                if (score == 0) continue;
                if (score > best) {
                    best = score;
                    all.clear();
                }
                if (score == best) all.add(new int[]{i, j});
            }
        return all.get(Game.rnd.nextInt(all.size()));
    }

    /** Plays one attempt at a stage. True if it passed. */
    static boolean attempt(int level, int stage) {
        Fila f = (Fila) Game.make("fila", level);
        f.start(stage);
        for (int guard = 0; guard < 2000; guard++) {
            if (f.v[Fila.PHASE] == 0) {
                if (f.v[Fila.STAGE] != stage) return true;
                if (f.notice != null) return false;
                int[] m = choose(f);
                f.swap(m[0], m[1]);
            }
            f.aiStep();
            if (f.result() == 1) return true;
            if (f.notice != null) return f.v[Fila.STAGE] != stage;
        }
        throw new AssertionError("stuck");
    }

    public static void main(String[] a) {
        Game.rnd = new Random(41);
        int games = a.length > 0 ? Integer.parseInt(a[0]) : 300;
        for (int level = 0; level < 3; level++) {
            StringBuilder b = new StringBuilder("level " + level + ":");
            for (int stage = 0; stage < Fila.STAGES; stage++) {
                int won = 0;
                for (int n = 0; n < games; n++) if (attempt(level, stage)) won++;
                b.append(' ').append(100 * won / games).append('%');
            }
            System.out.println(b);
        }
    }
}

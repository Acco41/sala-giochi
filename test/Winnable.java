package com.salagiochi;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;

/**
 * How many Castle deals can be won, by exhaustive search with a node limit. Not run by build.ps1.
 * Optional arguments: deals per level, node limit per deal.
 */
final class Winnable {
    static final class State {
        final int[][] tab = new int[8][];
        final int[] done = new int[4]; // cards on each foundation
        int[] cells;

        State copy() {
            State s = new State();
            for (int i = 0; i < 8; i++) s.tab[i] = tab[i];
            System.arraycopy(done, 0, s.done, 0, 4);
            s.cells = cells.clone();
            return s;
        }

        void take(int col) { tab[col] = Arrays.copyOf(tab[col], tab[col].length - 1); }

        void push(int col, int c) {
            tab[col] = Arrays.copyOf(tab[col], tab[col].length + 1);
            tab[col][tab[col].length - 1] = c;
        }

        boolean won() { return done[0] + done[1] + done[2] + done[3] == 52; }

        String key() {
            String[] cols = new String[8];
            for (int i = 0; i < 8; i++) cols[i] = Arrays.toString(tab[i]);
            Arrays.sort(cols);
            int[] c = cells.clone();
            Arrays.sort(c);
            return Arrays.toString(done) + Arrays.toString(c) + String.join("", cols);
        }
    }

    static int suit(int c) { return c / 13; }
    static int rank(int c) { return c % 13 + 1; }
    static boolean fits(State s, int c) { return rank(c) == s.done[suit(c)] + 1; }

    /** A card nothing can still be placed on goes up at once. This never loses a win. */
    static void settle(State s) {
        for (boolean again = true; again; ) {
            again = false;
            int low = Math.min(Math.min(s.done[0], s.done[1]), Math.min(s.done[2], s.done[3]));
            for (int i = 0; i < 8; i++) {
                if (s.tab[i].length == 0) continue;
                int c = s.tab[i][s.tab[i].length - 1];
                if (fits(s, c) && rank(c) <= low + 1) {
                    s.take(i);
                    s.done[suit(c)]++;
                    again = true;
                }
            }
            for (int i = 0; i < s.cells.length; i++) {
                int c = s.cells[i];
                if (c >= 0 && fits(s, c) && rank(c) <= low + 1) {
                    s.cells[i] = -1;
                    s.done[suit(c)]++;
                    again = true;
                }
            }
        }
    }

    static HashSet<String> seen;
    static int limit;

    /** 1 won, 0 no win below this state, -1 ran out of nodes. */
    static int search(State s) {
        settle(s);
        if (s.won()) return 1;
        if (!seen.add(s.key())) return 0;
        if (seen.size() > limit) return -1;
        boolean unknown = false;
        // Foundations first, then builds on cards, then empty columns, then free cells.
        for (int pass = 0; pass < 4; pass++) {
            for (int from = 0; from < 8 + s.cells.length; from++) {
                boolean cell = from >= 8;
                int c = cell ? s.cells[from - 8] : s.tab[from].length == 0 ? -1 : s.tab[from][s.tab[from].length - 1];
                if (c < 0) continue;
                if (pass == 0 && fits(s, c)) {
                    State n = s.copy();
                    lift(n, from);
                    n.done[suit(c)]++;
                    int r = search(n);
                    if (r == 1) return 1;
                    unknown |= r < 0;
                } else if (pass == 1 || pass == 2) {
                    boolean tried = false;
                    for (int to = 0; to < 8; to++) {
                        if (!cell && to == from) continue;
                        boolean empty = s.tab[to].length == 0;
                        if (empty != (pass == 2)) continue;
                        if (empty && (tried || (!cell && s.tab[from].length == 1))) continue; // empty columns are all alike
                        if (!empty && rank(s.tab[to][s.tab[to].length - 1]) != rank(c) + 1) continue;
                        tried = true;
                        State n = s.copy();
                        lift(n, from);
                        n.push(to, c);
                        int r = search(n);
                        if (r == 1) return 1;
                        unknown |= r < 0;
                    }
                } else if (pass == 3 && !cell) {
                    for (int k = 0; k < s.cells.length; k++) {
                        if (s.cells[k] >= 0) continue;
                        State n = s.copy();
                        lift(n, from);
                        n.cells[k] = c;
                        int r = search(n);
                        if (r == 1) return 1;
                        unknown |= r < 0;
                        break;
                    }
                }
                if (seen.size() > limit) return -1;
            }
        }
        return unknown ? -1 : 0;
    }

    static void lift(State s, int from) {
        if (from >= 8) s.cells[from - 8] = -1;
        else s.take(from);
    }

    public static void main(String[] a) throws Exception {
        int deals = a.length > 0 ? Integer.parseInt(a[0]) : 200;
        limit = a.length > 1 ? Integer.parseInt(a[1]) : 200000;
        Game.rnd = new Random(31);
        Thread t = new Thread(null, () -> {
            for (int level = 0; level < 3; level++) {
                int won = 0, lost = 0, open = 0;
                for (int n = 0; n < deals; n++) {
                    Castle g = (Castle) Game.make("castle", level);
                    State s = new State();
                    for (int i = 0; i < 8; i++) {
                        s.tab[i] = new int[g.tab[i].n];
                        for (int k = 0; k < g.tab[i].n; k++) s.tab[i][k] = g.tab[i].c[k] & 63;
                    }
                    Arrays.fill(s.done, 1);
                    s.cells = new int[new int[]{3, 1, 0}[level]];
                    Arrays.fill(s.cells, -1);
                    seen = new HashSet<>();
                    int r = search(s);
                    if (r == 1) won++;
                    else if (r == 0) lost++;
                    else open++;
                }
                System.out.printf("castle level %d: winnable %d, proven impossible %d, undecided %d, of %d deals%n", level, won, lost, open, deals);
            }
        }, "search", 1L << 30);
        t.start();
        t.join();
    }
}

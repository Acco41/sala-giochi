package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;

/** Flower sorting: move the top flowers from vase to vase until every vase holds one colour. No Android imports. */
final class Fiori extends Game {
    static final int CAP = 4, PICK = 0, BUDGET = 20000;
    static final int[] COLOR = {0xFFC62828, 0xFF1F5FB8, 0xFFC8962B, 0xFF1C7A45, 0xFF6A3FA0, 0xFFD81B7A, 0xFFEF7C00, 0xFF0097C7, 0xFF8A5A2B};
    final int kinds = new int[]{5, 7, 9}[level], count = kinds + 2;
    /** Vase k is cells k * CAP to k * CAP + CAP - 1, bottom first. They are the first piles. */
    final Pile[] cell = new Pile[count * CAP];
    /** Moves still to make from the position planFor, each as from * 16 + to. Not saved: a hint works it out again. */
    private ArrayList<Integer> plan;
    private String planFor;
    private boolean poured;

    Fiori() {
        tiles = slides = center = true;
        cardRatio = 1;
        cardWidth = .96f;
        int perRow = (count + 1) / 2;
        cols = perRow * 1.2f;
        rows = CAP * 2 + .8f;
        for (int k = 0; k < count; k++) {
            int row = k / perRow, inRow = row == 0 ? perRow : count - perRow;
            for (int i = 0; i < CAP; i++)
                cell[k * CAP + i] = pile(.12f + (perRow - inRow) * .6f + k % perRow * 1.2f, row * (CAP + .6f) + CAP - 1 - i, 0, 0);
        }
        Pile deck = new Pile(0, 0, 0, 0);
        do { // a random deal is nearly always winnable, and the search makes sure
            deck.n = 0;
            for (int i = 0; i < kinds * CAP; i++) deck.add(i / CAP | UP);
            shuffle(deck);
            for (int i = 0; i < kinds * CAP; i++) {
                cell[i].n = 1;
                cell[i].c[0] = deck.c[i];
            }
            plan = solve(vases());
        } while (plan == null || plan.isEmpty());
        planFor = String.join("|", vases());
    }

    @Override void layoutWide() {
        cols = count * 1.2f;
        rows = CAP + .2f;
        for (int k = 0; k < count; k++)
            for (int i = 0; i < CAP; i++) cell[k * CAP + i].at(.12f + k * 1.2f, CAP - 1 - i);
    }

    /** Each vase as letters, bottom first. */
    String[] vases() {
        String[] s = new String[count];
        for (int k = 0; k < count; k++) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < CAP && cell[k * CAP + i].n > 0; i++) b.append((char) ('a' + (cell[k * CAP + i].c[0] & 63)));
            s[k] = b.toString();
        }
        return s;
    }

    /** How many flowers on top are alike. */
    static int run(String vase) {
        int n = vase.isEmpty() ? 0 : 1;
        while (n > 0 && n < vase.length() && vase.charAt(vase.length() - 1 - n) == vase.charAt(vase.length() - 1)) n++;
        return n;
    }

    static boolean sorted(String vase) { return vase.isEmpty() || run(vase) == CAP; }

    /** How many flowers go from a to b: the top ones alike, as many as fit. 0 when the move is not allowed. */
    static int pour(String[] s, int a, int b) {
        String from = s[a], to = s[b];
        if (a == b || from.isEmpty() || to.length() == CAP) return 0;
        if (to.isEmpty()) return run(from) == from.length() ? 0 : run(from); // one colour alone gains nothing in an empty vase
        return to.charAt(to.length() - 1) == from.charAt(from.length() - 1) ? Math.min(run(from), CAP - to.length()) : 0;
    }

    /** The moves that finish the game, or null when the search finds none within its budget. */
    static ArrayList<Integer> solve(String[] s) {
        ArrayList<Integer> path = new ArrayList<>();
        return search(s.clone(), new HashSet<String>(), path, new int[]{BUDGET}) ? path : null;
    }

    private static boolean search(String[] s, HashSet<String> seen, ArrayList<Integer> path, int[] budget) {
        boolean done = true;
        for (String vase : s) done &= sorted(vase);
        if (done) return true;
        String[] key = s.clone();
        Arrays.sort(key); // which vase holds what does not matter
        if (budget[0]-- <= 0 || path.size() > 200 || !seen.add(String.join("|", key))) return false;
        for (int pass = 0; pass < 2; pass++) // onto flowers first, then into an empty vase
            for (int a = 0; a < s.length; a++)
                for (int b = 0; b < s.length; b++) {
                    int n = pour(s, a, b);
                    if (n == 0 || s[b].isEmpty() != (pass == 1)) continue;
                    String from = s[a], to = s[b];
                    s[b] = to + from.substring(from.length() - n);
                    s[a] = from.substring(0, from.length() - n);
                    path.add(a * 16 + b);
                    if (search(s, seen, path, budget)) return true;
                    path.remove(path.size() - 1);
                    s[a] = from;
                    s[b] = to;
                    if (to.isEmpty()) break; // one empty vase is like another
                }
        return false;
    }

    @Override boolean tap(Pile p, int i) {
        int k = piles.indexOf(p) / CAP, pick = v[PICK] - 1;
        if (result() != 0) return false;
        String[] s = vases();
        int n = pick < 0 ? 0 : pour(s, pick, k);
        if (n > 0) {
            for (int j = 0; j < n; j++) cell[k * CAP + s[k].length() + j].add(cell[pick * CAP + s[pick].length() - 1 - j].pop());
            v[PICK] = 0;
            poured = true;
            // Following the hints keeps to one plan, so they cannot lead round in a circle.
            if (plan != null && !plan.isEmpty() && plan.get(0) == pick * 16 + k && String.join("|", s).equals(planFor)) {
                plan.remove(0);
                planFor = String.join("|", vases());
            } else planFor = null;
            return true;
        }
        if (pick == k) {
            v[PICK] = 0;
            return true;
        }
        if (s[k].isEmpty() || sorted(s[k])) return false;
        v[PICK] = k + 1;
        return true;
    }

    /** Only a move can be undone, not picking a vase. */
    @Override boolean userTap(Pile p, int i) {
        String before = save();
        poured = false;
        if (!tap(p, i)) return false;
        if (poured) remember(before);
        return true;
    }

    @Override boolean won() {
        for (String vase : vases()) if (!sorted(vase)) return false;
        return true;
    }

    @Override String status() {
        String[] s = vases();
        int done = 0;
        boolean stuck = true;
        for (int a = 0; a < count; a++) {
            if (s[a].length() == CAP && sorted(s[a])) done++;
            for (int b = 0; b < count; b++) stuck &= pour(s, a, b) == 0;
        }
        if (stuck && done < kinds) return t("No moves left. Press Undo", "Nessuna mossa. Premi Annulla");
        return t("Vases done: ", "Vasi completati: ") + done + "/" + kinds;
    }

    /** Works out the whole way to the end and shows its first move, picking the vase for the player. */
    @Override void hint() {
        if (result() != 0) return;
        String[] s = vases();
        String now = String.join("|", s);
        if (!now.equals(planFor)) {
            plan = solve(s);
            planFor = now;
        }
        if (plan == null || plan.isEmpty()) {
            toast = t("No way to finish from here. Press Undo", "Da qui non si riesce a finire. Premi Annulla");
            return;
        }
        int a = plan.get(0) / 16, b = plan.get(0) % 16;
        v[PICK] = a + 1;
        mark(cell[a * CAP + s[a].length() - 1], 0);
        mark(cell[b * CAP + s[b].length()], 0);
        toast = t("Tap the lit vase to move the flowers there", "Tocca il vaso illuminato per spostarci i fiori");
    }

    @Override int tileFill(Pile p) {
        int at = piles.indexOf(p);
        if (at < 0) return 0xFFFFFDF6; // a flower in flight
        int k = at / CAP;
        String vase = vases()[k];
        if (run(vase) == CAP) return 0xFFD6EDC8;
        return k == v[PICK] - 1 && at % CAP >= vase.length() - run(vase) ? 0xFFFFE08A : 0xFFFFFDF6;
    }

    @Override int tileInk(Pile p) { return COLOR[p.c[0] & 63]; }

    @Override int tileShape(Pile p) { return 7; }
}

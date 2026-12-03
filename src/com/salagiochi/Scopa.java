package com.salagiochi;

import java.util.ArrayList;

/**
 * Scopa for two with the 40 Piacentine cards. A played card waits in its own pile for a moment, so both players see it,
 * and the next step takes the cards or leaves it on the table. First to 11 points wins.
 */
final class Scopa extends Game {
    static final int TURN = 0, MASK = 1, TAKE = 2, WHO = 3, LAST = 4, SCOPE = 5, TOTAL = 7, OVER = 9, DEALER = 10;
    static final int COINS = 3, SETTEBELLO = COINS * 13 + 6, GOAL = 11;
    final Pile stock = pile(0, 0, 0, 0), aiHand = pile(1.3f, 0, .6f, 0), play = pile(4.3f, 0, 0, 0);
    final Pile table = pile(0, 1.9f, 1.07f, 0), hand = pile(.9f, 5.6f, 1.1f, 0);
    /** Cards each player has taken this round. Never drawn. */
    final Pile[] won = {pile(-1, 0, 0, 0), pile(-1, 0, 0, 0)};

    Scopa() {
        cols = 5.3f;
        rows = 7.3f;
        center = true;
        undoable = false;
        italian = true;
        cardRatio = 1.75f; // Piacentine cards are tall
        play.slot = table.slot = hand.slot = aiHand.slot = false;
        table.wrap = 5;
        newRound();
    }

    @Override void layoutWide() {
        cols = 10;
        rows = 3.7f;
        stock.at(0, 0);
        aiHand.at(1.2f, 0);
        aiHand.dx = .5f;
        play.at(0, 1.9f);
        hand.at(1.2f, 1.9f);
        hand.dx = 1.05f;
        table.at(4.6f, 0);
    }

    void newRound() {
        for (Pile p : piles) p.n = 0;
        for (int s = 0; s < 4; s++)
            for (int r = 0; r < 13; r++)
                if (r < 7 || r > 9) stock.add(s * 13 + r);
        shuffle(stock);
        dealHands();
        for (int k = 0; k < 4; k++) deal(stock, table, true);
        v[DEALER] ^= 1;
        v[TURN] = 1 - v[DEALER];
        v[MASK] = v[TAKE] = v[SCOPE] = v[SCOPE + 1] = 0;
    }

    void dealHands() {
        for (int k = 0; k < 3; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
    }

    /** Fante, Cavallo and Re count 8, 9 and 10. */
    static int val(int c) { return rank(c) <= 7 ? rank(c) : rank(c) - 3; }

    /** Every way a card of this value can take from the table, as bits of table places: one equal card if there is one, otherwise cards that add up to it. */
    ArrayList<Integer> takes(int value) {
        ArrayList<Integer> out = new ArrayList<>();
        for (int i = 0; i < table.n && i < 30; i++) if (val(table.c[i]) == value) out.add(1 << i);
        if (out.isEmpty()) sums(value, 0, 0, out);
        return out;
    }

    void sums(int left, int from, int mask, ArrayList<Integer> out) {
        if (left == 0) {
            out.add(mask);
            return;
        }
        for (int i = from; i < table.n && i < 30; i++)
            if (val(table.c[i]) <= left) sums(left - val(table.c[i]), i + 1, mask | 1 << i, out);
    }

    static int prize(int c) { return ((c & 63) == SETTEBELLO ? 40 : 0) + (suit(c) == COINS ? 8 : 0) + (rank(c) == 7 ? 12 : rank(c) == 6 ? 4 : rank(c) == 1 ? 3 : 0) + 3; }

    /** How good it is to play this card and take these table cards, or to leave it when take is 0. */
    int gain(int card, int take) {
        if (take == 0) {
            int sum = val(card);
            for (int i = 0; i < table.n; i++) sum += val(table.c[i]);
            return -prize(card) - (sum <= 10 ? 15 : 0); // a table that adds up to ten or less invites a scopa
        }
        int g = 10 + prize(card);
        for (int i = 0; i < table.n; i++) if ((take >> i & 1) != 0) g += prize(table.c[i]);
        boolean lastPlay = stock.n == 0 && hand.n + aiHand.n == 1;
        return g + (Integer.bitCount(take) == table.n && !lastPlay ? 60 : 0);
    }

    int bestTake(int card) {
        int best = 0, bestGain = Integer.MIN_VALUE;
        for (int take : takes(val(card)))
            if (gain(card, take) > bestGain) {
                bestGain = gain(card, take);
                best = take;
            }
        return best;
    }

    /** The place in h of the best card to play. */
    int bestCard(Pile h, boolean careless) {
        int best = 0, bestGain = Integer.MIN_VALUE;
        for (int i = 0; i < h.n; i++) {
            int g = careless ? rnd.nextInt(100) : gain(h.c[i], bestTake(h.c[i])) + noise();
            if (g > bestGain) {
                bestGain = g;
                best = i;
            }
        }
        return best;
    }

    boolean mine() { return v[OVER] == 0 && v[TURN] == 0 && play.n == 0 && hand.n > 0; }

    @Override boolean tap(Pile p, int i) {
        if (!mine() || i < 0) return false;
        if (p == table && i < 30) {
            v[MASK] ^= 1 << i;
            return true;
        }
        if (p != hand) return false;
        ArrayList<Integer> ways = takes(val(hand.c[i]));
        if (v[MASK] != 0 && !ways.contains(v[MASK])) {
            toast = ways.isEmpty() ? t("This card takes nothing: tap the chosen cards to let them go", "Questa carta non prende nulla: tocca le carte scelte per lasciarle")
                    : t("This card cannot take those cards", "Questa carta non può prendere quelle carte");
            return false;
        }
        v[TAKE] = v[MASK] != 0 ? v[MASK] : bestTake(hand.c[i]);
        v[WHO] = v[MASK] = 0;
        play.add(hand.removeAt(i) | UP);
        return true;
    }

    @Override boolean selected(Pile p, int i) { return p == table && (v[MASK] >> i & 1) != 0; }

    @Override String badge(Pile p) { return p == stock && p.n > 0 ? String.valueOf(p.n) : null; }

    void resolve() {
        int who = v[WHO], card = play.pop();
        boolean lastPlay = stock.n == 0 && hand.n + aiHand.n == 0;
        if (v[TAKE] != 0) {
            for (int i = table.n - 1; i >= 0; i--) if ((v[TAKE] >> i & 1) != 0) won[who].add(table.removeAt(i) & 63);
            won[who].add(card & 63);
            sweep = who == 0 ? hand : aiHand;
            v[LAST] = who;
            if (table.n == 0 && !lastPlay) {
                v[SCOPE + who]++;
                toast = who == 0 ? "Scopa!" : t("Scopa for the computer", "Scopa del computer");
            }
        } else table.add(card | UP);
        v[TAKE] = 0;
        v[TURN] = 1 - who;
        if (hand.n + aiHand.n > 0) return;
        if (stock.n > 0) dealHands();
        else endRound();
    }

    /** Best card of each suit by its primiera value, added up. */
    static int primiera(Pile p) {
        int[] worth = {0, 16, 12, 13, 14, 15, 18, 21, 0, 0, 0, 10, 10, 10}, best = new int[4];
        for (int i = 0; i < p.n; i++) best[suit(p.c[i])] = Math.max(best[suit(p.c[i])], worth[rank(p.c[i])]);
        return best[0] + best[1] + best[2] + best[3];
    }

    static int coins(Pile p) {
        int n = 0;
        for (int i = 0; i < p.n; i++) if (suit(p.c[i]) == COINS) n++;
        return n;
    }

    static boolean holds(Pile p, int id) {
        for (int i = 0; i < p.n; i++) if ((p.c[i] & 63) == id) return true;
        return false;
    }

    void endRound() {
        while (table.n > 0) won[v[LAST]].add(table.pop() & 63); // what is left goes to whoever took last
        int[] pts = new int[2];
        StringBuilder b = new StringBuilder();
        String[] what = {t("Cards", "Carte"), t("Coins", "Denari"), "Settebello", "Primiera", t("Scope", "Scope")};
        int[][] count = {{won[0].n, won[1].n}, {coins(won[0]), coins(won[1])}, {holds(won[0], SETTEBELLO) ? 1 : 0, holds(won[1], SETTEBELLO) ? 1 : 0},
                {primiera(won[0]), primiera(won[1])}, {v[SCOPE], v[SCOPE + 1]}};
        for (int k = 0; k < 5; k++) {
            int mine = count[k][0], theirs = count[k][1];
            if (k == 4) {
                pts[0] += mine;
                pts[1] += theirs;
            } else if (mine != theirs) pts[mine > theirs ? 0 : 1]++;
            b.append(what[k]).append(": ").append(mine).append(" - ").append(theirs).append('\n');
        }
        v[TOTAL] += pts[0];
        v[TOTAL + 1] += pts[1];
        b.append(t("Points this round: ", "Punti di questa mano: ")).append(pts[0]).append(" - ").append(pts[1]);
        b.append('\n').append(t("Total: you ", "Totale: tu ")).append(v[TOTAL]).append(" - ").append(v[TOTAL + 1]);
        if (Math.max(v[TOTAL], v[TOTAL + 1]) >= GOAL && v[TOTAL] != v[TOTAL + 1]) {
            v[OVER] = 1;
            return;
        }
        notice = b.toString();
        newRound();
    }

    @Override boolean aiStep() {
        if (v[OVER] != 0) return false;
        if (play.n > 0) {
            resolve();
            return true;
        }
        if (v[TURN] != 1 || aiHand.n == 0) return false;
        int i = bestCard(aiHand, slack());
        v[TAKE] = bestTake(aiHand.c[i]);
        v[WHO] = 1;
        play.add(aiHand.removeAt(i) | UP);
        return true;
    }

    @Override void hint() {
        if (!mine()) {
            toast = waitTurn();
            return;
        }
        int i = bestCard(hand, false);
        v[MASK] = bestTake(hand.c[i]);
        for (int k = 0; k < table.n; k++) if ((v[MASK] >> k & 1) != 0) mark(table, k);
        mark(hand, i);
        toast = v[MASK] != 0 ? t("Play the lit card to take the lit cards", "Gioca la carta illuminata per prendere quelle illuminate") : t("Play the lit card", "Gioca la carta illuminata");
    }

    @Override int result() { return v[OVER] == 0 ? 0 : v[TOTAL] > v[TOTAL + 1] ? 1 : 2; }

    @Override String status() {
        return t("You ", "Tu ") + v[TOTAL] + " - " + v[TOTAL + 1] + "   " + t("Taken: ", "Prese: ") + won[0].n + " - " + won[1].n + "   Scope: " + v[SCOPE] + " - " + v[SCOPE + 1];
    }
}

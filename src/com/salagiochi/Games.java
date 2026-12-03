package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

final class Klondike extends Game {
    final Pile stock = pile(0, 0, 0, 0), waste = pile(1, 0, 0, 0);
    final Pile[] found = new Pile[4], tab = new Pile[7];

    Klondike() {
        for (int i = 0; i < 4; i++) found[i] = pile(3 + i, 0, 0, 0);
        for (int i = 0; i < 7; i++) tab[i] = pile(i, 1.6f, 0, .33f);
        deck(stock, 1, 4);
        for (int i = 0; i < 7; i++)
            for (int j = 0; j <= i; j++) deal(stock, tab[i], j == i);
        if (level == 2) {
            waste.dx = .3f;
            waste.fan = 3;
        }
    }

    static boolean fits(Pile f, int c) {
        return f.n == 0 ? rank(c) == 1 : suit(f.top()) == suit(c) && rank(f.top()) + 1 == rank(c);
    }

    @Override boolean canGrab(Pile p, int i) {
        return i >= 0 && p != stock && up(p.c[i]) && (in(tab, p) || i == p.n - 1);
    }

    @Override boolean canDrop(Pile a, int i, Pile b) {
        int c = a.c[i];
        if (in(found, b)) return a.n - i == 1 && fits(b, c);
        if (!in(tab, b)) return false;
        return b.n == 0 ? rank(c) == 13 : red(b.top()) != red(c) && rank(b.top()) == rank(c) + 1;
    }

    @Override void settle() {
        for (Pile t : tab) if (t.n > 0) t.c[t.n - 1] |= UP;
    }

    @Override boolean tap(Pile p, int i) {
        if (p != stock) return super.tap(p, i);
        if (stock.n > 0) {
            for (int k = level == 2 ? 3 : 1; k > 0 && stock.n > 0; k--) deal(stock, waste, true);
            return true;
        }
        if (waste.n == 0 || (level == 1 && v[0] >= 2)) return false;
        while (waste.n > 0) deal(waste, stock, false);
        v[0]++;
        return true;
    }

    @Override String status() { return level == 1 ? t("Redeals left: ", "Giri rimasti: ") + (2 - v[0]) : ""; }

    /** True when card c can go straight to a foundation. */
    static boolean homes(Pile[] found, int c) {
        for (Pile f : found) if (fits(f, c)) return true;
        return false;
    }

    @Override int worth(Pile a, int i, Pile b) {
        if (in(found, a)) return 0;
        if (in(found, b)) return 100;
        if (a == waste) return b.n > 0 ? 40 : 30;
        if (i > 0 && !up(a.c[i - 1])) return 80 + i; // turns over a hidden card
        if (i > 0) return homes(found, a.c[i - 1]) ? 70 : 0;
        return b.n > 0 ? 60 : 0;
    }

    @Override Pile drawHint() { return stock.n > 0 || (waste.n > 0 && !(level == 1 && v[0] >= 2)) ? stock : null; }

    @Override void layoutWide() {
        cols = 10.4f;
        rows = 5.4f;
        stock.at(0, 0);
        waste.at(0, 1.6f);
        if (waste.fan > 0) {
            waste.dx = 0;
            waste.dy = .3f;
        }
        for (int i = 0; i < 7; i++) tab[i].at(1.2f + i, 0);
        for (int i = 0; i < 4; i++) found[i].at(8.4f + i % 2, i / 2 * 1.5f);
    }

    @Override boolean won() {
        for (Pile f : found) if (f.n < 13) return false;
        return true;
    }
}

final class FreeCell extends Game {
    final Pile[] found = new Pile[4], cells = new Pile[4], tab = new Pile[8];

    FreeCell() {
        cols = 8;
        // Order matters for tap: foundations, then free cells, then columns.
        for (int i = 0; i < 4; i++) found[i] = pile(4 + i, 0, 0, 0);
        // Hard mode has three free cells: the fourth stays off the table.
        for (int i = 0; i < 4; i++) cells[i] = pile(level == 2 && i == 3 ? -1 : i, 0, 0, 0);
        for (int i = 0; i < 8; i++) tab[i] = pile(i, 1.6f, 0, .33f);
        Pile d = new Pile(0, 0, 0, 0);
        deck(d, 1, 4);
        for (int i = 0; d.n > 0; i++) deal(d, tab[i % 8], true);
    }

    static boolean run(Pile p, int i) {
        for (int k = i; k < p.n - 1; k++)
            if (red(p.c[k]) == red(p.c[k + 1]) || rank(p.c[k]) != rank(p.c[k + 1]) + 1) return false;
        return true;
    }

    @Override boolean canGrab(Pile p, int i) {
        if (i < 0 || in(found, p)) return false;
        return in(tab, p) ? run(p, i) : i == p.n - 1;
    }

    @Override boolean canDrop(Pile a, int i, Pile b) {
        int c = a.c[i], n = a.n - i;
        if (in(found, b)) return n == 1 && Klondike.fits(b, c);
        if (in(cells, b)) return n == 1 && b.n == 0 && !in(cells, a) && b.x >= 0;
        if (b.n > 0 && (red(b.top()) == red(c) || rank(b.top()) != rank(c) + 1)) return false;
        int free = 0, empty = 0;
        for (Pile p : cells) if (p.n == 0 && p.x >= 0) free++;
        for (Pile p : tab) if (p.n == 0 && p != b) empty++;
        return n <= (free + 1) << empty;
    }

    @Override void layoutWide() { sides(cells, tab, found); }

    @Override int worth(Pile a, int i, Pile b) {
        if (in(found, b)) return 100;
        if (in(cells, a)) return b.n > 0 ? 50 : 0;
        boolean freesHome = i > 0 && Klondike.homes(found, a.c[i - 1]);
        if (in(cells, b)) return freesHome ? 30 : 0;
        if (b.n == 0) return 0;
        if (i == 0) return 60;
        return run(a, i - 1) ? 0 : freesHome ? 70 : 40;
    }

    @Override boolean won() {
        for (Pile f : found) if (f.n < 13) return false;
        return true;
    }
}

final class Spider extends Game {
    final Pile[] found = new Pile[8], tab = new Pile[10];
    final Pile stock;

    Spider(int suits) {
        cols = 10;
        for (int i = 0; i < 8; i++) found[i] = pile(i, 0, 0, 0);
        stock = pile(9, 0, 0, 0);
        for (int i = 0; i < 10; i++) tab[i] = pile(i, 1.6f, 0, .33f);
        deck(stock, 8 / suits, suits);
        for (int i = 0; i < 54; i++) deal(stock, tab[i % 10], i >= 44);
    }

    @Override boolean canGrab(Pile p, int i) {
        if (i < 0 || !in(tab, p) || !up(p.c[i])) return false;
        for (int k = i; k < p.n - 1; k++)
            if (suit(p.c[k]) != suit(p.c[k + 1]) || rank(p.c[k]) != rank(p.c[k + 1]) + 1) return false;
        return true;
    }

    @Override boolean canDrop(Pile a, int i, Pile b) {
        return in(tab, b) && (b.n == 0 || rank(b.top()) == rank(a.c[i]) + 1);
    }

    @Override boolean tap(Pile p, int i) {
        if (p == stock) {
            if (stock.n == 0) return false;
            for (Pile t : tab) if (t.n == 0) return false;
            for (Pile t : tab) deal(stock, t, true);
            settle();
            return true;
        }
        if (i >= 0 && canGrab(p, i))
            for (Pile q : tab)
                if (q != p && q.n > 0 && suit(q.top()) == suit(p.c[i]) && canDrop(p, i, q)) {
                    move(p, i, q);
                    settle();
                    return true;
                }
        return super.tap(p, i);
    }

    @Override void layoutWide() {
        cols = 13.4f;
        rows = 6;
        stock.at(0, 0);
        for (int i = 0; i < 10; i++) tab[i].at(1.2f + i, 0);
        for (int i = 0; i < 8; i++) found[i].at(11.4f + i % 2, i / 2 * .5f); // overlapping: finished runs only need their top edge
    }

    @Override int worth(Pile a, int i, Pile b) {
        boolean hidden = i > 0 && !up(a.c[i - 1]);
        if (b.n == 0) return hidden ? 15 : 0;
        if (i > 0 && canGrab(a, i - 1)) return 0; // would break a run
        if (suit(b.top()) == suit(a.c[i])) return 70 + a.n - i + (hidden ? 30 : 0);
        return hidden ? 40 : i == 0 ? 25 : 0;
    }

    @Override Pile drawHint() {
        for (Pile t : tab) if (t.n == 0) return null;
        return stock.n > 0 ? stock : null;
    }

    static boolean complete(Pile t) {
        if (t.n < 13) return false;
        for (int j = 0; j < 13; j++) {
            int c = t.c[t.n - 1 - j];
            if (!up(c) || rank(c) != j + 1 || suit(c) != suit(t.top())) return false;
        }
        return true;
    }

    @Override void settle() {
        for (Pile t : tab) {
            if (complete(t))
                for (Pile f : found)
                    if (f.n == 0) {
                        move(t, t.n - 13, f);
                        break;
                    }
            if (t.n > 0) t.c[t.n - 1] |= UP;
        }
    }

    @Override boolean won() {
        for (Pile f : found) if (f.n < 13) return false;
        return true;
    }
}

/** Overlapping layouts. A card is open when no card sits on it in the next row. */
abstract class Peaks extends Game {
    final Pile[] cells;
    final Pile stock, waste;

    Peaks(float width, float[][] xy, float stockY) {
        cols = width;
        rows = stockY + 1.4f;
        center = true;
        cardWidth = 1; // no gap, so covered cards cannot show through between neighbours
        cells = new Pile[xy.length];
        for (int i = 0; i < xy.length; i++) {
            cells[i] = pile(xy[i][0], xy[i][1], 0, 0);
            cells[i].slot = false;
        }
        stock = pile(width / 2 - 1.1f, stockY, 0, 0);
        waste = pile(width / 2 + .1f, stockY, 0, 0);
        deck(stock, 1, 4);
        for (Pile c : cells) deal(stock, c, true);
    }

    boolean open(Pile p) {
        if (p.n == 0) return false;
        for (Pile q : cells)
            if (q.n > 0 && q.y > p.y && q.y - p.y < .8f && Math.abs(q.x - p.x) < .6f) return false;
        return true;
    }

    @Override boolean won() {
        for (Pile c : cells) if (c.n > 0) return false;
        return true;
    }
}

final class Pyramid extends Peaks {
    final Pile discard = pile(6, 5.9f, 0, 0);

    Pyramid() { super(7, layout(), 5.9f); }

    static float[][] layout() {
        float[][] xy = new float[28][];
        int k = 0;
        for (int r = 0; r < 7; r++)
            for (int c = 0; c <= r; c++) xy[k++] = new float[]{(6 - r) / 2f + c, r * .7f};
        return xy;
    }

    @Override boolean tap(Pile p, int i) {
        if (p == stock) {
            if (stock.n > 0) {
                v[0] = 0;
                deal(stock, waste, true);
                return true;
            }
            if (!canRedeal()) return false;
            v[0] = 0;
            while (waste.n > 0) deal(waste, stock, false);
            v[1]++;
            return true;
        }
        if (p.n == 0 || !(p == waste || (in(cells, p) && open(p)))) return false;
        int me = piles.indexOf(p) + 1;
        if (rank(p.top()) == 13) {
            v[0] = 0;
            deal(p, discard, true);
            return true;
        }
        if (v[0] != 0 && v[0] != me) {
            Pile s = piles.get(v[0] - 1);
            if (rank(s.top()) + rank(p.top()) == 13) {
                deal(s, discard, true);
                deal(p, discard, true);
                v[0] = 0;
                return true;
            }
        }
        v[0] = v[0] == me ? 0 : me;
        return true;
    }

    boolean canRedeal() { return waste.n > 0 && v[1] < new int[]{Integer.MAX_VALUE, 2, 0}[level]; }

    @Override void hint() {
        v[0] = 0;
        ArrayList<Pile> free = new ArrayList<>();
        for (Pile p : cells) if (open(p)) free.add(p);
        if (waste.n > 0) free.add(waste);
        for (Pile p : free)
            if (rank(p.top()) == 13) {
                markTop(p);
                toast = t("Tap this King", "Tocca questo Re");
                return;
            }
        for (Pile p : free)
            for (Pile q : free)
                if (p != q && rank(p.top()) + rank(q.top()) == 13) {
                    v[0] = piles.indexOf(p) + 1; // the first card is chosen for you
                    markTop(q);
                    toast = t("Tap the lit card: together they make 13", "Tocca la carta illuminata: insieme fanno 13");
                    return;
                }
        if (stock.n > 0 || canRedeal()) {
            markTop(stock);
            toast = t("Tap the stock", "Tocca il mazzo");
        } else toast = t("No moves left", "Non ci sono mosse");
    }

    @Override boolean selected(Pile p, int i) { return v[0] == piles.indexOf(p) + 1 && i == p.n - 1; }

    @Override void layoutWide() {
        cols = 8.2f;
        rows = 5.6f;
        stock.at(7.2f, 0);
        waste.at(7.2f, 1.5f);
        discard.at(7.2f, 3);
    }
}

final class TriPeaks extends Peaks {
    TriPeaks() {
        super(10, layout(), 4f);
        deal(stock, waste, true);
    }

    static float[][] layout() {
        float[][] xy = new float[28][];
        int k = 0;
        for (int p = 0; p < 3; p++) xy[k++] = new float[]{1.5f + 3 * p, 0};
        for (int p = 0; p < 3; p++)
            for (int j = 0; j < 2; j++) xy[k++] = new float[]{1 + 3 * p + j, .7f};
        for (int j = 0; j < 9; j++) xy[k++] = new float[]{.5f + j, 1.4f};
        for (int j = 0; j < 10; j++) xy[k++] = new float[]{j, 2.1f};
        return xy;
    }

    @Override boolean tap(Pile p, int i) {
        if (p == stock) {
            if (stock.n == 0) {
                if (level != 0 || v[1] == 1 || waste.n < 2) return false;
                while (waste.n > 1) deal(waste, stock, false); // the top card stays in play
                v[1] = 1;
                return true;
            }
            deal(stock, waste, true);
            return true;
        }
        if (!in(cells, p) || !open(p)) return false;
        int d = Math.abs(rank(p.top()) - rank(waste.top()));
        if (d != 1 && d != 12) return false;
        deal(p, waste, true);
        return true;
    }

    @Override void hint() {
        for (Pile p : cells) {
            if (!open(p)) continue;
            int d = Math.abs(rank(p.top()) - rank(waste.top()));
            if (d != 1 && d != 12) continue;
            markTop(p);
            toast = t("Tap the lit card", "Tocca la carta illuminata");
            return;
        }
        if (stock.n > 0 || (level == 0 && v[1] != 1 && waste.n >= 2)) {
            markTop(stock);
            toast = t("Tap the stock", "Tocca il mazzo");
        } else toast = t("No moves left", "Non ci sono mosse");
    }
}

final class Briscola extends Game {
    static final int LEADER = 0, TRUMP = 1, SCORE = 2;
    final Pile aiHand = pile(1.5f, 0, .7f, 0);
    final Pile stock = pile(0, 2.5f, 0, 0), trump = pile(1.05f, 2.5f, 0, 0);
    final Pile aiPlay = pile(2.7f, 2.5f, 0, 0), myPlay = pile(3.8f, 2.5f, 0, 0);
    final Pile hand = pile(.9f, 5, 1.1f, 0);
    final Pile done = pile(-1, 0, 0, 0);

    Briscola() {
        cols = 5;
        rows = 6.5f;
        center = true;
        undoable = false;
        aiPlay.slot = myPlay.slot = false;
        italian = true;
        rows = 6.8f;
        cardRatio = 1.75f; // Piacentine cards are tall
        // Italian 40-card deck: no 8, 9, 10.
        for (int s = 0; s < 4; s++)
            for (int r = 0; r < 13; r++)
                if (r < 7 || r > 9) stock.add(s * 13 + r);
        shuffle(stock);
        for (int k = 0; k < 3; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
        deal(stock, trump, true);
        v[TRUMP] = suit(trump.top());
    }

    @Override void layoutWide() {
        cols = 9.2f;
        rows = 3.6f;
        stock.at(0, .95f);
        trump.at(1.05f, .95f);
        aiPlay.at(2.9f, .95f);
        myPlay.at(4, .95f);
        aiHand.at(6, 0);
        hand.at(6, 1.95f);
    }

    static int points(int c) {
        switch (rank(c)) {
            case 1: return 11;
            case 3: return 10;
            case 13: return 4;
            case 12: return 3;
            case 11: return 2;
            default: return 0;
        }
    }

    static int strength(int c) { return points(c) * 20 + rank(c); }

    boolean beats(int lead, int second) {
        if (suit(lead) == suit(second)) return strength(second) > strength(lead);
        return suit(second) == v[TRUMP];
    }

    @Override boolean tap(Pile p, int i) {
        if (p != hand || i < 0 || myPlay.n > 0 || (v[LEADER] == 1 && aiPlay.n == 0)) return false;
        myPlay.add(hand.removeAt(i) | UP);
        return true;
    }

    int cost(int c) { return strength(c) + (suit(c) == v[TRUMP] ? 50 : 0); }

    /** Best final margin for the computer, once every remaining card is known. */
    int solve(int[] ai, int[] me, int aiCard, int myCard, int leader) {
        if (aiCard >= 0 && myCard >= 0) {
            int lead = leader == 0 ? myCard : aiCard, second = leader == 0 ? aiCard : myCard;
            int w = beats(lead, second) ? 1 - leader : leader, pts = points(lead) + points(second);
            return (w == 1 ? pts : -pts) + (ai.length == 0 ? 0 : solve(ai, me, -1, -1, w));
        }
        boolean mine = aiCard < 0 && (leader == 1 || myCard >= 0);
        int[] hand = mine ? ai : me;
        int best = mine ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (int i = 0; i < hand.length; i++) {
            int r = mine ? solve(without(ai, i), me, ai[i], myCard, leader) : solve(ai, without(me, i), aiCard, me[i], leader);
            best = mine ? Math.max(best, r) : Math.min(best, r);
        }
        return best;
    }

    static int[] without(int[] a, int i) {
        int[] out = new int[a.length - 1];
        System.arraycopy(a, 0, out, 0, i);
        System.arraycopy(a, i + 1, out, i, a.length - 1 - i);
        return out;
    }

    /** The deck is gone, so a hard opponent knows your hand and plays the last tricks perfectly. */
    int endgame() {
        int[] ai = Arrays.copyOf(aiHand.c, aiHand.n), me = Arrays.copyOf(hand.c, hand.n);
        int best = 0, bestValue = Integer.MIN_VALUE, played = myPlay.n > 0 ? myPlay.top() : -1;
        for (int i = 0; i < ai.length; i++) {
            int value = solve(without(ai, i), me, ai[i], played, v[LEADER]);
            if (value > bestValue) {
                bestValue = value;
                best = i;
            }
        }
        return best;
    }

    int aiChoice() {
        if (level == 2 && stock.n == 0 && trump.n == 0) return endgame();
        if (slack()) return rnd.nextInt(aiHand.n);
        int best = -1;
        boolean lead = myPlay.n == 0;
        // Win a trick with points as cheaply as possible, otherwise throw the cheapest card.
        // A hard opponent also takes pointless tricks, but keeps its big trumps for big tricks.
        if (!lead && (points(myPlay.top()) > 0 || level == 2))
            for (int i = 0; i < aiHand.n; i++) {
                int c = aiHand.c[i];
                if (level == 2 && suit(c) == v[TRUMP] && points(c) >= 10 && points(myPlay.top()) < 10) continue;
                if (beats(myPlay.top(), c) && (best < 0 || cost(c) < cost(aiHand.c[best]))) best = i;
            }
        if (best >= 0) return best;
        best = 0;
        for (int i = 1; i < aiHand.n; i++) if (cost(aiHand.c[i]) < cost(aiHand.c[best])) best = i;
        return best;
    }

    @Override void hint() {
        if (hand.n == 0 || myPlay.n > 0 || (v[LEADER] == 1 && aiPlay.n == 0)) {
            toast = waitTurn();
            return;
        }
        int best = -1;
        // Take a trick that has points as cheaply as possible, keeping big trumps for big tricks. Otherwise play the cheapest card.
        if (aiPlay.n > 0 && points(aiPlay.top()) > 0)
            for (int i = 0; i < hand.n; i++) {
                int c = hand.c[i];
                if (suit(c) == v[TRUMP] && points(c) >= 10 && points(aiPlay.top()) < 10) continue;
                if (beats(aiPlay.top(), c) && (best < 0 || cost(c) < cost(hand.c[best]))) best = i;
            }
        if (best < 0) {
            best = 0;
            for (int i = 1; i < hand.n; i++) if (cost(hand.c[i]) < cost(hand.c[best])) best = i;
        }
        mark(hand, best);
        toast = t("Play the lit card", "Gioca la carta illuminata");
    }

    void draw(int who) {
        Pile src = stock.n > 0 ? stock : trump;
        if (src.n > 0) deal(src, who == 0 ? hand : aiHand, who == 0);
    }

    @Override boolean aiStep() {
        if (myPlay.n > 0 && aiPlay.n > 0) {
            int lead = v[LEADER] == 0 ? myPlay.top() : aiPlay.top(), second = v[LEADER] == 0 ? aiPlay.top() : myPlay.top();
            int w = beats(lead, second) ? 1 - v[LEADER] : v[LEADER];
            v[SCORE + w] += points(lead) + points(second);
            sweep = w == 0 ? hand : aiHand;
            move(myPlay, 0, done);
            move(aiPlay, 0, done);
            v[LEADER] = w;
            draw(w);
            draw(1 - w);
            return true;
        }
        if (aiHand.n > 0 && aiPlay.n == 0 && (v[LEADER] == 1 || myPlay.n > 0)) {
            aiPlay.add(aiHand.removeAt(aiChoice()) | UP);
            return true;
        }
        return false;
    }

    @Override int result() {
        if (hand.n + aiHand.n + myPlay.n + aiPlay.n > 0) return 0;
        return v[SCORE] > v[SCORE + 1] ? 1 : v[SCORE] < v[SCORE + 1] ? 2 : 3;
    }

    @Override String status() {
        String[] names = {t("swords", "spade"), t("cups", "coppe"), t("clubs", "bastoni"), t("coins", "denari")};
        return t("Trump: ", "Briscola: ") + names[v[TRUMP]] + "   " + t("You ", "Tu ") + v[SCORE] + " - " + v[SCORE + 1];
    }
}

/** Beleaguered Castle in columns: aces start on the foundations, build down in any suit, one card at a time. */
final class Castle extends Game {
    final Pile[] found = new Pile[4], cells = new Pile[3], tab = new Pile[8];

    Castle() {
        cols = 8;
        int free = new int[]{3, 1, 0}[level];
        // Order matters for tap: foundations, then free cells, then columns.
        for (int i = 0; i < 4; i++) found[i] = pile(4 + i, 0, 0, 0);
        for (int i = 0; i < 3; i++) cells[i] = pile(i < free ? i : -1, 0, 0, 0);
        for (int i = 0; i < 8; i++) tab[i] = pile(i, 1.6f, 0, .33f);
        Pile d = new Pile(0, 0, 0, 0);
        for (int s = 0; s < 4; s++) {
            found[s].add(s * 13 | UP);
            for (int r = 1; r < 13; r++) d.add(s * 13 + r);
        }
        shuffle(d);
        for (int i = 0; d.n > 0; i++) deal(d, tab[i % 8], true);
    }

    @Override boolean canGrab(Pile p, int i) { return i >= 0 && i == p.n - 1 && !in(found, p); }

    @Override void layoutWide() { sides(cells, tab, found); }

    @Override int worth(Pile a, int i, Pile b) {
        if (in(found, b)) return 100;
        if (in(cells, a)) return b.n > 0 ? 50 : 0;
        boolean freesHome = i > 0 && Klondike.homes(found, a.c[i - 1]);
        if (in(cells, b)) return freesHome ? 30 : 0;
        if (b.n == 0) return freesHome ? 20 : 0;
        if (i == 0) return 60;
        if (freesHome) return 70;
        return rank(a.c[i - 1]) == rank(a.c[i]) + 1 ? 0 : 20; // leaving a built sequence would go back and forth
    }

    @Override boolean canDrop(Pile a, int i, Pile b) {
        int c = a.c[i];
        if (in(found, b)) return Klondike.fits(b, c);
        if (in(cells, b)) return b.n == 0 && b.x >= 0 && !in(cells, a);
        return b.n == 0 || rank(b.top()) == rank(c) + 1;
    }

    @Override boolean won() {
        for (Pile f : found) if (f.n < 13) return false;
        return true;
    }
}

/** Cell value: the digit, 0 when empty, plus GIVEN for the puzzle's own digits. */
final class Sudoku extends Game {
    static final int GIVEN = 16, DIGIT = 15, PICK = 0, NOTES = 1, NOTE = 32;
    final Pile[] cell = new Pile[81], key = new Pile[10];

    Sudoku() {
        cols = 9.24f;
        rows = 12;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        for (int i = 0; i < 81; i++) {
            cell[i] = pile(i % 9 + i % 9 / 3 * .12f, i / 9 + i / 9 / 3 * .12f, 0, 0);
            cell[i].add(0);
        }
        // Digits 1 to 9, then 0 for the erase key.
        for (int k = 0; k < 10; k++) {
            key[k] = pile(.54f + k % 5 * 1.8f, 9.7f + k / 5 * 1.2f, 0, 0);
            key[k].add((k + 1) % 10);
        }
        int[] g = new int[81];
        solve(g, 1, true);
        carve(g, new int[]{40, 32, 26}[level]);
        for (int i = 0; i < 81; i++) cell[i].c[0] = g[i] == 0 ? 0 : g[i] | GIVEN;
    }

    /** Removes pairs of opposite digits while the solution stays unique. Stops at the target or when nothing more can go. */
    static void carve(int[] g, int target) {
        Pile order = new Pile(0, 0, 0, 0);
        for (int i = 0; i < 81; i++) order.add(i);
        for (int i = 80; i > 0; i--) {
            int j = rnd.nextInt(i + 1), x = order.c[i];
            order.c[i] = order.c[j];
            order.c[j] = x;
        }
        int left = 81;
        for (int k = 0; k < 81 && left > target; k++) {
            int a = order.c[k], b = 80 - a, keepA = g[a], keepB = g[b];
            if (keepA == 0) continue;
            g[a] = g[b] = 0;
            if (solve(g.clone(), 2, false) == 1) left -= a == b ? 1 : 2;
            else {
                g[a] = keepA;
                g[b] = keepB;
            }
        }
    }

    /** Counts solutions up to limit, trying digits in random order. With fill set, g keeps the last one found. */
    static int solve(int[] g, int limit, boolean fill) {
        int[] row = new int[9], col = new int[9], box = new int[9];
        for (int i = 0; i < 81; i++) {
            int bit = g[i] == 0 ? 0 : 1 << g[i];
            row[i / 9] |= bit;
            col[i % 9] |= bit;
            box[i / 27 * 3 + i % 9 / 3] |= bit;
        }
        int best = -1, bestFree = 0, fewest = 10;
        for (int i = 0; i < 81 && fewest > 1; i++) {
            if (g[i] != 0) continue;
            int free = ~(row[i / 9] | col[i % 9] | box[i / 27 * 3 + i % 9 / 3]) & 0x3FE, count = Integer.bitCount(free);
            if (count < fewest) {
                fewest = count;
                best = i;
                bestFree = free;
            }
        }
        if (best < 0) return 1;
        int found = 0, start = rnd.nextInt(9);
        for (int k = 0; k < 9; k++) {
            int d = (start + k) % 9 + 1;
            if ((bestFree >> d & 1) == 0) continue;
            g[best] = d;
            found += solve(g, limit - found, fill);
            if (found >= limit) {
                if (!fill) g[best] = 0;
                return found;
            }
            g[best] = 0;
        }
        return found;
    }

    @Override void layoutWide() {
        cols = 13.3f;
        rows = 9.24f;
        for (int k = 0; k < 10; k++) key[k].at(9.7f + (k == 9 ? 1 : k % 3) * 1.2f, 1.6f + k / 3 * 1.2f);
    }

    int digit(int i) { return cell[i].c[0] & DIGIT; }

    boolean conflict(int i) {
        if (digit(i) == 0) return false;
        for (int k = 0; k < 81; k++)
            if (k != i && digit(k) == digit(i) && (k / 9 == i / 9 || k % 9 == i % 9 || (k / 27 == i / 27 && k % 9 / 3 == i % 9 / 3))) return true;
        return false;
    }

    int index(Pile p) { return Arrays.asList(cell).indexOf(p); }

    /** Choosing a square is not a move, so undo steps only through digits. */
    @Override boolean userTap(Pile p, int i) { return in(key, p) ? super.userTap(p, i) : tap(p, i); }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || won()) return false;
        if (!in(key, p)) {
            if (v[PICK] == index(p) + 1) return false;
            v[PICK] = index(p) + 1;
            return true;
        }
        if (v[PICK] == 0) {
            toast = t("Tap a square first", "Tocca prima una casella");
            return false;
        }
        Pile target = cell[v[PICK] - 1];
        if ((target.c[0] & GIVEN) != 0) return false;
        int now = p.c[0];
        if (v[NOTES] == 1) {
            if ((target.c[0] & DIGIT) != 0) return false;
            if (now != 0) now = target.c[0] ^ NOTE << now - 1; // the X key clears every note
        }
        if (target.c[0] == now) return false;
        target.c[0] = now;
        return true;
    }

    @Override String actionLabel() { return t("Notes", "Note"); }

    @Override boolean action() {
        if (won()) return false;
        v[NOTES] ^= 1;
        return true;
    }

    @Override void hint() {
        if (won()) return;
        int[] g = new int[81];
        for (int i = 0; i < 81; i++) g[i] = (cell[i].c[0] & GIVEN) != 0 ? digit(i) : 0;
        solve(g, 1, true);
        v[NOTES] = 0;
        for (int i = 0; i < 81; i++)
            if (digit(i) != 0 && digit(i) != g[i]) {
                v[PICK] = i + 1;
                mark(key[9], 0);
                toast = t("This square is wrong: tap the lit X", "Questa casella è sbagliata: tocca la X illuminata");
                return;
            }
        int best = -1, fewest = 10;
        for (int i = 0; i < 81; i++) {
            if (digit(i) != 0) continue;
            int count = 0;
            for (int d = 1; d <= 9; d++) count += fitsAt(i, d) ? 1 : 0;
            if (count < fewest) {
                fewest = count;
                best = i;
            }
        }
        v[PICK] = best + 1;
        mark(key[g[best] - 1], 0);
        toast = t("Tap the lit digit", "Tocca il numero illuminato");
    }

    boolean fitsAt(int i, int d) {
        for (int k = 0; k < 81; k++)
            if (digit(k) == d && (k / 9 == i / 9 || k % 9 == i % 9 || (k / 27 == i / 27 && k % 9 / 3 == i % 9 / 3))) return false;
        return true;
    }

    @Override int tileNotes(Pile p) { return in(key, p) ? 0 : p.c[0] / NOTE; }

    @Override boolean won() {
        for (int i = 0; i < 81; i++) if (digit(i) == 0 || conflict(i)) return false;
        return true;
    }

    @Override String status() {
        int empty = 0;
        for (int i = 0; i < 81; i++) if (digit(i) == 0) empty++;
        return t("Empty: ", "Vuote: ") + empty + (v[NOTES] == 1 ? "   " + t("Writing notes", "Scrivi note") : "");
    }

    @Override int tileFill(Pile p) {
        if (in(key, p)) return v[NOTES] == 1 ? 0xFF7A5C12 : 0xFF123D2A;
        int i = index(p), pick = v[PICK] - 1;
        if (i == pick) return 0xFFFFC107;
        return pick >= 0 && digit(i) != 0 && digit(i) == digit(pick) ? 0xFFF5DD9A : 0xFFFBF3DF;
    }

    @Override int tileInk(Pile p) {
        if (in(key, p)) return 0xFFFBF3DF;
        int i = index(p);
        return conflict(i) ? 0xFFC62828 : (p.c[0] & GIVEN) != 0 ? 0xFF111111 : 0xFF1F3F86;
    }

    @Override String tileText(Pile p) {
        int d = p.c[0] & DIGIT;
        return d != 0 ? String.valueOf(d) : in(key, p) ? "X" : "";
    }
}

/** Cell value: MINE, OPEN and FLAG bits, plus the number of neighbouring mines times COUNT. */
final class Minesweeper extends Game {
    static final int MINE = 1, OPEN = 2, FLAG = 4, COUNT = 8, STARTED = 0, MODE = 1, HIT = 2;
    final int across = new int[]{9, 9, 10}[level], down = new int[]{9, 13, 15}[level], mines = new int[]{10, 18, 30}[level];
    final Pile[] cell = new Pile[across * down];

    Minesweeper() {
        cols = across;
        rows = down;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        undoable = false;
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile(i % across, i / across, 0, 0);
            cell[i].add(0);
        }
    }

    /** The same board on its side, so the squares stay large. */
    @Override void layoutWide() {
        cols = down;
        rows = across;
        for (int i = 0; i < cell.length; i++) cell[i].at(i / across, i % across);
    }

    ArrayList<Integer> around(int i) {
        ArrayList<Integer> out = new ArrayList<>();
        for (int y = Math.max(0, i / across - 1); y <= Math.min(down - 1, i / across + 1); y++)
            for (int x = Math.max(0, i % across - 1); x <= Math.min(across - 1, i % across + 1); x++)
                if (y * across + x != i) out.add(y * across + x);
        return out;
    }

    /** Lays the mines after the first tap, so the first square and its neighbours are always safe. */
    void lay(int first) {
        ArrayList<Integer> safe = around(first);
        safe.add(first);
        ArrayList<Integer> spots = new ArrayList<>();
        for (int i = 0; i < cell.length; i++) if (!safe.contains(i)) spots.add(i);
        for (int k = 0; k < mines; k++) cell[spots.remove(rnd.nextInt(spots.size()))].c[0] |= MINE;
        for (int i = 0; i < cell.length; i++)
            for (int n : around(i)) if ((cell[n].c[0] & MINE) != 0) cell[i].c[0] += COUNT;
        v[STARTED] = 1;
    }

    void open(int start) {
        ArrayList<Integer> todo = new ArrayList<>();
        todo.add(start);
        while (!todo.isEmpty()) {
            int i = todo.remove(todo.size() - 1);
            if ((cell[i].c[0] & (OPEN | FLAG)) != 0) continue;
            cell[i].c[0] |= OPEN;
            if (cell[i].c[0] / COUNT == 0) todo.addAll(around(i));
        }
    }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || result() != 0) return false;
        int at = Arrays.asList(cell).indexOf(p);
        if ((p.c[0] & OPEN) != 0) return v[MODE] == 0 && chord(at);
        if (v[MODE] == 1) {
            p.c[0] ^= FLAG;
            return true;
        }
        if ((p.c[0] & FLAG) != 0) return false;
        if (v[STARTED] == 0) lay(at);
        if ((p.c[0] & MINE) != 0) blowUp(at);
        else {
            open(at);
            flagIfWon();
        }
        return true;
    }

    void blowUp(int at) {
        v[HIT] = at + 1;
        for (Pile c : cell) if ((c.c[0] & MINE) != 0) c.c[0] |= OPEN;
    }

    void flagIfWon() { if (won()) for (Pile c : cell) if ((c.c[0] & MINE) != 0) c.c[0] |= FLAG; }

    /** An opened number with all its flags placed opens its other neighbours. A wrong flag can lose the game. */
    boolean chord(int at) {
        int flags = 0, shut = 0, mine = -1, number = cell[at].c[0] / COUNT;
        for (int n : around(at)) {
            int c = cell[n].c[0];
            if ((c & FLAG) != 0) flags++;
            else if ((c & OPEN) == 0) {
                shut++;
                if ((c & MINE) != 0) mine = n;
            }
        }
        if (number == 0 || flags != number || shut == 0) return false;
        if (mine >= 0) blowUp(mine);
        else {
            for (int n : around(at)) open(n);
            flagIfWon();
        }
        return true;
    }

    @Override boolean action() {
        if (result() != 0) return false;
        v[MODE] ^= 1;
        return true;
    }

    @Override String actionLabel() { return t("Flag", "Bandiera"); }

    @Override void hint() {
        if (result() != 0) return;
        v[MODE] = 0;
        if (v[STARTED] == 0) {
            mark(cell[cell.length / 2], 0);
            toast = t("Start here", "Inizia da qui");
            return;
        }
        for (Pile c : cell)
            if ((c.c[0] & (FLAG | MINE)) == FLAG) {
                v[MODE] = 1;
                mark(c, 0);
                toast = t("This flag is wrong: tap to remove it", "Questa bandiera è sbagliata: tocca per toglierla");
                return;
            }
        int safe = -1;
        for (int i = 0; i < cell.length; i++) {
            if ((cell[i].c[0] & (MINE | OPEN | FLAG)) != 0) continue;
            safe = i;
            boolean edge = false;
            for (int n : around(i)) edge |= (cell[n].c[0] & OPEN) != 0;
            if (edge) break;
        }
        if (safe < 0) return;
        mark(cell[safe], 0);
        toast = t("This square is safe", "Questa casella è sicura");
    }

    @Override boolean won() {
        if (v[HIT] != 0 || v[STARTED] == 0) return false;
        for (Pile c : cell) if ((c.c[0] & (MINE | OPEN)) == 0) return false;
        return true;
    }

    @Override int result() { return v[HIT] != 0 ? 2 : won() ? 1 : 0; }

    @Override String status() {
        if (result() != 0) return "";
        int left = mines;
        for (Pile c : cell) if ((c.c[0] & FLAG) != 0) left--;
        return t("Mines: ", "Mine: ") + left + "   " + (v[MODE] == 1 ? t("Tap to flag", "Tocca: bandiera") : t("Tap to open", "Tocca: apri"));
    }

    @Override int tileFill(Pile p) {
        int c = p.c[0];
        if (v[HIT] == Arrays.asList(cell).indexOf(p) + 1) return 0xFFC62828;
        return (c & OPEN) != 0 ? 0xFFFBF3DF : 0xFFB9A77A;
    }

    @Override int tileInk(Pile p) {
        int c = p.c[0];
        if ((c & OPEN) == 0 || (c & MINE) != 0) return (c & FLAG) != 0 ? 0xFFC62828 : 0xFF111111;
        return new int[]{0, 0xFF1F3F86, 0xFF1C6B45, 0xFFC62828, 0xFF12205A, 0xFF7A1F1F, 0xFF137A7A, 0xFF111111, 0xFF666666}[c / COUNT];
    }

    @Override int tileShape(Pile p) {
        int c = p.c[0];
        return (c & FLAG) != 0 ? 5 : (c & (OPEN | MINE)) == (OPEN | MINE) ? 4 : -1;
    }

    @Override String tileText(Pile p) {
        int c = p.c[0];
        return (c & OPEN) != 0 && c / COUNT > 0 ? String.valueOf(c / COUNT) : "";
    }
}

final class Hearts extends Game {
    static final int PHASE = 0, TURN = 1, LEAD = 2, BROKEN = 3, DIR = 4, TRICKS = 5, POINTS = 6, TOTAL = 10, MASK = 14, OVER = 15;
    static final int TWO_CLUBS = 27, QUEEN_SPADES = 11;
    final Pile[] h = new Pile[4], tr = new Pile[4];
    final Pile done;

    Hearts() {
        cols = 6;
        rows = 7.8f;
        center = true;
        undoable = false;
        h[1] = pile(0, 2.4f, 0, .12f);
        h[2] = pile(1.6f, 0, .12f, 0);
        h[3] = pile(5, 2.4f, 0, .12f);
        tr[2] = pile(2.5f, 1.7f, 0, 0);
        tr[1] = pile(1.3f, 3.0f, 0, 0);
        tr[3] = pile(3.7f, 3.0f, 0, 0);
        tr[0] = pile(2.5f, 4.3f, 0, 0);
        h[0] = pile(0, 6.3f, .6f, 0);
        sorts = true;
        done = pile(-1, 0, 0, 0);
        for (Pile p : tr) p.slot = false;
        for (Pile p : h) p.slot = false;
        newHand();
    }

    @Override void layoutWide() {
        cols = 11;
        rows = 5;
        h[1].at(0, .4f);
        h[2].at(1.2f, 0);
        h[3].at(10, .4f);
        tr[2].at(5, 0);
        tr[1].at(3.8f, 1);
        tr[3].at(6.2f, 1);
        tr[0].at(5, 2);
        h[0].at(.5f, 3.6f);
        h[0].dx = .75f;
    }

    static int high(int c) { return rank(c) == 1 ? 14 : rank(c); }
    static int id(int c) { return c & 63; }

    /** By suit, aces high. The player's hand goes by value instead when the Sort button says so. */
    void sort(Pile p) {
        boolean value = p == h[0] && byValue;
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && key(p.c[j - 1], value) > key(x, value); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    static int key(int c, boolean value) { return value ? high(c) * 4 + suit(c) : suit(c) * 20 + high(c); }

    /** Sorting moves cards, and the cards picked to pass are kept by place in the hand, so the pick is dropped. */
    @Override void tidy() {
        sort(h[0]);
        v[MASK] = 0;
    }

    void newHand() {
        done.n = 0;
        Pile d = new Pile(0, 0, 0, 0);
        deck(d, 1, 4);
        for (int i = 0; d.n > 0; i++) deal(d, h[i % 4], i % 4 == 0);
        for (Pile p : h) sort(p);
        for (int i = 0; i < 4; i++) v[POINTS + i] = 0;
        v[MASK] = 0;
        v[PHASE] = 0;
        if (v[DIR] == 3) startPlay();
    }

    void startPlay() {
        v[PHASE] = 1;
        v[TRICKS] = 0;
        v[BROKEN] = 0;
        for (int p = 0; p < 4; p++)
            for (int i = 0; i < h[p].n; i++)
                if (id(h[p].c[i]) == TWO_CLUBS) v[TURN] = v[LEAD] = p;
    }

    int played() { return tr[0].n + tr[1].n + tr[2].n + tr[3].n; }

    void pass() {
        int[][] out = new int[4][3];
        for (int p = 0; p < 4; p++) {
            int m = v[MASK];
            for (int k = 0; k < 3; k++) {
                int idx = 0;
                if (p == 0) {
                    idx = 31 - Integer.numberOfLeadingZeros(m);
                    m ^= 1 << idx;
                } else {
                    for (int i = 1; i < h[p].n; i++) if (passScore(h[p], h[p].c[i]) > passScore(h[p], h[p].c[idx])) idx = i;
                }
                out[p][k] = h[p].removeAt(idx);
            }
        }
        int shift = new int[]{1, 3, 2}[v[DIR]];
        for (int p = 0; p < 4; p++) {
            int to = (p + shift) % 4;
            for (int c : out[p]) h[to].add(to == 0 ? c | UP : c & ~UP);
        }
        sort(h[0]);
        for (int p = 1; p < 4; p++) sort(h[p]);
        v[MASK] = 0;
        startPlay();
    }

    static int passValue(int c) { return high(c) + (suit(c) == 0 && high(c) >= 12 ? 20 : 0) + (suit(c) == 1 ? 5 : 0); }

    /** A hard opponent also empties a short minor suit, so it can dump penalty cards later. */
    int passScore(Pile hand, int c) {
        if (level != 2 || suit(c) < 2) return passValue(c);
        int same = 0;
        for (int i = 0; i < hand.n; i++) if (suit(hand.c[i]) == suit(c)) same++;
        return passValue(c) + (same <= 3 ? 12 : 0);
    }

    /** A hard opponent also gets rid of the spade ace and king while the queen is still out. */
    int dumpScore(Pile hand, int c) {
        return dumpValue(c) + (level == 2 && suit(c) == 0 && high(c) > 12 && queenAtLarge(hand) ? 80 : 0);
    }

    static boolean penalty(int c) { return suit(c) == 1 || id(c) == QUEEN_SPADES; }

    boolean legal(int pl, int c) {
        Pile hand = h[pl];
        boolean first = v[TRICKS] == 0, hasSafe = false, hasNonHeart = false;
        for (int i = 0; i < hand.n; i++) {
            hasSafe |= !penalty(hand.c[i]);
            hasNonHeart |= suit(hand.c[i]) != 1;
        }
        if (played() == 0) {
            if (first) return id(c) == TWO_CLUBS;
            return suit(c) != 1 || v[BROKEN] == 1 || !hasNonHeart;
        }
        int lead = suit(tr[v[LEAD]].top());
        if (suit(c) != lead)
            for (int i = 0; i < hand.n; i++) if (suit(hand.c[i]) == lead) return false;
        return !(first && penalty(c) && hasSafe);
    }

    void play(int pl, int i) {
        int c = h[pl].removeAt(i);
        tr[pl].add(c | UP);
        if (suit(c) == 1) v[BROKEN] = 1;
        v[TURN] = (pl + 1) % 4;
    }

    @Override boolean tap(Pile p, int i) {
        if (p != h[0] || i < 0 || v[OVER] == 1) return false;
        if (v[PHASE] == 0) {
            v[MASK] ^= 1 << i;
            if (Integer.bitCount(v[MASK]) == 3) pass();
            return true;
        }
        if (v[TURN] != 0 || played() == 4 || !legal(0, p.c[i])) return false;
        play(0, i);
        return true;
    }

    int aiChoice(int pl) {
        ArrayList<Integer> ok = new ArrayList<>();
        Pile hand = h[pl];
        for (int i = 0; i < hand.n; i++) if (legal(pl, hand.c[i])) ok.add(i);
        if (slack()) return ok.get(rnd.nextInt(ok.size()));
        int best = ok.get(0), n = played();
        if (n == 0) {
            int flush = level == 2 && queenAtLarge(hand) ? 20 : 0; // low spades drive out the queen
            for (int i : ok) {
                int c = hand.c[i], b = hand.c[best];
                if (leadCost(c) - (suit(c) == 0 && high(c) < 12 ? flush : 0) < leadCost(b) - (suit(b) == 0 && high(b) < 12 ? flush : 0)) best = i;
            }
            return best;
        }
        int lead = suit(tr[v[LEAD]].top());
        if (suit(hand.c[best]) != lead) {
            // Void in the led suit: dump the worst card.
            for (int i : ok) if (dumpScore(hand, hand.c[i]) > dumpScore(hand, hand.c[best])) best = i;
            return best;
        }
        int win = 0, pts = 0;
        for (Pile t : tr)
            if (t.n > 0) {
                if (suit(t.top()) == lead) win = Math.max(win, high(t.top()));
                pts += penalty(t.top()) ? 1 : 0;
            }
        int under = -1, low = best, top = best;
        for (int i : ok) {
            int c = high(hand.c[i]);
            if (c < win && (under < 0 || c > high(hand.c[under]))) under = i;
            if (c < high(hand.c[low])) low = i;
            if (c > high(hand.c[top]) && id(hand.c[i]) != QUEEN_SPADES) top = i;
        }
        if (under >= 0) return under;
        return n == 3 && pts == 0 ? top : low;
    }

    /** True when the queen of spades is unplayed and this hand does not hold it. */
    boolean queenAtLarge(Pile hand) {
        for (int i = 0; i < hand.n; i++) if (id(hand.c[i]) == QUEEN_SPADES) return false;
        for (int i = 0; i < done.n; i++) if (id(done.c[i]) == QUEEN_SPADES) return false;
        return true;
    }

    static int leadCost(int c) { return high(c) + (suit(c) == 1 ? 30 : 0) + (suit(c) == 0 && high(c) >= 12 ? 40 : 0); }
    static int dumpValue(int c) { return id(c) == QUEEN_SPADES ? 100 : high(c) + (suit(c) == 1 ? 50 : 0); }

    @Override boolean aiStep() {
        if (v[OVER] == 1 || v[PHASE] == 0) return false;
        if (v[TRICKS] == 13) { // a separate step, so the last trick still slides away before the new deal
            endHand();
            return true;
        }
        if (played() == 4) {
            int lead = suit(tr[v[LEAD]].top()), w = v[LEAD];
            for (int p = 0; p < 4; p++)
                if (suit(tr[p].top()) == lead && high(tr[p].top()) > high(tr[w].top())) w = p;
            for (Pile t : tr) {
                int c = t.top();
                v[POINTS + w] += suit(c) == 1 ? 1 : id(c) == QUEEN_SPADES ? 13 : 0;
                move(t, 0, done);
            }
            v[TURN] = v[LEAD] = w;
            v[TRICKS]++;
            sweep = h[w];
            return true;
        }
        if (v[TURN] == 0) return false;
        play(v[TURN], aiChoice(v[TURN]));
        return true;
    }

    void endHand() {
        int moon = -1;
        for (int p = 0; p < 4; p++) if (v[POINTS + p] == 26) moon = p;
        boolean finished = false;
        String[] who = {t("You", "Tu"), t("Left", "Sinistra"), t("Across", "Di fronte"), t("Right", "Destra")};
        StringBuilder summary = new StringBuilder(t("Hand over. Points (total):", "Mano finita. Punti (totale):"));
        for (int p = 0; p < 4; p++) {
            int got = moon < 0 ? v[POINTS + p] : p == moon ? 0 : 26;
            v[TOTAL + p] += got;
            finished |= v[TOTAL + p] >= 100;
            summary.append('\n').append(who[p]).append(" +").append(got).append("  (").append(v[TOTAL + p]).append(')');
        }
        if (moon >= 0) summary.append('\n').append(t("Took all 26: ", "Ha preso tutti i 26: ")).append(who[moon]);
        if (finished) v[OVER] = 1;
        else {
            notice = summary.toString();
            v[DIR] = (v[DIR] + 1) % 4;
            newHand();
        }
    }

    @Override int result() {
        if (v[OVER] == 0) return 0;
        for (int p = 1; p < 4; p++) if (v[TOTAL + p] < v[TOTAL]) return 2;
        return 1;
    }

    @Override String status() {
        String score = t("You ", "Tu ") + v[TOTAL] + " · " + v[TOTAL + 1] + " · " + v[TOTAL + 2] + " · " + v[TOTAL + 3];
        if (v[PHASE] == 1) return score;
        String[] dir = {t("left", "a sinistra"), t("right", "a destra"), t("across", "di fronte")};
        return t("Pick 3 to pass ", "Scegli 3 da passare ") + dir[v[DIR]];
    }

    @Override boolean selected(Pile p, int i) { return p == h[0] && v[PHASE] == 0 && (v[MASK] >> i & 1) == 1; }

    @Override void hint() {
        if (v[OVER] == 1 || h[0].n == 0 || (v[PHASE] == 1 && (v[TURN] != 0 || played() == 4))) {
            toast = waitTurn();
            return;
        }
        if (v[PHASE] == 1) {
            mark(h[0], aiChoice(0));
            toast = t("Play the lit card", "Gioca la carta illuminata");
            return;
        }
        boolean[] taken = new boolean[h[0].n];
        for (int k = Integer.bitCount(v[MASK]); k < 3; k++) {
            int best = -1;
            for (int i = 0; i < h[0].n; i++)
                if (!taken[i] && (v[MASK] >> i & 1) == 0 && (best < 0 || passValue(h[0].c[i]) > passValue(h[0].c[best]))) best = i;
            taken[best] = true;
            mark(h[0], best);
        }
        toast = t("Pass the lit cards", "Passa le carte illuminate");
    }
}

/** Tap uncovered tiles into a tray of seven. Three alike leave it. A full tray with no three alike loses. */
final class Tris extends Game {
    /** Index into GameActivity.SHAPES and the color for each kind of tile. */
    static final int[] SHAPE = {1, 0, 2, 3, 4, 6, 7, 8, 9, 10, 11, 5};
    static final int[] COLOR = {0xFFC62828, 0xFF1E2A24, 0xFF1C7A45, 0xFF1F5FB8, 0xFFC8962B, 0xFF6A3FA0, 0xFFD81B7A, 0xFF3949AB, 0xFF0097C7, 0xFF6FA51E, 0xFFEF7C00, 0xFF8A5A2B};
    final int width = new int[]{5, 6, 6}[level], height = new int[]{6, 7, 7}[level];
    final Pile[] board, tray = new Pile[7];
    /** The order that proves this deal can be won. Not saved, only the tests read it. */
    final ArrayList<Pile> solution = new ArrayList<>();

    Tris() {
        cols = 7;
        rows = height + 2.2f;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        slides = true;
        undoable = level < 2;
        int layers = level == 2 ? 3 : 2, total = 0;
        for (int k = 0; k < layers; k++) total += (width - k) * (height - k);
        int spare = total % 3; // the bottom corners go, so tiles come in threes
        float left = (7 - width) / 2f;
        ArrayList<Pile> cells = new ArrayList<>();
        for (int k = 0; k < layers; k++)
            for (int j = 0; j < height - k; j++)
                for (int i = 0; i < width - k; i++) {
                    if (k == 0 && j == 0 && ((i == 0 && spare > 0) || (i == width - 1 && spare > 1))) continue;
                    Pile p = pile(left + k * .5f + i, k * .5f + j, 0, 0);
                    p.slot = false;
                    p.add(0);
                    cells.add(p);
                }
        board = cells.toArray(new Pile[0]);
        for (int i = 0; i < 7; i++) tray[i] = pile(i, height + 1, 0, 0);
        fill();
    }

    /** Takes tiles off in a random legal order, naming them as it goes, so that order always wins. */
    void fill() {
        ArrayList<Pile> left = new ArrayList<>(Arrays.asList(board));
        int kinds = new int[]{8, 10, 12}[level], next = rnd.nextInt(kinds);
        while (!left.isEmpty()) {
            ArrayList<Integer> batch = new ArrayList<>();
            // Hard mixes two kinds together, so a tray of seven is really needed.
            for (int g = Math.min(level == 2 ? 2 : 1, left.size() / 3); g > 0; g--) {
                batch.addAll(Arrays.asList(next % kinds, next % kinds, next % kinds));
                next++;
            }
            Collections.shuffle(batch, rnd);
            for (int kind : batch) {
                ArrayList<Pile> open = new ArrayList<>();
                for (Pile p : left) if (free(p)) open.add(p);
                Pile p = open.get(rnd.nextInt(open.size()));
                left.remove(p);
                p.c[0] = kind | UP;
                p.n = 0;
                solution.add(p);
            }
        }
        for (Pile p : board) p.n = 1;
    }

    @Override void layoutWide() {
        float x = (7 - width) / 2f + width + .6f;
        cols = x + 1;
        rows = 7;
        for (int i = 0; i < 7; i++) tray[i].at(x, i);
    }

    boolean free(Pile p) {
        for (int i = board.length - 1; i >= 0 && board[i] != p; i--)
            if (board[i].n > 0 && Math.abs(board[i].x - p.x) < .9f && Math.abs(board[i].y - p.y) < .9f) return false;
        return true;
    }

    int used() {
        int n = 0;
        while (n < 7 && tray[n].n > 0) n++;
        return n;
    }

    int tripleAt() {
        for (int i = 0; i + 2 < used(); i++)
            if (tray[i].c[0] == tray[i + 1].c[0] && tray[i].c[0] == tray[i + 2].c[0]) return i;
        return -1;
    }

    void clearTriple() {
        int at = tripleAt(), n = used();
        if (at < 0) return;
        for (int i = at; i + 3 < n; i++) tray[i].c[0] = tray[i + 3].c[0];
        for (int i = n - 3; i < n; i++) tray[i].n = 0;
        sweep = tray[at + 1];
    }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || result() != 0 || !in(board, p) || !free(p)) return false;
        clearTriple(); // a fast player need not wait for the last three to leave
        int n = used(), at = n, value = p.pop();
        for (int k = 0; k < n; k++) if (tray[k].c[0] == value) at = k + 1;
        for (int k = n; k > at; k--) tray[k].c[0] = tray[k - 1].c[0];
        tray[n].n = 1;
        tray[at].c[0] = value;
        return true;
    }

    /** Three alike stay a moment, so the player sees the last one land. */
    @Override boolean aiStep() {
        clearTriple();
        return false;
    }

    int left() {
        int n = 0;
        for (Pile p : board) n += p.n;
        return n;
    }

    @Override int result() {
        int n = used();
        if (n == 0 && left() == 0) return 1;
        return n == 7 && tripleAt() < 0 ? 2 : 0;
    }

    @Override String status() { return t("Tiles left: ", "Tessere rimaste: ") + left(); }

    /** The kind closest to making three, counting what is already in the tray. */
    @Override void hint() {
        if (result() != 0) return;
        Pile best = null;
        int bestScore = -1;
        for (Pile p : board) {
            if (p.n == 0 || !free(p)) continue;
            int inTray = 0, open = 0;
            for (int k = 0; k < used(); k++) if (tray[k].c[0] == p.c[0]) inTray++;
            for (Pile q : board) if (q.n > 0 && free(q) && q.c[0] == p.c[0]) open++;
            int score = (open >= 3 - inTray ? 1000 : 0) + inTray * 100 + open;
            if (score > bestScore) {
                bestScore = score;
                best = p;
            }
        }
        if (best == null) {
            toast = waitTurn();
            return;
        }
        mark(best, 0);
        toast = t("Tap the lit tile", "Tocca la tessera illuminata");
    }

    boolean covered(Pile p) { return in(board, p) && !free(p); }

    @Override int tileFill(Pile p) { return covered(p) ? 0xFFB9B2A0 : 0xFFFFFDF6; }

    @Override int tileInk(Pile p) {
        int ink = COLOR[p.c[0] & 63];
        return covered(p) ? 0xFF000000 | ((ink & 0xFEFEFE) + (0xFFB9B2A0 & 0xFEFEFE)) >> 1 : ink;
    }

    @Override int tileShape(Pile p) { return SHAPE[p.c[0] & 63]; }
}

/** Swap neighbours to line up three or more. Ten stages, each with goals and a move limit. No timer, and a failed stage just restarts. */
final class Fila extends Game {
    static final int ACROSS = 7, DOWN = 8, STAGES = 10;
    static final int STAGE = 0, PHASE = 1, PICK = 2, MOVES = 3, NEED = 4, DONE = 6, LAST = 7, BLAST = 9, CROWN_AT = 10;
    /** A tile value is its kind, plus ROW or COLUMN for an arrow tile. CROWN stands in for the kind. */
    static final int KIND_BITS = 7, CROWN = 7, ROW = 8, COLUMN = 16, EVERY_KIND = 8;
    /** Which Tris kinds to use, chosen to be easy to tell apart. */
    static final int[] KIND = {0, 3, 2, 4, 6, 8, 10};
    final int kinds = new int[]{5, 6, 7}[level];
    final Pile[] cell = new Pile[ACROSS * DOWN], goal = new Pile[2];

    Fila() {
        cols = ACROSS;
        rows = DOWN + 2.2f;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        slides = true;
        undoable = false;
        stepMs = 260;
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile(i % ACROSS, i / ACROSS, 0, 0);
            cell[i].slot = false;
        }
        for (int k = 0; k < 2; k++) {
            goal[k] = pile(2 + k * 2, DOWN + 1, 0, 0);
            goal[k].slot = false;
        }
        start(0);
    }

    @Override void layoutWide() {
        cols = ACROSS + 2.4f;
        rows = DOWN;
        for (int k = 0; k < 2; k++) goal[k].at(ACROSS + .7f, 2 + k * 2);
    }

    static int need(int stage) { return 12 + 2 * stage; }
    static final int[] MOVE_LIMIT = {30, 24, 22};

    void start(int stage) {
        v[STAGE] = stage;
        v[MOVES] = MOVE_LIMIT[level];
        v[PICK] = v[PHASE] = 0;
        deal();
        int a = rnd.nextInt(kinds), b = (a + 1 + rnd.nextInt(kinds - 1)) % kinds;
        goal[0].n = goal[1].n = 0;
        goal[0].add(a | UP);
        v[NEED] = need(stage);
        v[NEED + 1] = 0;
        if (stage >= 3) { // from here on, two goals share the same moves
            goal[1].add(b | UP);
            v[NEED + 1] = need(stage) / 2 + 2;
            v[NEED] = need(stage) / 2 + 2;
        }
    }

    /** A full board with no ready lines and at least one possible move. */
    void deal() {
        do {
            for (int i = 0; i < cell.length; i++) {
                int kind;
                do kind = rnd.nextInt(kinds);
                while ((i % ACROSS >= 2 && same(i - 1, kind) && same(i - 2, kind)) || (i / ACROSS >= 2 && same(i - ACROSS, kind) && same(i - 2 * ACROSS, kind)));
                cell[i].n = 0;
                cell[i].add(kind | UP);
            }
        } while (!hasMove());
    }

    boolean same(int i, int kind) { return cell[i].n > 0 && (cell[i].c[0] & KIND_BITS) == kind; }

    int kind(int i) { return cell[i].c[0] & KIND_BITS; }

    boolean crown(int i) { return kind(i) == CROWN; }

    /** Every line of three or more, as start, length and step (1 across, ACROSS down). Crowns never line up. */
    ArrayList<int[]> lines() {
        ArrayList<int[]> out = new ArrayList<>();
        for (int i = 0; i < cell.length; i++) {
            if (cell[i].n == 0 || crown(i)) continue;
            int kind = kind(i), x = i % ACROSS, y = i / ACROSS;
            for (int step : new int[]{1, ACROSS}) {
                boolean across = step == 1;
                if (across ? x > 0 && same(i - 1, kind) : y > 0 && same(i - ACROSS, kind)) continue;
                int n = 0;
                while ((across ? x + n < ACROSS : y + n < DOWN) && same(i + n * step, kind)) n++;
                if (n >= 3) out.add(new int[]{i, n, step});
            }
        }
        return out;
    }

    boolean[] matches() {
        boolean[] hit = new boolean[cell.length];
        for (int[] line : lines()) for (int k = 0; k < line[1]; k++) hit[line[0] + k * line[2]] = true;
        return hit;
    }

    boolean anyMatch() {
        for (boolean b : matches()) if (b) return true;
        return false;
    }

    void exchange(int a, int b) {
        int x = cell[a].c[0];
        cell[a].c[0] = cell[b].c[0];
        cell[b].c[0] = x;
    }

    boolean hasMove() {
        for (int i = 0; i < cell.length; i++) if (crown(i)) return true;
        for (int i = 0; i < cell.length; i++)
            for (int j : new int[]{i % ACROSS < ACROSS - 1 ? i + 1 : -1, i / ACROSS < DOWN - 1 ? i + ACROSS : -1}) {
                if (j < 0) continue;
                exchange(i, j);
                boolean good = anyMatch();
                exchange(i, j);
                if (good) return true;
            }
        return false;
    }

    boolean near(int a, int b) { return Math.abs(a % ACROSS - b % ACROSS) + Math.abs(a / ACROSS - b / ACROSS) == 1; }

    int index(Pile p) { return Arrays.asList(cell).indexOf(p); }

    /** Tries the swap. Changes nothing when it returns false. */
    boolean swap(int a, int b) {
        if (crown(a) || crown(b)) {
            int at = crown(a) ? a : b, other = crown(a) ? b : a;
            v[CROWN_AT] = at + 1;
            v[BLAST] = crown(other) ? EVERY_KIND : kind(other) + 1;
            v[PICK] = 0;
            v[MOVES]--;
            v[PHASE] = 1;
            return true;
        }
        exchange(a, b);
        if (!anyMatch()) {
            exchange(a, b);
            toast = t("That makes no line of three", "Così non fai una fila di tre");
            return false;
        }
        v[PICK] = 0;
        v[LAST] = a + 1;
        v[LAST + 1] = b + 1;
        v[MOVES]--;
        v[PHASE] = 1;
        return true;
    }

    boolean idle() { return v[PHASE] == 0 && v[DONE] == 0; }

    @Override boolean tap(Pile p, int i) {
        int at = index(p), pick = v[PICK] - 1;
        if (i < 0 || at < 0 || !idle()) return false;
        if (pick >= 0 && near(pick, at)) return swap(pick, at);
        v[PICK] = pick == at ? 0 : at + 1;
        return true;
    }

    @Override boolean swipe(Pile p, int i, int dx, int dy) {
        int at = index(p), x = at % ACROSS + dx, y = at / ACROSS + dy;
        if (i < 0 || at < 0 || !idle() || x < 0 || y < 0 || x >= ACROSS || y >= DOWN) return false;
        return swap(at, y * ACROSS + x);
    }

    /** One step: lines leave, then tiles fall, and so on until the board is calm. */
    @Override boolean aiStep() {
        if (v[PHASE] == 0) return false;
        if (v[PHASE] == 2) {
            fall();
            v[PHASE] = 1;
            return true;
        }
        boolean[] hit = matches();
        int[] made = madeTiles();
        if (v[BLAST] != 0) {
            for (int i = 0; i < cell.length; i++) hit[i] |= v[BLAST] == EVERY_KIND || kind(i) == v[BLAST] - 1;
            hit[v[CROWN_AT] - 1] = true;
            v[BLAST] = v[CROWN_AT] = 0;
        }
        fire(hit);
        v[LAST] = v[LAST + 1] = 0;
        int count = 0, middle = -1;
        for (boolean b : hit) if (b) count++;
        if (count == 0) {
            settleTurn();
            return false;
        }
        for (int i = 0, seen = 0; i < cell.length; i++) {
            if (!hit[i]) continue;
            if (seen++ == count / 2) middle = i;
            for (int k = 0; k < 2; k++) if (goal[k].n > 0 && (goal[k].c[0] & KIND_BITS) == kind(i) && v[NEED + k] > 0) v[NEED + k]--;
            if (made[i] != 0) cell[i].c[0] = made[i];
            else cell[i].n = 0;
        }
        sweep = cell[middle];
        v[PHASE] = 2;
        return true;
    }

    /** Where this step's long lines leave a special tile: 4 makes an arrow, 5 or more a crown. Zero elsewhere. */
    int[] madeTiles() {
        int[] made = new int[cell.length];
        for (int[] line : lines()) {
            if (line[1] < 4) continue;
            int at = line[0] + line[1] / 2 * line[2];
            for (int k = 0; k < line[1]; k++) {
                int p = line[0] + k * line[2];
                if (p + 1 == v[LAST] || p + 1 == v[LAST + 1]) at = p; // it appears where the player moved
            }
            made[at] = (line[1] >= 5 ? CROWN : kind(at) | (line[2] == 1 ? ROW : COLUMN)) | UP;
        }
        return made;
    }

    /** Arrow tiles being removed take their row or column with them, setting off any arrows they reach. */
    void fire(boolean[] hit) {
        boolean[] fired = new boolean[cell.length];
        for (boolean more = true; more; ) {
            more = false;
            for (int i = 0; i < cell.length; i++) {
                if (!hit[i] || fired[i] || (cell[i].c[0] & (ROW | COLUMN)) == 0) continue;
                fired[i] = more = true;
                boolean across = (cell[i].c[0] & ROW) != 0;
                for (int k = 0; k < (across ? ACROSS : DOWN); k++) hit[across ? i / ACROSS * ACROSS + k : i % ACROSS + k * ACROSS] = true;
            }
        }
    }

    void fall() {
        for (int x = 0; x < ACROSS; x++) {
            int write = DOWN - 1;
            for (int y = DOWN - 1; y >= 0; y--) {
                Pile from = cell[y * ACROSS + x];
                if (from.n == 0) continue;
                int value = from.pop();
                Pile to = cell[write-- * ACROSS + x];
                to.n = 0;
                to.add(value);
            }
            for (; write >= 0; write--) {
                cell[write * ACROSS + x].n = 0;
                cell[write * ACROSS + x].add(rnd.nextInt(kinds) | UP);
            }
        }
        fallIn = true;
    }

    void settleTurn() {
        v[PHASE] = 0;
        if (v[NEED] == 0 && v[NEED + 1] == 0) {
            if (v[STAGE] == STAGES - 1) v[DONE] = 1;
            else {
                earned = 1;
                notice = t("Stage ", "Livello ") + (v[STAGE] + 1) + t(" passed!", " superato!");
                start(v[STAGE] + 1);
            }
        } else if (v[MOVES] == 0) {
            notice = t("Out of moves. Try this stage again.", "Mosse finite. Riprova questo livello.");
            start(v[STAGE]);
        } else if (!hasMove()) {
            toast = t("No moves left, so here are new tiles", "Nessuna mossa, ecco nuove tessere");
            deal();
        }
    }

    @Override void hint() {
        if (!idle()) {
            toast = t("Wait for the tiles to settle", "Aspetta che le tessere si fermino");
            return;
        }
        v[PICK] = 0;
        int a = -1, b = -1, most = 0;
        for (int i = 0; i < cell.length; i++) {
            if (crown(i)) {
                v[PICK] = i + 1;
                mark(cell[i % ACROSS < ACROSS - 1 ? i + 1 : i - 1], 0);
                toast = t("Tap the lit tile to use the crown", "Tocca la tessera illuminata per usare la corona");
                return;
            }
            for (int j : new int[]{i % ACROSS < ACROSS - 1 ? i + 1 : -1, i / ACROSS < DOWN - 1 ? i + ACROSS : -1}) {
                if (j < 0) continue;
                exchange(i, j);
                int count = 0;
                for (boolean hit : matches()) count += hit ? 1 : 0;
                exchange(i, j);
                if (count > most) {
                    most = count;
                    a = i;
                    b = j;
                }
            }
        }
        if (a < 0) return;
        v[PICK] = a + 1;
        mark(cell[b], 0);
        toast = t("Tap the lit tile to swap", "Tocca la tessera illuminata per scambiare");
    }

    @Override int result() { return v[DONE] == 1 ? 1 : 0; }

    @Override String status() { return t("Stage ", "Livello ") + (v[STAGE] + 1) + "/" + STAGES + "   " + t("Moves: ", "Mosse: ") + v[MOVES]; }

    @Override int tileFill(Pile p) {
        if (index(p) >= 0 && index(p) == v[PICK] - 1) return 0xFFFFC107;
        return (p.c[0] & KIND_BITS) == CROWN ? 0xFFFFE9A8 : 0xFFFFFDF6;
    }

    @Override int tileInk(Pile p) { return (p.c[0] & KIND_BITS) == CROWN ? Tris.COLOR[5] : Tris.COLOR[KIND[p.c[0] & KIND_BITS]]; }

    @Override int tileShape(Pile p) { return (p.c[0] & KIND_BITS) == CROWN ? Tris.SHAPE[5] : Tris.SHAPE[KIND[p.c[0] & KIND_BITS]]; }

    @Override int tileArrows(Pile p) { return (p.c[0] & (ROW | COLUMN)) / ROW; }

    @Override String tileLabel(Pile p) {
        for (int k = 0; k < 2; k++) if (p == goal[k]) return String.valueOf(v[NEED + k]);
        return null;
    }
}

package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/** Burraco for 2 players or 4 in two teams (seats 0 and 2 against 1 and 3). Game to 2005. */
final class Burraco extends Game {
    static final int TURN = 0, PHASE = 1, POZ = 2, TOTAL = 4, OVER = 6, DEALER = 7, SLOTS = 20, TARGET = 2005;
    final int seats;
    final Pile[] hands = new Pile[4];
    final Pile[] poz = new Pile[2];
    final Pile[][] melds = new Pile[2][SLOTS];
    final Pile stock, discard, hand;

    Burraco(int seats) {
        this.seats = seats;
        rows = 12.1f;
        undoable = false;
        for (int s = 1; s < seats; s++) {
            float x = seats == 2 ? 0 : (s - 1) * 1.7f;
            hands[s] = pile(x, 0, seats == 2 ? .1f : .05f, 0);
            hands[s].maxX = seats == 2 ? 4 : x + 1.5f;
            hands[s].slot = false;
        }
        stock = pile(5, 0, 0, 0);
        discard = pile(6, 0, 0, 0);
        poz[0] = pile(-1, 0, 0, 0);
        poz[1] = pile(-1, 0, 0, 0);
        for (int i = 0; i < 10; i++) slot(1, i);
        for (int i = 0; i < 10; i++) slot(0, i);
        hand = hands[0] = pile(0, 9.9f, .85f, 0);
        hand.slot = false;
        hand.wrap = 8;
        for (int team = 0; team < 2; team++)
            for (int i = 10; i < SLOTS; i++) slot(team, i); // made after the hand, so saves from when there were 10 still load
        place();
        sorts = true;
        v[DEALER] = seats - 1;
        newRound();
    }

    @Override void layoutWide() {
        cols = 14.3f;
        rows = 5.9f;
        stock.at(0, 0);
        discard.at(0, 1.6f);
        for (int s = 1; s < seats; s++) {
            hands[s].at(1.2f, seats == 2 ? 0 : (s - 1) * 1.5f);
            hands[s].dx = .02f;
            hands[s].maxX = 2.2f;
        }
        hand.at(2.3f, 4.4f);
        hand.dx = .6f;
        hand.wrap = 19;
    }

    @Override Pile[] ownMelds() { return melds[0]; }

    void slot(int team, int i) {
        Pile p = melds[team][i] = pile(0, 0, .4f, 0);
        p.slot = false;
        p.badgeHigh = true;
    }

    @Override void place() {
        for (int team = 0; team < 2; team++) {
            float left = team == 1 ? 2.3f : 8.3f;
            if (cols > rows) grid(melds[team], 2, 5, left, left + 6, 0, .7f);
            else grid(melds[team], 2, 5, 0, 7.1f, team == 1 ? 1.5f : 5.4f, .75f);
        }
    }

    void newRound() {
        for (Pile p : piles) p.n = 0;
        deck(stock, 2, 4);
        for (int j = 52; j < 54; j++) {
            stock.add(j);
            stock.add(j);
        }
        shuffle(stock);
        for (int k = 0; k < 11; k++) {
            for (int s = 0; s < seats; s++) deal(stock, hands[s], s == 0);
            deal(stock, poz[0], false);
            deal(stock, poz[1], false);
        }
        deal(stock, discard, true);
        tidy();
        v[POZ] = v[POZ + 1] = v[PHASE] = 0;
        v[DEALER] = (v[DEALER] + 1) % seats;
        v[TURN] = v[DEALER];
    }

    static boolean wildCard(int c) { return joker(c) || rank(c) == 2; }

    static int value(int c) {
        if (joker(c)) return 30;
        int r = rank(c);
        return r == 2 ? 20 : r == 1 ? 15 : r >= 8 ? 10 : 5;
    }

    static int key(int c) { return joker(c) ? 1000 : suit(c) * 20 + rank(c); }

    @Override void tidy() { sort(hand, byValue); }

    static void sort(Pile p) {
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && key(p.c[j - 1]) > key(x); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    static int sum(int[] cs) {
        int s = 0;
        for (int c : cs) s += value(c);
        return s;
    }

    static int[] cards(Pile p) { return Arrays.copyOf(p.c, p.n); }

    /** Returns the cards in table order if legal. A meld holds at most one wild card. */
    static int[] arrange(int[] cs) {
        if (cs.length < 3) return null;
        ArrayList<Integer> rest = new ArrayList<>(), twos = new ArrayList<>();
        int joker = -1, jokers = 0;
        for (int c : cs) {
            if (joker(c)) {
                joker = c;
                jokers++;
            } else if (rank(c) == 2) twos.add(c);
            else rest.add(c);
        }
        if (jokers > 1 || twos.size() > 2 || rest.size() < 2 - Math.min(1, twos.size())) return null;
        boolean sameRank = !rest.isEmpty(), sameSuit = true;
        for (int c : rest) {
            sameRank &= rank(c) == rank(rest.get(0));
            sameSuit &= suit(c) == suit(rest.get(0));
        }
        if (sameRank && rest.size() >= 2 && jokers + twos.size() <= 1) {
            int[] set = new int[cs.length];
            int n = 0;
            for (int c : rest) set[n++] = c;
            if (jokers == 1) set[n++] = joker;
            for (int c : twos) set[n++] = c;
            return set;
        }
        if (!sameSuit || rest.isEmpty()) return null;
        int s = suit(rest.get(0));
        // First try every two as a natural card, then let one act as the wild card.
        if (twos.size() <= 1 && (twos.isEmpty() || suit(twos.get(0)) == s)) {
            int[] m = run(rest, twos, joker);
            if (m != null) return m;
        }
        if (jokers == 0)
            for (int k = 0; k < twos.size(); k++) {
                ArrayList<Integer> natural = new ArrayList<>(twos);
                int wild = natural.remove(k);
                if (natural.size() == 1 && suit(natural.get(0)) != s) continue;
                int[] m = run(rest, natural, wild);
                if (m != null) return m;
            }
        return null;
    }

    private static int[] run(ArrayList<Integer> rest, ArrayList<Integer> twos, int wild) {
        int[] nat = new int[rest.size() + twos.size()];
        int n = 0;
        for (int c : rest) nat[n++] = c;
        for (int c : twos) nat[n++] = c;
        int[] m = Scala.run(nat, wild, false);
        return m != null ? m : Scala.run(nat, wild, true);
    }

    /** True when an arranged meld uses no wild card. A two in its natural place is not wild. */
    static boolean clean(int[] m) {
        boolean set = true;
        int firstRank = -1;
        for (int c : m) {
            if (joker(c)) return false;
            if (rank(c) == 2) continue;
            if (firstRank < 0) firstRank = rank(c);
            set &= rank(c) == firstRank;
        }
        for (int i = 0; i < m.length; i++) {
            if (rank(m[i]) != 2) continue;
            if (set) return false;
            int s = suit(m[i]);
            boolean afterAce = i > 0 && rank(m[i - 1]) == 1 && suit(m[i - 1]) == s;
            boolean beforeThree = i + 1 < m.length && rank(m[i + 1]) == 3 && suit(m[i + 1]) == s;
            if (!afterAce && !beforeThree) return false;
        }
        return true;
    }

    /** Burraco value of an arranged meld: 200 clean, 150 for seven clean cards with a wild card at one end, otherwise 100. */
    static int bonus(int[] m) {
        if (clean(m)) return 200;
        boolean head = m.length >= 8 && clean(Arrays.copyOfRange(m, 1, m.length));
        boolean tail = m.length >= 8 && clean(Arrays.copyOf(m, m.length - 1));
        return head || tail ? 150 : 100;
    }

    int burracos(int team) {
        int n = 0;
        for (Pile m : melds[team]) if (m.n >= 7) n++;
        return n;
    }

    Pile freeSlot(int team) {
        for (Pile m : melds[team]) if (m.n == 0) return m;
        return null;
    }

    int[] selection() {
        int n = 0;
        for (int i = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) n++;
        int[] out = new int[n];
        for (int i = 0, k = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) out[k++] = hand.c[i] & 63;
        return out;
    }

    void clearSelection() { for (int i = 0; i < hand.n; i++) hand.c[i] &= ~SEL; }

    void remove(int seat, int[] cs) {
        Pile h = hands[seat];
        for (int c : cs)
            for (int i = 0; i < h.n; i++)
                if ((h.c[i] & 63) == (c & 63)) {
                    h.removeAt(i);
                    break;
                }
        clearSelection();
    }

    /** Lays cards as a new meld or onto target. Changes nothing when it returns false. */
    boolean play(int seat, int[] cs, Pile target) {
        int team = seat % 2;
        Pile h = hands[seat];
        int[] all = target == null ? cs : Canasta.concat(cards(target), cs);
        int[] m = arrange(all);
        if (m == null) {
            toast = target == null ? t("Those cards are not a valid meld", "Queste carte non formano una combinazione")
                    : t("Those cards do not fit there", "Queste carte non si possono attaccare qui");
            return false;
        }
        Pile slot = target != null ? target : freeSlot(team);
        if (slot == null) {
            toast = t("The table is full", "Il tavolo è pieno");
            return false;
        }
        boolean newBurraco = all.length >= 7 && (target == null || target.n < 7);
        if (h.n - cs.length < 2 && v[POZ + team] == 1 && burracos(team) + (newBurraco ? 1 : 0) < 1) {
            toast = t("You need a burraco to close", "Serve un burraco per chiudere");
            return false;
        }
        if (advising) return true;
        remove(seat, cs);
        slot.n = 0;
        for (int c : m) slot.add(c & 63 | UP);
        if (h.n == 0) {
            if (v[POZ + team] == 1) endRound(team);
            else takePozzetto(seat);
        }
        return true;
    }

    void takePozzetto(int seat) {
        int team = seat % 2;
        Pile h = hands[seat];
        for (int i = 0; i < poz[team].n; i++) h.add(seat == 0 ? poz[team].c[i] & 63 | UP : poz[team].c[i] & 63);
        poz[team].n = 0;
        v[POZ + team] = 1;
        arrive = stock;
        if (seat == 0) {
            tidy();
            toast = t("You took the pozzetto", "Hai preso il pozzetto");
        }
    }

    void nextTurn(int seat) {
        v[TURN] = (seat + 1) % seats;
        v[PHASE] = 0;
    }

    /** Discards a card, then takes the pozzetto or closes if the hand is empty. */
    void discardCard(int seat, int c) {
        int team = seat % 2;
        discard.add(c & 63 | UP);
        if (hands[seat].n == 0) {
            if (v[POZ + team] == 1) {
                endRound(team);
                return;
            }
            takePozzetto(seat);
        }
        nextTurn(seat);
    }

    int score(int team, boolean closed) {
        int total = (closed ? 100 : 0) - (v[POZ + team] == 0 ? 100 : 0);
        for (Pile m : melds[team]) {
            if (m.n == 0) continue;
            total += sum(cards(m));
            if (m.n >= 7) total += bonus(cards(m));
        }
        for (int s = 0; s < seats; s++) if (s % 2 == team) total -= sum(cards(hands[s]));
        return total;
    }

    void endRound(int closer) {
        int mine = score(0, closer == 0), theirs = score(1, closer == 1);
        v[TOTAL] += mine;
        v[TOTAL + 1] += theirs;
        if (v[TOTAL] >= TARGET || v[TOTAL + 1] >= TARGET) {
            v[OVER] = 1;
            return;
        }
        notice = t("Round over. You ", "Mano finita. Tu ") + Canasta.signed(mine) + t(", others ", ", avversari ") + Canasta.signed(theirs);
        newRound();
    }

    @Override boolean selected(Pile p, int i) { return p == hand && (p.c[i] & SEL) != 0; }

    @Override String badge(Pile p) {
        for (int s = 1; s < seats; s++)
            if (hands[s] == p) return (seats == 4 && s == 2 ? t("Ally ", "Socio ") : "") + p.n;
        if (p.badgeHigh && p.n >= 7) return String.valueOf(bonus(cards(p)));
        return null;
    }

    @Override String actionLabel() { return t("Meld", "Cala"); }

    @Override boolean action() {
        if (v[TURN] != 0 || v[PHASE] != 1 || v[OVER] == 1) return false;
        int[] cs = selection();
        return cs.length > 0 && play(0, cs, null);
    }

    @Override boolean tap(Pile p, int i) {
        if (v[OVER] == 1 || v[TURN] != 0) return false;
        if (p == hand) {
            if (i < 0) return false;
            p.c[i] ^= SEL;
            return true;
        }
        if (p == stock) {
            if (v[PHASE] != 0) return false;
            if (stock.n == 0) {
                endRound(-1);
                return true;
            }
            deal(stock, hand, true);
            afterDraw();
            return true;
        }
        if (p == discard) {
            if (v[PHASE] == 1) return discardSelected();
            if (discard.n == 0) return false;
            while (discard.n > 0) hand.add(discard.pop() & 63 | UP);
            afterDraw();
            return true;
        }
        if (v[PHASE] != 1 || p.n == 0) return false;
        for (Pile m : melds[0])
            if (m == p) {
                int[] cs = selection();
                return cs.length > 0 && play(0, cs, p);
            }
        return false;
    }

    void afterDraw() {
        clearSelection();
        tidy();
        v[PHASE] = 1;
    }

    boolean discardSelected() {
        int[] cs = selection();
        if (cs.length != 1) {
            toast = t("Select one card to discard", "Seleziona una carta da scartare");
            return false;
        }
        if (hand.n == 1 && v[POZ] == 1 && burracos(0) < 1) {
            toast = t("You need a burraco to close", "Serve un burraco per chiudere");
            return false;
        }
        remove(0, cs);
        discardCard(0, cs[0]);
        return true;
    }

    /** The longest, most valuable meld in h, or null. */
    int[] bestMeld(Pile h) {
        int[][] at = new int[4][15];
        for (int[] row : at) Arrays.fill(row, -1);
        ArrayList<Integer> wilds = new ArrayList<>();
        ArrayList<ArrayList<Integer>> byRank = new ArrayList<>();
        for (int r = 0; r <= 13; r++) byRank.add(new ArrayList<>());
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i] & 63;
            if (joker(c)) {
                wilds.add(c);
                continue;
            }
            if (rank(c) == 2) wilds.add(c);
            else byRank.get(rank(c)).add(c);
            at[suit(c)][rank(c)] = c;
            if (rank(c) == 1) at[suit(c)][14] = c;
        }
        ArrayList<int[]> options = new ArrayList<>();
        for (int r = 1; r <= 13; r++) {
            ArrayList<Integer> have = byRank.get(r);
            if (have.size() >= 3) options.add(Canasta.toArray(have));
            else if (have.size() == 2 && !wilds.isEmpty()) {
                ArrayList<Integer> withWild = new ArrayList<>(have);
                withWild.add(wilds.get(0));
                options.add(Canasta.toArray(withWild));
            }
        }
        for (int s = 0; s < 4; s++)
            for (int a = 1; a <= 12; a++)
                for (int b = a + 2; b <= 14 && b - a < 13; b++) {
                    ArrayList<Integer> have = new ArrayList<>();
                    int missing = 0;
                    for (int r = a; r <= b; r++) {
                        if (at[s][r] >= 0) have.add(at[s][r]);
                        else missing++;
                    }
                    if (missing > 1) continue;
                    if (missing == 0) {
                        options.add(Canasta.toArray(have));
                        continue;
                    }
                    for (int w : wilds)
                        if (!have.contains(w)) {
                            ArrayList<Integer> withWild = new ArrayList<>(have);
                            withWild.add(w);
                            options.add(Canasta.toArray(withWild));
                            break;
                        }
                }
        int[] best = null;
        int bestScore = 0;
        for (int[] cs : options) {
            if (arrange(cs) == null) continue;
            int score = cs.length * 100 + sum(cs) - (clean(arrange(cs)) ? 0 : 60);
            if (score > bestScore) {
                bestScore = score;
                best = cs;
            }
        }
        return best;
    }

    boolean fitsTeam(int team, int c) {
        for (Pile m : melds[team]) {
            if (m.n == 0) continue;
            if (arrange(Canasta.concat(cards(m), new int[]{c & 63})) != null) return true;
        }
        return false;
    }

    boolean aiWantsPile(int seat) {
        if (discard.n == 0 || slack()) return false;
        // Measured with test/Strength.java. Lowering this makes Hard stronger: 8 wins 85% against Normal, 12 wins 75%.
        if (level == 2 && discard.n >= 12) return true;
        // One card left and no burraco: nothing can be laid, so a single discard would only be passed back.
        if (discard.n == 1 && hands[seat].n < 2 && v[POZ + seat % 2] == 1 && burracos(seat % 2) == 0) return false;
        int top = discard.top() & 63;
        if (!wildCard(top) && fitsTeam(seat % 2, top)) return true; // computers only lay wild cards inside new melds
        Pile with = new Pile(0, 0, 0, 0);
        for (int c : cards(hands[seat])) with.add(c & 63);
        int before = with.n;
        int[] old = bestMeld(with);
        with.add(top);
        int[] now = bestMeld(with);
        if (now == null) return false;
        boolean usesTop = false;
        for (int c : now) usesTop |= c == top;
        return usesTop && (old == null || now.length > old.length) && before >= 0;
    }

    boolean aiPlay(int seat) {
        if (slack()) return false;
        Pile h = hands[seat];
        int[] best = bestMeld(h);
        if (best != null && play(seat, best, null)) {
            toast = null;
            return true;
        }
        toast = null;
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i] & 63;
            if (wildCard(c)) continue;
            for (Pile m : melds[seat % 2]) {
                if (m.n == 0 || arrange(Canasta.concat(cards(m), new int[]{c})) == null) continue;
                if (play(seat, new int[]{c}, m)) {
                    toast = null;
                    return true;
                }
                toast = null;
            }
        }
        // A hard opponent uses a wild card to finish a burraco one card short.
        for (int i = 0; level == 2 && i < h.n; i++) {
            int c = h.c[i] & 63;
            if (!wildCard(c)) continue;
            for (Pile m : melds[seat % 2]) {
                if (m.n != 6 || arrange(Canasta.concat(cards(m), new int[]{c})) == null) continue;
                if (play(seat, new int[]{c}, m)) {
                    toast = null;
                    return true;
                }
                toast = null;
            }
        }
        return false;
    }

    void aiDiscard(int seat) { discardCard(seat, hands[seat].removeAt(discardIndex(seat))); }

    int discardIndex(int seat) {
        Pile h = hands[seat];
        int best = 0, bestCost = Integer.MIN_VALUE;
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i] & 63, cost = noise();
            if (wildCard(c)) cost -= 1000;
            else {
                cost += value(c);
                for (int k = 0; k < h.n; k++) {
                    int o = h.c[k] & 63;
                    if (k == i || wildCard(o)) continue;
                    if (rank(o) == rank(c)) cost -= 6;
                    if (suit(o) == suit(c) && Math.abs(rank(o) - rank(c)) <= 2 && rank(o) != rank(c)) cost -= 6;
                }
                if (fitsTeam(1 - seat % 2, c)) cost -= 40;
            }
            if (cost > bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    @Override void hint() {
        if (v[OVER] == 1 || v[TURN] != 0) {
            toast = waitTurn();
            return;
        }
        clearSelection();
        if (v[PHASE] == 0) {
            boolean pile = aiWantsPile(0);
            markTop(pile ? discard : stock);
            toast = pile ? t("Take the pile", "Prendi il monte") : t("Draw from the stock", "Pesca dal mazzo");
            return;
        }
        int[] best = bestMeld(hand);
        if (best != null && play(0, best, null)) {
            select(hand, best);
            for (int i = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) mark(hand, i);
            toast = t("Press Meld", "Premi Cala");
            return;
        }
        for (boolean wilds : new boolean[]{false, true})
            for (int i = 0; i < hand.n; i++) {
                int c = hand.c[i] & 63;
                if (wildCard(c) != wilds) continue;
                for (Pile m : melds[0]) {
                    if (m.n == 0 || (wilds && m.n != 6) || !play(0, new int[]{c}, m)) continue;
                    hand.c[i] |= SEL;
                    markTop(m);
                    toast = t("Tap the lit meld to add this card", "Tocca la combinazione illuminata per attaccare la carta");
                    return;
                }
            }
        hand.c[discardIndex(0)] |= SEL;
        markTop(discard);
        toast = t("Tap the pile to discard this card", "Tocca gli scarti per scartare questa carta");
    }

    @Override boolean aiStep() {
        if (v[OVER] == 1 || v[TURN] == 0) return false;
        int seat = v[TURN];
        if (v[PHASE] == 0) {
            if (stock.n == 0) {
                endRound(-1);
                return true;
            }
            if (aiWantsPile(seat)) while (discard.n > 0) hands[seat].add(discard.pop() & 63);
            else deal(stock, hands[seat], false);
            v[PHASE] = 1;
            return true;
        }
        if (aiPlay(seat)) return true;
        aiDiscard(seat);
        return true;
    }

    @Override int result() {
        if (v[OVER] == 0) return 0;
        return v[TOTAL] > v[TOTAL + 1] ? 1 : v[TOTAL] < v[TOTAL + 1] ? 2 : 3;
    }

    @Override String status() {
        String score = t("You ", "Tu ") + v[TOTAL] + " - " + v[TOTAL + 1];
        if (v[TURN] != 0) return score;
        return score + "   " + (v[PHASE] == 0 ? t("Draw or take pile", "Pesca o prendi il monte") : t("Meld or discard", "Cala o scarta"));
    }
}

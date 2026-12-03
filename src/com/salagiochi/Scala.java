package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/** Scala 40 for two players: open with 40 points, one joker per meld, first to 101 loses. */
final class Scala extends Game {
    static final int TURN = 0, PHASE = 1, MASK = 2, OPEN = 3, TOTAL = 5, OVER = 7, TOOK = 8, TOOK_N = 9, DEALER = 10;
    final Pile aiHand = pile(0, 0, .12f, 0), stock = pile(4.5f, 0, 0, 0), discard = pile(5.7f, 0, 0, 0);
    final Pile[] aiMelds = new Pile[16], myMelds = new Pile[16];
    final Pile hand;

    Scala() {
        rows = 11.2f;
        undoable = false;
        for (int i = 0; i < 8; i++) meld(aiMelds, i);
        for (int i = 0; i < 8; i++) meld(myMelds, i);
        hand = pile(0, 9, .85f, 0);
        hand.slot = aiHand.slot = false;
        hand.wrap = 8;
        for (int i = 8; i < 16; i++) { // made after the hand, so saves from when there were 8 still load
            meld(aiMelds, i);
            meld(myMelds, i);
        }
        place();
        sorts = true;
        newRound();
    }

    @Override void place() {
        if (cols > rows) {
            grid(aiMelds, 2, 4, 1.2f, 7.1f, 0, .8f);
            grid(myMelds, 2, 4, 7.1f, 13, 0, .8f);
        } else {
            grid(aiMelds, 2, 4, 0, 7.1f, 1.6f, .8f);
            grid(myMelds, 2, 4, 0, 7.1f, 4.9f, .8f);
        }
    }

    @Override Pile[] ownMelds() { return myMelds; }

    void meld(Pile[] melds, int i) {
        melds[i] = pile(0, 0, .33f, 0);
        melds[i].slot = false;
    }

    @Override void layoutWide() {
        cols = 13;
        rows = 5.4f;
        stock.at(0, 0);
        discard.at(0, 1.5f);
        aiHand.at(0, 3);
        aiHand.dx = .02f;
        hand.at(1.2f, 4);
        hand.dx = .7f;
        hand.wrap = 0;
    }


    void newRound() {
        for (Pile p : piles) p.n = 0;
        deck(stock, 2, 4);
        for (int j = 52; j < 54; j++) {
            stock.add(j);
            stock.add(j);
        }
        shuffle(stock);
        for (int k = 0; k < 13; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
        deal(stock, discard, true);
        tidy();
        v[OPEN] = v[OPEN + 1] = v[MASK] = v[PHASE] = v[TOOK] = v[TOOK_N] = 0;
        v[DEALER] ^= 1;
        v[TURN] = 1 - v[DEALER];
    }

    /** Sorting moves cards, and the selection is kept by place in the hand, so it is dropped. */
    @Override void tidy() {
        sort(hand, byValue);
        v[MASK] = 0;
    }

    static void sort(Pile p) {
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && (p.c[j - 1] & 63) > (x & 63); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    static int value(int rank) { return rank == 1 ? 11 : Math.min(rank, 10); }
    static int penalty(int c) { return joker(c) ? 25 : value(rank(c)); }

    /** Returns the cards in table order if they form a legal meld, otherwise null. */
    static int[] arrange(int[] cs) {
        if (cs.length < 3 || cs.length > 13) return null;
        int jokers = 0;
        for (int c : cs) if (joker(c)) jokers++;
        if (jokers > 1) return null;
        int[] nat = new int[cs.length - jokers];
        int n = 0, jok = -1;
        for (int c : cs) {
            if (joker(c)) jok = c;
            else nat[n++] = c;
        }
        boolean sameRank = true, sameSuit = true, distinctSuits = true;
        for (int i = 0; i < n; i++)
            for (int k = i + 1; k < n; k++) {
                sameRank &= rank(nat[i]) == rank(nat[k]);
                sameSuit &= suit(nat[i]) == suit(nat[k]);
                distinctSuits &= suit(nat[i]) != suit(nat[k]);
            }
        if (sameRank) {
            if (!distinctSuits || cs.length > 4) return null;
            int[] set = Arrays.copyOf(nat, cs.length);
            if (jokers == 1) set[n] = jok;
            return set;
        }
        if (!sameSuit) return null;
        int[] low = run(nat, jok, false);
        return low != null ? low : run(nat, jok, true);
    }

    static int[] run(int[] nat, int jok, boolean aceHigh) {
        int n = nat.length;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = nat[i];
        Arrays.sort(order, (a, b) -> runRank(a, aceHigh) - runRank(b, aceHigh));
        int gaps = 0, gapAt = -1;
        for (int i = 0; i + 1 < n; i++) {
            int d = runRank(order[i + 1], aceHigh) - runRank(order[i], aceHigh) - 1;
            if (d < 0) return null;
            if (d > 0) gapAt = i + 1;
            gaps += d;
        }
        boolean hasJoker = jok >= 0;
        if (gaps > (hasJoker ? 1 : 0)) return null;
        int[] out = new int[n + (hasJoker ? 1 : 0)];
        int at = 0;
        // A joker with no gap to fill goes on the high end, or the low end when the ace is high.
        int jokerAt = !hasJoker ? -1 : gaps == 1 ? gapAt : runRank(order[n - 1], aceHigh) == 14 ? 0 : n;
        for (int i = 0; i <= n; i++) {
            if (i == jokerAt) out[at++] = jok;
            if (i < n) out[at++] = order[i];
        }
        return out;
    }

    private static int runRank(int c, boolean aceHigh) { return rank(c) == 1 && aceHigh ? 14 : rank(c); }

    /** Point value of an arranged meld. */
    static int points(int[] m) {
        int first = joker(m[0]) ? 1 : 0, second = first + 1 == m.length ? first : first + 1;
        if (joker(m[second]) && second + 1 < m.length) second++;
        if (rank(m[first]) == rank(m[second])) return value(rank(m[first])) * m.length;
        int r = rank(m[first]) == 1 && first > 0 ? 14 : rank(m[first]);
        int total = 0;
        for (int i = 0; i < m.length; i++) {
            int pos = r - first + i;
            total += pos == 14 ? 11 : pos == 1 ? 1 : Math.min(pos, 10);
        }
        return total;
    }

    static int[] cards(Pile p) { return Arrays.copyOf(p.c, p.n); }

    static Pile free(Pile[] melds) {
        for (Pile m : melds) if (m.n == 0) return m;
        return null;
    }

    static void put(Pile p, int[] m) {
        p.n = 0;
        for (int c : m) p.add(c | UP);
    }

    int tentative() {
        int sum = 0;
        for (Pile m : myMelds) if (m.n > 0) sum += points(cards(m));
        return sum;
    }

    int[] selected() {
        int[] out = new int[Integer.bitCount(v[MASK])];
        for (int i = 0, n = 0; i < hand.n; i++) if ((v[MASK] >> i & 1) == 1) out[n++] = hand.c[i];
        return out;
    }

    void removeSelected() {
        for (int i = hand.n - 1; i >= 0; i--) if ((v[MASK] >> i & 1) == 1) hand.removeAt(i);
        v[MASK] = 0;
    }

    static int count(Pile p, int id) {
        int n = 0;
        for (int i = 0; i < p.n; i++) if ((p.c[i] & 63) == id) n++;
        return n;
    }

    void refill() {
        if (stock.n > 0 || discard.n < 2) return;
        int top = discard.pop();
        while (discard.n > 0) deal(discard, stock, false);
        shuffle(stock);
        discard.add(top);
    }

    @Override boolean selected(Pile p, int i) { return p == hand && (v[MASK] >> i & 1) == 1; }

    @Override String actionLabel() { return t("Meld", "Cala"); }

    @Override boolean action() {
        if (v[TURN] != 0 || v[PHASE] != 1 || v[MASK] == 0 || v[OVER] == 1) return false;
        int[] m = arrange(selected());
        if (m == null) {
            toast = t("Those cards are not a valid meld", "Queste carte non formano una combinazione");
            return false;
        }
        if (hand.n - m.length < 1) {
            toast = t("Keep one card to discard", "Tieni una carta da scartare");
            return false;
        }
        Pile f = free(myMelds);
        if (f == null) {
            toast = t("The table is full", "Il tavolo è pieno");
            return false;
        }
        removeSelected();
        put(f, m);
        if (v[OPEN] == 0 && tentative() >= 40) v[OPEN] = 1;
        return true;
    }

    @Override boolean tap(Pile p, int i) {
        if (v[OVER] == 1 || v[TURN] != 0) return false;
        if (p == hand) {
            if (i < 0) return false;
            v[MASK] ^= 1 << i;
            return true;
        }
        if (p == stock) {
            if (v[PHASE] != 0) return false;
            refill();
            if (stock.n == 0) return false;
            deal(stock, hand, true);
            afterDraw();
            return true;
        }
        if (p == discard) return tapDiscard();
        if (v[PHASE] != 1 || p.n == 0 || !(in(myMelds, p) || in(aiMelds, p))) return false;
        if (v[OPEN] == 0) {
            if (!in(myMelds, p)) return false;
            // Not opened yet: tapping a meld takes it back into the hand.
            for (int c : cards(p)) hand.add(c);
            p.n = 0;
            tidy();
            v[MASK] = 0;
            return true;
        }
        return v[MASK] != 0 && attach(p);
    }

    void afterDraw() {
        tidy();
        v[PHASE] = 1;
        v[MASK] = 0;
    }

    boolean tapDiscard() {
        if (v[PHASE] == 0) {
            if (discard.n == 0) return false;
            int id = discard.top() & 63;
            hand.add(discard.pop() | UP);
            v[TOOK] = id + 1;
            v[TOOK_N] = v[OPEN] == 0 ? count(hand, id) : 0;
            afterDraw();
            return true;
        }
        int took = v[TOOK] - 1;
        if (v[MASK] == 0) {
            // A player who took the discard to open can change their mind.
            if (v[TOOK_N] > 0 && tentative() == 0 && count(hand, took) == v[TOOK_N]) {
                for (int i = 0; i < hand.n; i++)
                    if ((hand.c[i] & 63) == took) {
                        discard.add(hand.removeAt(i));
                        break;
                    }
                v[TOOK] = v[TOOK_N] = v[PHASE] = 0;
                return true;
            }
            toast = t("Select one card to discard", "Seleziona una carta da scartare");
            return false;
        }
        if (Integer.bitCount(v[MASK]) != 1) {
            toast = t("Select only one card to discard", "Seleziona una sola carta da scartare");
            return false;
        }
        if (v[OPEN] == 0 && tentative() > 0) {
            toast = t("You need 40 points to open", "Servono 40 punti per aprire");
            return false;
        }
        if (v[TOOK_N] > 0 && count(hand, took) >= v[TOOK_N]) {
            toast = t("You must use the card you took to open", "Devi aprire usando la carta presa");
            return false;
        }
        int c = selected()[0];
        if ((c & 63) == took) {
            toast = t("You cannot discard the card you just took", "Non puoi scartare la carta appena presa");
            return false;
        }
        removeSelected();
        discard.add(c | UP);
        endTurn(0);
        return true;
    }

    boolean attach(Pile p) {
        int[] sel = selected();
        if (sel.length == 1)
            for (int k = 0; k < p.n; k++) {
                if (!joker(p.c[k])) continue;
                int[] swapped = cards(p);
                swapped[k] = sel[0] | UP;
                int[] m = arrange(swapped);
                // The real card must land exactly where the joker was.
                if (m == null || m[k] != swapped[k]) continue;
                int jok = p.c[k];
                removeSelected();
                put(p, m);
                hand.add(jok | UP);
                tidy();
                return true;
            }
        int[] all = Arrays.copyOf(p.c, p.n + sel.length);
        System.arraycopy(sel, 0, all, p.n, sel.length);
        int[] m = arrange(all);
        if (m == null) {
            toast = t("Those cards do not fit there", "Queste carte non si possono attaccare qui");
            return false;
        }
        if (hand.n - sel.length < 1) {
            toast = t("Keep one card to discard", "Tieni una carta da scartare");
            return false;
        }
        removeSelected();
        put(p, m);
        return true;
    }

    void endTurn(int pl) {
        if ((pl == 0 ? hand : aiHand).n == 0) {
            endRound(pl);
            return;
        }
        v[TURN] = 1 - pl;
        v[PHASE] = v[TOOK] = v[TOOK_N] = 0;
    }

    void endRound(int winner) {
        int loser = 1 - winner, sum = 0;
        Pile h = loser == 0 ? hand : aiHand;
        for (int i = 0; i < h.n; i++) sum += penalty(h.c[i]);
        if (v[OPEN + loser] == 0) sum = 100;
        v[TOTAL + loser] += sum;
        if (v[TOTAL + loser] >= 101) {
            v[OVER] = 1;
            return;
        }
        notice = (winner == 0 ? t("You closed! Computer +", "Hai chiuso! Computer +") : t("Computer closed. You +", "Il computer ha chiuso. Tu +")) + sum;
        newRound();
    }

    /** Indices into h of the most valuable meld available, or null. */
    static int[] bestMeld(Pile h) {
        int jokerIdx = -1;
        int[][] at = new int[4][15];
        for (int[] row : at) Arrays.fill(row, -1);
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i];
            if (joker(c)) jokerIdx = i;
            else {
                at[suit(c)][rank(c)] = i;
                if (rank(c) == 1) at[suit(c)][14] = i;
            }
        }
        int[] best = null;
        int bestScore = 0;
        ArrayList<int[]> options = new ArrayList<>();
        for (int r = 1; r <= 13; r++) {
            ArrayList<Integer> have = new ArrayList<>();
            for (int s = 0; s < 4; s++) if (at[s][r] >= 0) have.add(at[s][r]);
            if (have.size() >= 3) options.add(toArray(have));
            else if (have.size() == 2 && jokerIdx >= 0) {
                have.add(jokerIdx);
                options.add(toArray(have));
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
                    if (missing > 1 || (missing == 1 && jokerIdx < 0)) continue;
                    if (missing == 1) have.add(jokerIdx);
                    options.add(toArray(have));
                }
        for (int[] idx : options) {
            int[] cs = new int[idx.length];
            boolean usesJoker = false;
            for (int i = 0; i < idx.length; i++) {
                cs[i] = h.c[idx[i]];
                usesJoker |= joker(cs[i]);
            }
            int[] m = arrange(cs);
            if (m == null) continue;
            int score = points(m) - (usesJoker ? 8 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = idx;
            }
        }
        return best;
    }

    private static int[] toArray(ArrayList<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    /** Removes the given indices from h and returns those cards arranged as a meld. */
    static int[] take(Pile h, int[] idx) {
        int[] cs = new int[idx.length];
        for (int i = 0; i < idx.length; i++) cs[i] = h.c[idx[i]];
        int[] sorted = idx.clone();
        Arrays.sort(sorted);
        for (int i = sorted.length - 1; i >= 0; i--) h.removeAt(sorted[i]);
        return arrange(cs);
    }

    boolean fitsTable(int c) {
        for (Pile[] side : new Pile[][]{aiMelds, myMelds})
            for (Pile m : side) {
                if (m.n == 0) continue;
                int[] all = Arrays.copyOf(m.c, m.n + 1);
                all[m.n] = c;
                if (arrange(all) != null) return true;
            }
        return false;
    }

    /** The melds aiOpen would lay from these cards, removing them from the pile given. */
    static ArrayList<int[]> openingPlan(Pile tmp) {
        ArrayList<int[]> plan = new ArrayList<>();
        while (plan.size() < 8) {
            int[] idx = bestMeld(tmp);
            if (idx == null || tmp.n - idx.length < 1) break;
            plan.add(take(tmp, idx));
        }
        return plan;
    }

    /** True when taking this discard lets the computer open at once, using that card. */
    boolean opensWith(int c) {
        Pile tmp = new Pile(0, 0, 0, 0);
        for (int x : cards(aiHand)) tmp.add(x);
        int before = count(aiHand, c & 63);
        tmp.add(c & ~UP);
        int total = 0;
        for (int[] m : openingPlan(tmp)) total += points(m);
        return total >= 40 && count(tmp, c & 63) <= before;
    }

    boolean wantsDiscard() {
        if (discard.n == 0 || slack()) return false;
        if (v[OPEN + 1] == 0) return level == 2 && opensWith(discard.top());
        return helps(aiHand, discard.top());
    }

    /** True when card c goes on the table or into the best new meld from hand h. */
    boolean helps(Pile h, int c) {
        if (fitsTable(c)) return true;
        Pile with = new Pile(0, 0, 0, 0);
        for (int x : cards(h)) with.add(x);
        with.add(c);
        int[] best = bestMeld(with);
        if (best == null) return false;
        for (int i : best) if (i == with.n - 1) return true;
        return false;
    }

    boolean aiOpen() {
        Pile tmp = new Pile(0, 0, 0, 0);
        for (int c : cards(aiHand)) tmp.add(c);
        ArrayList<int[]> plan = openingPlan(tmp);
        int total = 0;
        for (int[] m : plan) total += points(m);
        if (total < 40) return false;
        for (int[] m : plan) put(free(aiMelds), m);
        aiHand.n = 0;
        for (int c : cards(tmp)) aiHand.add(c & ~UP);
        v[OPEN + 1] = 1;
        return true;
    }

    boolean aiMeldOrAttach() {
        if (slack()) return false;
        int[] idx = bestMeld(aiHand);
        Pile slot = free(aiMelds);
        if (idx != null && slot != null && aiHand.n - idx.length >= 1) {
            put(slot, take(aiHand, idx));
            return true;
        }
        if (aiHand.n < 2) return false;
        for (int i = 0; i < aiHand.n; i++) {
            int c = aiHand.c[i];
            for (Pile[] side : new Pile[][]{aiMelds, myMelds})
                for (Pile m : side) {
                    if (m.n == 0) continue;
                    int[] all = Arrays.copyOf(m.c, m.n + 1);
                    all[m.n] = c;
                    int[] done = arrange(all);
                    if (done == null) continue;
                    aiHand.removeAt(i);
                    put(m, done);
                    return true;
                }
        }
        return false;
    }

    int aiDiscardIndex() { return discardIndex(aiHand, 1); }

    int discardIndex(Pile h, int pl) {
        int best = 0, bestCost = Integer.MIN_VALUE;
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i];
            if (pl == 0 && (c & 63) == v[TOOK] - 1) continue; // a card just taken cannot go back
            // Before opening high cards are worth keeping, since 40 points are needed.
            // The noise stops the computer hoarding the same useless hand forever.
            int cost = (joker(c) ? -1000 : v[OPEN + pl] == 0 ? -penalty(c) : penalty(c)) + noise();
            if (level == 2 && !joker(c) && fitsTable(c)) cost -= 30; // do not feed the opponent
            for (int k = 0; k < h.n; k++) {
                int o = h.c[k];
                if (k == i || joker(o) || joker(c)) continue;
                if (rank(o) == rank(c) && suit(o) != suit(c)) cost -= 6;
                if (suit(o) == suit(c) && Math.abs(rank(o) - rank(c)) <= 2 && rank(o) != rank(c)) cost -= 6;
            }
            if (cost > bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    void pressMeld(int[] idx) {
        for (int i : idx) {
            v[MASK] |= 1 << i;
            mark(hand, i);
        }
        toast = t("Press Meld", "Premi Cala");
    }

    @Override void hint() {
        if (v[OVER] == 1 || v[TURN] != 0) {
            toast = waitTurn();
            return;
        }
        v[MASK] = 0;
        if (v[PHASE] == 0) {
            boolean take = v[OPEN] == 1 && discard.n > 0 && helps(hand, discard.top());
            markTop(take ? discard : stock);
            toast = take ? t("Take the top discard", "Prendi la carta scartata") : t("Draw from the stock", "Pesca dal mazzo");
            return;
        }
        int[] idx = bestMeld(hand);
        if (v[OPEN] == 0) {
            Pile tmp = new Pile(0, 0, 0, 0);
            for (int x : cards(hand)) tmp.add(x);
            int total = tentative();
            for (int[] m : openingPlan(tmp)) total += points(m);
            if (total >= 40 && idx != null) {
                pressMeld(idx);
                return;
            }
            if (v[TOOK_N] > 0 && tentative() == 0 && count(hand, v[TOOK] - 1) == v[TOOK_N]) {
                markTop(discard);
                toast = t("You cannot open: tap the pile to put the card back", "Non puoi aprire: tocca gli scarti per rimettere la carta");
                return;
            }
            for (Pile m : myMelds)
                if (m.n > 0) {
                    markTop(m);
                    toast = t("Not 40 points: tap to take this meld back", "Non fai 40 punti: tocca per riprendere la combinazione");
                    return;
                }
        } else {
            if (idx != null && hand.n - idx.length >= 1 && free(myMelds) != null) {
                pressMeld(idx);
                return;
            }
            for (int i = 0; i < hand.n && hand.n >= 2; i++) {
                if (joker(hand.c[i])) continue;
                for (Pile[] side : new Pile[][]{myMelds, aiMelds})
                    for (Pile m : side) {
                        if (m.n == 0) continue;
                        int[] all = Arrays.copyOf(m.c, m.n + 1);
                        all[m.n] = hand.c[i];
                        if (arrange(all) == null) continue;
                        v[MASK] = 1 << i;
                        markTop(m);
                        toast = t("Tap the lit meld to add this card", "Tocca la combinazione illuminata per attaccare la carta");
                        return;
                    }
            }
        }
        v[MASK] = 1 << discardIndex(hand, 0);
        markTop(discard);
        toast = t("Tap the pile to discard this card", "Tocca gli scarti per scartare questa carta");
    }

    @Override boolean aiStep() {
        if (v[OVER] == 1 || v[TURN] != 1) return false;
        if (v[PHASE] == 0) {
            if (wantsDiscard()) aiHand.add(discard.pop() & ~UP);
            else {
                refill();
                if (stock.n > 0) deal(stock, aiHand, false);
            }
            v[PHASE] = 1;
            return true;
        }
        if (v[OPEN + 1] == 0 ? aiOpen() : aiMeldOrAttach()) return true;
        discard.add(aiHand.removeAt(aiDiscardIndex()) | UP);
        endTurn(1);
        return true;
    }

    @Override int result() {
        if (v[OVER] == 0) return 0;
        return v[TOTAL] < v[TOTAL + 1] ? 1 : 2;
    }

    @Override String status() {
        String score = t("You ", "Tu ") + v[TOTAL] + " - " + v[TOTAL + 1];
        if (v[TURN] != 0) return score;
        if (v[PHASE] == 0) return score + "   " + t("Draw a card", "Pesca una carta");
        if (v[OPEN] == 1) return score + "   " + t("Meld or discard", "Cala o scarta");
        return score + "   " + t("Open: ", "Apertura: ") + tentative() + "/40";
    }
}

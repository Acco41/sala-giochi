package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Machiavelli for two: two decks without jokers, 13 cards each. On the player's turn they may add cards to the table and
 * rearrange every group on it. Tapping the stock ends the turn: it must leave only valid groups, and a turn that
 * played no card from the hand draws one instead. The first empty hand wins.
 *
 * The computer on Normal and Hard takes the whole table apart to fit a card in (split).
 *
 * The table as it was when the player's turn began is kept as the only entry of history, which this game does not use for undo,
 * so a table the player cannot put right goes back to it, also after the app was closed.
 */
final class Machiavelli extends Game {
    static final int TURN = 0, OPEN = 1, PLAYED = 3, OVER = 4, PASSES = 5, START = 6, GROUPS = 36;
    final Pile aiHand = pile(0, 0, .1f, 0), stock = pile(5.6f, 0, 0, 0);
    final Pile[] melds = new Pile[GROUPS];
    /** Cards lifted off the table this turn, waiting to go back into a group. */
    final Pile bench, hand;

    Machiavelli() {
        cols = 8;
        rows = 14.5f;
        undoable = false;
        sorts = true;
        aiHand.maxX = 4;
        aiHand.slot = false;
        for (int i = 0; i < 24; i++) group(i);
        bench = pile(0, 9.3f, .6f, 0);
        hand = pile(0, 10.8f, .78f, 0);
        hand.wrap = 10;
        hand.slot = false;
        for (int i = 24; i < GROUPS; i++) group(i); // made after the hand, so saves from when there were 24 still load
        place();
        deck(stock, 2, 4);
        for (int k = 0; k < 13; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
        tidy();
        begin();
    }

    @Override void layoutWide() {
        cols = 16;
        rows = 7.3f;
        stock.at(0, 0);
        aiHand.at(0, 1.5f);
        aiHand.dx = .02f;
        aiHand.maxX = 0;
        bench.at(12.4f, 0);
        bench.dx = .5f;
        hand.at(1.3f, 5.9f);
        hand.dx = .6f;
        hand.wrap = 0;
    }

    void group(int i) {
        melds[i] = pile(0, 0, .3f, 0);
        melds[i].slot = false;
    }

    @Override void place() {
        if (cols > rows) grid(melds, 4, 6, 1.3f, 12.3f, 0, .85f);
        else grid(melds, 3, 8, 0, 8, 1.6f, .9f);
    }

    @Override void tidy() { sort(hand, byValue); }

    /** The player's turn starts: remember the table, so it can be put back. */
    void begin() {
        history.clear();
        v[START] = hand.n;
        history.add(save());
    }

    boolean mine() { return v[OVER] == 0 && v[TURN] == 0; }

    static int[] picked(Pile... from) {
        int n = 0;
        for (Pile p : from) for (int i = 0; i < p.n; i++) if ((p.c[i] & SEL) != 0) n++;
        int[] out = new int[n];
        n = 0;
        for (Pile p : from) for (int i = 0; i < p.n; i++) if ((p.c[i] & SEL) != 0) out[n++] = p.c[i] & 63;
        return out;
    }

    static void removePicked(Pile... from) {
        for (Pile p : from) for (int i = p.n - 1; i >= 0; i--) if ((p.c[i] & SEL) != 0) p.removeAt(i);
    }

    static void unpick(Pile... from) {
        for (Pile p : from) for (int i = 0; i < p.n; i++) p.c[i] &= ~SEL;
    }

    /** Puts cards in a group, in meld order when they make one and by suit otherwise. */
    static void lay(Pile p, int[] cs) {
        int[] m = Scala.arrange(cs);
        if (m == null) {
            m = cs.clone();
            for (int i = 0; i < m.length; i++) m[i] &= 63;
            Arrays.sort(m);
        }
        Scala.put(p, m);
    }

    static boolean valid(Pile p) { return Scala.arrange(Scala.cards(p)) != null; }

    boolean tableValid() {
        for (Pile m : melds) if (m.n > 0 && !valid(m)) return false;
        return bench.n == 0;
    }

    @Override boolean selected(Pile p, int i) { return (p == hand || p == bench) && (p.c[i] & SEL) != 0; }

    @Override String badge(Pile p) {
        if (p == stock || p == aiHand) return p.n > 0 ? String.valueOf(p.n) : null;
        return in(melds, p) && !valid(p) ? "?" : null;
    }

    @Override String actionLabel() { return t("Meld", "Cala"); }

    /** The chosen cards become a new group. Only the first one is checked here: the rest is checked when the turn ends. */
    @Override boolean action() {
        if (!mine()) return false;
        int[] sel = picked(bench, hand);
        Pile f = Scala.free(melds);
        if (sel.length == 0 || f == null) {
            toast = f == null ? t("The table is full", "Il tavolo è pieno") : t("Select cards first", "Seleziona prima le carte");
            return false;
        }
        if (v[OPEN] == 0 && Scala.arrange(sel) == null) {
            toast = t("Your first group must be valid: three or more cards", "La prima combinazione deve essere valida: tre o più carte");
            return false;
        }
        removePicked(bench, hand);
        lay(f, sel);
        v[OPEN] = 1;
        return true;
    }

    @Override boolean tap(Pile p, int i) {
        if (!mine()) return false;
        if (p == hand || p == bench) {
            if (i < 0) return false;
            p.c[i] ^= SEL;
            return true;
        }
        if (p == stock) return endTurn();
        if (!in(melds, p) || p.n == 0 || i < 0) return false;
        if (v[OPEN] == 0) {
            toast = t("Lay a group of your own first", "Cala prima una tua combinazione");
            return false;
        }
        int[] sel = picked(bench, hand);
        if (sel.length > 0) {
            if (p.n + sel.length > 13) return false;
            int[] all = Arrays.copyOf(Scala.cards(p), p.n + sel.length);
            System.arraycopy(sel, 0, all, p.n, sel.length);
            removePicked(bench, hand);
            lay(p, all);
            return true;
        }
        if (bench.n >= 40) return false;
        bench.add(p.removeAt(i) & 63 | UP);
        lay(p, Scala.cards(p));
        return true;
    }

    void back() { if (!history.isEmpty()) load(history.get(0)); }

    /** Tapping the stock. Always does something on the player's turn. */
    boolean endTurn() {
        if (!tableValid()) {
            back();
            toast = t("The table was not valid, so it is back as it was", "Il tavolo non era valido: è tornato com'era");
            return true;
        }
        if (hand.n == 0) {
            v[OVER] = 1;
            return true;
        }
        if (hand.n >= v[START]) { // no card played: any rearranging is taken back, and the player draws
            back();
            if (stock.n > 0) {
                deal(stock, hand, true);
                tidy();
                v[PASSES] = 0;
            } else v[PASSES]++;
        } else v[PASSES] = 0;
        unpick(hand);
        history.clear();
        v[TURN] = 1;
        v[PLAYED] = 0;
        if (v[PASSES] >= 2) v[OVER] = 1;
        return true;
    }

    /** One thing the computer can do with its hand, or false. */
    boolean aiAct() {
        if (slack()) return false;
        int[] idx = Scala.bestMeld(aiHand);
        Pile f = Scala.free(melds);
        if (idx != null && f != null) {
            Scala.put(f, Scala.take(aiHand, idx));
            v[OPEN + 1] = 1;
            return true;
        }
        if (v[OPEN + 1] == 0) return false;
        for (int i = 0; i < aiHand.n; i++)
            for (Pile m : melds)
                if (fits(m, aiHand.c[i])) {
                    add(m, aiHand.removeAt(i));
                    return true;
                }
        return level > 0 && aiRearrange();
    }

    static boolean fits(Pile m, int c) {
        if (m.n == 0 || m.n >= 13) return false;
        int[] all = Arrays.copyOf(m.c, m.n + 1);
        all[m.n] = c;
        return Scala.arrange(all) != null;
    }

    static void add(Pile m, int c) {
        int[] all = Arrays.copyOf(m.c, m.n + 1);
        all[m.n] = c;
        Scala.put(m, Scala.arrange(all));
    }

    /**
     * Splits cards into valid groups that use every one of them, or returns null. n[id] says how many of each card there are.
     * It always places the lowest card left, so that card starts its run or, being in the lowest suit left, its set.
     */
    static ArrayList<int[]> split(int[] n, int budget) {
        ArrayList<int[]> out = new ArrayList<>();
        return cover(n.clone(), out, new int[]{budget}) ? out : null;
    }

    private static boolean cover(int[] n, ArrayList<int[]> out, int[] budget) {
        int c = 0;
        while (c < 52 && n[c] == 0) c++;
        if (c == 52) return true;
        if (--budget[0] < 0) return false;
        int s = c / 13, r = c % 13, base = s * 13;
        // Runs upward from this card. An ace may also close a run that ends King, Ace.
        for (int len = 1; r + len <= 13 && n[c + len - 1] > 0; len++)
            if (len >= 3 && place(n, out, budget, run(c, len, -1))) return true;
        for (int from = 11; r == 0 && from >= 1 && n[base + from] > 0; from--) {
            boolean whole = true;
            for (int k = from; k <= 12; k++) whole &= n[base + k] > 0;
            if (whole && place(n, out, budget, run(base + from, 13 - from, c))) return true;
        }
        // Sets with the same rank in the suits after this one.
        int[] other = new int[3];
        int others = 0;
        for (int t = s + 1; t < 4; t++) if (n[t * 13 + r] > 0) other[others++] = t * 13 + r;
        if (others == 3 && place(n, out, budget, new int[]{c, other[0], other[1], other[2]})) return true;
        for (int i = 0; i < others; i++)
            for (int j = i + 1; j < others; j++)
                if (place(n, out, budget, new int[]{c, other[i], other[j]})) return true;
        return false;
    }

    private static int[] run(int first, int len, int ace) {
        int[] g = new int[len + (ace >= 0 ? 1 : 0)];
        for (int k = 0; k < len; k++) g[k] = first + k;
        if (ace >= 0) g[len] = ace;
        return g;
    }

    private static boolean place(int[] n, ArrayList<int[]> out, int[] budget, int[] group) {
        for (int c : group) n[c]--;
        out.add(group);
        if (cover(n, out, budget)) return true;
        out.remove(out.size() - 1);
        for (int c : group) n[c]++;
        return false;
    }

    static String key(int[] cards) {
        int[] ids = cards.clone();
        for (int i = 0; i < ids.length; i++) ids[i] &= 63;
        Arrays.sort(ids);
        return Arrays.toString(ids);
    }

    /** Plays these cards of the computer's hand by taking the whole table apart and building it again, if that can be done. */
    boolean aiRebuild(int budget, int... at) {
        int[] n = new int[52];
        for (Pile m : melds) for (int i = 0; i < m.n; i++) n[m.c[i] & 63]++;
        for (int i : at) n[aiHand.c[i] & 63]++;
        ArrayList<int[]> groups = split(n, budget);
        if (groups == null || groups.size() > GROUPS) return false;
        for (int k = at.length - 1; k >= 0; k--) aiHand.removeAt(at[k]);
        // Groups that did not change stay where they are, so only what was rebuilt moves.
        for (Pile m : melds) {
            int same = -1;
            for (int k = 0; k < groups.size() && same < 0; k++) if (m.n > 0 && key(groups.get(k)).equals(key(Scala.cards(m)))) same = k;
            if (same >= 0) groups.remove(same);
            else m.n = 0;
        }
        for (int[] g : groups) Scala.put(Scala.free(melds), Scala.arrange(g));
        return true;
    }

    /** One card, or on Hard two cards, that fit once the table is rebuilt. */
    boolean aiRearrange() {
        for (int i = 0; i < aiHand.n; i++) if (aiRebuild(level == 2 ? 20000 : 60, i)) return true; // Normal gives up on a table that takes long thought
        for (int i = 0; i < aiHand.n && level == 2; i++)
            for (int j = i + 1; j < aiHand.n; j++) {
                int a = aiHand.c[i] & 63, b = aiHand.c[j] & 63;
                boolean near = a % 13 == b % 13 ? a != b : a / 13 == b / 13 && (Math.abs(a - b) <= 2 || Math.abs(a - b) >= 11);
                if (near && aiRebuild(4000, i, j)) return true; // two cards only help each other in one group
            }
        return false;
    }

    @Override boolean aiStep() {
        if (v[OVER] != 0 || v[TURN] != 1) return false;
        if (aiAct()) {
            v[PLAYED] = 1;
            if (aiHand.n == 0) v[OVER] = 1;
            return true;
        }
        if (v[PLAYED] == 1) v[PASSES] = 0;
        else if (stock.n > 0) {
            deal(stock, aiHand, false);
            v[PASSES] = 0;
        } else v[PASSES]++;
        v[TURN] = 0;
        if (v[PASSES] >= 2) v[OVER] = 1;
        else begin();
        return false;
    }

    @Override void hint() {
        if (!mine()) {
            toast = waitTurn();
            return;
        }
        unpick(hand, bench);
        if (!tableValid()) {
            markTop(stock);
            toast = t("Tap the stock to put the table back as it was", "Tocca il mazzo per rimettere il tavolo com'era");
            return;
        }
        int[] idx = Scala.bestMeld(hand);
        if (idx != null && Scala.free(melds) != null) {
            for (int i : idx) {
                hand.c[i] |= SEL;
                mark(hand, i);
            }
            toast = t("Press Meld", "Premi Cala");
            return;
        }
        for (int i = 0; i < hand.n && v[OPEN] == 1; i++)
            for (Pile m : melds)
                if (fits(m, hand.c[i])) {
                    hand.c[i] |= SEL;
                    markTop(m);
                    toast = t("Tap the lit group to add this card", "Tocca la combinazione illuminata per attaccare la carta");
                    return;
                }
        markTop(stock);
        toast = hand.n < v[START] ? t("Tap the stock to end your turn", "Tocca il mazzo per finire il turno") : t("Nothing to play: tap the stock to draw", "Niente da giocare: tocca il mazzo per pescare");
    }

    /** Whoever empties the hand wins. With the stock gone and nobody able to play, the smaller hand wins. */
    @Override int result() {
        if (v[OVER] == 0) return 0;
        return hand.n < aiHand.n ? 1 : hand.n > aiHand.n ? 2 : 3;
    }

    @Override String status() {
        if (v[OVER] != 0 || v[TURN] != 0) return "";
        if (bench.n > 0) return t("Cards to put back: ", "Carte da rimettere: ") + bench.n;
        return hand.n < v[START] ? t("Play more, or tap the stock to end your turn", "Gioca ancora, o tocca il mazzo per finire il turno") : t("Play cards, or tap the stock to draw", "Gioca delle carte, o tocca il mazzo per pescare");
    }
}

/**
 * Pinnacola for two: two decks and four jokers, 13 cards each, to 1000 points. Melds score their cards, cards left in
 * hand cost theirs. A discard can be taken with everything thrown after it, and is played at once.
 * Closing needs a pinnacola (seven or more in suit, no joker) and a poker (four of a kind, no joker).
 */
final class Pinnacola extends Game {
    static final int TURN = 0, PHASE = 1, TOTAL = 2, OVER = 4, DEALER = 5, GROUPS = 20, GOAL = 1000;
    final Pile aiHand = pile(0, 0, .08f, 0), stock = pile(3, 0, 0, 0), discard = pile(4.2f, 0, .28f, 0);
    final Pile[][] melds = new Pile[2][GROUPS];
    final Pile hand;

    Pinnacola() {
        cols = 8;
        rows = 13.9f;
        undoable = false;
        sorts = true;
        aiHand.maxX = 2.6f;
        aiHand.slot = false;
        for (int side = 1; side >= 0; side--)
            for (int i = 0; i < 10; i++) meld(side, i);
        hand = pile(0, 10.9f, .78f, 0);
        hand.wrap = 10;
        hand.slot = false;
        for (int side = 0; side < 2; side++)
            for (int i = 10; i < GROUPS; i++) meld(side, i); // made after the hand, so saves from when there were 10 still load
        place();
        newRound();
    }

    @Override void layoutWide() {
        cols = 16.4f;
        rows = 7.3f;
        stock.at(0, 0);
        discard.at(1.1f, 0);
        discard.dx = .25f;
        discard.maxX = 5.2f;
        aiHand.at(0, 1.5f);
        aiHand.dx = .02f;
        aiHand.maxX = 0;
        hand.at(0, 5.9f);
        hand.dx = .6f;
        hand.wrap = 0;
    }

    @Override Pile[] ownMelds() { return melds[0]; }

    void meld(int side, int i) {
        melds[side][i] = pile(0, 0, .3f, 0);
        melds[side][i].slot = false;
    }

    @Override void place() {
        for (int side = 0; side < 2; side++) {
            float left = side == 1 ? 5.4f : 10.95f;
            if (cols > rows) grid(melds[side], 2, 5, left, left + 5.5f, 0, .85f);
            else grid(melds[side], 2, 5, 0, 8, side == 1 ? 1.55f : 6.2f, .8f);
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
        for (int k = 0; k < 13; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
        deal(stock, discard, true);
        tidy();
        v[DEALER] ^= 1;
        v[TURN] = 1 - v[DEALER];
        v[PHASE] = 0;
    }

    @Override void tidy() { sort(hand, byValue); }

    Pile handOf(int pl) { return pl == 0 ? hand : aiHand; }

    static int value(int c) { return joker(c) ? 25 : rank(c) == 1 ? 15 : rank(c) <= 5 ? 5 : 10; }

    static boolean clean(Pile m) {
        for (int i = 0; i < m.n; i++) if (joker(m.c[i])) return false;
        return true;
    }

    static boolean isRun(Pile m) { return m.n >= 3 && suit(m.c[0]) == suit(m.c[m.n - 1]) && rank(m.c[0]) != rank(m.c[m.n - 1]); }

    static boolean pinnacola(Pile m) { return m.n >= 7 && clean(m) && isRun(m); }

    static boolean poker(Pile m) { return m.n == 4 && clean(m) && !isRun(m); }

    boolean canClose(int pl) {
        boolean run = false, four = false;
        for (Pile m : melds[pl]) {
            run |= pinnacola(m);
            four |= poker(m);
        }
        return run && four;
    }

    /** Whether a hand of n cards may lose k of them to the table: one must be left to discard, and going out needs the right to close. */
    boolean room(int pl, int n, int k) { return n - k >= 2 || (n - k == 1 && canClose(pl)); }

    int meldPoints(int pl) {
        int sum = 0;
        for (Pile m : melds[pl]) {
            int cards = 0;
            for (int i = 0; i < m.n; i++) cards += value(m.c[i]);
            sum += pinnacola(m) ? cards * 2 : cards;
            if (poker(m)) sum += rank(m.c[0]) == 1 ? 120 : rank(m.c[0]) <= 5 ? 40 : 80;
        }
        return sum;
    }

    int handPoints(int pl) {
        int sum = 0;
        for (int i = 0; i < handOf(pl).n; i++) sum += value(handOf(pl).c[i]);
        return sum;
    }

    /** Places in h of cards that make a meld with card c, or null. Sets first, then the longest run. */
    static int[] partners(Pile h, int c) {
        if (joker(c)) return null;
        int jok = -1;
        int[] bySuit = {-1, -1, -1, -1}, byRank = new int[15];
        Arrays.fill(byRank, -1);
        for (int i = 0; i < h.n; i++) {
            int x = h.c[i];
            if (joker(x)) jok = i;
            else if (rank(x) == rank(c) && suit(x) != suit(c)) bySuit[suit(x)] = i;
            else if (suit(x) == suit(c) && rank(x) != rank(c)) {
                byRank[rank(x)] = i;
                if (rank(x) == 1) byRank[14] = i;
            }
        }
        ArrayList<Integer> set = new ArrayList<>();
        for (int i : bySuit) if (i >= 0) set.add(i);
        if (set.size() >= 2) return ints(set);
        int[] best = null;
        for (int r : rank(c) == 1 ? new int[]{1, 14} : new int[]{rank(c)})
            for (int a = Math.max(1, r - 12); a <= r; a++)
                for (int b = Math.max(r, a + 2); b <= 14 && b - a < 13; b++) {
                    ArrayList<Integer> run = new ArrayList<>();
                    int missing = 0;
                    for (int x = a; x <= b; x++) {
                        if (x == r) continue;
                        if (byRank[x] >= 0 && !run.contains(byRank[x])) run.add(byRank[x]);
                        else missing++;
                    }
                    if (missing > (jok >= 0 ? 1 : 0)) continue;
                    if (missing == 1) run.add(jok);
                    if (best == null || run.size() > best.length) best = ints(run);
                }
        if (best != null) return best;
        if (set.size() == 1 && jok >= 0) {
            set.add(jok);
            return ints(set);
        }
        return null;
    }

    static int[] ints(ArrayList<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    /** Whether the discard at place i can be taken: it must go on the table at once, and leave a card to discard. */
    boolean usable(int pl, int i) {
        if (i < 0 || i >= discard.n) return false;
        int c = discard.c[i], after = handOf(pl).n + discard.n - i - 1;
        for (Pile m : melds[pl]) if (Machiavelli.fits(m, c)) return room(pl, after, 0);
        int[] with = partners(handOf(pl), c);
        return with != null && Scala.free(melds[pl]) != null && room(pl, after, with.length);
    }

    /** Takes the discard at place i and all thrown after it, and plays that card. */
    void takeDiscard(int pl, int i) {
        Pile h = handOf(pl);
        int c = discard.c[i];
        boolean placed = false;
        for (Pile m : melds[pl])
            if (!placed && Machiavelli.fits(m, c)) {
                Machiavelli.add(m, c);
                placed = true;
            }
        if (!placed) {
            int[] with = partners(h, c), cs = new int[with.length + 1];
            for (int k = 0; k < with.length; k++) cs[k] = h.c[with[k]] & 63;
            cs[with.length] = c & 63;
            Arrays.sort(with);
            for (int k = with.length - 1; k >= 0; k--) h.removeAt(with[k]);
            Scala.put(Scala.free(melds[pl]), Scala.arrange(cs));
        }
        for (int k = i + 1; k < discard.n; k++) h.add(pl == 0 ? discard.c[k] | UP : discard.c[k] & 63);
        discard.n = i;
        if (pl == 0) tidy();
        v[PHASE] = 1;
    }

    boolean mine() { return v[OVER] == 0 && v[TURN] == 0; }

    @Override boolean selected(Pile p, int i) { return p == hand && (p.c[i] & SEL) != 0; }

    @Override String badge(Pile p) { return (p == stock || p == aiHand) && p.n > 0 ? String.valueOf(p.n) : null; }

    @Override String actionLabel() { return t("Meld", "Cala"); }

    @Override boolean action() {
        if (!mine() || v[PHASE] != 1) return false;
        int[] sel = Machiavelli.picked(hand), m = Scala.arrange(sel);
        Pile f = Scala.free(melds[0]);
        if (m == null || f == null) {
            toast = t("Those cards are not a valid meld", "Queste carte non formano una combinazione");
            return false;
        }
        if (!room(0, hand.n, sel.length)) {
            toast = keep();
            return false;
        }
        Machiavelli.removePicked(hand);
        Scala.put(f, m);
        return true;
    }

    String keep() {
        return canClose(0) ? t("Keep one card to discard", "Tieni una carta da scartare")
                : t("To go out you need a pinnacola and a poker: keep two cards", "Per chiudere servono una pinnacola e un poker: tieni due carte");
    }

    @Override boolean tap(Pile p, int i) {
        if (!mine()) return false;
        if (p == hand) {
            if (i < 0) return false;
            p.c[i] ^= SEL;
            return true;
        }
        if (v[PHASE] == 0) {
            if (p == stock) {
                if (stock.n == 0) endRound(-1);
                else {
                    deal(stock, hand, true);
                    tidy();
                    v[PHASE] = 1;
                }
                return true;
            }
            if (p != discard || i < 0) return false;
            if (!usable(0, i)) {
                toast = t("You can take a discard only if it goes on the table at once", "Puoi prendere uno scarto solo se lo cali subito");
                return false;
            }
            Machiavelli.unpick(hand);
            takeDiscard(0, i);
            return true;
        }
        int[] sel = Machiavelli.picked(hand);
        if (p == discard) {
            if (sel.length != 1) {
                toast = t("Select one card to discard", "Seleziona una carta da scartare");
                return false;
            }
            Machiavelli.removePicked(hand);
            discard.add(sel[0] | UP);
            endTurn(0);
            return true;
        }
        if (!in(melds[0], p) || p.n == 0 || sel.length == 0) return false;
        return attach(p, sel);
    }

    boolean attach(Pile p, int[] sel) {
        if (sel.length == 1)
            for (int k = 0; k < p.n; k++) {
                if (!joker(p.c[k]) || joker(sel[0])) continue;
                int[] swapped = Scala.cards(p);
                swapped[k] = sel[0] | UP;
                int[] m = Scala.arrange(swapped);
                if (m == null || m[k] != swapped[k]) continue; // the real card must land exactly where the joker was
                int jok = p.c[k];
                Machiavelli.removePicked(hand);
                Scala.put(p, m);
                hand.add(jok | UP);
                tidy();
                return true;
            }
        int[] all = Arrays.copyOf(p.c, p.n + sel.length);
        System.arraycopy(sel, 0, all, p.n, sel.length);
        int[] m = Scala.arrange(all);
        if (m == null) {
            toast = t("Those cards do not fit there", "Queste carte non si possono attaccare qui");
            return false;
        }
        if (!room(0, hand.n, sel.length)) {
            toast = keep();
            return false;
        }
        Machiavelli.removePicked(hand);
        Scala.put(p, m);
        return true;
    }

    void endTurn(int pl) {
        if (handOf(pl).n == 0) {
            endRound(pl);
            return;
        }
        v[TURN] = 1 - pl;
        v[PHASE] = 0;
    }

    /** Scores the round. closer is the player who went out, or -1 when the stock ran dry. */
    void endRound(int closer) {
        int[] pts = new int[2];
        for (int pl = 0; pl < 2; pl++) {
            pts[pl] = meldPoints(pl) - handPoints(pl) + (pl == closer ? 100 : 0);
            v[TOTAL + pl] += pts[pl];
        }
        if (Math.max(v[TOTAL], v[TOTAL + 1]) >= GOAL && v[TOTAL] != v[TOTAL + 1]) {
            v[OVER] = 1;
            return;
        }
        notice = (closer == 0 ? t("You went out!", "Hai chiuso!") : closer == 1 ? t("The computer went out.", "Il computer ha chiuso.") : t("The stock is finished.", "Il mazzo è finito."))
                + "\n" + t("This round: you ", "Questa mano: tu ") + pts[0] + ", computer " + pts[1]
                + "\n" + t("Total: you ", "Totale: tu ") + v[TOTAL] + ", computer " + v[TOTAL + 1];
        newRound();
    }

    /** The card h can best spare: dear ones first, but not jokers, and not cards with a partner near them. */
    int discardIndex(Pile h) {
        int best = 0, bestCost = Integer.MIN_VALUE;
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i], cost = joker(c) ? -1000 : value(c) + noise();
            for (int k = 0; k < h.n && !joker(c); k++) {
                int o = h.c[k];
                if (k == i || joker(o)) continue;
                if (rank(o) == rank(c) && suit(o) != suit(c)) cost -= 8;
                if (suit(o) == suit(c) && Math.abs(rank(o) - rank(c)) <= 2 && rank(o) != rank(c)) cost -= 8;
            }
            if (cost > bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    /** A meld from h that the rules let this player lay now, as places in h, or null. */
    int[] meldNow(int pl) {
        int[] idx = Scala.bestMeld(handOf(pl));
        return idx != null && Scala.free(melds[pl]) != null && room(pl, handOf(pl).n, idx.length) ? idx : null;
    }

    @Override boolean aiStep() {
        if (v[OVER] != 0 || v[TURN] != 1) return false;
        if (v[PHASE] == 0) {
            int deep = slack() ? -1 : new int[]{0, 0, 2}[level];
            for (int i = discard.n - 1; i >= Math.max(0, discard.n - 1 - deep) && deep >= 0; i--)
                if (usable(1, i)) {
                    takeDiscard(1, i);
                    return true;
                }
            if (stock.n == 0) {
                endRound(-1);
                return true;
            }
            deal(stock, aiHand, false);
            v[PHASE] = 1;
            return true;
        }
        int[] idx = slack() ? null : meldNow(1);
        if (idx != null) {
            Scala.put(Scala.free(melds[1]), Scala.take(aiHand, idx));
            return true;
        }
        for (int i = 0; i < aiHand.n && room(1, aiHand.n, 1); i++)
            for (Pile m : melds[1])
                if (Machiavelli.fits(m, aiHand.c[i])) {
                    Machiavelli.add(m, aiHand.removeAt(i));
                    return true;
                }
        discard.add(aiHand.removeAt(discardIndex(aiHand)) | UP);
        endTurn(1);
        return true;
    }

    @Override void hint() {
        if (!mine()) {
            toast = waitTurn();
            return;
        }
        Machiavelli.unpick(hand);
        if (v[PHASE] == 0) {
            boolean take = usable(0, discard.n - 1);
            markTop(take ? discard : stock);
            toast = take ? t("Take the top discard", "Prendi la carta scartata") : stock.n > 0 ? t("Draw from the stock", "Pesca dal mazzo") : t("Tap the stock to end the round", "Tocca il mazzo per chiudere la mano");
            return;
        }
        int[] idx = meldNow(0);
        if (idx != null) {
            for (int i : idx) {
                hand.c[i] |= SEL;
                mark(hand, i);
            }
            toast = t("Press Meld", "Premi Cala");
            return;
        }
        for (int i = 0; i < hand.n && room(0, hand.n, 1); i++)
            for (Pile m : melds[0])
                if (Machiavelli.fits(m, hand.c[i])) {
                    hand.c[i] |= SEL;
                    markTop(m);
                    toast = t("Tap the lit meld to add this card", "Tocca la combinazione illuminata per attaccare la carta");
                    return;
                }
        hand.c[discardIndex(hand)] |= SEL;
        markTop(discard);
        toast = t("Tap the discards to throw this card", "Tocca gli scarti per scartare questa carta");
    }

    @Override int result() { return v[OVER] == 0 ? 0 : v[TOTAL] > v[TOTAL + 1] ? 1 : 2; }

    @Override String status() {
        String score = t("You ", "Tu ") + v[TOTAL] + " - " + v[TOTAL + 1] + "   " + t("On the table: ", "Sul tavolo: ") + meldPoints(0) + " - " + meldPoints(1);
        if (v[OVER] != 0 || v[TURN] != 0) return score;
        return score + "\n" + (v[PHASE] == 0 ? t("Draw, or take a discard", "Pesca, o prendi uno scarto") : t("Meld or discard", "Cala o scarta"));
    }
}

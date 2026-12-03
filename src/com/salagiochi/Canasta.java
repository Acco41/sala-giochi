package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/** Two-player Canasta: 15 cards, draw 2, two canastas to go out, game to 5000. */
final class Canasta extends Game {
    static final int TURN = 0, PHASE = 1, OPEN = 2, TOTAL = 4, OVER = 6, DEALER = 7, CONCEALED = 8;
    static final int SLOTS = 14, RED = 13;
    /** Measured with test/Strength.java: 3 to 6 play about the same, 2 and 10 slightly worse. */
    static final int PILE_WORTH_A_WILD = 6;
    final Pile aiHand = pile(0, 0, .1f, 0), stock = pile(5, 0, 0, 0), discard = pile(6, 0, 0, 0);
    final Pile[][] melds = new Pile[2][SLOTS];
    final Pile hand;

    Canasta() {
        rows = 11.9f;
        undoable = false;
        aiHand.maxX = 4;
        aiHand.slot = false;
        grid(1, 1.5f);
        grid(0, 5.3f);
        hand = pile(0, 9.7f, .85f, 0);
        hand.slot = false;
        hand.wrap = 8;
        sorts = true;
        newRound();
    }

    @Override void layoutWide() {
        cols = 15.6f;
        rows = 6;
        stock.at(0, 0);
        discard.at(0, 1.6f);
        aiHand.at(0, 3.2f);
        aiHand.dx = .02f;
        for (int pl = 0; pl < 2; pl++)
            for (int i = 0; i < SLOTS; i++) {
                float y = i / 7 * 1.75f;
                melds[pl][i].at((pl == 1 ? 1.2f : 8.6f) + i % 7, y);
                melds[pl][i].maxY = y + 2;
            }
        hand.at(1.2f, 4.4f);
        hand.dx = .6f;
        hand.wrap = 22;
    }

    @Override Pile[] ownMelds() { return melds[0]; }

    void grid(int pl, float top) {
        for (int i = 0; i < SLOTS; i++) {
            float y = top + i / 7 * 1.85f;
            Pile p = pile(i % 7, y, 0, .36f);
            p.slot = false;
            p.maxY = y + 2.4f;
            // Melds keep wild cards last, so these four show every wild card there can be.
            p.fan = 4;
            p.badgeHigh = true;
            melds[pl][i] = p;
        }
    }

    static boolean wild(int c) { return joker(c) || rank(c) == 2; }
    static boolean red3(int c) { return !joker(c) && rank(c) == 3 && red(c); }
    static boolean black3(int c) { return !joker(c) && rank(c) == 3 && !red(c); }

    static int value(int c) {
        if (joker(c)) return 50;
        int r = rank(c);
        return r == 1 || r == 2 ? 20 : r >= 8 ? 10 : 5;
    }

    Pile handOf(int pl) { return pl == 0 ? hand : aiHand; }

    void newRound() {
        for (Pile p : piles) p.n = 0;
        deck(stock, 2, 4);
        for (int j = 52; j < 54; j++) {
            stock.add(j);
            stock.add(j);
        }
        shuffle(stock);
        for (int k = 0; k < 15; k++) {
            deal(stock, hand, true);
            deal(stock, aiHand, false);
        }
        harvest(0);
        harvest(1);
        // The first upcard must be an ordinary card.
        while (true) {
            deal(stock, discard, true);
            if (!wild(discard.top()) && !red3(discard.top())) break;
            deal(discard, stock, false);
            shuffle(stock);
        }
        order(hand);
        v[OPEN] = v[OPEN + 1] = v[PHASE] = 0;
        v[DEALER] ^= 1;
        v[TURN] = 1 - v[DEALER];
    }

    void harvest(int pl) {
        Pile h = handOf(pl);
        for (int i = h.n - 1; i >= 0; i--)
            if (red3(h.c[i])) {
                melds[pl][RED].add(h.removeAt(i) & 63 | UP);
                drawOne(pl);
            }
    }

    /** Takes one card from the stock, laying down red threes and replacing them. */
    boolean drawOne(int pl) {
        while (stock.n > 0) {
            int c = stock.pop() & 63;
            if (red3(c)) {
                melds[pl][RED].add(c | UP);
                continue;
            }
            handOf(pl).add(pl == 0 ? c | UP : c);
            return true;
        }
        return false;
    }

    static int key(int c) { return wild(c) ? 100 + (c & 63) : (rank(c) == 1 ? 14 : rank(c)) * 4 + suit(c); }

    @Override void tidy() { order(hand); }

    /** Sorts a hand by value. Hers goes by suit instead when the Sort button says so, with wild cards still last. */
    void order(Pile p) {
        sort(p);
        if (p != hand || byValue) return;
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && suitKey(p.c[j - 1]) > suitKey(x); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    static int suitKey(int c) { return wild(c) ? 4 : suit(c); }

    static void sort(Pile p) {
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && key(p.c[j - 1]) > key(x); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    int minimum(int pl) {
        int score = v[TOTAL + pl];
        return score < 0 ? 15 : score < 1500 ? 50 : score < 3000 ? 90 : 120;
    }

    static int sum(int[] cs) {
        int s = 0;
        for (int c : cs) s += value(c);
        return s;
    }

    static int[] cards(Pile p) { return Arrays.copyOf(p.c, p.n); }

    static int[] concat(int[] a, int[] b) {
        int[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    int tentative(int pl) {
        int s = 0;
        for (int i = 0; i < RED; i++) s += sum(cards(melds[pl][i]));
        return s;
    }

    /** At least 3 cards, one natural rank, at least 2 naturals, at most 3 wild. */
    static boolean legal(int[] cs, boolean blackThreesOk) {
        int nat = 0, wilds = 0, r = -1;
        boolean black = true;
        for (int c : cs) {
            if (wild(c)) wilds++;
            else {
                if (r >= 0 && rank(c) != r) return false;
                r = rank(c);
                nat++;
                black &= black3(c);
            }
        }
        if (cs.length < 3 || nat < 2 || wilds > 3) return false;
        return r != 3 || (blackThreesOk && black && wilds == 0);
    }

    static int naturalRank(int[] cs) {
        for (int c : cs) if (!wild(c)) return rank(c);
        return -1;
    }

    Pile meldOf(int pl, int r) {
        for (int i = 0; i < RED; i++)
            if (melds[pl][i].n > 0 && naturalRank(cards(melds[pl][i])) == r) return melds[pl][i];
        return null;
    }

    Pile freeSlot(int pl) {
        for (int i = 0; i < RED; i++) if (melds[pl][i].n == 0) return melds[pl][i];
        return null;
    }

    int canastas(int pl) {
        int n = 0;
        for (int i = 0; i < RED; i++) if (melds[pl][i].n >= 7) n++;
        return n;
    }

    int[] selection() {
        int n = 0;
        for (int i = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) n++;
        int[] out = new int[n];
        for (int i = 0, k = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) out[k++] = hand.c[i] & 63;
        return out;
    }

    void clearSelection() { for (int i = 0; i < hand.n; i++) hand.c[i] &= ~SEL; }

    void remove(int pl, int[] cs) {
        Pile h = handOf(pl);
        for (int c : cs)
            for (int i = 0; i < h.n; i++)
                if ((h.c[i] & 63) == (c & 63)) {
                    h.removeAt(i);
                    break;
                }
        clearSelection();
    }

    static void addAll(Pile p, int[] cs) { for (int c : cs) p.add(c & 63 | UP); }

    /** Lays cards on a meld of their rank, or on target. Changes nothing when it returns false. */
    boolean playMeld(int pl, int[] cs, Pile target) {
        int r = naturalRank(cs);
        Pile t = target != null ? target : r > 0 ? meldOf(pl, r) : null;
        if (t == null && r < 0) {
            toast = t("Tap the meld for these wild cards", "Tocca la combinazione per queste matte");
            return false;
        }
        int[] all = t == null ? cs : concat(cards(t), cs);
        Pile h = handOf(pl);
        boolean goesOut = h.n == cs.length;
        if (!legal(all, goesOut && canastas(pl) >= 2) || (t != null && r > 0 && naturalRank(cards(t)) != r)) {
            toast = t("Those cards are not a valid meld", "Queste carte non formano una combinazione");
            return false;
        }
        boolean newCanasta = all.length >= 7 && (t == null || t.n < 7);
        if (h.n - cs.length < 2 && canastas(pl) + (newCanasta ? 1 : 0) < 2) {
            toast = t("You need 2 canastas to go out", "Servono 2 canaste per chiudere");
            return false;
        }
        Pile slot = t != null ? t : freeSlot(pl);
        if (slot == null) return false;
        if (advising) return true;
        remove(pl, cs);
        addAll(slot, cs);
        sort(slot);
        if (v[OPEN + pl] == 0 && tentative(pl) >= minimum(pl)) v[OPEN + pl] = 1;
        if (h.n == 0) endRound(pl);
        return true;
    }

    /** With an empty stock, a pile whose top card fits one of your melds has to be taken. */
    boolean mustTake(int pl) {
        if (discard.n == 0 || v[OPEN + pl] == 0 || pileFrozen()) return false;
        int top = discard.top() & 63;
        if (black3(top) || wild(top) || meldOf(pl, rank(top)) == null) return false;
        return handOf(pl).n + discard.n - 1 >= 2 || canastas(pl) >= 2;
    }

    boolean pileFrozen() {
        for (int i = 0; i < discard.n; i++) if (wild(discard.c[i])) return true;
        return false;
    }

    /** Takes the discard pile: its top card must be melded with cs. */
    boolean pack(int pl, int[] cs) {
        if (discard.n == 0) return false;
        int top = discard.top() & 63;
        if (black3(top) || wild(top)) {
            toast = t("The pile is blocked", "Il pozzo è bloccato");
            return false;
        }
        int r = rank(top), nat = 0;
        for (int c : cs) {
            if (wild(c)) continue;
            if (rank(c) != r) {
                toast = t("Select cards matching the top card", "Seleziona carte uguali a quella in cima");
                return false;
            }
            nat++;
        }
        Pile t = meldOf(pl, r);
        boolean frozen = v[OPEN + pl] == 0 || pileFrozen();
        if (frozen ? nat < 2 : nat < 1 && t == null) {
            toast = frozen ? t("The pile is frozen: select 2 matching cards", "Pozzo congelato: seleziona 2 carte uguali")
                    : t("Select cards matching the top card", "Seleziona carte uguali a quella in cima");
            return false;
        }
        int[] played = concat(new int[]{top}, cs);
        if (!legal(t == null ? played : concat(cards(t), played), false)) {
            toast = t("Those cards are not a valid meld", "Queste carte non formano una combinazione");
            return false;
        }
        if (v[OPEN + pl] == 0 && sum(played) + tentative(pl) < minimum(pl)) {
            toast = t("You need ", "Servono ") + minimum(pl) + t(" points to open", " punti per aprire");
            return false;
        }
        Pile slot = t != null ? t : freeSlot(pl);
        if (slot == null) return false;
        Pile h = handOf(pl);
        int merged = (t == null ? 0 : t.n) + played.length;
        boolean newCanasta = merged >= 7 && (t == null || t.n < 7);
        if (h.n - cs.length + discard.n - 1 < 2 && canastas(pl) + (newCanasta ? 1 : 0) < 2) {
            toast = t("You need 2 canastas to go out", "Servono 2 canaste per chiudere");
            return false;
        }
        if (advising) return true;
        discard.pop();
        remove(pl, cs);
        addAll(slot, played);
        sort(slot);
        for (int i = 0; i < discard.n; i++) h.add(pl == 0 ? discard.c[i] & 63 | UP : discard.c[i] & 63);
        discard.n = 0;
        v[OPEN + pl] = 1;
        v[PHASE] = 1;
        v[CONCEALED + pl] = 0;
        order(h);
        if (h.n == 0) endRound(pl);
        return true;
    }

    void drawFor(int pl) {
        v[CONCEALED + pl] = tentative(pl) == 0 ? 1 : 0;
        boolean got = drawOne(pl);
        got |= drawOne(pl);
        if (!got) {
            endRound(-1);
            return;
        }
        v[PHASE] = 1;
        order(handOf(pl));
    }

    void endTurn(int pl) {
        if (handOf(pl).n == 0) {
            endRound(pl);
            return;
        }
        v[TURN] = 1 - pl;
        v[PHASE] = 0;
    }

    int score(int pl, boolean out) {
        int total = out ? v[CONCEALED + pl] == 1 ? 200 : 100 : 0;
        boolean any = false;
        for (int i = 0; i < RED; i++) {
            Pile m = melds[pl][i];
            if (m.n == 0) continue;
            any = true;
            total += sum(cards(m));
            if (m.n >= 7) {
                boolean clean = true;
                for (int c : cards(m)) clean &= !wild(c);
                total += clean ? 500 : 300;
            }
        }
        int threes = melds[pl][RED].n, bonus = threes == 4 ? 800 : threes * 100;
        total += any ? bonus : -bonus;
        return total - sum(cards(handOf(pl)));
    }

    void endRound(int out) {
        int mine = score(0, out == 0), theirs = score(1, out == 1);
        v[TOTAL] += mine;
        v[TOTAL + 1] += theirs;
        if (v[TOTAL] >= 5000 || v[TOTAL + 1] >= 5000) {
            v[OVER] = 1;
            return;
        }
        notice = t("Round over. You ", "Mano finita. Tu ") + signed(mine) + ", computer " + signed(theirs);
        newRound();
    }

    static String signed(int n) { return (n >= 0 ? "+" : "") + n; }

    @Override boolean selected(Pile p, int i) { return p == hand && (p.c[i] & SEL) != 0; }

    @Override String badge(Pile p) {
        for (Pile[] side : melds)
            for (int i = 0; i < RED; i++)
                if (side[i] == p && p.n > 0) {
                    if (p.n < 7) return String.valueOf(p.n);
                    boolean clean = true;
                    for (int c : cards(p)) clean &= !wild(c);
                    return (clean ? t("Clean ", "Pulita ") : t("Mixed ", "Sporca ")) + p.n;
                }
        return null;
    }

    @Override String actionLabel() { return t("Meld", "Cala"); }

    @Override boolean action() {
        if (v[TURN] != 0 || v[OVER] == 1 || (v[PHASE] == 0 && v[OPEN] == 1)) return false;
        int[] cs = selection();
        return cs.length > 0 && playMeld(0, cs, null);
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
            if (stock.n == 0 && mustTake(0)) {
                toast = t("The stock is empty: you must take the pile", "Il mazzo è finito: devi prendere il pozzo");
                return false;
            }
            clearSelection();
            drawFor(0);
            return true;
        }
        if (p == discard) return v[PHASE] == 0 ? pack(0, selection()) : discardSelected();
        for (int k = 0; k < RED; k++)
            if (melds[0][k] == p && p.n > 0) {
                if (v[OPEN] == 0) {
                    // Not opened yet: tapping a meld takes it back into the hand.
                    for (int c : cards(p)) hand.add(c);
                    p.n = 0;
                    clearSelection();
                    order(hand);
                    return true;
                }
                int[] cs = selection();
                return v[PHASE] == 1 && cs.length > 0 && playMeld(0, cs, p);
            }
        return false;
    }

    boolean discardSelected() {
        int[] cs = selection();
        if (cs.length != 1) {
            toast = t("Select one card to discard", "Seleziona una carta da scartare");
            return false;
        }
        if (v[OPEN] == 0 && tentative(0) > 0) {
            toast = t("You need ", "Servono ") + minimum(0) + t(" points to open", " punti per aprire");
            return false;
        }
        if (hand.n == 1 && canastas(0) < 2) {
            toast = t("You need 2 canastas to go out", "Servono 2 canaste per chiudere");
            return false;
        }
        remove(0, cs);
        discard.add(cs[0] | UP);
        endTurn(0);
        return true;
    }

    /** Natural cards of rank r in the computer's hand. */
    ArrayList<Integer> naturals(int r) { return naturals(aiHand, r); }

    static ArrayList<Integer> naturals(Pile h, int r) {
        ArrayList<Integer> out = new ArrayList<>();
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i] & 63;
            if (!wild(c) && rank(c) == r) out.add(c);
        }
        return out;
    }

    static int[] toArray(ArrayList<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    int firstWild() {
        for (int i = 0; i < aiHand.n; i++) if (wild(aiHand.c[i])) return aiHand.c[i] & 63;
        return -1;
    }

    boolean aiTakePile() {
        if (discard.n == 0 || (stock.n > 0 && slack())) return false;
        int top = discard.top() & 63;
        if (black3(top) || wild(top)) return false;
        int[] nat = toArray(naturals(rank(top)));
        boolean frozen = v[OPEN + 1] == 0 || pileFrozen();
        boolean taken = (nat.length >= 2 || (!frozen && meldOf(1, rank(top)) != null)) && pack(1, nat);
        // Wild cards can pay for the opening minimum, or for a pile big enough to be worth one.
        ArrayList<Integer> wilds = wildCards();
        boolean worthIt = level > 0 && nat.length >= (frozen ? 2 : 1) && (v[OPEN + 1] == 0 || discard.n >= PILE_WORTH_A_WILD);
        for (int k = 1; !taken && worthIt && k <= Math.min(2, wilds.size()); k++)
            taken = pack(1, concat(nat, toArray(new ArrayList<>(wilds.subList(0, k)))));
        toast = null;
        return taken;
    }

    ArrayList<Integer> wildCards() { return wildCards(aiHand); }

    static ArrayList<Integer> wildCards(Pile h) {
        ArrayList<Integer> out = new ArrayList<>();
        for (int i = 0; i < h.n; i++) if (wild(h.c[i])) out.add(h.c[i] & 63);
        return out;
    }

    boolean aiOpen() {
        ArrayList<int[]> plan = new ArrayList<>();
        int total = 0, used = 0;
        for (int r : new int[]{1, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4}) {
            int[] nat = toArray(naturals(r));
            if (nat.length < 3) continue;
            plan.add(nat);
            total += sum(nat);
            used += nat.length;
            if (total >= minimum(1)) break;
        }
        // A hard opponent spends as many wild cards as it takes to open. The others spend one.
        ArrayList<Integer> wilds = wildCards();
        int spare = level == 2 ? wilds.size() : Math.min(1, wilds.size()), next = 0;
        for (int r : new int[]{1, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4}) {
            if (total >= minimum(1) || next >= spare) break;
            int[] nat = toArray(naturals(r));
            if (nat.length != 2) continue;
            plan.add(new int[]{nat[0], nat[1], wilds.get(next++)});
            total += sum(plan.get(plan.size() - 1));
            used += 3;
        }
        if (total < minimum(1) || aiHand.n - used < 2) return false;
        for (int[] m : plan) playMeld(1, m, null);
        toast = null;
        return true;
    }

    boolean aiMeld() {
        if (slack()) return false;
        for (int r : new int[]{1, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4}) {
            int[] nat = toArray(naturals(r));
            if (nat.length >= (meldOf(1, r) != null ? 1 : 3) && playMeld(1, nat, null)) return true;
        }
        int wildCard = firstWild();
        if (wildCard >= 0)
            for (int i = 0; i < RED; i++) {
                Pile m = melds[1][i];
                if (m.n >= (level == 2 ? 4 : 5) && m.n < 7 && playMeld(1, new int[]{wildCard}, m)) return true;
            }
        toast = null;
        return false;
    }

    void aiDiscard() {
        discard.add(aiHand.removeAt(discardIndex(1)) & 63 | UP);
        endTurn(1);
    }

    int discardIndex(int pl) {
        Pile h = handOf(pl);
        int best = 0, bestCost = Integer.MIN_VALUE;
        for (int i = 0; i < h.n; i++) {
            int c = h.c[i] & 63, cost = noise();
            if (wild(c)) cost -= 1000;
            else if (black3(c)) cost += 1000;
            else {
                cost += value(c) - 6 * naturals(h, rank(c)).size();
                if (meldOf(1 - pl, rank(c)) != null && !pileFrozen()) cost -= 50;
            }
            if (cost > bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    static final int[] HIGH_FIRST = {1, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4};

    boolean canMeld(int[] cs, Pile target) {
        boolean ok = playMeld(0, cs, target);
        toast = null;
        return ok;
    }

    void pressMeld(int[] cs) {
        select(hand, cs);
        for (int i = 0; i < hand.n; i++) if ((hand.c[i] & SEL) != 0) mark(hand, i);
        toast = t("Press Meld", "Premi Cala");
    }

    /** The first meld of a plan that reaches the opening minimum, or null. */
    int[] openingMeld() {
        int need = minimum(0) - tentative(0), total = 0, used = 0, next = 0;
        int[] first = null;
        ArrayList<Integer> wilds = wildCards(hand);
        for (int pass = 0; pass < 2; pass++)
            for (int r : HIGH_FIRST) {
                ArrayList<Integer> nat = naturals(hand, r);
                if (total >= need || nat.size() < 3 - pass || (pass == 1 && (nat.size() != 2 || next >= wilds.size()))) continue;
                if (pass == 1) nat.add(wilds.get(next++));
                int[] m = toArray(nat);
                total += sum(m);
                used += m.length;
                if (first == null) first = m;
            }
        return total >= need && hand.n - used >= 2 ? first : null;
    }

    @Override void hint() {
        if (v[OVER] == 1 || v[TURN] != 0) {
            toast = waitTurn();
            return;
        }
        clearSelection();
        if (v[PHASE] == 0) {
            int[] nat = discard.n == 0 ? new int[0] : toArray(naturals(hand, rank(discard.top())));
            boolean take = discard.n > 0 && pack(0, nat);
            if (take) select(hand, nat);
            markTop(take ? discard : stock);
            toast = take ? t("Tap the pile to take it", "Tocca il pozzo per prenderlo") : t("Draw from the stock", "Pesca dal mazzo");
            return;
        }
        if (v[OPEN] == 0) {
            int[] first = openingMeld();
            if (first != null && canMeld(first, null)) {
                pressMeld(first);
                return;
            }
            for (int i = 0; i < RED; i++)
                if (melds[0][i].n > 0) {
                    markTop(melds[0][i]);
                    toast = t("Not enough to open: tap to take this meld back", "Non basta per aprire: tocca per riprendere la combinazione");
                    return;
                }
        } else {
            for (int r : HIGH_FIRST) {
                int[] nat = toArray(naturals(hand, r));
                if (nat.length >= (meldOf(0, r) != null ? 1 : 3) && canMeld(nat, null)) {
                    pressMeld(nat);
                    return;
                }
            }
            for (int w : wildCards(hand))
                for (int i = 0; i < RED; i++) {
                    Pile m = melds[0][i];
                    if (m.n < 5 || m.n >= 7 || !canMeld(new int[]{w}, m)) continue;
                    select(hand, new int[]{w});
                    markTop(m);
                    toast = t("Tap the lit meld to add this wild card", "Tocca la combinazione illuminata per aggiungere la matta");
                    return;
                }
        }
        hand.c[discardIndex(0)] |= SEL;
        markTop(discard);
        toast = t("Tap the pile to discard this card", "Tocca il pozzo per scartare questa carta");
    }

    @Override boolean aiStep() {
        if (v[OVER] == 1 || v[TURN] != 1) return false;
        if (v[PHASE] == 0) {
            if (!aiTakePile()) drawFor(1);
            return true;
        }
        if (v[OPEN + 1] == 0 ? aiOpen() : aiMeld()) return true;
        aiDiscard();
        return true;
    }

    @Override int result() {
        if (v[OVER] == 0) return 0;
        return v[TOTAL] > v[TOTAL + 1] ? 1 : v[TOTAL] < v[TOTAL + 1] ? 2 : 3;
    }

    @Override String status() {
        String score = t("You ", "Tu ") + v[TOTAL] + " - " + v[TOTAL + 1];
        if (v[TURN] != 0) return score;
        if (v[OPEN] == 0 && tentative(0) > 0) return score + "   " + t("Open: ", "Apertura: ") + tentative(0) + "/" + minimum(0);
        if (v[PHASE] == 0 && stock.n == 0) return score + "   " + t("Take pile, or tap stock to end", "Prendi il pozzo o tocca il mazzo");
        if (v[PHASE] == 0) return score + "   " + t("Draw or take pile", "Pesca o prendi il pozzo");
        return score + "   " + t("Meld or discard", "Cala o scarta");
    }
}

package com.salagiochi;

import java.util.Arrays;
import java.util.Random;

/** Desktop self-check of the rules. Run by build.ps1 with assertions on. */
final class Check {
    static int[] cards(Game g) {
        int n = 0;
        for (Game.Pile p : g.piles) n += p.n; // a colouring picture has far more squares than any game has cards
        int[] all = new int[n];
        n = 0;
        for (Game.Pile p : g.piles) for (int i = 0; i < p.n; i++) all[n++] = p.c[i] & 63;
        int[] out = Arrays.copyOf(all, n);
        Arrays.sort(out);
        return out;
    }

    static void levels() {
        Game.nextLevel = 2;
        Klondike hard = new Klondike();
        Game.nextLevel = 1;
        int stock = hard.stock.n;
        hard.tap(hard.stock, 0);
        assert stock - hard.stock.n == 3 && hard.waste.n == 3 : "hard klondike draws 3";

        Klondike normal = new Klondike();
        normal.stock.n = 0;
        normal.waste.n = 0;
        normal.waste.add(5 | Game.UP);
        assert normal.tap(normal.stock, 0) && normal.tap(normal.stock, 0) && normal.tap(normal.stock, 0) && normal.tap(normal.stock, 0) : "two redeals";
        assert normal.v[0] == 2 && normal.stock.n == 0 && !normal.tap(normal.stock, 0) : "no third redeal";

        Game.nextLevel = 2;
        FreeCell three = new FreeCell();
        Game.nextLevel = 1;
        three.tab[0].n = 0;
        three.tab[0].add(4 | Game.UP);
        assert !three.canDrop(three.tab[0], 0, three.cells[3]) && three.canDrop(three.tab[0], 0, three.cells[2]) : "hard freecell has 3 cells";

        Game.nextLevel = 2;
        Pyramid onePass = new Pyramid();
        Game.nextLevel = 1;
        onePass.stock.n = 0;
        onePass.waste.add(5 | Game.UP);
        assert !onePass.tap(onePass.stock, 0) : "hard pyramid has one pass";

        Game.nextLevel = 0;
        TriPeaks easy = new TriPeaks();
        Game.nextLevel = 1;
        easy.stock.n = 0;
        easy.waste.add(5 | Game.UP);
        assert easy.waste.n >= 2 && easy.tap(easy.stock, 0) && easy.waste.n == 1 && easy.stock.n > 0 : "easy tripeaks reuses stock once";
        easy.stock.n = 0;
        easy.waste.add(6 | Game.UP);
        assert !easy.tap(easy.stock, 0) : "only once";

        Game.nextLevel = 0;
        Klondike undo = new Klondike(); // unlimited passes, so taps never run out
        Game.nextLevel = 1;
        for (int i = 0; i < Game.UNDO_LIMIT + 50; i++) undo.userTap(undo.stock, 0);
        assert undo.history.size() == Game.UNDO_LIMIT : "undo history is capped, so saves stay small";

        assert new Klondike().dealt() == 28 : "klondike deals 28, the stock stays out";
        assert new FreeCell().dealt() == 52 : "freecell deals everything";
        assert Game.make("sudoku", 1).dealt() == 0 : "puzzles deal no cards";
    }

    static void fuzz(String id, Random r) { fuzz(id, r, 1); }

    static void fuzz(String id, Random r, int level) {
        Game g = Game.make(id, level);
        int[] start = cards(g);
        for (int step = 0; step < 4000 && g.result() == 0; step++) {
            Game.Pile p = g.piles.get(r.nextInt(g.piles.size()));
            int i = p.n == 0 ? -1 : r.nextInt(p.n);
            String before = g.save();
            int undoSize = g.history.size();
            boolean did = r.nextBoolean() || i < 0 ? g.userTap(p, i) : g.userDrop(p, i, g.piles.get(r.nextInt(g.piles.size())));
            if (!did) assert g.save().equals(before) : id + " rejected move changed state";
            boolean recorded = !g.history.isEmpty() && g.history.get(g.history.size() - 1).equals(before);
            if (did && g.undoable && recorded && r.nextInt(5) == 0) {
                assert g.history.size() == Math.min(undoSize + 1, Game.UNDO_LIMIT);
                g.undo();
                assert g.save().equals(before) : id + " undo";
            }
            if (r.nextInt(4) == 0) hintKeepsTable(id, g);
            if (r.nextInt(3) == 0) g.action();
            while (g.aiStep()) assert g.tiles || Arrays.equals(cards(g), start) : id + " cards lost in AI step";
            assert g.tiles || Arrays.equals(cards(g), start) : id + " cards lost";
        }
        String saved = g.dump();
        Game copy = Game.make(id, level);
        copy.restore(saved);
        assert copy.save().equals(g.save()) : id + " save/restore";
    }

    /** A hint may only change what is selected, must name real cards, and must say something unless the game is over. */
    static void hintKeepsTable(String id, Game g) {
        int[] before = cards(g);
        String tilesBefore = g.save().split("\\|", 2)[1];
        g.toast = null;
        g.suggest();
        assert g.toast != null || g.result() != 0 || !g.marks.isEmpty() : id + " hint says nothing";
        assert g.tiles ? g.save().split("\\|", 2)[1].equals(tilesBefore) : Arrays.equals(cards(g), before) : id + " hint moved something";
        assert !g.advising;
        for (int[] m : g.marks) assert m[0] >= 0 && m[0] < g.piles.size() && m[1] >= 0 && m[1] < Math.max(1, g.piles.get(m[0]).n) : id + " hint names no card";
        g.toast = null;
    }

    /** Plays only what the hints say. Every hint must be a move the game accepts. */
    static Game followHints(String id, int level, int steps) {
        Game g = Game.make(id, level);
        for (int step = 0; step < steps && g.result() == 0; step++) {
            while (g.aiStep() && g.result() == 0);
            if (g.result() != 0) break;
            g.toast = null;
            g.notice = null;
            g.suggest();
            if (g.marks.isEmpty()) {
                assert g.undoable : id + " hint gave up on a game that has no undo: " + g.toast;
                break;
            }
            int[] first = g.marks.get(0), last = g.marks.get(g.marks.size() - 1);
            Game.Pile from = g.piles.get(first[0]), to = g.piles.get(last[0]);
            boolean did;
            if (from != to && g.canGrab(from, first[1]) && g.canDrop(from, first[1], to)) did = g.userDrop(from, first[1], to);
            else if (to.c == handOf(g)) did = g.action();
            else did = g.userTap(to, last[1]);
            assert did : id + " level " + level + " refused its own hint, step " + step + ": " + g.toast + " " + g.status();
        }
        return g;
    }

    /** The Sort button: by value, the hand runs from aces to kings with jokers last, and hints still play. */
    static void sorting() {
        for (String id : Game.IDS) {
            if (!Game.make(id).sorts) continue;
            Game.byValue = true;
            Game g = Game.make(id);
            for (int k = 0; k < 5; k++) followHints(id, 1, 3000);
            if (g instanceof Hearts) {
                Game.Pile mine = ((Hearts) g).h[0];
                for (int i = 1; i < mine.n; i++) assert Hearts.key(mine.c[i - 1], true) < Hearts.key(mine.c[i], true) : "hearts hand not by value";
                playOut(id);
            }
            if (g instanceof Canasta) {
                Game.Pile mine = ((Canasta) g).hand;
                for (int i = 1; i < mine.n; i++) assert Canasta.key(mine.c[i - 1]) <= Canasta.key(mine.c[i]) : "canasta hand not by value";
                Game.byValue = false;
                g.tidy();
                for (int i = 1; i < mine.n; i++) assert Canasta.suitKey(mine.c[i - 1]) <= Canasta.suitKey(mine.c[i]) : "canasta hand not by suit";
            }
            if (!(g instanceof Scala || g instanceof Burraco)) {
                Game.byValue = false;
                continue;
            }
            int[] hand = handOf(g);
            int n = g instanceof Scala ? ((Scala) g).hand.n : ((Burraco) g).hand.n;
            for (int i = 1; i < n; i++) assert Game.sortKey(hand[i - 1], true) <= Game.sortKey(hand[i], true) : id + " hand not by value";
            Game.byValue = false;
            g.tidy();
            for (int i = 1; i < n; i++) assert (hand[i - 1] & 63) <= (hand[i] & 63) : id + " hand not by suit";
        }
        Game.Pile p = new Game.Pile(0, 0, 0, 0);
        for (int c : new int[]{52, 14, 1, 13, 0}) p.add(c | Game.UP);
        Game.sort(p, true);
        assert (p.c[0] & 63) == 0 && (p.c[1] & 63) == 13 && (p.c[2] & 63) == 1 && (p.c[3] & 63) == 14 && (p.c[4] & 63) == 52 : "aces, then twos, joker last";
    }

    static int[] handOf(Game g) {
        if (g instanceof Machiavelli) return ((Machiavelli) g).hand.c;
        if (g instanceof Pinnacola) return ((Pinnacola) g).hand.c;
        return g instanceof Burraco ? ((Burraco) g).hand.c : g instanceof Canasta ? ((Canasta) g).hand.c : g instanceof Scala ? ((Scala) g).hand.c : null;
    }

    static void hints() {
        for (String id : Game.IDS)
            for (int level = 0; level < 3; level++)
                for (int k = 0; k < 15; k++) followHints(id, level, 3000);
        for (int level = 0; level < 3; level++)
            for (int k = 0; k < 40; k++) {
                assert followHints("sudoku", level, 200).result() == 1 : "hints solve a sudoku";
                assert followHints("minesweeper", level, 400).result() == 1 : "hints never hit a mine";
            }
        Canasta c = new Canasta();
        for (Game.Pile p : c.melds[0]) p.n = 0;
        c.hand.n = 0;
        for (int card : new int[]{4, 17, 13 + 1, 30, 3 * 13 + 2, 8, 9}) c.hand.add(card | Game.UP);
        c.v[Canasta.OPEN] = 1;
        c.v[Canasta.PHASE] = 1;
        c.v[Canasta.TURN] = 0;
        Game.select(c.hand, new int[]{4, 17, 13 + 1});
        assert c.action() : "two fives and a two meld";
        assert Game.rank(c.melds[0][0].top()) == 2 : "melds keep wild cards on top, where the fan shows them";
    }

    /** Human plays the first accepted card until the game ends. */
    static Game playOut(String id) {
        Game g = Game.make(id);
        for (int guard = 0; guard < 200000 && g.result() == 0; guard++) {
            while (g.aiStep()) if (g.result() != 0) return g;
            Game.Pile hand = id.equals("hearts") ? ((Hearts) g).h[0] : ((Briscola) g).hand;
            boolean did = false;
            if (g instanceof Hearts && g.v[Hearts.PHASE] == 0) {
                g.userTap(hand, 0);
                g.userTap(hand, 1);
                did = g.userTap(hand, 2);
            }
            for (int i = 0; i < hand.n && !did; i++) did = g.userTap(hand, i);
            assert did || g.result() != 0 : id + " stuck";
        }
        return g;
    }

    /** Sets the hand and selects the given card ids. */
    static void hand(Scala s, int[] all, int... pick) {
        s.hand.n = 0;
        for (int c : all) s.hand.add(c | Game.UP);
        Scala.sort(s.hand);
        select(s, pick);
    }

    static void select(Scala s, int... pick) {
        s.v[Scala.MASK] = 0;
        for (int id : pick)
            for (int i = 0; i < s.hand.n; i++)
                if ((s.hand.c[i] & 63) == id && (s.v[Scala.MASK] >> i & 1) == 0) {
                    s.v[Scala.MASK] |= 1 << i;
                    break;
                }
    }

    static void scala() {
        final int J = 52; // joker
        final int AS = 0, S2 = 1, S3 = 2, S5 = 4, S6 = 5, S7 = 6, S8 = 7, TS = 9, JS = 10, QS = 11, KS = 12, TH = 22, TC = 35, TD = 48;
        assert Arrays.equals(Scala.arrange(new int[]{S3, AS, S2}), new int[]{AS, S2, S3});
        assert Arrays.equals(Scala.arrange(new int[]{AS, KS, QS}), new int[]{QS, KS, AS}) : "ace high";
        assert Scala.arrange(new int[]{KS, AS, S2}) == null : "no wraparound";
        assert Scala.arrange(new int[]{TS, TS, TH}) == null : "set needs different suits";
        assert Arrays.equals(Scala.arrange(new int[]{S7, S5, J}), new int[]{S5, J, S7}) : "joker fills gap";
        assert Scala.arrange(new int[]{S5, J, J}) == null : "one joker only";
        assert Scala.arrange(new int[]{S5, S8, J}) == null : "joker fills one gap";
        assert Scala.arrange(new int[]{TS, TH, TC, TD, J}) == null : "set max 4";
        assert Scala.points(Scala.arrange(new int[]{AS, S2, S3})) == 6 : "ace low is 1";
        assert Scala.points(Scala.arrange(new int[]{QS, KS, AS})) == 31 : "ace high is 11";
        assert Scala.points(Scala.arrange(new int[]{TS, TH, J})) == 30;
        assert Scala.points(Scala.arrange(new int[]{JS, QS, J})) == 30 : "joker as king";

        Scala s = new Scala();
        s.v[Scala.TURN] = 0;
        s.v[Scala.PHASE] = 1;
        int[] cards = {JS, QS, KS, TS, TH, TC, S5, S7, S2, S6, J};
        hand(s, cards, JS, QS, KS);
        assert s.action() && s.v[Scala.OPEN] == 0 && s.tentative() == 30 : "30 points is tentative";
        select(s, S2);
        assert !s.tap(s.discard, 0) : "cannot discard below 40";
        assert s.toast != null;
        Game.Pile first = s.myMelds[0];
        assert s.tap(first, 0) && first.n == 0 && s.hand.n == cards.length : "tentative meld returns";
        select(s, JS, QS, KS);
        s.action();
        select(s, TS, TH, TC);
        assert s.action() && s.v[Scala.OPEN] == 1 && s.tentative() == 60 : "opens at 60";
        select(s, S5, J, S7);
        assert s.action() : "joker meld";
        Game.Pile jokerRun = s.myMelds[2];
        select(s, S6);
        assert s.tap(jokerRun, 0) && Scala.count(s.hand, J) == 1 && jokerRun.c[1] % 64 == S6 : "real card frees joker";
        select(s, S2);
        assert !s.tap(jokerRun, 0) : "2 does not fit";
        s.hand.n = 0;
        s.hand.add(S2 | Game.UP);
        s.aiHand.n = 0;
        s.aiHand.add(KS);
        s.aiHand.add(J);
        select(s, S2);
        int before = s.v[Scala.TOTAL + 1];
        assert s.tap(s.discard, 0) : "closing discard";
        assert s.v[Scala.TOTAL + 1] == before + 100 && s.hand.n == 13 : "unopened loser pays 100, then new round";
        assert s.notice != null;

        Scala taker = new Scala();
        taker.aiHand.n = 0;
        for (int x : new int[]{QS, KS, S5, 13 + 4, 26 + 4, TH, S2}) taker.aiHand.add(x);
        assert taker.opensWith(JS | Game.UP) : "the discard completes a 45 point opening";
        assert !taker.opensWith(S7 | Game.UP) : "this discard does not open";

        Scala c = new Scala();
        c.v[Scala.TURN] = 0;
        c.v[Scala.OPEN] = 1;
        c.v[Scala.PHASE] = 0;
        c.discard.n = 0;
        c.discard.add(TS | Game.UP);
        hand(c, new int[]{S2, S3}, new int[0]);
        assert c.tap(c.discard, 0);
        select(c, TS);
        assert !c.tap(c.discard, 0) : "cannot discard card just taken";

        int finished = 0;
        for (int n = 0; n < 50; n++) {
            Scala t = new Scala();
            int[] start = cards(t);
            assert start.length == 108;
            for (int guard = 0; guard < 20000 && t.result() == 0; guard++) {
                while (t.aiStep() && t.result() == 0) assert Arrays.equals(cards(t), start) : "scala AI lost cards";
                if (t.result() != 0) break;
                t.userTap(t.stock, 0);
                t.userTap(t.hand, 0);
                t.userTap(t.discard, 0);
            }
            // A computer left with one card and only full sets on the table cannot close alone.
            // That only lasts because this test player never opens. Any other stuck state fails here.
            if (t.result() == 0) {
                assert t.aiHand.n == 1 && t.v[Scala.OPEN + 1] == 1 : "scala stuck: ai hand " + t.aiHand.n + " open " + t.v[Scala.OPEN + 1];
                continue;
            }
            finished++;
            assert t.result() == 2 && t.v[Scala.TOTAL] >= 101 : "computer beats a player who never opens";
        }
        assert finished >= 25 : "computer closes rounds, finished " + finished;
    }

    static void hand(Canasta c, int[] all, int... pick) {
        c.hand.n = 0;
        for (int x : all) c.hand.add(x | Game.UP);
        Canasta.sort(c.hand);
        select(c, pick);
    }

    static void select(Canasta c, int... pick) {
        c.clearSelection();
        for (int id : pick)
            for (int i = 0; i < c.hand.n; i++)
                if ((c.hand.c[i] & 63) == id && (c.hand.c[i] & Game.SEL) == 0) {
                    c.hand.c[i] |= Game.SEL;
                    break;
                }
    }

    static Canasta playing(int phase) {
        Canasta c = new Canasta();
        c.v[Canasta.TURN] = 0;
        c.v[Canasta.PHASE] = phase;
        c.discard.n = 0;
        return c;
    }

    static void canasta() {
        final int JOKER = 52, TWO = 1, BLACK3 = 2, RED3 = 15, AS = 0, AH = 13, AC = 26, KS = 12, KH = 25, KC = 38, KD = 51, QS = 11, QH = 24, FIVE = 4, SIX = 5;
        assert Canasta.legal(new int[]{KS, KH, KC}, false);
        assert Canasta.legal(new int[]{KS, KH, TWO}, false) : "two naturals and a wild";
        assert !Canasta.legal(new int[]{KS, TWO, JOKER}, false) : "needs two naturals";
        assert !Canasta.legal(new int[]{KS, KH, TWO, TWO, JOKER, JOKER}, false) : "max three wild";
        assert !Canasta.legal(new int[]{BLACK3, BLACK3, BLACK3}, false) : "black threes only when going out";
        assert Canasta.legal(new int[]{BLACK3, BLACK3, BLACK3}, true);
        assert !Canasta.legal(new int[]{KS, QS, QH}, false) : "one rank only";
        assert Canasta.value(JOKER) == 50 && Canasta.value(TWO) == 20 && Canasta.value(AS) == 20 && Canasta.value(KS) == 10 && Canasta.value(FIVE) == 5;

        Canasta o = playing(1);
        hand(o, new int[]{KS, KH, KC, QS, QH, FIVE, SIX}, KS, KH, KC);
        assert o.action() && o.v[Canasta.OPEN] == 0 && o.tentative(0) == 30 : "30 is below the 50 minimum";
        select(o, FIVE);
        assert !o.tap(o.discard, 0) : "cannot discard below minimum";
        Game.Pile first = o.meldOf(0, 13);
        assert o.tap(first, 0) && first.n == 0 && o.hand.n == 7 : "tentative meld returns";

        Canasta frozen = playing(0);
        frozen.discard.add(KD | Game.UP);
        hand(frozen, new int[]{KS, TWO, AS, AH, AC, FIVE}, KS, TWO);
        assert !frozen.tap(frozen.discard, 0) : "unopened pile needs two naturals";
        Canasta open = playing(0);
        open.v[Canasta.OPEN] = 1;
        open.discard.add(JOKER | Game.UP);
        open.discard.add(QS | Game.UP);
        open.discard.add(KD | Game.UP);
        hand(open, new int[]{KS, TWO, FIVE, SIX}, KS, TWO);
        assert !open.tap(open.discard, 0) : "wild in pile freezes it";
        open.discard.c[0] = FIVE | Game.UP;
        assert open.tap(open.discard, 0) && open.discard.n == 0 && open.meldOf(0, 13).n == 3 : "takes pile";
        assert open.hand.n == 4 && open.v[Canasta.PHASE] == 1 : "rest of pile joins hand";

        Canasta opener = playing(0);
        opener.discard.add(AH | Game.UP);
        hand(opener, new int[]{AS, AC, FIVE, SIX}, AS, AC);
        assert opener.tap(opener.discard, 0) && opener.v[Canasta.OPEN] == 1 : "three aces is 60, enough to open";

        Canasta black = playing(0);
        black.v[Canasta.OPEN] = 1;
        black.discard.add(BLACK3 | Game.UP);
        hand(black, new int[]{KS, KH}, KS, KH);
        assert !black.tap(black.discard, 0) : "black three blocks";

        Canasta out = playing(1);
        out.v[Canasta.OPEN] = 1;
        hand(out, new int[]{KS, KH, KC, FIVE}, KS, KH, KC);
        assert !out.action() && out.hand.n == 4 : "without 2 canastas must keep 2 cards";

        Canasta scoring = playing(1);
        scoring.v[Canasta.OPEN] = 1;
        scoring.melds[0][Canasta.RED].n = 0;
        scoring.melds[1][Canasta.RED].n = 0;
        scoring.aiHand.n = 0;
        for (int i = 0; i < 7; i++) scoring.melds[0][0].add(KS | Game.UP);
        for (int i = 0; i < 6; i++) scoring.melds[0][1].add(QS | Game.UP);
        scoring.melds[0][1].add(TWO | Game.UP);
        hand(scoring, new int[]{FIVE}, FIVE);
        assert scoring.tap(scoring.discard, 0) && scoring.notice != null : "goes out with 2 canastas";
        assert scoring.v[Canasta.TOTAL] == 70 + 500 + 80 + 300 + 100 : "clean 500, mixed 300, out 100, got " + scoring.v[Canasta.TOTAL];

        Canasta last = playing(0);
        last.v[Canasta.OPEN] = 1;
        last.discard.add(KD | Game.UP);
        hand(last, new int[]{KS, KH}, KS, KH);
        assert !last.tap(last.discard, 0) && last.hand.n == 2 && last.discard.n == 1 : "pile cannot empty the hand without 2 canastas";
        for (int i = 0; i < 7; i++) last.melds[0][0].add(QS | Game.UP);
        for (int i = 0; i < 7; i++) last.melds[0][1].add(FIVE | Game.UP);
        select(last, KS, KH);
        assert last.tap(last.discard, 0) && last.notice != null : "taking the pile with the last cards goes out";

        Canasta red = playing(0);
        red.melds[0][Canasta.RED].n = 0;
        red.hand.n = 0;
        red.stock.add(FIVE);
        red.stock.add(SIX);
        red.stock.add(RED3);
        red.drawFor(0);
        assert red.melds[0][Canasta.RED].n == 1 && red.hand.n == 2 : "red three is replaced";

        Canasta empty = playing(0);
        empty.stock.n = 0;
        empty.drawFor(0);
        assert empty.notice != null : "empty stock ends the round";

        Canasta paid = playing(0);
        paid.v[Canasta.TURN] = 1;
        paid.discard.add(KD | Game.UP);
        paid.aiHand.n = 0;
        for (int x : new int[]{KS, KH, JOKER, FIVE, SIX}) paid.aiHand.add(x);
        assert paid.aiTakePile() && paid.v[Canasta.OPEN + 1] == 1 && paid.meldOf(1, 13).n == 4 : "a wild card pays for the opening";

        Canasta forced = playing(0);
        forced.stock.n = 0;
        forced.v[Canasta.OPEN] = 1;
        forced.melds[0][0].add(KS | Game.UP);
        forced.melds[0][0].add(KH | Game.UP);
        forced.melds[0][0].add(KC | Game.UP);
        forced.discard.add(FIVE | Game.UP);
        forced.discard.add(KD | Game.UP);
        hand(forced, new int[]{SIX, QS});
        assert !forced.tap(forced.stock, 0) && forced.toast != null && forced.notice == null : "must take a pile that fits a meld";
        assert forced.tap(forced.discard, 0) && forced.melds[0][0].n == 4 && forced.hand.n == 3 : "takes it and play goes on";

        Canasta quiet = playing(0);
        quiet.stock.n = 0;
        quiet.discard.add(FIVE | Game.UP);
        hand(quiet, new int[]{SIX, QS});
        assert quiet.tap(quiet.stock, 0) && quiet.notice != null : "nothing to take, so tapping the stock ends the round";

        Canasta hidden = playing(0);
        hidden.melds[0][Canasta.RED].n = 0;
        hidden.melds[1][Canasta.RED].n = 0;
        hidden.aiHand.n = 0;
        hidden.stock.n = 0;
        hidden.stock.add(FIVE);
        hidden.stock.add(FIVE);
        hidden.hand.n = 0;
        hidden.drawFor(0);
        assert hidden.v[Canasta.CONCEALED] == 1 : "no melds before this turn";
        hidden.hand.n = 0;
        for (int i = 0; i < 7; i++) hidden.melds[0][0].add(KS | Game.UP);
        for (int i = 0; i < 7; i++) hidden.melds[0][1].add(QS | Game.UP);
        assert hidden.score(0, true) == 70 + 500 + 70 + 500 + 200 : "concealed going out scores 200";
        hidden.v[Canasta.CONCEALED] = 0;
        assert hidden.score(0, true) == 70 + 500 + 70 + 500 + 100 : "ordinary going out scores 100";

        int finished = 0;
        for (int n = 0; n < 30; n++) {
            Canasta t = new Canasta();
            int[] start = cards(t);
            assert start.length == 108;
            for (int guard = 0; guard < 50000 && t.result() == 0; guard++) {
                while (t.aiStep() && t.result() == 0) assert Arrays.equals(cards(t), start) : "canasta AI lost cards";
                if (t.result() != 0) break;
                t.userTap(t.stock, 0);
                t.userTap(t.hand, 0);
                t.userTap(t.discard, 0);
            }
            if (t.result() == 2) finished++;
        }
        assert finished >= 25 : "computer wins against a player who never melds, won " + finished;
    }

    static void hand(Burraco b, int[] all, int... pick) {
        b.hand.n = 0;
        for (int x : all) b.hand.add(x | Game.UP);
        Burraco.sort(b.hand);
        b.clearSelection();
        for (int id : pick)
            for (int i = 0; i < b.hand.n; i++)
                if ((b.hand.c[i] & 63) == id && (b.hand.c[i] & Game.SEL) == 0) {
                    b.hand.c[i] |= Game.SEL;
                    break;
                }
    }

    static Burraco burracoPlaying() {
        Burraco b = new Burraco(2);
        b.v[Burraco.TURN] = 0;
        b.v[Burraco.PHASE] = 1;
        return b;
    }

    static void burraco() {
        final int JOKER = 52, AS = 0, S2 = 1, S3 = 2, S4 = 3, S5 = 4, S6 = 5, S7 = 6, S8 = 7, S9 = 8, KS = 12, KH = 25, H2 = 14, H9 = 21, D2 = 40;
        assert Burraco.arrange(new int[]{S5, S3, S4}) != null : "run";
        assert Burraco.arrange(new int[]{KS, KS, KH}) != null : "set may repeat a suit";
        assert Arrays.equals(Burraco.arrange(new int[]{S3, S2, AS}), new int[]{AS, S2, S3}) : "two in natural place";
        assert Arrays.equals(Burraco.arrange(new int[]{S7, S5, H2}), new int[]{S5, H2, S7}) : "two as wild";
        assert Arrays.equals(Burraco.arrange(new int[]{S4, S5, JOKER}), new int[]{S4, S5, JOKER});
        assert Burraco.arrange(new int[]{S5, S6, JOKER, H2}) == null : "one wild only";
        assert Burraco.arrange(new int[]{S5, S5, JOKER, H2}) == null : "set one wild only";
        assert Burraco.arrange(new int[]{H2, D2, KS}) == null : "not enough naturals";
        assert Burraco.arrange(new int[]{S3, S4, S5, H9}) == null : "one suit";
        assert Burraco.arrange(new int[]{S2, H2, S3, S4}) != null : "natural two plus wild two";

        int[] natural = {AS, S2, S3, S4, S5, S6, S7};
        assert Burraco.clean(Burraco.arrange(natural)) : "natural two stays clean";
        assert !Burraco.clean(Burraco.arrange(new int[]{S3, S4, S5, S6, S7, S8, JOKER})) : "joker is dirty";
        assert !Burraco.clean(Burraco.arrange(new int[]{S3, S4, S5, H2, S7, S8, S9})) : "wild two is dirty";
        assert Burraco.clean(Burraco.arrange(new int[]{KS, KS, KH, KH, KS, KH, KS})) : "clean set";
        assert !Burraco.clean(Burraco.arrange(new int[]{AS, AS, AS, H2})) : "two in a set is wild";
        assert Burraco.bonus(Burraco.arrange(natural)) == 200 : "clean burraco";
        assert Burraco.bonus(Burraco.arrange(new int[]{S3, S4, S5, S6, S7, S8, S9, JOKER})) == 150 : "seven natural cards and a wild at the end";
        assert Burraco.bonus(Burraco.arrange(new int[]{S3, S4, S5, S6, S7, S8, JOKER})) == 100 : "only six natural cards";
        assert Burraco.bonus(Burraco.arrange(new int[]{KS, KH, KS, KH, KS, KH, KS, JOKER})) == 150 : "semi-clean set";
        assert Burraco.value(JOKER) == 30 && Burraco.value(H2) == 20 && Burraco.value(AS) == 15 && Burraco.value(KS) == 10 && Burraco.value(S5) == 5;

        Burraco p = burracoPlaying();
        hand(p, new int[]{S3, S4, S5}, S3, S4, S5);
        assert p.action() && p.v[Burraco.POZ] == 1 && p.hand.n == 11 && p.poz[0].n == 0 : "empty hand takes pozzetto";
        assert p.v[Burraco.TURN] == 0 && p.v[Burraco.PHASE] == 1 : "keeps playing after meld";

        Burraco d = burracoPlaying();
        hand(d, new int[]{S3}, S3);
        assert d.tap(d.discard, 0) && d.v[Burraco.POZ] == 1 && d.hand.n == 11 && d.v[Burraco.TURN] == 1 : "discard into pozzetto ends turn";

        Burraco no = burracoPlaying();
        no.v[Burraco.POZ] = 1;
        hand(no, new int[]{S3, S4, S5, S7}, S3, S4, S5);
        assert !no.action() && no.hand.n == 4 && no.toast != null : "no closing without burraco";
        Burraco one = burracoPlaying();
        one.v[Burraco.POZ] = 1;
        hand(one, new int[]{S3}, S3);
        assert !one.tap(one.discard, 0) : "cannot discard last card without burraco";

        Burraco close = burracoPlaying();
        close.v[Burraco.POZ] = 1;
        close.v[Burraco.POZ + 1] = 1;
        for (Game.Pile hd : new Game.Pile[]{close.hands[1]}) hd.n = 0;
        for (int c : natural) close.melds[0][0].add(c | Game.UP);
        hand(close, new int[]{S9}, S9);
        assert close.tap(close.discard, 0) && close.notice != null : "closes with burraco";
        int cardPoints = 15 + 20 + 5 * 5;
        assert close.v[Burraco.TOTAL] == cardPoints + 200 + 100 : "clean 200, close 100, got " + close.v[Burraco.TOTAL];

        Burraco miss = burracoPlaying();
        miss.hands[1].n = 0;
        miss.hand.n = 0;
        miss.endRound(-1);
        assert miss.v[Burraco.TOTAL] == -100 && miss.v[Burraco.TOTAL + 1] == -100 : "untaken pozzetto costs 100";

        Burraco dry = burracoPlaying();
        dry.v[Burraco.TURN] = 1;
        dry.v[Burraco.PHASE] = 0;
        dry.stock.n = 0;
        assert dry.aiStep() && dry.notice != null : "computer ends the round when the stock is empty";

        Burraco big = burracoPlaying();
        big.hands[1].n = 0;
        big.hands[1].add(S3);
        big.discard.n = 0;
        for (int i = 0; i < 12; i++) big.discard.add(KS | Game.UP);
        big.level = 1;
        assert !big.aiWantsPile(1) : "normal ignores a pile it cannot use";
        big.level = 2;
        assert big.aiWantsPile(1) : "hard takes a big pile";

        Burraco six = burracoPlaying();
        for (int id = S3; id <= S8; id++) six.melds[1][0].add(id | Game.UP);
        six.hands[1].n = 0;
        six.hands[1].add(JOKER);
        six.hands[1].add(KH);
        six.hands[1].add(H9);
        six.level = 1;
        assert !six.aiPlay(1) && six.melds[1][0].n == 6 : "normal keeps its wild card";
        six.level = 2;
        assert six.aiPlay(1) && six.melds[1][0].n == 7 : "hard finishes the burraco with a wild card";

        Burraco wilds = burracoPlaying();
        for (int id = S3; id <= S5; id++) wilds.melds[1][0].add(id | Game.UP);
        wilds.hands[1].n = 0;
        wilds.hands[1].add(JOKER);
        wilds.hands[1].add(H2);
        wilds.discard.n = 0;
        wilds.discard.add(D2 | Game.UP);
        assert !wilds.aiWantsPile(1) : "a lone wild is not passed back and forth";

        for (int seats : new int[]{2, 4}) {
            int finished = 0;
            for (int n = 0; n < 30; n++) {
                Burraco t = new Burraco(seats);
                int[] start = cards(t);
                assert start.length == 108 && t.hand.n == 11 : "deal";
                for (int guard = 0; guard < 50000 && t.result() == 0; guard++) {
                    while (t.aiStep() && t.result() == 0) assert Arrays.equals(cards(t), start) : "burraco AI lost cards";
                    if (t.result() != 0) break;
                    t.userTap(t.stock, 0);
                    t.userTap(t.hand, 0);
                    t.userTap(t.discard, 0);
                }
                if (t.result() != 0) finished++;
            }
            assert finished >= 25 : "games finish with " + seats + " seats, finished " + finished;
        }
    }

    static void castle() {
        Castle c = new Castle();
        assert cards(c).length == 52;
        for (int s = 0; s < 4; s++) assert c.found[s].n == 1 && Game.rank(c.found[s].top()) == 1 : "aces start on the foundations";
        for (Game.Pile t : c.tab) assert t.n == 6 : "six cards per column";
        final int S2 = 1, S6 = 5, S7 = 6, H5 = 13 + 4;
        c.tab[0].n = 0;
        c.tab[0].add(H5 | Game.UP);
        c.tab[1].n = 0;
        c.tab[1].add(S6 | Game.UP);
        c.tab[2].n = 0;
        c.tab[2].add(S7 | Game.UP);
        c.tab[3].n = 0;
        assert c.canDrop(c.tab[0], 0, c.tab[1]) : "builds down in any suit";
        assert !c.canDrop(c.tab[2], 0, c.tab[1]) : "not upward";
        assert c.canDrop(c.tab[2], 0, c.tab[3]) : "any card to an empty column";
        c.tab[1].add(S2 | Game.UP);
        assert !c.canGrab(c.tab[1], 0) && c.canGrab(c.tab[1], 1) : "only the end card moves";
        assert c.canDrop(c.tab[1], 1, c.found[0]) && !c.canDrop(c.tab[1], 1, c.found[1]) : "foundation by suit";
        assert !c.canGrab(c.found[0], 0) : "foundations stay";
        assert c.canDrop(c.tab[1], 1, c.cells[0]) && !c.canDrop(c.tab[1], 1, c.cells[1]) : "normal has one free cell";
        for (int level = 0; level <= 2; level += 2) {
            Game.nextLevel = level;
            Castle l = new Castle();
            Game.nextLevel = 1;
            assert l.canDrop(l.tab[0], 5, l.cells[0]) == (level == 0) && l.canDrop(l.tab[0], 5, l.cells[2]) == (level == 0) : "cells by level";
        }
        for (int s = 0; s < 4; s++) for (int r = 1; r < 13; r++) c.found[s].add(s * 13 + r | Game.UP);
        assert c.result() == 1 : "all foundations full wins";
    }

    static void sudoku() {
        int[] minimum = {40, 32, 26};
        for (int level = 0; level < 3; level++)
            for (int n = 0; n < 20; n++) {
                Sudoku s = (Sudoku) Game.make("sudoku", level);
                int[] puzzle = new int[81];
                int clues = 0;
                for (int i = 0; i < 81; i++) {
                    puzzle[i] = s.digit(i);
                    if (puzzle[i] != 0) clues++;
                }
                // Digits leave in pairs, so the count can land one under the target.
                assert clues >= minimum[level] - 1 && clues <= minimum[level] + 12 : "clues " + clues + " at level " + level;
                assert Sudoku.solve(puzzle.clone(), 2, false) == 1 : "one solution";
                int[] answer = puzzle.clone();
                assert Sudoku.solve(answer, 1, true) == 1;
                for (int i = 0; i < 81; i++) {
                    if (puzzle[i] != 0) continue;
                    assert !s.won();
                    assert s.userTap(s.cell[i], 0) && s.userTap(s.key[answer[i] - 1], 0) : "enters a digit";
                    assert s.digit(i) == answer[i] && !s.conflict(i);
                }
                assert s.result() == 1 : "full correct grid wins";
            }

        Sudoku s = new Sudoku();
        int given = -1, empty = -1;
        for (int i = 80; i >= 0; i--) {
            if (s.digit(i) != 0) given = i;
            else empty = i;
        }
        assert !s.userTap(s.key[0], 0) && s.toast != null : "needs a square first";
        int moves = s.history.size();
        assert s.userTap(s.cell[given], 0) && s.history.size() == moves : "choosing a square is not a move";
        assert !s.userTap(s.key[s.digit(given) % 9], 0) : "given digits stay";
        s.userTap(s.cell[empty], 0);
        int d = 1;
        for (int k = 0; k < 81; k++) if (k / 9 == empty / 9 && k != empty && s.digit(k) != 0) d = s.digit(k);
        assert s.userTap(s.key[d - 1], 0) && s.digit(empty) == d && s.conflict(empty) : "repeated digit in a row is marked";
        assert !s.won();
        s.undo();
        assert s.digit(empty) == 0 : "undo removes the digit";
        s.userTap(s.key[d - 1], 0);
        assert s.userTap(s.key[9], 0) && s.digit(empty) == 0 : "X erases";

        assert s.action() && s.userTap(s.key[2], 0) && s.userTap(s.key[8], 0) : "writes notes";
        assert s.digit(empty) == 0 && s.tileNotes(s.cell[empty]) == (1 << 2 | 1 << 8) : "notes are not digits";
        assert s.userTap(s.key[2], 0) && s.tileNotes(s.cell[empty]) == 1 << 8 : "a second tap removes a note";
        assert s.tileNotes(s.key[2]) == 0 && !s.conflict(empty);
        assert s.userTap(s.key[9], 0) && s.tileNotes(s.cell[empty]) == 0 : "X clears notes";
        assert !s.userTap(s.key[9], 0) : "nothing left to clear";
        s.userTap(s.key[4], 0);
        s.action();
        assert s.userTap(s.key[0], 0) && s.digit(empty) == 1 && s.tileNotes(s.cell[empty]) == 0 : "a digit replaces notes";
        s.action();
        assert !s.userTap(s.key[1], 0) : "no notes on a filled square";
        s.userTap(s.cell[given], 0);
        assert !s.userTap(s.key[1], 0) : "no notes on given digits";
    }

    static void minesweeper() {
        int[][] sizes = {{9, 9, 10}, {9, 13, 18}, {10, 15, 30}};
        for (int level = 0; level < 3; level++)
            for (int n = 0; n < 50; n++) {
                Minesweeper m = (Minesweeper) Game.make("minesweeper", level);
                assert m.across == sizes[level][0] && m.down == sizes[level][1] && m.mines == sizes[level][2];
                int first = Game.rnd.nextInt(m.cell.length);
                assert m.userTap(m.cell[first], 0) && m.result() == 0 : "first tap is safe";
                assert m.cell[first].c[0] / Minesweeper.COUNT == 0 : "first tap opens an area";
                int mines = 0;
                for (int i = 0; i < m.cell.length; i++) {
                    int c = m.cell[i].c[0], near = 0;
                    if ((c & Minesweeper.MINE) != 0) mines++;
                    for (int k : m.around(i)) if ((m.cell[k].c[0] & Minesweeper.MINE) != 0) near++;
                    assert c / Minesweeper.COUNT == near : "neighbour count";
                }
                assert mines == m.mines;
                if (n % 2 == 0) {
                    for (Game.Pile c : m.cell) if ((c.c[0] & (Minesweeper.MINE | Minesweeper.OPEN)) == 0) assert m.userTap(c, 0) && m.result() != 2;
                    assert m.result() == 1 : "all safe squares open wins";
                } else {
                    for (Game.Pile c : m.cell) if ((c.c[0] & Minesweeper.MINE) != 0) {
                        assert m.userTap(c, 0) && m.result() == 2 : "mine loses";
                        break;
                    }
                    assert !m.userTap(m.cell[first], 0) : "no moves after the end";
                }
            }

        Minesweeper f = new Minesweeper();
        assert f.action() && f.userTap(f.cell[0], 0) && (f.cell[0].c[0] & Minesweeper.FLAG) != 0 && f.v[Minesweeper.STARTED] == 0 : "flag mode lays no mines";
        assert f.action() && !f.userTap(f.cell[0], 0) : "a flagged square does not open";

        for (int wrong = 0; wrong < 2; wrong++) {
            Minesweeper m = new Minesweeper();
            m.userTap(m.cell[40], 0);
            int number = -1;
            for (int i = 0; i < m.cell.length && number < 0; i++) {
                int c = m.cell[i].c[0], shut = 0, near = 0;
                for (int k : m.around(i)) {
                    if ((m.cell[k].c[0] & (Minesweeper.OPEN | Minesweeper.MINE)) == 0) shut++;
                    if ((m.cell[k].c[0] & Minesweeper.MINE) != 0) near++;
                }
                if ((c & Minesweeper.OPEN) != 0 && near == 1 && shut > 0) number = i;
            }
            assert number >= 0 : "board has a number to chord";
            assert !m.userTap(m.cell[number], 0) : "no flags yet, so nothing opens";
            int mine = -1, safe = -1;
            for (int k : m.around(number)) {
                int c = m.cell[k].c[0];
                if ((c & Minesweeper.MINE) != 0) mine = k;
                else if ((c & Minesweeper.OPEN) == 0) safe = k;
            }
            m.action();
            m.userTap(m.cell[wrong == 0 ? mine : safe], 0);
            m.action();
            assert m.userTap(m.cell[number], 0) : "flags placed, so neighbours open";
            if (wrong == 0) assert m.result() != 2 && (m.cell[safe].c[0] & Minesweeper.OPEN) != 0 : "right flag opens safe squares";
            else assert m.result() == 2 : "wrong flag loses";
        }
    }

    /** A board with no lines: rows repeat four kinds, columns alternate two. */
    static Fila filaBoard() {
        Fila f = new Fila();
        for (int i = 0; i < f.cell.length; i++) f.cell[i].c[0] = (i % Fila.ACROSS + 2 * (i / Fila.ACROSS)) % 4 | Game.UP;
        return f;
    }

    static void fila() {
        for (int level = 0; level < 3; level++)
            for (int n = 0; n < 40; n++) {
                Fila f = (Fila) Game.make("fila", level);
                assert !f.anyMatch() && f.hasMove() : "a new board is calm and playable";
                for (Game.Pile p : f.cell) assert (p.c[0] & 63) < f.kinds;
            }

        Fila f = filaBoard();
        assert !f.anyMatch();
        assert f.tap(f.cell[0], 0) && f.v[Fila.PICK] == 1 : "first tap picks";
        assert f.tap(f.cell[5], 0) && f.v[Fila.PICK] == 6 : "a far tile moves the pick";
        assert f.tap(f.cell[5], 0) && f.v[Fila.PICK] == 0 : "same tile drops the pick";
        f.tap(f.cell[0], 0);
        String before = f.save();
        assert !f.tap(f.cell[1], 0) && f.toast != null && f.save().equals(before) : "a swap with no line is refused";

        f.cell[0].c[0] = f.cell[1].c[0] = f.cell[3].c[0] = 4 | Game.UP;
        f.v[Fila.PICK] = 0;
        f.goal[0].c[0] = 4 | Game.UP;
        f.v[Fila.NEED] = 5;
        int moves = f.v[Fila.MOVES];
        assert f.swipe(f.cell[3], 0, -1, 0) && f.v[Fila.MOVES] == moves - 1 && f.v[Fila.PHASE] == 1 : "swipe swaps";
        assert !f.tap(f.cell[10], 0) : "no taps while tiles fall";
        assert f.aiStep() && f.cell[0].n == 0 && f.cell[2].n == 0 && f.v[Fila.NEED] == 2 && f.sweep != null : "the line leaves and counts";
        assert f.aiStep() && f.fallIn : "tiles fall";
        for (Game.Pile p : f.cell) assert p.n == 1 : "the board refills";
        for (int guard = 0; guard < 100 && f.aiStep(); guard++) assert f.result() == 0;
        assert f.v[Fila.PHASE] == 0 : "the board calms down";
        assert !f.swipe(f.cell[0], 0, -1, 0) : "cannot swipe off the board";

        Fila four = filaBoard();
        for (int i : new int[]{0, 1, 3, 9}) four.cell[i].c[0] = 4 | Game.UP;
        assert four.swap(2, 9) && four.aiStep() : "a line of four resolves";
        assert four.cell[2].n == 1 && (four.cell[2].c[0] & Fila.KIND_BITS) == 4 && (four.cell[2].c[0] & Fila.ROW) != 0 : "an arrow tile appears where the player moved";
        assert four.cell[0].n == 0 && four.cell[1].n == 0 && four.cell[3].n == 0;

        Fila down = filaBoard();
        for (int i : new int[]{0, 7, 21, 15}) down.cell[i].c[0] = 4 | Game.UP;
        assert down.swap(14, 15) && down.aiStep() && (down.cell[14].c[0] & Fila.COLUMN) != 0 : "a line down makes a column arrow";

        Fila arrow = filaBoard();
        arrow.cell[7].c[0] = 4 | Game.UP;
        arrow.cell[8].c[0] = 4 | Fila.ROW | Game.UP;
        arrow.cell[16].c[0] = 4 | Game.UP;
        assert arrow.swap(9, 16) && arrow.aiStep();
        for (int x = 0; x < 7; x++) assert arrow.cell[7 + x].n == 0 : "an arrow clears its row";
        assert arrow.cell[0].n == 1 && arrow.cell[14].n == 1 : "and nothing else";

        Fila chain = filaBoard();
        chain.cell[7].c[0] = 4 | Game.UP;
        chain.cell[8].c[0] = 4 | Fila.ROW | Game.UP;
        chain.cell[16].c[0] = 4 | Game.UP;
        chain.cell[12].c[0] = 2 | Fila.COLUMN | Game.UP;
        assert chain.swap(9, 16) && chain.aiStep() && chain.cell[5].n == 0 && chain.cell[54].n == 0 : "one arrow sets off another";

        Fila five = filaBoard();
        for (int i : new int[]{0, 1, 3, 4, 9}) five.cell[i].c[0] = 4 | Game.UP;
        assert five.swap(2, 9) && five.aiStep() && five.crown(2) : "a line of five makes a crown";
        assert five.lines().isEmpty() : "crowns never line up";

        Fila crown = filaBoard();
        crown.cell[0].c[0] = Fila.CROWN | Game.UP;
        int moved = crown.v[Fila.MOVES], kind = crown.kind(1);
        assert crown.swipe(crown.cell[0], 0, 1, 0) && crown.v[Fila.MOVES] == moved - 1 : "a crown swaps with any tile";
        boolean[] was = new boolean[crown.cell.length];
        for (int i = 0; i < was.length; i++) was[i] = crown.kind(i) == kind;
        assert crown.aiStep() && crown.cell[0].n == 0 && crown.cell[1].n == 0 : "the crown goes too";
        for (int i = 0; i < was.length; i++) assert (crown.cell[i].n == 0) == (was[i] || i == 0) : "only that kind leaves";

        Fila both = filaBoard();
        both.cell[0].c[0] = both.cell[1].c[0] = Fila.CROWN | Game.UP;
        assert both.swap(0, 1) && both.aiStep();
        for (Game.Pile p : both.cell) assert p.n == 0 : "two crowns clear the board";
        assert both.aiStep();
        for (Game.Pile p : both.cell) assert p.n == 1 : "and it refills";

        Fila stuck = filaBoard();
        stuck.cell[0].c[0] = Fila.CROWN | Game.UP;
        assert stuck.hasMove() : "a crown is always a move";

        Fila passed = filaBoard();
        passed.v[Fila.NEED] = 0;
        passed.v[Fila.PHASE] = 1;
        assert !passed.aiStep() && passed.notice != null && passed.v[Fila.STAGE] == 1 : "goal met moves on a stage";
        Fila out = filaBoard();
        out.v[Fila.NEED] = 3;
        out.v[Fila.MOVES] = 0;
        out.v[Fila.PHASE] = 1;
        assert !out.aiStep() && out.notice != null && out.v[Fila.STAGE] == 0 && out.v[Fila.MOVES] == Fila.MOVE_LIMIT[1] : "out of moves restarts the stage";
        Fila last = filaBoard();
        last.v[Fila.STAGE] = Fila.STAGES - 1;
        last.v[Fila.NEED] = 0;
        last.v[Fila.PHASE] = 1;
        last.aiStep();
        assert last.result() == 1 : "the last stage wins the game";
        Fila two = (Fila) Game.make("fila", 1);
        two.start(3);
        assert two.goal[1].n == 1 && two.goal[1].c[0] != two.goal[0].c[0] && two.v[Fila.NEED + 1] > 0 : "two different goals from stage 4";
        two.start(2);
        assert two.goal[1].n == 0 && two.v[Fila.NEED + 1] == 0 : "one goal before that";
    }

    static boolean near(float a, float b) { return Math.abs(a - b) < .06f; }

    static void quests() {
        for (int n = 0; n < 300; n++) {
            Quests q = new Quests(7);
            for (int i = 0; i < Quests.COUNT; i++) {
                assert q.target(i) > 0 && q.count(i) == 0 && q.stars(i) == i + 1 && !q.text(i).isEmpty();
                int kind = q.kind[i], tile = q.tile[i];
                q.done[i] = 1;
                q.roll(i);
                assert (q.kind[i] != kind || q.tile[i] != tile) && q.done[i] == 0 && q.target(i) > 0 : "a reroll gives a different quest and starts again";
            }
            for (int i = 0; i < Quests.COUNT; i++) for (int j = 0; j < i; j++) assert q.kind[i] != q.kind[j] || q.tile[i] != q.tile[j] : "three different quests";
        }
        for (int[] goals : Quests.TARGET) for (int i = 1; i < Quests.COUNT; i++) assert goals[i - 1] < goals[i] || goals[i] == 0 : "more stars ask for more play";

        Quests q = new Quests(7);
        System.arraycopy(new int[]{Quests.MOVES, Quests.WINS, Quests.MOVES}, 0, q.kind, 0, 3);
        System.arraycopy(new int[]{2, -1, 3}, 0, q.tile, 0, 3);
        assert q.report(Quests.MOVES, 5) == 0 && q.count(0) == 0 : "moves in another game do not count";
        for (int n = 1; n < q.target(0); n++) assert q.report(Quests.MOVES, 2) == 0;
        assert q.report(Quests.MOVES, 2) == 1 && q.complete(0) : "finishing pays once";
        assert q.report(Quests.MOVES, 2) == 0 && q.count(0) == q.target(0) : "a finished quest stops counting";
        assert q.report(Quests.WINS, 2) == 2 && q.completed() == 2 && q.count(2) == 0;

        q = new Quests(7);
        q.kind[0] = Quests.VARIETY;
        q.tile[0] = -1;
        q.kind[1] = q.kind[2] = Quests.STAGES;
        q.tile[1] = q.tile[2] = -1;
        assert q.report(Quests.MOVES, 4) == 0 && q.report(Quests.MOVES, 4) == 0 && q.count(0) == 1 : "the same game counts once";
        assert q.report(Quests.MOVES, 14) == 1 : "a second game finishes it";

        q.done[1] = 1;
        Quests back = Quests.parse(q.dump(), 7);
        assert back.dump().equals(q.dump()) : "saves and loads the same day";
        assert Quests.parse(q.dump(), 8).completed() == 0 && Quests.parse(q.dump(), 8).day == 8 : "a new day brings new quests";
        for (String bad : new String[]{null, "", "7", "7,9,9,9,9,9,9,9,9,9", "7,0,99,0,1,-1,0,3,-1,0", "x"}) assert Quests.parse(bad, 7).completed() == 0 && Quests.parse(bad, 7).target(0) > 0 : "a bad save gives new quests";
    }

    static void room() {
        try (java.io.InputStream in = new java.io.FileInputStream("assets/furniture.bin")) {
            Mesh.load(in);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        for (Room.Goods g : Room.SHOP) assert Mesh.of(g.model) != null && Mesh.of(g.model).h >= 0 && g.price > 0 && !g.name().isEmpty() && Room.goods(g.model) == g : g.model;
        Room.Goods sofa = Room.goods("loungeSofa"), table = Room.goods("tableCoffee"), lamp = Room.goods("lampRoundTable"), frame = Room.goods("frame");
        Room r = new Room();
        assert r.empty() && r.buy(sofa) == null && r.items.isEmpty() : "cannot pay";
        r.stars = sofa.price + table.price + lamp.price + frame.price + 2;
        Room.Item s = r.buy(sofa);
        assert s != null && r.stars == table.price + lamp.price + frame.price + 2 && !r.empty() : "buying costs stars";
        assert s.x == Room.SIZE / 2 && s.z == Room.SIZE / 2 : "a new item starts in the middle";

        float[] at = {(1f - 2f) * Room.ACROSS, -(1f + 2f) * Room.DOWN};
        r.place(s, at[0], at[1]);
        assert near(s.x, 1) && near(s.z, 2) : "the finger's floor point becomes the item's position";
        float[] h = r.handle(s);
        assert near(h[0], at[0]) && near(h[1], at[1]) : "handle and place agree";
        r.place(s, -40, -40);
        assert s.x >= s.hx() && s.z <= Room.SIZE - s.hz() : "an item cannot leave the floor";
        r.place(s, 40, -40);
        assert s.x <= Room.SIZE - s.hx() && s.z >= s.hz() : "nor on the other side";
        float wide = s.hx();
        r.place(s, 0, -2 * Room.DOWN * Room.SIZE);
        r.turn(s);
        assert s.turn == 1 && near(s.hx(), Mesh.of("loungeSofa").hz) && s.x <= Room.SIZE - s.hx() && wide != s.hx() : "turning swaps its width and depth";
        assert r.pick(r.handle(s)[0], r.handle(s)[1] + .1f) == s : "a tap on the item finds it";
        assert r.pick(Room.SIZE * Room.ACROSS * .95f, 0) == null : "a tap on bare wall finds nothing";

        Room.Item t = r.buy(table), l = r.buy(lamp);
        r.place(t, 0, -2 * Room.DOWN);
        r.place(l, 0, -2 * Room.DOWN);
        assert near(l.y, t.mesh().h) : "a lamp rests on the table under it";
        assert r.pick(0, r.handle(l)[1] + .1f) == l : "the nearest item is picked";
        r.place(t, 0, -2 * Room.DOWN * 3);
        assert l.y == 0 : "it comes down when the table leaves";

        Room.Goods bookcase = Room.goods("bookcaseOpen");
        r.stars += bookcase.price;
        Room.Item shelf = r.buy(bookcase);
        r.place(shelf, 0, -4 * Room.DOWN);
        float top = shelf.mesh().h, onTop = top * Room.UP - 4 * Room.DOWN;
        r.place(l, 0, onTop);
        assert near(l.x, 2) && near(l.z, 2) && near(l.y, top) : "a lamp goes on the bookcase top under the finger";
        assert near(r.handle(l)[0], 0) && near(r.handle(l)[1], onTop) : "and stays under the finger";
        r.place(l, .5f, -2 * Room.DOWN);
        assert l.y == 0 : "away from it, the lamp is back on the floor";

        Room.Item f = r.buy(frame);
        assert f.wall() && f.y > 0 && f.z == f.hz() : "a frame starts on a wall";
        r.place(f, -1, .5f);
        assert f.turn == 1 && near(f.x, f.hx()) && f.z > 0 : "left of the corner is the other wall";
        r.place(f, 40, 40);
        assert f.turn == 0 && f.y + f.mesh().h <= Room.WALL + .001f && f.x <= Room.SIZE - f.hx() : "it stays on the wall";
        int oldTurn = f.turn;
        r.turn(f);
        assert f.turn == oldTurn : "wall items do not turn";

        f.color = 2;
        assert f.colorOf(0) != f.mesh().color[0] || f.mesh().shade[0] <= 0;
        Room.Item boxed = r.boxed(frame);
        assert boxed == null;
        r.putAway(f);
        assert r.boxed(frame) == f && r.pick(r.handle(f)[0], r.handle(f)[1]) != f : "put away is out of the room but still owned";
        int stars = r.stars;
        r.putOut(f);
        assert f.placed && r.stars == stars : "taking it out again is free";

        Room back = Room.parse(r.dump());
        assert back.dump().equals(r.dump()) : "saves and loads";
        assert Room.parse(null).stars == 0 && Room.parse("damaged").stars == 0 && Room.parse("3|1|sofa,x").items.isEmpty() : "a bad save gives an empty room";
        assert Room.parse("27,0,1,-1,2").stars == 27 && Room.parse("27,0,1,-1,2").items.isEmpty() : "an old save keeps its stars";

        Fila stage = filaBoard();
        stage.v[Fila.NEED] = 0;
        stage.v[Fila.PHASE] = 1;
        stage.aiStep();
        assert stage.earned == 1 : "passing a stage earns a star";
    }

    static void tris() {
        int[] sizes = {48, 72, 90};
        for (int level = 0; level < 3; level++)
            for (int n = 0; n < 40; n++) {
                Tris t = (Tris) Game.make("tris", level);
                assert t.board.length == sizes[level] && t.board.length % 3 == 0 : "tiles come in threes, got " + t.board.length;
                int[] count = new int[12];
                for (Game.Pile p : t.board) count[p.c[0] & 63]++;
                for (int c : count) assert c % 3 == 0 : "each kind comes in threes";
                assert t.undoable == (level < 2);
                boolean pause = n % 2 == 0; // with and without waiting for three alike to leave
                for (Game.Pile p : t.solution) {
                    assert t.result() == 0 && t.free(p) : "solution tile is uncovered";
                    assert t.userTap(p, 0) : "solution tap is accepted";
                    if (pause) t.aiStep();
                }
                t.aiStep();
                assert t.result() == 1 : "the solution wins";
            }

        Tris t = (Tris) Game.make("tris", 1);
        Game.Pile top = t.board[t.board.length - 1], under = null;
        for (Game.Pile p : t.board) if (p != top && !t.free(p) && Math.abs(p.x - top.x) < .9f && Math.abs(p.y - top.y) < .9f) under = p;
        assert under != null && !t.userTap(under, 0) : "covered tile refuses";
        assert !t.userTap(t.tray[0], -1) : "tray is not a move";
        for (Game.Pile p : t.board) p.n = 0;
        int[] board = {3, 5, 3, 7, 3};
        Game.Pile[] loose = new Game.Pile[board.length];
        for (int i = 0; i < board.length; i++) {
            loose[i] = t.board[t.board.length - 1 - i * 2]; // far enough apart that none covers another
            loose[i].n = 1;
            loose[i].c[0] = board[i] | Game.UP;
        }
        for (int i = 0; i < 3; i++) assert t.free(loose[i]) && t.tap(loose[i], 0);
        assert (t.tray[0].c[0] & 63) == 3 && (t.tray[1].c[0] & 63) == 3 && (t.tray[2].c[0] & 63) == 5 : "same kinds sit together";
        assert t.tripleAt() < 0 && t.used() == 3;
        t.tap(loose[3], 0);
        t.tap(loose[4], 0);
        assert t.used() == 5 && t.tripleAt() == 0 && t.result() == 0 : "three alike wait a moment";
        t.aiStep();
        assert t.used() == 2 && t.tripleAt() < 0 && (t.tray[0].c[0] & 63) == 5 && (t.tray[1].c[0] & 63) == 7 : "three alike leave and the rest close up";

        Tris full = (Tris) Game.make("tris", 1);
        for (Game.Pile p : full.board) p.n = 0;
        for (int i = 0; i < 7; i++) {
            full.tray[i].n = 1;
            full.tray[i].c[0] = i | Game.UP;
        }
        Game.Pile last = full.board[full.board.length - 1];
        last.n = 1;
        assert full.result() == 2 && !full.userTap(last, 0) : "seven with no three alike loses";
        full.tray[6].c[0] = full.tray[5].c[0] = full.tray[4].c[0];
        assert full.result() == 0 && full.userTap(last, 0) && full.used() == 5 : "a full tray with three alike still plays";
    }

    static void set(Fiori f, String... vases) {
        for (Game.Pile p : f.cell) p.n = 0;
        for (int k = 0; k < vases.length; k++)
            for (int i = 0; i < vases[k].length(); i++) f.cell[k * Fiori.CAP + i].add(vases[k].charAt(i) - 'a' | Game.UP);
    }

    static void fiori() {
        long slowest = 0;
        for (int level = 0; level < 3; level++)
            for (int n = 0; n < 40; n++) {
                long start = System.nanoTime();
                Fiori f = (Fiori) Game.make("fiori", level);
                slowest = Math.max(slowest, System.nanoTime() - start);
                int[] each = new int[9];
                for (Game.Pile p : f.cell) if (p.n > 0) each[p.c[0] & 63]++;
                for (int k = 0; k < 9; k++) assert each[k] == (k < f.kinds ? Fiori.CAP : 0) : "four of each colour";
                assert f.vases()[f.count - 1].isEmpty() && f.vases()[f.count - 2].isEmpty() : "two empty vases";
                assert followHints("fiori", level, 400).result() == 1 : "hints sort the flowers";
            }
        assert slowest < 2_000_000_000L : "a deal takes too long: " + slowest / 1000000 + " ms";

        Fiori f = (Fiori) Game.make("fiori", 0);
        set(f, "abba", "bcc", "", "aacc", "b");
        Game.Pile[] vase = new Game.Pile[5];
        for (int k = 0; k < 5; k++) vase[k] = f.cell[k * Fiori.CAP];
        assert !f.userTap(vase[2], -1) : "an empty vase has nothing to pick";
        assert f.userTap(vase[0], 0) && f.v[Fiori.PICK] == 1 && f.history.isEmpty() : "picking is not a move";
        assert f.userTap(vase[3], 0) && f.v[Fiori.PICK] == 4 : "a full vase takes nothing, so the pick moves there";
        assert f.userTap(vase[3], 0) && f.v[Fiori.PICK] == 0 : "the same vase lets go";
        f.userTap(vase[3], 0);
        assert f.userTap(vase[1], 0) && f.vases()[1].equals("bccc") && f.vases()[3].equals("aac") && f.history.size() == 1 : "only as many as fit";
        f.undo();
        assert f.vases()[1].equals("bcc") && f.vases()[3].equals("aacc") : "undo puts them back";
        f.v[Fiori.PICK] = 4;
        assert f.userTap(vase[2], -1) && f.vases()[2].equals("cc") && f.vases()[3].equals("aa") : "flowers alike move together into an empty vase";
        f.userTap(vase[3], 0);
        assert !f.userTap(vase[2], 0) || f.v[Fiori.PICK] == 3 : "another colour refuses";
        set(f, "aaaa", "bbbb", "", "", "");
        assert f.result() == 1 && !f.userTap(vase[0], 0) : "all sorted wins";
        set(f, "aaab", "bbba", "cc", "cc", "");
        assert f.result() == 0 && Fiori.solve(f.vases()) != null;
        set(f, "abab", "baba", "cdcd", "dcdc", "eeee", "abab", "cdcd");
        assert Fiori.solve(f.vases()) == null && f.status().contains("Undo") : "a stuck table says so";
    }

    static void jigsaw() {
        int[] pieces = {24, 48, 96};
        for (String id : new String[]{"jigsaw", "jigsaww"})
            for (int level = 0; level < 3; level++)
                for (int n = 0; n < 20; n++) {
                    Jigsaw j = (Jigsaw) Game.make(id, level);
                    assert j.cell.length == pieces[level] && j.result() == 0 : "a deal never starts finished";
                    boolean[] seen = new boolean[j.cell.length];
                    for (Game.Pile p : j.cell) seen[j.piece(p)] = true;
                    for (boolean s : seen) assert s : "every piece is there once";
                    float width = j.across, height = j.down * j.cardRatio;
                    assert Math.abs(width / height - (j.wide ? 4f / 3 : 3f / 4)) < .001f : "the picture keeps its shape";
                    assert followHints(id, level, 200).result() == 1 : "hints finish the picture";
                }
        Jigsaw.nextPic = -3;
        Jigsaw j = (Jigsaw) Game.make("jigsaw", 0);
        Jigsaw.nextPic = 0;
        assert j.v[Jigsaw.PIC] == -3 && new Jigsaw(false).v[Jigsaw.PIC] == 0 : "the game remembers its picture";
        for (int i = 0; i < 24; i++) j.cell[i].c[0] = (i < 2 ? 1 - i : i == 3 ? 4 : i == 4 ? 3 : i) << 8 | Game.UP; // pieces 0 and 1 change places, and so do 3 and 4
        assert !j.userTap(j.cell[2], 0) && !j.userDrop(j.cell[2], 0, j.cell[0]) : "a piece at home stays";
        assert !j.userDrop(j.cell[0], 0, j.cell[2]) : "and nothing lands on it";
        assert j.userTap(j.cell[0], 0) && j.v[Jigsaw.PICK] == 1 && j.history.isEmpty() : "picking is not a move";
        assert j.userTap(j.cell[3], 0) && j.v[Jigsaw.PICK] == 0 && j.placed() == 20 && j.history.size() == 1 : "tap then tap swaps";
        j.undo();
        assert j.piece(j.cell[0]) == 1 && j.piece(j.cell[3]) == 4 : "undo swaps back";
        j.v[Jigsaw.PICK] = 0;
        assert j.userDrop(j.cell[0], 0, j.cell[1]) && j.placed() == 22 : "a drag swaps too";
        assert j.userDrop(j.cell[3], 0, j.cell[4]) && j.result() == 1 && !j.userTap(j.cell[0], 0) : "all home wins";
        paintings();
    }

    static void colori() {
        Colori grey = (Colori) Game.make("colori", 0);
        for (int k = 1; k <= grey.crayon.length; k++) {
            int f = grey.faint(k) & 255;
            assert f >= 150 && f <= 250 : "faint picture stays pale";
            for (int j = 1; j <= grey.crayon.length; j++)
                assert Regions.light(grey.rgb(j)) <= Regions.light(grey.rgb(k)) || (grey.faint(j) & 255) >= f : "a lighter colour shows lighter";
        }
        for (String[] pic : Colori.PICS) {
            int size = pic.length - 2;
            assert size <= 14 : pic[0] + " is larger than Easy has room for";
            for (int y = 2; y < pic.length; y++) assert pic[y].matches("[" + Colori.CODES + ".]{" + size + "}") : pic[0] + " row " + (y - 2);
        }
        for (String id : new String[]{"colori", "dipingi"})
            for (int level = 0; level < 3; level++)
                for (int n = 0; n < (level == 0 ? 20 : 3); n++) {
                int before = Game.make(id, level).v[Colori.PIC];
                Colori c = (Colori) Game.make(id, level);
                assert c.result() == 0 && c.left(c.v[Colori.PICK]) > 0 : "the crayon in hand has work";
                assert level > 0 || c.areas || c.v[Colori.PIC] != before : "not the same drawing twice running";
                assert followHints(id, level, 3000).result() == 1 : "hints finish the picture";
                Game copy = Game.make(id, level); // most likely a drawing of another size
                copy.restore(c.dump());
                assert Arrays.equals(spots(copy), spots(c)) && copy.cols == c.cols && copy.rows == c.rows : "a loaded save lays out its own picture";
            }
        for (int level = 1; level < 3; level++)
            for (int wide = 0; wide < 2; wide++) {
                int side = level == 1 ? 30 : 45, long3 = side * 4 / 3, w = (wide == 1 ? long3 : side) * 10, h = (wide == 1 ? side : long3) * 10;
                int[] px = new int[w * h];
                for (int i = 0; i < px.length; i++) px[i] = i % w < w / 20 * 10 ? 0xFFC80000 : 0xFF0000C8; // red on the left, blue on the right
                Colori c = (Colori) Game.make("colori", level);
                c.picture(7, px, w, h);
                assert c.v[Colori.PIC] == 7 && c.across() == (wide == 1 ? side * 4 / 3 : side) && c.across() * c.down() == c.cell.length : "wider than tall gives more squares across";
                int red = c.cell[0].c[0], blue = c.cell[c.across() - 1].c[0];
                assert red != blue && c.rgb(red) == 0xFFC80000 && c.rgb(blue) == 0xFF0000C8 : "the crayons are the picture's own colours";
                for (int i = 0; i < c.cell.length; i++) assert c.cell[i].c[0] == (i % c.across() < c.across() / 2 ? red : blue) && c.cell[i].x == i % c.across() : "square " + i;
                assert c.left(red) + c.left(blue) == c.cell.length && c.zoomW == c.across() && c.zoomH == c.down();
                assert c.canGrab(c.cell[0], 0) == (c.v[Colori.PICK] == red) && !c.canGrab(c.crayon[0], 0) : "only a square for the crayon in hand starts a stroke";
            }
        regions();
        Colori c = (Colori) Game.make("colori", 0);
        Game.Pile mine = null, other = null;
        for (Game.Pile p : c.cell) {
            if (p.c[0] == c.v[Colori.PICK] && mine == null) mine = p;
            if (p.c[0] != 0 && p.c[0] != c.v[Colori.PICK]) other = p;
        }
        int left = c.left(), hand = c.v[Colori.PICK];
        assert !c.userTap(other, 0) && c.toast != null && c.left() == left : "a square refuses another colour";
        assert !c.userTap(c.crayon[hand - 1], 0) : "the crayon in hand is already taken";
        assert c.userTap(mine, 0) && c.left() == left - 1 && !c.userTap(mine, 0) : "a square is coloured once";
        assert c.userTap(c.crayon[other.c[0] - 1], 0) && c.selected(c.crayon[other.c[0] - 1], 0) && c.userTap(other, 0) : "taking its crayon colours it";
        for (Game.Pile p : c.cell) if (p.c[0] != 0 && p.c[0] != hand) p.c[0] |= Colori.DONE;
        for (int n = c.left(); n > 0; n--) {
            assert c.result() == 0;
            c.suggest();
            assert c.v[Colori.PICK] == hand && c.userTap(c.piles.get(c.marks.get(0)[0]), 0) : "the hint takes the crayon that still has work";
        }
        assert c.result() == 1 && c.v[Colori.PICK] == 0 && c.status().equals(Colori.PICS[c.v[Colori.PIC]][0]) : "the last square wins and names the drawing";
    }

    /** A made-up picture: red above, blue below, a black line between them too thin to tap, a yellow block in the red, and a green speck too small to keep. */
    static int[] flag(int w, int h) {
        int[] px = new int[w * h];
        for (int i = 0; i < px.length; i++) {
            int x = i % w, y = i / w;
            px[i] = y >= h / 2 && y < h / 2 + 2 ? 0xFF000000 : x > 20 && x < 26 && y > 20 && y < 26 ? 0xFF00C800 : x > w / 2 && x < w / 2 + 40 && y > 30 && y < 70 ? 0xFFF0F000 : y < h / 2 ? 0xFFC80000 : 0xFF0000C8;
        }
        return px;
    }

    static void regions() {
        Regions r = new Regions(flag(320, 240), 320, 240, 10, 120, 150), again = new Regions(flag(320, 240), 320, 240, 10, 120, 150);
        assert r.w == Regions.LONG && r.h == 480 && r.at.length == r.w * r.h : "the long side is always the same";
        assert r.n == 4 : "red, yellow, the line and blue, with the speck gone: " + r.n;
        assert r.n == again.n && Arrays.equals(r.at, again.at) && Arrays.equals(r.colour, again.colour) && Arrays.equals(r.rgb, again.rgb) : "the same pixels give the same areas";
        for (int i = 0; i < r.n; i++) {
            assert r.at[r.y[i] * r.w + r.x[i]] == i : "an area's number sits inside it";
            assert r.rgb[r.colour[i] - 1] == new int[]{0xFFC80000, 0xFFF0F000, 0xFF000000, 0xFF0000C8}[i] && (r.room[i] < Regions.THIN) == (i == 2) : "area " + i + " has its own colour, and only the line is thin";
        }
        assert new Regions(flag(240, 320), 240, 320, 10, 120, 150).h == Regions.LONG : "a tall picture keeps its shape";
        int[] clear = new int[100 * 100]; // nothing drawn: all paper
        Regions paper = new Regions(clear, 100, 100, 10, 120, 150);
        assert paper.n == 1 && paper.rgb[paper.colour[0] - 1] == 0xFFFFFFFF : "a clear picture is white paper";

        for (int level = 0; level < 3; level++) {
            Regions mine = new Regions(flag(320, 240), 320, 240, new int[]{10, 16, 24}[level], 120, 150); // cut with this level's crayons
            Colori c = (Colori) Game.make("dipingi", level);
            c.areas(1003, mine);
            assert c.v[Colori.PIC] == 1003 && c.left() == 3 && c.fits(mine) && c.zoomW == 40 && c.zoomH == 30 : "three areas to colour, in a frame of the picture's shape";
            for (Game.Pile p : c.cell) assert p.x < 0 : "areas are not piles on the table";
            c.suggest();
            assert c.userTap(c.piles.get(c.marks.get(0)[0]), 0) && c.left() == 2 && c.fits(mine) : "a coloured area still fits";
            Colori copy = (Colori) Game.make("dipingi", level);
            copy.restore(c.dump());
            assert copy.fits(mine) && copy.left() == 2 && copy.zoomW == 40 && copy.zoomH == 30 : "a loaded save finds its picture";
            assert !copy.fits(paper) && !((Colori) Game.make("dipingi", level)).fits(mine) : "another picture does not fit";
            while (c.result() == 0) {
                c.suggest();
                assert c.userTap(c.piles.get(c.marks.get(0)[0]), 0);
            }
            assert c.status().contains("area");
        }
    }

    /** Every built-in painting has its line of text, in both languages or neither. Skipped where the assets folder is not at hand. */
    static void paintings() {
        java.io.File[] files = new java.io.File("assets").listFiles();
        if (files == null) return;
        java.util.HashMap<String, String[]> text = new java.util.HashMap<>();
        try {
            for (String line : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("assets/paintings.txt"), java.nio.charset.StandardCharsets.UTF_8)) text.put(line.split("\\|", -1)[0], line.split("\\|", -1));
        } catch (java.io.IOException e) {
            throw new AssertionError("assets/paintings.txt is missing");
        }
        int pictures = 0;
        for (java.io.File f : files) {
            String name = f.getName();
            if (!name.startsWith("puzzle_")) continue;
            pictures++;
            String[] row = text.get(name.substring(7, name.length() - 4));
            assert row != null && row.length == 9 : name + " has no text";
            for (int i = 3; i < 7; i++) assert !row[i].isEmpty() : name + " lacks a title or artist";
            assert row[1].isEmpty() == row[2].isEmpty() && row[7].isEmpty() == row[8].isEmpty() : name + " has text in one language only";
        }
        assert pictures == text.size() : "paintings.txt describes pictures that are not there";
    }

    /** Every visible pile starts on the table in landscape, and turning back restores portrait exactly. */
    static void landscape() {
        for (String id : Game.IDS)
            for (int level = 0; level < 3; level++) {
                Game g = Game.make(id, level);
                String saved = g.save();
                float[] tall = spots(g);
                float cols = g.cols, rows = g.rows;
                g.orient(true);
                float[] wide = spots(g);
                for (int i = 0; i < g.piles.size(); i++) {
                    Game.Pile p = g.piles.get(i);
                    assert (tall[i * 2] < 0) == (p.x < 0) : id + " hidden pile changed";
                    if (p.x < 0) continue;
                    assert p.y >= 0 && p.x + g.cardWidth <= g.cols + .01f && p.y + g.cardWidth * g.cardRatio <= g.rows + .01f : id + " pile " + i + " off the table at " + p.x + "," + p.y;
                }
                assert g.cols >= g.rows : id + " is wide";
                g.orient(false);
                assert Arrays.equals(spots(g), tall) && g.cols == cols && g.rows == rows : id + " portrait restored";
                assert g.save().equals(saved) : id + " layout must not touch the game";
                g.orient(true);
                assert Arrays.equals(spots(g), wide) : id + " landscape repeatable";
            }
    }

    static float[] spots(Game g) {
        float[] out = new float[g.piles.size() * 2];
        for (int i = 0; i < g.piles.size(); i++) {
            out[i * 2] = g.piles.get(i).x;
            out[i * 2 + 1] = g.piles.get(i).y;
        }
        return out;
    }

    static void rules() {
        for (String tile : Game.TILES) {
            Game.IT = false;
            String[] en = Rules.text(tile);
            Game.IT = true;
            String[] it = Rules.text(tile);
            Game.IT = false;
            assert en.length == 3 && it.length == 3 : tile;
            for (int i = 0; i < 3; i++) assert !en[i].isEmpty() && !en[i].equals(it[i]) && en[i].split("\n").length == it[i].split("\n").length : tile + " text " + i;
        }
        for (String id : Game.IDS)
            for (int level = 0; level < 3; level++) {
                Game g = Game.make(id, level);
                assert !Rules.parts(g).isEmpty() : id + " has parts to show";
                for (Rules.Part p : Rules.parts(g)) assert p.pile.x >= 0 && g.piles.contains(p.pile) : id + " part " + p.label;
            }
    }

    static void type(Lettere g, String word, boolean enter) {
        for (char ch : word.toCharArray()) assert g.userTap(g.keyFor(ch - 'A' + 1), 0) : "letter " + ch;
        if (enter) assert g.userTap(g.keyFor(Lettere.ENTER), 0);
    }

    /** The games added on 2026-11-12: Scopa, Machiavelli, Pinnacola, Checkers, Four and Five in a Row, Mahjong, Memory, Doubles, Guess the Word, Crossword. */
    static void added() {
        for (String[] list : new String[][]{Parola.IT_WORDS, Parola.EN_WORDS})
            for (String w : list) assert w.matches("[A-Z]{5}") : "not five letters: " + w;
        for (String[] list : new String[][]{Clues.IT, Clues.EN}) {
            assert list.length >= 100 : "too few crossword words: " + list.length;
            for (String e : list) assert e.matches("[A-Z]{3,7}=.{6,}") && !e.contains("[") && !e.contains("{") : "crossword entry " + e;
        }
        assert Words.has(Words.EN, "APPLE") && Words.has(Words.IT, "GATTO") && !Words.has(Words.EN, "QQQQQ") && !Words.has(Words.IT, "APPLE") : "word lists";
        assert Words.EN.length() % 5 == 0 && Words.IT.length() % 5 == 0;

        Scopa s = new Scopa();
        s.table.n = 0;
        for (int c : new int[]{2, 13 + 3, 26 + 6}) s.table.add(c | Game.UP); // a three, a four and a seven
        assert s.takes(7).size() == 1 && s.takes(7).get(0) == 4 : "an equal card must be taken, not a sum";
        assert s.takes(10).size() == 1 && s.takes(10).get(0) == 5 : "three and seven make ten";
        assert Scopa.val(12) == 10 && Scopa.val(10) == 8 : "Re is 10, Fante is 8";
        s.hand.n = 0;
        s.hand.add(Scopa.SETTEBELLO | Game.UP);
        s.v[Scopa.TURN] = 0;
        assert s.userTap(s.hand, 0) && s.play.n == 1 && s.aiStep() && s.won[0].n == 2 && s.table.n == 2 : "seven takes seven";
        s.table.n = 0;
        s.table.add(4 | Game.UP);
        s.hand.add(13 + 4 | Game.UP);
        s.v[Scopa.TURN] = 0;
        int scope = s.v[Scopa.SCOPE];
        assert s.userTap(s.hand, 0) && s.aiStep() && s.v[Scopa.SCOPE] == scope + 1 : "clearing the table is a scopa";
        Game.Pile prime = new Game.Pile(0, 0, 0, 0);
        for (int c : new int[]{6, 13 + 5, 26, 39 + 12, 2}) prime.add(c);
        assert Scopa.primiera(prime) == 21 + 18 + 16 + 10 : "primiera";
        for (int level = 0; level < 3; level++)
            for (int k = 0; k < 10; k++) {
                Scopa end = (Scopa) followHints("scopa", level, 5000);
                assert end.result() != 0 && Math.max(end.v[Scopa.TOTAL], end.v[Scopa.TOTAL + 1]) >= Scopa.GOAL : "scopa ends at 11";
            }

        Machiavelli m = new Machiavelli();
        m.hand.n = 0;
        for (int c : new int[]{0, 13, 26, 5, 20}) m.hand.add(c | Game.UP);
        m.begin();
        Game.select(m.hand, new int[]{0, 13});
        assert !m.action() : "the player's first group must be valid";
        Game.select(m.hand, new int[]{26});
        assert m.action() && m.v[Machiavelli.OPEN] == 1 && m.hand.n == 2 : "three aces";
        assert m.userTap(m.melds[0], 0) && m.bench.n == 1 && m.badge(m.melds[0]) != null : "a lifted card leaves the group not valid";
        assert m.userTap(m.stock, 0) && m.bench.n == 0 && m.hand.n == 5 && m.v[Machiavelli.TURN] == 0 : "a table that is not valid goes back";
        Game.select(m.hand, new int[]{0, 13, 26});
        int stock = m.stock.n;
        assert m.action() && m.userTap(m.stock, 0) && m.v[Machiavelli.TURN] == 1 && m.stock.n == stock : "a turn that played cards does not draw";
        int[] deck = new int[52];
        for (int c : new int[]{2, 3, 4, 5, 13 + 5, 26 + 5}) deck[c]++;
        java.util.ArrayList<int[]> groups = Machiavelli.split(deck, 1000);
        assert groups != null && groups.size() == 2 && groups.get(0).length == 3 : "a run of four gives up its end to make a set";
        deck[39 + 5]++;
        deck[0]++;
        assert Machiavelli.split(deck, 1000) == null : "a lone ace fits nowhere";
        deck[11]++;
        deck[12]++;
        assert Machiavelli.split(deck, 1000).size() == 3 : "queen, king, ace";
        Game.nextLevel = 2;
        Machiavelli smart = new Machiavelli();
        Game.nextLevel = 1;
        for (Game.Pile pile : smart.melds) pile.n = 0;
        for (int c : new int[]{2, 3, 4, 5}) smart.melds[0].add(c | Game.UP);
        smart.aiHand.n = 0;
        for (int c : new int[]{13 + 5, 26 + 5, 40}) smart.aiHand.add(c);
        smart.v[Machiavelli.OPEN + 1] = 1;
        smart.v[Machiavelli.TURN] = 1;
        assert smart.aiStep() && smart.aiHand.n == 1 && smart.melds[0].n == 3 && smart.melds[1].n == 3 : "the computer rebuilds the table to play two cards";
        Machiavelli draws = new Machiavelli();
        assert draws.userTap(draws.stock, 0) && draws.hand.n == 14 && draws.v[Machiavelli.TURN] == 1 : "a turn that played nothing draws";
        Machiavelli crowded = new Machiavelli();
        float wide = crowded.melds[0].maxX - crowded.melds[0].x;
        for (int i = 0; i < 24; i++) crowded.melds[i].add(Game.UP);
        crowded.place();
        Game.Pile next = crowded.melds[24];
        assert next.y < crowded.bench.y - .5f && crowded.melds[0].maxX - crowded.melds[0].x < wide : "a full table makes room for one more group";
        for (int i = 0; i < 24; i++) assert next.x != crowded.melds[i].x || next.y != crowded.melds[i].y : "the new spot is free";
        String old = crowded.save();
        for (int i = 0; i < 12; i++) old = old.substring(0, old.lastIndexOf('|'));
        Machiavelli loaded = new Machiavelli();
        loaded.load(old);
        assert loaded.melds[23].n == 1 && loaded.hand.n == crowded.hand.n && loaded.melds[24].n == 0 : "a save from before the extra groups still loads";
        int finished = 0;
        for (int level = 0; level < 3; level++)
            for (int k = 0; k < 10; k++) if (followHints("machiavelli", level, 3000).result() != 0) finished++;
        assert finished >= 25 : "machiavelli games end, " + finished;

        Pinnacola p = new Pinnacola();
        for (int r = 2; r < 9; r++) p.melds[0][0].add(r | Game.UP); // three to nine of spades
        for (int suit = 0; suit < 4; suit++) p.melds[0][1].add(suit * 13 + 12 | Game.UP);
        assert p.meldPoints(0) == 110 + 40 + 80 : "a pinnacola doubles, a poker of kings adds 80: " + p.meldPoints(0);
        assert p.canClose(0) && !p.canClose(1) && p.room(0, 3, 2) && !p.room(1, 3, 2) : "going out needs a pinnacola and a poker";
        Game.Pile few = new Game.Pile(0, 0, 0, 0);
        few.add(4);
        few.add(52);
        assert Pinnacola.partners(few, 5).length == 2 : "five, six and a joker";
        few.n = 1;
        assert Pinnacola.partners(few, 5) == null : "two cards are no meld";
        p.discard.n = 0;
        for (int c : new int[]{9, 30, 31}) p.discard.add(c | Game.UP);
        p.v[Pinnacola.TURN] = p.v[Pinnacola.PHASE] = 0;
        int before = p.hand.n;
        assert p.userTap(p.discard, 0) && p.discard.n == 0 && p.hand.n == before + 2 && p.melds[0][0].n == 8 && p.v[Pinnacola.PHASE] == 1 : "a discard is taken with those after it, and played";
        for (int k = 0; k < 6; k++) followHints("pinnacola", k % 3, 3000);

        int[] b = new int[64];
        b[36] = 1;
        b[27] = 3;
        assert Dama.moves(b, 1).size() == 1 && Dama.moves(b, 1).get(0)[1] == 18 : "capturing is compulsory";
        b[11] = 3;
        int[] twice = Dama.moves(b, 1).get(0);
        assert twice.length == 4 && twice[1] == 4 : "two jumps in one move";
        Dama.apply(b, twice);
        assert b[4] == 2 && b[27] == 0 && b[11] == 0 : "a man at the far row is crowned";
        b = new int[64];
        b[36] = 1;
        b[27] = 4;
        assert Dama.moves(b, 1).size() == 1 && Dama.moves(b, 1).get(0).length == 2 : "a man cannot take a king";
        assert Dama.moves(b, 2).size() == 1 && Dama.moves(b, 2).get(0)[1] == 45 : "a king takes backwards";

        for (int need = 4; need <= 5; need++) {
            String id = need == 4 ? "quattro" : "cinque";
            InFila f = (InFila) Game.make(id, 2);
            int row = (f.down - 1) * f.across;
            for (int col = 0; col < need - 1; col++) {
                f.cell[row + col].n = 1;
                f.cell[row + col].c[0] = InFila.AI;
            }
            f.v[InFila.TURN] = 1;
            f.aiStep();
            assert f.result() == 2 : id + ": the computer finishes its line";
            f = (InFila) Game.make(id, 2);
            for (int col = 0; col < need - 1; col++) {
                f.cell[row + col].n = 1;
                f.cell[row + col].c[0] = InFila.ME;
            }
            f.v[InFila.TURN] = 1;
            f.aiStep();
            assert f.cell[row + need - 1].n == 1 && f.result() == 0 : id + ": the computer blocks the player's line";
        }

        for (int level = 0; level < 3; level++) {
            assert followHints("memory", level, 500).result() == 1 : "hints finish memory";
            Mahjong mj = (Mahjong) Game.make("mahjong", level);
            int under = 0;
            while (mj.layer[under] != 3) under++;
            assert mj.free(0) && mj.free(143) && !mj.free(under) && !mj.free(1) : "a corner and the top are free, a covered tile and one between two others are not";
            assert mj.left() == 144 : "the turtle has 144 tiles";
            int[] seen = new int[36];
            for (Game.Pile t : mj.cell) seen[t.c[0] & 63]++;
            for (int kind = 0; kind < mj.kinds; kind++) assert seen[kind] == 144 / mj.kinds : "every kind as often as the others";
            for (int guard = 0; guard < 500 && !mj.won(); guard++) {
                mj.suggest();
                if (mj.marks.isEmpty()) assert mj.action() : "shuffle";
                else assert mj.userTap(mj.piles.get(mj.marks.get(1)[0]), 0) : "mahjong hint";
            }
            assert mj.won() : "hints and shuffles clear mahjong";
            mj.undo();
            assert mj.left() == 2 : "undo brings back a pair";
        }

        int[] line = new int[16];
        line[0] = line[1] = line[2] = line[3] = 1;
        assert Doppio.shift(line, 0) && line[0] == 2 && line[1] == 2 && line[2] == 0 : "four twos make two fours";
        assert Doppio.shift(line, 0) && line[0] == 3 && line[1] == 0 && !Doppio.shift(line, 0) : "then one eight";
        assert Doppio.shift(line, 3) && line[3] == 3 && Doppio.shift(line, 2) && line[15] == 3 : "right, then down";
        Doppio d = new Doppio();
        String start = d.save();
        assert d.swipe(d.cell[0], 0, -1, 0) || d.swipe(d.cell[0], 0, 0, -1) : "one of two ways always moves two tiles";
        d.undo();
        assert d.save().equals(start) : "a swipe can be undone";

        Game.IT = false;
        Parola w = new Parola();
        for (int i = 0; i < 5; i++) w.v[Parola.WORD + i] = "APPLE".charAt(i) - 'A' + 1;
        type(w, "PAPAL", true);
        int[] want = {Parola.PRESENT, Parola.PRESENT, Parola.RIGHT, Parola.ABSENT, Parola.PRESENT};
        for (int i = 0; i < 5; i++) assert w.cell[i].c[0] >> 5 == want[i] : "letter " + i + " judged " + (w.cell[i].c[0] >> 5);
        assert w.known('P' - 'A' + 1) == Parola.RIGHT && w.known('Z' - 'A' + 1) == 0;
        type(w, "APP", false);
        assert !w.userTap(w.keyFor(Lettere.ENTER), 0) && w.userTap(w.keyFor(Lettere.ERASE), 0) && w.v[Parola.COL] == 2 : "a short row is not entered";
        type(w, "PLE", true);
        assert w.result() == 1 : "the word wins";

        for (int lang = 0; lang < 2; lang++) {
            Game.IT = lang == 1;
            for (int level = 0; level < 3; level++)
                for (int k = 0; k < 20; k++) {
                    assert followHints("parola", level, 100).result() == 1 : "hints spell the word";
                    Cruciverba c = (Cruciverba) Game.make("cruciverba", level);
                    assert c.count() >= 4 : "crossword with " + c.count() + " words";
                    int letters = 0;
                    for (int i = 0; i < c.cell.length; i++) {
                        if (c.sol(i) == 0) continue;
                        letters++;
                        assert c.wordAt(i, 0) >= 0 || c.wordAt(i, 1) >= 0 : "a letter outside every word";
                    }
                    for (int word = 0; word < c.count(); word++) {
                        String text = Cruciverba.word(c.entry(word));
                        boolean crosses = false;
                        for (int j = 0; j < text.length(); j++) {
                            int at = c.words.c[word * 3 + 1] + j * c.step(word);
                            assert c.sol(at) == text.charAt(j) - 'A' + 1 : "grid and word differ";
                            crosses |= c.wordAt(at, 1 - c.words.c[word * 3 + 2]) >= 0;
                        }
                        assert crosses : text + " crosses nothing";
                    }
                    assert letters > 0 && followHints("cruciverba", level, 2000).result() == 1 : "hints fill a crossword";
                }
        }
        Game.IT = false;
    }

    public static void main(String[] a) {
        Random r = new Random(7);
        Game.rnd = r;
        for (String id : Game.IDS)
            for (int k = 0; k < 30; k++) fuzz(id, r);

        assert cards(Game.make("klondike")).length == 52;
        assert cards(Game.make("spider1")).length == 104 && cards(Game.make("spider2")).length == 104 && cards(Game.make("spider4")).length == 104;
        assert cards(Game.make("briscola")).length == 40;

        Klondike k = new Klondike();
        k.tab[0].n = 0;
        k.tab[1].n = 0;
        k.tab[1].add(12 | Game.UP); // K spades
        k.tab[2].n = 0;
        k.tab[2].add(13 + 11 | Game.UP); // Q hearts
        k.tab[3].n = 0;
        k.tab[3].add(11 | Game.UP); // Q spades
        assert k.canDrop(k.tab[2], 0, k.tab[1]) : "red queen on black king";
        assert !k.canDrop(k.tab[3], 0, k.tab[1]) : "black queen on black king";
        assert k.canDrop(k.tab[1], 0, k.tab[0]) : "king to empty";
        assert !k.canDrop(k.tab[2], 0, k.tab[0]) : "queen to empty";

        Spider s = new Spider(1);
        s.tab[0].n = 0;
        for (int rank = 12; rank >= 0; rank--) s.tab[0].add(rank | Game.UP);
        s.settle();
        assert s.tab[0].n == 0 && s.found[0].n == 13 : "spider run clears";

        FreeCell f = new FreeCell();
        for (Game.Pile c : f.cells) c.add(0 | Game.UP);
        for (Game.Pile t : f.tab) if (t.n == 0) t.add(0);
        f.tab[0].n = 0;
        f.tab[0].add(13 + 4 | Game.UP); // 5 hearts
        f.tab[0].add(3 | Game.UP); // 4 spades
        f.tab[1].n = 0;
        f.tab[1].add(5 | Game.UP); // 6 spades
        assert !f.canDrop(f.tab[0], 0, f.tab[1]) : "two cards need a free cell";
        f.cells[0].n = 0;
        assert f.canDrop(f.tab[0], 0, f.tab[1]) : "two cards with a free cell";

        Pyramid p = new Pyramid();
        assert !p.open(p.cells[0]) && p.open(p.cells[27]);
        for (int i = 21; i < 28; i++) p.cells[i].n = 0;
        assert p.open(p.cells[15]) : "row 5 open after row 6 clears";

        TriPeaks t = new TriPeaks();
        assert !t.open(t.cells[0]) && t.open(t.cells[18]);
        t.cells[18].n = 0;
        assert !t.open(t.cells[9]);
        t.cells[19].n = 0;
        assert t.open(t.cells[9]) : "row 2 card opens when both row 3 cards leave";

        for (int n = 0; n < 200; n++) {
            Briscola b = (Briscola) playOut("briscola");
            assert b.result() != 0 && b.v[Briscola.SCORE] + b.v[Briscola.SCORE + 1] == 120 : "briscola points";
            Hearts h = (Hearts) playOut("hearts");
            assert h.result() != 0 : "hearts ends";
            int sum = 0;
            for (int i = 0; i < 4; i++) sum += h.v[Hearts.TOTAL + i];
            assert sum % 26 == 0 : "hearts points per hand";
        }

        Hearts h = new Hearts();
        h.tap(h.h[0], 0);
        h.tap(h.h[0], 1);
        h.tap(h.h[0], 2);
        assert h.v[Hearts.PHASE] == 1 && h.h[0].n == 13 : "pass keeps 13 cards";
        int clubs2 = 0;
        for (Game.Pile hand : h.h) for (int i = 0; i < hand.n; i++) if (Hearts.id(hand.c[i]) == Hearts.TWO_CLUBS) clubs2++;
        assert clubs2 == 1;

        Briscola last = (Briscola) Game.make("briscola", 2);
        last.stock.n = last.trump.n = last.hand.n = last.aiHand.n = 0;
        last.v[Briscola.TRUMP] = 0;
        last.v[Briscola.LEADER] = 0;
        last.myPlay.n = 0;
        last.myPlay.add(13 + 3 | Game.UP); // 4 of hearts, worth nothing
        last.aiHand.add(0); // ace of the trump suit
        last.aiHand.add(13 + 4); // 5 of hearts, beats the 4 and keeps the ace for the last trick
        last.hand.add(2 | Game.UP); // 3 of the trump suit, worth 10, which the ace can then take
        assert last.endgame() == 1 : "saves the ace for the card worth points";

        Klondike fan = (Klondike) Game.make("klondike", 2);
        assert fan.waste.fan == 3 && new Klondike().waste.fan == 0 : "only draw 3 fans the waste";

        Hearts summary = new Hearts();
        summary.v[Hearts.TRICKS] = 13;
        summary.v[Hearts.PHASE] = 1;
        summary.v[Hearts.POINTS] = 26;
        for (int i = 0; i < 4; i++) summary.h[i].n = 0;
        assert summary.aiStep() && summary.notice != null && summary.notice.contains("26") : "hand summary";
        assert summary.v[Hearts.TOTAL] == 0 && summary.v[Hearts.TOTAL + 1] == 26 : "moon scores for the others";
        assert summary.h[0].n == 13 : "next hand dealt";
        for (String id : Game.IDS)
            for (int level = 0; level < 3; level += 2) fuzz(id, new Random(id.hashCode() + level), level);
        levels();
        Game.rnd = new Random(24);
        sorting();
        // Each section gets its own seed, so adding a game to the fuzz above cannot shift its results.
        Game.rnd = new Random(11);
        scala();
        Game.rnd = new Random(12);
        canasta();
        Game.rnd = new Random(13);
        burraco();
        Game.rnd = new Random(14);
        castle();
        Game.rnd = new Random(15);
        sudoku();
        Game.rnd = new Random(16);
        minesweeper();
        Game.rnd = new Random(17);
        tris();
        Game.rnd = new Random(18);
        fila();
        room();
        Game.rnd = new Random(19);
        quests();
        Game.rnd = new Random(20);
        hints();
        Game.rnd = new Random(21);
        fiori();
        Game.rnd = new Random(22);
        jigsaw();
        Game.rnd = new Random(23);
        colori();
        Game.rnd = new Random(25);
        added();
        rules();
        landscape();
        System.out.println("ok");
    }
}

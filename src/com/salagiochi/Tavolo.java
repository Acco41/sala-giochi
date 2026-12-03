package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/** Find the pairs. Cell value: the kind, plus OPEN while it shows and DONE once its pair is found. */
final class Memory extends Game {
    static final int OPEN = 64, DONE = 128, FIRST = 0, SECOND = 1, MOVES = 2;
    final int across = new int[]{4, 4, 6}[level], down = new int[]{4, 6, 6}[level];
    final Pile[] cell = new Pile[across * down];

    Memory() {
        cols = across;
        rows = down;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        undoable = false;
        stepMs = 1100; // how long two tiles that differ stay in view
        Pile kinds = new Pile(0, 0, 0, 0);
        for (int i = 0; i < cell.length; i++) kinds.add(i / 2);
        shuffle(kinds);
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile(i % across, i / across, 0, 0);
            cell[i].add(kinds.c[i]);
        }
    }

    /** The same board on its side, so the tiles stay large. */
    @Override void layoutWide() {
        if (down == across) return;
        cols = down;
        rows = across;
        for (int i = 0; i < cell.length; i++) cell[i].at(i / across, i % across);
    }

    void close() {
        cell[v[FIRST] - 1].c[0] &= 63;
        cell[v[SECOND] - 1].c[0] &= 63;
        v[FIRST] = v[SECOND] = 0;
    }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || (p.c[0] & (OPEN | DONE)) != 0) return false;
        if (v[SECOND] != 0) close(); // a fast player need not wait for the last two to turn back
        int at = Arrays.asList(cell).indexOf(p);
        if (v[FIRST] == 0) {
            p.c[0] |= OPEN;
            v[FIRST] = at + 1;
            return true;
        }
        Pile q = cell[v[FIRST] - 1];
        v[MOVES]++;
        if ((q.c[0] & 63) == p.c[0]) {
            p.c[0] |= DONE;
            q.c[0] = p.c[0];
            v[FIRST] = 0;
        } else {
            p.c[0] |= OPEN;
            v[SECOND] = at + 1;
        }
        return true;
    }

    /** Two tiles that differ stay a moment, then turn back. */
    @Override boolean aiStep() {
        if (v[SECOND] != 0) close();
        return false;
    }

    @Override void hint() {
        if (won()) return;
        if (v[FIRST] != 0 && v[SECOND] == 0) {
            for (Pile p : cell)
                if (p != cell[v[FIRST] - 1] && p.c[0] == (cell[v[FIRST] - 1].c[0] & 63)) mark(p, 0);
            toast = t("Its pair is here", "La sua compagna è qui");
            return;
        }
        for (Pile p : cell)
            if ((p.c[0] & (OPEN | DONE)) == 0) {
                mark(p, 0);
                toast = t("Turn this tile", "Gira questa tessera");
                return;
            }
    }

    int left() {
        int n = 0;
        for (Pile p : cell) if ((p.c[0] & DONE) == 0) n++;
        return n / 2;
    }

    @Override boolean won() { return left() == 0; }

    @Override String status() { return t("Moves: ", "Mosse: ") + v[MOVES] + "   " + t("Pairs left: ", "Coppie rimaste: ") + left(); }

    @Override int tileFill(Pile p) { return (p.c[0] & DONE) != 0 ? 0xFFDDEBCF : (p.c[0] & OPEN) != 0 ? 0xFFFFFDF6 : 0xFF1F3F86; }

    /** Kinds past the twelfth reuse the shapes in another colour. */
    @Override int tileInk(Pile p) {
        int k = p.c[0] & 63;
        return (p.c[0] & (OPEN | DONE)) == 0 ? 0xFFF4D08A : Tris.COLOR[k < 12 ? k : (k - 12 + 5) % 12];
    }

    @Override int tileShape(Pile p) { return (p.c[0] & (OPEN | DONE)) == 0 ? -1 : Tris.SHAPE[(p.c[0] & 63) % 12]; }

    @Override String tileText(Pile p) { return "?"; }
}

/**
 * Mahjong solitaire on the classic turtle of 144 tiles: take away pairs of free tiles. Every deal is built from an order that wins.
 * The turtle is 15 tiles long. In landscape it lies as usual. In portrait it is turned a quarter, so the tiles stay large,
 * and the two sides that count as open or shut are then above and below a tile.
 */
final class Mahjong extends Game {
    static final int PICK = 0, TILES = 144;
    static final int[] INK = {0xFFC62828, 0xFF1F5FB8, 0xFF1C7A45};
    /** How far apart tiles are along their tall side, and how far each layer is drawn up and to the left of the one below. */
    static final float STEP = 1.2f, LIFT = .08f;
    /** First and last column of each row of the bottom layer. */
    static final int[][] ROW = {{1, 12}, {3, 10}, {2, 11}, {1, 12}, {1, 12}, {2, 11}, {3, 10}, {1, 12}};
    final int kinds = new int[]{18, 24, 36}[level];
    final Pile[] cell = new Pile[TILES];
    /** Each tile's layer, and its place in half tiles: gx along the turtle, gy across it. */
    final int[] layer = new int[TILES], gx = new int[TILES], gy = new int[TILES];
    private int made;

    Mahjong() {
        cardWidth = .96f;
        cardRatio = 1.25f;
        center = true;
        tiles = true;
        edges = true;
        cols = 8.34f;
        rows = 15 * STEP + .34f;
        for (int y = 0; y < 8; y++)
            for (int x = ROW[y][0]; x <= ROW[y][1]; x++) tile(0, x * 2, y * 2);
        tile(0, 0, 7); // the head and the tail sit halfway between the two middle rows
        tile(0, 26, 7);
        tile(0, 28, 7);
        for (int k = 1; k <= 3; k++)
            for (int y = k; y < 8 - k; y++)
                for (int x = 3 + k; x <= 10 - k; x++) tile(k, x * 2, y * 2);
        tile(4, 13, 7); // the one on top
        int[] pairs = new int[TILES / 2];
        for (int k = 0; k < pairs.length; k++) pairs[k] = k % kinds;
        deal(pairs);
    }

    private void tile(int k, int x, int y) {
        layer[made] = k;
        gx[made] = x;
        gy[made] = y;
        float lift = LIFT * (4 - k);
        cell[made] = pile(y / 2f + lift, x / 2f * STEP + lift, 0, 0);
        cell[made].slot = false;
        cell[made++].add(UP);
    }

    @Override void layoutWide() {
        cols = 15.34f;
        rows = 8 * STEP + .34f;
        for (int i = 0; i < TILES; i++) cell[i].at(gx[i] / 2f + LIFT * (4 - layer[i]), gy[i] / 2f * STEP + LIFT * (4 - layer[i]));
    }

    /** A tile is free with nothing on it and one of its two sides along the turtle open. */
    boolean free(int i) {
        boolean before = false, after = false;
        for (int j = 0; j < TILES; j++) {
            if (cell[j].n == 0 || j == i || Math.abs(gy[j] - gy[i]) >= 2) continue;
            int dx = gx[j] - gx[i];
            if (layer[j] == layer[i] + 1 && Math.abs(dx) < 2) return false;
            if (layer[j] == layer[i]) {
                before |= dx == -2;
                after |= dx == 2;
            }
        }
        return !(before && after);
    }

    /** Names the tiles still on the table, two at a time, in an order that takes them all away. */
    void deal(int[] pairs) {
        ArrayList<Integer> present = new ArrayList<>();
        for (int i = 0; i < cell.length; i++) if (cell[i].n > 0) present.add(i);
        for (int attempt = 0; attempt < 500; attempt++) {
            boolean ok = true;
            for (int k = 0; k < pairs.length && ok; k++) {
                ArrayList<Integer> open = new ArrayList<>();
                for (int i : present) if (cell[i].n > 0 && free(i)) open.add(i);
                ok = open.size() >= 2;
                for (int twice = 0; twice < 2 && ok; twice++) {
                    int i = open.remove(rnd.nextInt(open.size()));
                    cell[i].c[0] = pairs[k] | UP;
                    cell[i].n = 0;
                }
            }
            for (int i : present) cell[i].n = 1;
            if (ok) return;
        }
    }

    int left() {
        int n = 0;
        for (Pile p : cell) n += p.n;
        return n;
    }

    /** Two free tiles alike, or null. */
    int[] pair() {
        for (int a = 0; a < cell.length; a++) {
            if (cell[a].n == 0 || !free(a)) continue;
            for (int b = a + 1; b < cell.length; b++)
                if (cell[b].n > 0 && cell[b].c[0] == cell[a].c[0] && free(b)) return new int[]{a, b};
        }
        return null;
    }

    @Override boolean tap(Pile p, int i) {
        int a = Arrays.asList(cell).indexOf(p);
        if (i < 0 || a < 0 || p.n == 0) return false;
        if (!free(a)) {
            toast = t("That tile is blocked", "Questa tessera è bloccata");
            return false;
        }
        if (v[PICK] == a + 1) v[PICK] = 0;
        else if (v[PICK] != 0 && cell[v[PICK] - 1].c[0] == p.c[0]) {
            cell[v[PICK] - 1].n = p.n = 0;
            v[PICK] = 0;
        } else v[PICK] = a + 1;
        return true;
    }

    /** Choosing a tile is not a move, so undo steps only through pairs taken. */
    @Override boolean userTap(Pile p, int i) {
        String before = save();
        int left = left();
        if (!tap(p, i)) return false;
        if (left() != left) remember(before);
        return true;
    }

    @Override String actionLabel() { return t("Shuffle", "Mescola"); }

    /** Mixes the tiles left, again in a way that can be finished. */
    @Override boolean action() {
        int[] left = new int[cell.length];
        int n = 0;
        for (Pile p : cell) if (p.n > 0) left[n++] = p.c[0] & 63;
        if (n < 2) return false;
        Arrays.sort(left, 0, n);
        Pile pairs = new Pile(0, 0, 0, 0);
        for (int k = 0; k + 1 < n; k += 2) pairs.add(left[k]);
        shuffle(pairs);
        deal(Arrays.copyOf(pairs.c, pairs.n));
        v[PICK] = 0;
        return true;
    }

    @Override void hint() {
        if (won()) return;
        int[] two = pair();
        if (two == null) {
            v[PICK] = 0;
            toast = t("No pairs left: press Shuffle", "Non ci sono coppie: premi Mescola");
            return;
        }
        v[PICK] = two[0] + 1;
        mark(cell[two[0]], 0);
        mark(cell[two[1]], 0);
        toast = t("Tap the other lit tile", "Tocca l'altra tessera illuminata");
    }

    @Override boolean won() { return left() == 0; }

    @Override String status() {
        return t("Tiles left: ", "Tessere rimaste: ") + left() + (left() > 0 && pair() == null ? "   " + t("No pairs: press Shuffle", "Nessuna coppia: premi Mescola") : "");
    }

    boolean blocked(Pile p) {
        int a = Arrays.asList(cell).indexOf(p);
        return a >= 0 && !free(a);
    }

    @Override int tileFill(Pile p) { return v[PICK] > 0 && cell[v[PICK] - 1] == p ? 0xFFFFD54F : blocked(p) ? 0xFFCFC8B4 : 0xFFFFFDF6; }

    @Override int tileInk(Pile p) {
        int ink = INK[(p.c[0] & 63) / 12];
        return blocked(p) ? 0xFF000000 | ((ink & 0xFEFEFE) + (0xFFCFC8B4 & 0xFEFEFE)) >> 1 : ink;
    }

    @Override int tileShape(Pile p) { return Tris.SHAPE[(p.c[0] & 63) % 12]; }
}

/** Slide every number one way: two alike that meet become their double. A tile value is the power of two it shows. */
final class Doppio extends Game {
    static final int KEY = 40;
    static final String[] ARROW = {"←", "↑", "↓", "→"};
    static final int[] FILL = {0xFFFBF3DF, 0xFFF5DD9A, 0xFFE9C46A, 0xFFD9A441, 0xFFC8762B, 0xFFB5482A, 0xFF8F2D3A, 0xFF6A3FA0, 0xFF1F5FB8, 0xFF1C7A45, 0xFF123D2A};
    final int goal = new int[]{9, 10, 11}[level];
    final Pile[] cell = new Pile[16], key = new Pile[4];

    Doppio() {
        cols = 4;
        rows = 5.3f;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        slides = true;
        for (int i = 0; i < 16; i++) cell[i] = pile(i % 4, i / 4, 0, 0);
        // Left, up, down, right: for a finger that would rather tap than swipe.
        for (int d = 0; d < 4; d++) {
            key[d] = pile(d, 4.3f, 0, 0);
            key[d].add(KEY + d);
        }
        spawn();
        spawn();
    }

    @Override void layoutWide() {
        cols = 5.3f;
        rows = 4;
        for (int d = 0; d < 4; d++) key[d].at(4.3f, d);
    }

    int[] read() {
        int[] b = new int[16];
        for (int i = 0; i < 16; i++) b[i] = cell[i].n == 0 ? 0 : cell[i].c[0];
        return b;
    }

    static boolean shift(int[] b, int dir) { return shift(b, dir, new int[16]); }

    /** Slides and joins the numbers in b, and notes in to where each square's tile ends up. Returns false when nothing can move that way. */
    static boolean shift(int[] b, int dir, int[] to) {
        boolean moved = false;
        for (int line = 0; line < 4; line++) {
            int[] at = new int[4], out = new int[4];
            for (int k = 0; k < 4; k++) at[k] = dir == 0 ? line * 4 + k : dir == 3 ? line * 4 + 3 - k : dir == 1 ? k * 4 + line : (3 - k) * 4 + line;
            int n = 0, last = 0; // a tile made by joining does not join again in the same move
            for (int k = 0; k < 4; k++) {
                int x = b[at[k]];
                if (x == 0) continue;
                if (x == last) {
                    out[n - 1] = x + 1;
                    last = 0;
                } else {
                    out[n++] = x;
                    last = x;
                }
                to[at[k]] = at[n - 1];
            }
            for (int k = 0; k < 4; k++) {
                moved |= b[at[k]] != out[k];
                b[at[k]] = out[k];
            }
        }
        return moved;
    }

    /** Returns the square of the new tile, or -1 when the board is full. */
    int spawn() {
        ArrayList<Pile> empty = new ArrayList<>();
        for (Pile p : cell) if (p.n == 0) empty.add(p);
        if (empty.isEmpty()) return -1;
        Pile p = empty.get(rnd.nextInt(empty.size()));
        p.n = 1;
        p.c[0] = rnd.nextInt(10) == 0 ? 2 : 1;
        return Arrays.asList(cell).indexOf(p);
    }

    boolean play(int dir) {
        int[] b = read(), was = b.clone(), to = new int[16], arrivals = new int[16];
        if (result() != 0 || !shift(b, dir, to)) return false;
        for (int i = 0; i < 16; i++) {
            cell[i].n = b[i] == 0 ? 0 : 1;
            cell[i].c[0] = b[i];
        }
        // Tell the screen where each tile went: two tiles alike cannot be told apart from their numbers.
        glide = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            if (was[i] == 0) continue;
            glide.add(new int[]{i, to[i], was[i]});
            if (++arrivals[to[i]] == 2) glide.add(new int[]{-2, to[i], 0});
        }
        glide.add(new int[]{-1, spawn(), 0});
        return true;
    }

    @Override boolean tap(Pile p, int i) { return i >= 0 && in(key, p) && play(p.c[0] - KEY); }

    @Override boolean swipe(Pile p, int i, int dx, int dy) {
        String before = save();
        if (!play(dx < 0 ? 0 : dx > 0 ? 3 : dy < 0 ? 1 : 2)) return false;
        remember(before);
        return true;
    }

    int best() {
        int most = 0;
        for (int x : read()) most = Math.max(most, x);
        return most;
    }

    @Override int result() {
        if (best() >= goal) return 1;
        for (int d = 0; d < 4; d++) if (shift(read(), d)) return 0;
        return 2;
    }

    /** The way that leaves the most room and the most neighbours alike, keeping the largest number in a corner. */
    @Override void hint() {
        if (result() != 0) return;
        int way = -1, bestScore = Integer.MIN_VALUE;
        for (int d = 0; d < 4; d++) {
            int[] b = read();
            if (!shift(b, d)) continue;
            int score = 0, most = 0;
            for (int i = 0; i < 16; i++) {
                most = Math.max(most, b[i]);
                if (b[i] == 0) score += 10;
                if (b[i] != 0 && i % 4 < 3 && b[i] == b[i + 1]) score += 5;
                if (b[i] != 0 && i < 12 && b[i] == b[i + 4]) score += 5;
            }
            if (b[12] == most) score += 40;
            if (score > bestScore) {
                bestScore = score;
                way = d;
            }
        }
        mark(key[way], 0);
        toast = t("Slide this way", "Scorri da questa parte");
    }

    @Override String status() { return t("Goal: ", "Obiettivo: ") + (1 << goal) + "   " + t("Largest: ", "Più grande: ") + (1 << best()); }

    @Override int tileFill(Pile p) { return p.c[0] >= KEY ? 0xFF123D2A : FILL[Math.min(p.c[0], FILL.length) - 1]; }

    @Override int tileInk(Pile p) { return p.c[0] >= KEY || p.c[0] > 4 ? 0xFFFBF3DF : 0xFF1E2A24; }

    @Override String tileText(Pile p) { return p.c[0] >= KEY ? ARROW[p.c[0] - KEY] : String.valueOf(1 << p.c[0]); }
}

/** Drop pieces into columns against the computer: four in a row on a small board, or five on a larger one. */
final class InFila extends Game {
    static final int TURN = 0, OVER = 1, ME = 1, AI = 2, LINE = 4, DISC = 12;
    final int need, across, down;
    final Pile[] cell;
    /** Every run of squares that would win, as square numbers. */
    final ArrayList<int[]> lines = new ArrayList<>();

    InFila(int need) {
        this.need = need;
        across = need == 4 ? 7 : 9;
        down = need == 4 ? 6 : 7;
        cols = across;
        rows = down;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        slides = true;
        undoable = false;
        cell = new Pile[across * down];
        for (int i = 0; i < cell.length; i++) cell[i] = pile(i % across, i / across, 0, 0);
        int[][] ways = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        for (int y = 0; y < down; y++)
            for (int x = 0; x < across; x++)
                for (int[] w : ways) {
                    int ex = x + w[0] * (need - 1), ey = y + w[1] * (need - 1);
                    if (ex >= across || ey < 0 || ey >= down) continue;
                    int[] line = new int[need];
                    for (int k = 0; k < need; k++) line[k] = (y + w[1] * k) * across + x + w[0] * k;
                    lines.add(line);
                }
    }

    int[] read() {
        int[] b = new int[cell.length];
        for (int i = 0; i < b.length; i++) b[i] = cell[i].n == 0 ? 0 : cell[i].c[0] & 3;
        return b;
    }

    /** Where a piece dropped in this column comes to rest, or -1 when the column is full. */
    int land(int[] b, int col) {
        for (int y = down - 1; y >= 0; y--) if (b[y * across + col] == 0) return y * across + col;
        return -1;
    }

    /** The winning line through square at, or null. */
    int[] line(int[] b, int at) {
        for (int[] l : lines) {
            boolean through = false, all = true;
            for (int s : l) {
                through |= s == at;
                all &= b[s] == b[at];
            }
            if (through && all) return l;
        }
        return null;
    }

    /** How good the table is for the side given: open lines count for more the fuller they are. */
    int eval(int[] b, int who) {
        int score = 0;
        for (int[] l : lines) {
            int mine = 0, theirs = 0;
            for (int s : l) {
                if (b[s] == who) mine++;
                else if (b[s] != 0) theirs++;
            }
            if (theirs == 0) score += 1 << mine * 3;
            if (mine == 0) score -= 1 << theirs * 3;
        }
        return score;
    }

    int search(int[] b, int who, int depth, int alpha, int beta) {
        if (depth == 0) return eval(b, who);
        int best = -10000000;
        boolean any = false;
        for (int k = 0; k < across; k++) {
            int at = land(b, column(k));
            if (at < 0) continue;
            any = true;
            b[at] = who;
            int s = line(b, at) != null ? 1000000 + depth : -search(b, 3 - who, depth - 1, -beta, -alpha);
            b[at] = 0;
            best = Math.max(best, s);
            alpha = Math.max(alpha, s);
            if (alpha >= beta) break;
        }
        return any ? best : 0;
    }

    /** Columns from the middle outward, where the good moves usually are. */
    int column(int k) { return across / 2 + (k % 2 == 0 ? k / 2 : -(k + 1) / 2); }

    int choose(int who, int depth) {
        int[] b = read();
        int best = -1, bestScore = Integer.MIN_VALUE;
        for (int k = 0; k < across; k++) {
            int col = column(k), at = land(b, col);
            if (at < 0) continue;
            b[at] = who;
            int s = (line(b, at) != null ? 2000000 : -search(b, 3 - who, depth - 1, -10000000, 10000000)) + noise();
            b[at] = 0;
            if (slack()) s = rnd.nextInt(1000);
            if (s > bestScore) {
                bestScore = s;
                best = col;
            }
        }
        return best;
    }

    void drop(int col, int who) {
        int[] b = read();
        int at = land(b, col);
        b[at] = who;
        cell[at].n = 1;
        cell[at].c[0] = who;
        fallIn = true;
        int[] won = line(b, at);
        if (won != null) {
            for (int s : won) cell[s].c[0] |= LINE;
            v[OVER] = who;
        } else {
            boolean full = true;
            for (int top = 0; top < across; top++) full &= b[top] != 0;
            if (full) v[OVER] = 3;
        }
        v[TURN] = who == ME ? 1 : 0;
    }

    @Override boolean tap(Pile p, int i) {
        int at = Arrays.asList(cell).indexOf(p);
        if (v[OVER] != 0 || v[TURN] != 0 || at < 0 || land(read(), at % across) < 0) return false;
        drop(at % across, ME);
        return true;
    }

    @Override boolean aiStep() {
        if (v[OVER] == 0 && v[TURN] == 1) drop(choose(AI, new int[]{1, 3, 4}[level]), AI);
        return false;
    }

    @Override void hint() {
        if (v[OVER] != 0 || v[TURN] != 0) {
            toast = waitTurn();
            return;
        }
        mark(cell[land(read(), choose(ME, 2))], 0);
        toast = t("Drop a piece in this column", "Metti una pedina in questa colonna");
    }

    @Override int result() { return v[OVER]; }

    @Override String status() { return v[OVER] != 0 ? "" : v[TURN] == 0 ? t("Your turn: you are red", "Tocca a te: sei il rosso") : t("The computer is thinking", "Il computer pensa"); }

    @Override int tileFill(Pile p) { return (p.c[0] & LINE) != 0 ? 0xFFFFFDF6 : 0xFF1F3F86; }

    @Override int tileInk(Pile p) { return (p.c[0] & 3) == ME ? 0xFFD32F2F : 0xFFF2B600; }

    @Override int tileShape(Pile p) { return DISC; }
}

/**
 * Italian draughts against the computer. Square value: 1 the player's man, 2 the player's king, 3 the computer's man, 4 its king.
 * The player's pieces move up the board. A move is {from, to, then every square captured}.
 */
final class Dama extends Game {
    static final int TURN = 0, PICK = 1, OVER = 2, QUIET = 3;
    final Pile[] cell = new Pile[64];

    Dama() {
        cols = rows = 8;
        cardWidth = .98f;
        cardRatio = 1;
        center = true;
        tiles = true;
        slides = true;
        undoable = false;
        for (int i = 0; i < 64; i++) {
            cell[i] = pile(i % 8, i / 8, 0, 0);
            boolean dark = (i / 8 + i % 8) % 2 == 0; // each player has a dark corner on the right
            cell[i].slot = dark;
            if (dark && (i / 8 < 3 || i / 8 > 4)) cell[i].add(i / 8 < 3 ? 3 : 1);
        }
    }

    static int owner(int piece) { return piece == 0 ? 0 : piece <= 2 ? 1 : 2; }
    static boolean king(int piece) { return piece == 2 || piece == 4; }

    int[] read() {
        int[] b = new int[64];
        for (int i = 0; i < 64; i++) b[i] = cell[i].n == 0 ? 0 : cell[i].c[0];
        return b;
    }

    static void jumps(int[] b, int from, int at, ArrayList<Integer> taken, ArrayList<int[]> out) {
        int piece = b[from];
        boolean more = false;
        for (int d = 0; d < 4; d++) {
            int dr = d < 2 ? -1 : 1, dc = d % 2 == 0 ? -1 : 1;
            if (!king(piece) && dr != (piece == 1 ? -1 : 1)) continue;
            int r = at / 8 + dr * 2, c = at % 8 + dc * 2;
            if (r < 0 || r > 7 || c < 0 || c > 7) continue;
            int mid = (at / 8 + dr) * 8 + at % 8 + dc, land = r * 8 + c, victim = b[mid];
            if (victim == 0 || owner(victim) == owner(piece) || taken.contains(mid) || (b[land] != 0 && land != from)) continue;
            if (!king(piece) && king(victim)) continue; // a man cannot take a king
            more = true;
            taken.add(mid);
            jumps(b, from, land, taken, out);
            taken.remove(taken.size() - 1);
        }
        if (more || taken.isEmpty()) return;
        int[] m = new int[2 + taken.size()];
        m[0] = from;
        m[1] = at;
        for (int k = 0; k < taken.size(); k++) m[2 + k] = taken.get(k);
        out.add(m);
    }

    static int kings(int[] b, int[] m) {
        int n = 0;
        for (int k = 2; k < m.length; k++) if (king(b[m[k]])) n++;
        return n;
    }

    /** Every legal move. Capturing is compulsory: the most pieces, then with a king, then the most kings. */
    static ArrayList<int[]> moves(int[] b, int side) {
        ArrayList<int[]> caps = new ArrayList<>(), out = new ArrayList<>();
        for (int s = 0; s < 64; s++) if (owner(b[s]) == side) jumps(b, s, s, new ArrayList<>(), caps);
        if (!caps.isEmpty()) {
            int best = 0;
            for (int[] m : caps) best = Math.max(best, rank(b, m));
            for (int[] m : caps) if (rank(b, m) == best) out.add(m);
            return out;
        }
        for (int s = 0; s < 64; s++) {
            if (owner(b[s]) != side) continue;
            for (int d = 0; d < 4; d++) {
                int dr = d < 2 ? -1 : 1, dc = d % 2 == 0 ? -1 : 1, r = s / 8 + dr, c = s % 8 + dc;
                if (!king(b[s]) && dr != (side == 1 ? -1 : 1)) continue;
                if (r >= 0 && r < 8 && c >= 0 && c < 8 && b[r * 8 + c] == 0) out.add(new int[]{s, r * 8 + c});
            }
        }
        return out;
    }

    private static int rank(int[] b, int[] m) { return m.length * 100 + (king(b[m[0]]) ? 50 : 0) + kings(b, m); }

    static void apply(int[] b, int[] m) {
        int piece = b[m[0]];
        b[m[0]] = 0;
        for (int k = 2; k < m.length; k++) b[m[k]] = 0;
        b[m[1]] = piece == 1 && m[1] < 8 ? 2 : piece == 3 && m[1] >= 56 ? 4 : piece;
    }

    static int eval(int[] b, int side) {
        int score = 0;
        for (int s = 0; s < 64; s++) {
            if (b[s] == 0) continue;
            int worth = king(b[s]) ? 260 : 100 + 4 * (b[s] == 1 ? 7 - s / 8 : s / 8);
            score += owner(b[s]) == side ? worth : -worth;
        }
        return score;
    }

    static int search(int[] b, int side, int depth, int alpha, int beta) {
        ArrayList<int[]> list = moves(b, side);
        if (list.isEmpty()) return -100000 - depth;
        if (depth == 0) return eval(b, side);
        int best = -1000000;
        for (int[] m : list) {
            int[] next = b.clone();
            apply(next, m);
            best = Math.max(best, -search(next, 3 - side, depth - 1, -beta, -alpha));
            alpha = Math.max(alpha, best);
            if (alpha >= beta) break;
        }
        return best;
    }

    int[] choose(int side, int depth) {
        int[] b = read(), best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] m : moves(b, side)) {
            int[] next = b.clone();
            apply(next, m);
            int s = slack() ? rnd.nextInt(1000) : -search(next, 3 - side, depth - 1, -1000000, 1000000) + noise();
            if (s > bestScore) {
                bestScore = s;
                best = m;
            }
        }
        return best;
    }

    void play(int[] m) {
        int[] b = read();
        v[QUIET] = m.length > 2 || !king(b[m[0]]) ? 0 : v[QUIET] + 1;
        int side = owner(b[m[0]]);
        apply(b, m);
        for (int i = 0; i < 64; i++) {
            cell[i].n = b[i] == 0 ? 0 : 1;
            cell[i].c[0] = b[i];
        }
        v[PICK] = 0;
        v[TURN] = side == 1 ? 1 : 0;
        if (moves(b, 3 - side).isEmpty()) v[OVER] = side;
        else if (v[QUIET] >= 40) v[OVER] = 3; // only kings wandering: nobody is going to win
    }

    @Override boolean tap(Pile p, int i) {
        int s = Arrays.asList(cell).indexOf(p), pick = v[PICK] - 1;
        if (v[OVER] != 0 || v[TURN] != 0 || s < 0) return false;
        int[] b = read();
        ArrayList<int[]> list = moves(b, 1);
        for (int[] m : list)
            if (m[0] == pick && m[1] == s) {
                play(m);
                return true;
            }
        if (owner(b[s]) != 1 || pick == s || list.isEmpty()) return false;
        for (int[] m : list)
            if (m[0] == s) {
                v[PICK] = s + 1;
                return true;
            }
        toast = list.get(0).length > 2 ? t("You must capture", "Devi mangiare") : t("This piece cannot move", "Questa pedina non può muoversi");
        return false;
    }

    @Override boolean aiStep() {
        if (v[OVER] == 0 && v[TURN] == 1) play(choose(2, new int[]{1, 3, 5}[level]));
        return false;
    }

    @Override void hint() {
        if (v[OVER] != 0 || v[TURN] != 0) {
            toast = waitTurn();
            return;
        }
        int[] m = choose(1, 3);
        v[PICK] = m[0] + 1;
        mark(cell[m[1]], 0);
        toast = t("Move the gold piece to the lit square", "Sposta la pedina dorata sulla casella illuminata");
    }

    /** The squares the chosen piece can go to. */
    @Override boolean ringed(Pile p) {
        if (v[PICK] == 0 || v[TURN] != 0 || v[OVER] != 0) return false;
        int s = Arrays.asList(cell).indexOf(p);
        for (int[] m : moves(read(), 1)) if (m[0] == v[PICK] - 1 && m[1] == s) return true;
        return false;
    }

    int count(int side) {
        int n = 0;
        for (int x : read()) if (owner(x) == side) n++;
        return n;
    }

    @Override int result() { return v[OVER]; }

    @Override String status() {
        return t("You ", "Tu ") + count(1) + " - " + count(2) + (v[OVER] != 0 ? "" : "   " + (v[TURN] == 0 ? t("Your move: you are white", "Tocca a te: hai le bianche") : t("The computer is thinking", "Il computer pensa")));
    }

    @Override int tileFill(Pile p) { return v[PICK] > 0 && cell[v[PICK] - 1] == p ? 0xFFFFC107 : 0x2A000000; }

    @Override int tileInk(Pile p) { return owner(p.c[0]) == 1 ? 0xFFFBF3DF : 0xFFD32F2F; }

    @Override int tileShape(Pile p) { return king(p.c[0]) ? 6 : InFila.DISC; }
}

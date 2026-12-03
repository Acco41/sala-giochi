package com.salagiochi;

/** A picture cut into rectangles and mixed up. Swap pieces until each one is home. No Android imports. */
final class Jigsaw extends Game {
    static final int PIC = 0, PICK = 1;
    /** The picture for the next new game: 0 and up are built in, below 0 are the player's own photos. */
    static int nextPic;
    /** Whether that picture is wider than tall, which chooses between the ids "jigsaw" and "jigsaww". */
    static boolean nextWide;
    final boolean wide;
    final int across, down;
    /** Cell i is the home of piece i, counted along the rows. */
    final Pile[] cell;
    private boolean swapped;

    Jigsaw(boolean wide) {
        this.wide = wide;
        int few = new int[]{4, 6, 8}[level], many = new int[]{6, 8, 12}[level];
        across = wide ? many : few;
        down = wide ? few : many;
        tiles = slides = center = true;
        idMask = 0xFF00; // 96 pieces do not fit in the six bits a card uses, so the piece number sits above the flags
        cardWidth = 1; // pieces touch
        cardRatio = (wide ? 3f : 4f) / down / ((wide ? 4f : 3f) / across); // the whole picture is 3 by 4, or 4 by 3
        cols = across + .2f;
        rows = down * cardRatio + .2f;
        cell = new Pile[across * down];
        Pile deck = new Pile(0, 0, 0, 0);
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile(.1f + i % across, .1f + i / across * cardRatio, 0, 0);
            cell[i].slot = false;
            deck.add(i << 8 | UP);
        }
        shuffle(deck);
        if (deck.c[0] == UP) { // piece 0 at home: move it, so no deal starts finished
            deck.c[0] = deck.c[1];
            deck.c[1] = UP;
        }
        for (int i = 0; i < cell.length; i++) cell[i].add(deck.c[i]);
        v[PIC] = nextPic;
    }

    @Override void layoutWide() {
        if (cols >= rows) return;
        float shift = (rows - cols) / 2;
        cols = rows;
        for (Pile p : cell) p.at(p.x + shift, p.y);
    }

    int piece(Pile p) { return p.c[0] >> 8; }

    boolean home(Pile p) { return piece(p) == piles.indexOf(p); }

    void swap(Pile a, Pile b) {
        int x = a.c[0];
        a.c[0] = b.c[0];
        b.c[0] = x;
        v[PICK] = 0;
        swapped = true;
    }

    /** A piece that is home stays there. */
    @Override boolean canGrab(Pile p, int i) { return i >= 0 && result() == 0 && !home(p); }

    @Override boolean canDrop(Pile a, int i, Pile b) { return a != b && !home(b); }

    @Override boolean tap(Pile p, int i) {
        if (!canGrab(p, i)) return false;
        int at = piles.indexOf(p) + 1;
        if (v[PICK] == 0 || home(cell[v[PICK] - 1])) v[PICK] = at;
        else if (v[PICK] == at) v[PICK] = 0;
        else swap(cell[v[PICK] - 1], p);
        return true;
    }

    /** Only a swap can be undone, not picking a piece. */
    @Override boolean userTap(Pile p, int i) {
        String before = save();
        swapped = false;
        if (!tap(p, i)) return false;
        if (swapped) remember(before);
        return true;
    }

    @Override boolean userDrop(Pile a, int i, Pile b) {
        if (!canGrab(a, i) || !canDrop(a, i, b)) return false;
        remember(save());
        swap(a, b);
        return true;
    }

    int placed() {
        int n = 0;
        for (Pile p : cell) if (home(p)) n++;
        return n;
    }

    @Override boolean won() { return placed() == cell.length; }

    @Override String status() { return t("Pieces in place: ", "Pezzi a posto: ") + placed() + "/" + cell.length; }

    @Override boolean selected(Pile p, int i) { return v[PICK] - 1 == piles.indexOf(p); }

    /** Picks the first piece out of place and lights up its home. */
    @Override void hint() {
        for (Pile p : cell) {
            if (home(p)) continue;
            v[PICK] = piles.indexOf(p) + 1;
            mark(p, 0);
            mark(cell[piece(p)], 0);
            toast = t("Tap the lit place to put the piece there", "Tocca il posto illuminato per metterci il pezzo");
            return;
        }
    }

    /** Shown only when the picture is missing. */
    @Override int tileFill(Pile p) { return 0xFFFFFDF6; }
    @Override int tileInk(Pile p) { return 0xFF1E2A24; }
    @Override String tileText(Pile p) { return String.valueOf(piece(p) + 1); }
}

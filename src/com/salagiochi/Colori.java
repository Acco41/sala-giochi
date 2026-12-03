package com.salagiochi;

/**
 * Colour by number: a mosaic of squares, each numbered with the crayon that fills it. Easy is a small drawing from PICS.
 * Normal and Hard are a painting or photo, which the screen hands to picture(). No Android imports.
 */
final class Colori extends Game {
    static final int PICK = 0, PIC = 1, ACROSS = 2, DOWN = 3, DONE = UP, CRAYON = SEL;
    /** One letter per crayon in the pictures below. Crayon numbers start at 1. */
    static final String CODES = "roygsbpnkw";
    static final int[] COLOR = {0xFFD32F2F, 0xFFF57C00, 0xFFFDD835, 0xFF43A047, 0xFF81D4FA, 0xFF1E5AA8, 0xFFF48FB1, 0xFF795548, 0xFF2B2B2B, 0xFFFFFFFF};
    /** The Easy drawings: English name, Italian name, then the rows. A dot is bare table. A drawing is square, at most 14 a side. */
    static final String[][] PICS = {
            {"Heart", "Cuore",
                    ".rrr..rrr.",
                    "rrprrrrrrr",
                    "rpprrrrrrr",
                    "rrrrrrrrrr",
                    "rrrrrrrrrr",
                    ".rrrrrrrr.",
                    "..rrrrrr..",
                    "...rrrr...",
                    "....rr....",
                    ".........."},
            {"Tulip", "Tulipano",
                    "..r.rr.r..",
                    "..rrrrrr..",
                    "..rrrrrr..",
                    "..rrrrrr..",
                    "...rrrr...",
                    "....gg....",
                    ".g..gg..g.",
                    ".gg.gg.gg.",
                    "..gggggg..",
                    "....gg...."},
            {"Mushroom", "Fungo",
                    "...rrrr...",
                    "..rrwwrr..",
                    ".rrrwwrrr.",
                    "rwwrrrrwwr",
                    "rwwrrrrwwr",
                    "rrrrrrrrrr",
                    "...wwww...",
                    "...wwww...",
                    "...wwww...",
                    ".gggggggg."},
            {"Chick", "Pulcino",
                    "..........",
                    "...yyyy...",
                    "..yyyyyy..",
                    "..ykyyyyoo",
                    "..yyyyyy..",
                    ".yyyyyyyy.",
                    "yyyyyyyyy.",
                    ".yyyyyyyy.",
                    "..yyyyyy..",
                    "...o..o..."},
            {"House", "Casa",
                    ".....rr.....",
                    "....rrrr..n.",
                    "...rrrrrr.n.",
                    "..rrrrrrrrn.",
                    ".rrrrrrrrrr.",
                    "rrrrrrrrrrrr",
                    ".yyyyyyyyyy.",
                    ".yssyyyyssy.",
                    ".yssynnyssy.",
                    ".yyyynnyyyy.",
                    ".yyyynnyyyy.",
                    "gggggggggggg"},
            {"Butterfly", "Farfalla",
                    "...k....k...",
                    "....k..k....",
                    ".bb..kk..bb.",
                    "bbbb.kk.bbbb",
                    "bssbbkkbbssb",
                    "bssbbkkbbssb",
                    "bbbbbkkbbbbb",
                    ".bbb.kk.bbb.",
                    ".ppp.kk.ppp.",
                    "pppppkkppppp",
                    "pyypp..ppyyp",
                    ".ppp....ppp."},
            {"Cat", "Gatto",
                    ".o........o.",
                    ".oo......oo.",
                    ".opo....opo.",
                    ".oooooooooo.",
                    "oooooooooooo",
                    "oogkoooogkoo",
                    "oogkoooogkoo",
                    "oooooppooooo",
                    "oooowppwoooo",
                    "ooowwwwwwooo",
                    ".oooowwoooo.",
                    "..oooooooo.."},
            {"Sailing boat", "Barca a vela",
                    ".....n......",
                    ".....nw.....",
                    "....rnww....",
                    "...rrnwww...",
                    "..rrrnwwww..",
                    ".rrrrnwwwww.",
                    ".....n......",
                    "nnnnnnnnnnnn",
                    ".nnnnnnnnnn.",
                    "..nnnnnnnn..",
                    "bbsbbbbsbbbs",
                    "sbbbsbbbbsbb"},
            {"Sunflower", "Girasole",
                    "....y.yy.y....",
                    "..yyyyyyyyyy..",
                    "..yyynnnnyyy..",
                    ".yyynnnnnnyyy.",
                    "yyynnonnonnyyy",
                    ".yynnnnnnnnyy.",
                    "yyynnonnonnyyy",
                    ".yyynnnnnnyyy.",
                    "..yyynnnnyyy..",
                    "..yyyyyyyyyy..",
                    "....y.gg.y....",
                    "...ggggg......",
                    "......ggggg...",
                    "......gg......"},
            {"Fish", "Pesce",
                    "..s...........",
                    "....s.........",
                    ".....oooo.....",
                    "...ooowwooo..o",
                    "..oooowwoooooo",
                    ".okooowwoowooo",
                    ".ooooowwoowooo",
                    "..oooowwoooooo",
                    "...ooowwooo..o",
                    ".....oooo.....",
                    "..............",
                    ".g.......g....",
                    ".gg.g...gg..g.",
                    "yyyyyyyyyyyyyy"},
            {"Apple tree", "Melo",
                    "....gggggg....",
                    "..gggggggggg..",
                    ".gggrgggggrgg.",
                    "gggggggrgggggg",
                    "ggrggggggggrgg",
                    "ggggggrggggggg",
                    ".ggggggggrggg.",
                    "..gggggggggg..",
                    "....ggnngg....",
                    "......nn......",
                    "......nn......",
                    "......nn......",
                    ".....nnnn.....",
                    "gggggggggggggg"},
            {"Rainbow", "Arcobaleno",
                    "..............",
                    "....rrrrrr....",
                    "..rrroooorrr..",
                    ".rrooyyyyoorr.",
                    ".rooyyggyyoor.",
                    "rroyggbbggyorr",
                    "royygb..bgyyor",
                    "roygb....bgyor",
                    "roygb....bgyor",
                    "wwwwb....bwwww",
                    "wwwwww..wwwwww",
                    ".wwww....wwww.",
                    "..............",
                    "gggggggggggggg"}};

    private static int last = -1;
    /** For a picture cut into areas, by level: the smallest area in pixels, and the most areas, which is also the piles a save holds. */
    static final int[] LEAST = {300, 120, 45}, MOST = {150, 400, 800};
    /** True for Paint by Numbers: the picture is areas of any shape, found by Regions, and each cell is one area. */
    final boolean areas;
    /** Squares on the short side of a painting. The long side has a third more. */
    final int side = new int[]{0, 30, 45}[level];
    /** Crayons in a row. */
    final int per = level == 0 ? 5 : 8;
    /** Easy keeps room for the largest drawing, so every save has the same piles. A smaller drawing leaves the rest hidden. */
    final Pile[] cell, crayon = new Pile[new int[]{10, 16, 24}[level]];

    Colori(boolean areas) {
        this.areas = areas;
        cell = new Pile[areas ? MOST[level] : level == 0 ? 196 : side * side * 4 / 3];
        tiles = paints = center = true;
        undoable = false;
        cardRatio = 1;
        cardWidth = .96f;
        for (int i = 0; i < cell.length; i++) cell[i] = pile(0, 0, 0, 0);
        for (int k = 0; k < crayon.length; k++) crayon[k] = pile(0, 0, 0, 0);
        if (level == 0 && !areas) {
            int pic;
            do pic = rnd.nextInt(PICS.length);
            while (pic == last); // not the same drawing twice running
            last = pic;
            int size = PICS[pic].length - 2;
            int[] colour = new int[size * size];
            for (int i = 0; i < colour.length; i++) colour[i] = CODES.indexOf(PICS[pic][2 + i / size].charAt(i % size)) + 1;
            set(pic, size, 0, colour, COLOR);
        } else { // random colours, until the screen brings the picture. The desktop checks play these.
            int[] colour = new int[areas ? cell.length / 2 : cell.length], rgb = new int[crayon.length];
            for (int i = 0; i < colour.length; i++) colour[i] = rnd.nextInt(crayon.length) + 1;
            for (int k = 0; k < rgb.length; k++) rgb[k] = 0xFF000000 | rnd.nextInt(1 << 24);
            set(0, areas ? 480 : side, areas ? 640 : 0, colour, rgb);
        }
    }

    /**
     * Starts a picture: the crayon number of each square along the rows, or of each area, 0 for none, and the colour of each crayon.
     * For squares, across is how many make a row. For areas, across and down are the picture's size in pixels.
     */
    void set(int pic, int across, int down, int[] colour, int[] rgb) {
        v[PIC] = pic;
        v[ACROSS] = across;
        v[DOWN] = down;
        for (int i = 0; i < cell.length; i++) {
            cell[i].n = 0;
            cell[i].add(i < colour.length ? colour[i] : 0);
        }
        for (int k = 0; k < crayon.length; k++) {
            crayon[k].n = 0;
            crayon[k].add(k + 1 | CRAYON);
            crayon[k].add(rgb[k]); // kept in the pile, so a save holds its own colours
        }
        v[PICK] = next();
        lay(false);
    }

    /**
     * Starts a painting or photo from its pixels. The middle is cut to 3 by 4, or 4 by 3 when it is wider than tall,
     * each square takes the average colour of its part, and the crayons are the colours that serve those squares best.
     */
    void picture(int pic, int[] px, int w, int h) {
        boolean wide = w > h;
        int across = wide ? side * 4 / 3 : side, down = cell.length / across;
        int cutW = Math.min(w, h * across / down), cutH = cutW * down / across, x0 = (w - cutW) / 2, y0 = (h - cutH) / 2;
        int[] cut = new int[cutW * cutH];
        for (int y = 0; y < cutH; y++) System.arraycopy(px, (y0 + y) * w + x0, cut, y * cutW, cutW);
        int[] sq = Regions.shrink(cut, cutW, cutH, across, down), rgb = Regions.palette(sq, crayon.length);
        for (int i = 0; i < sq.length; i++) sq[i] = Regions.nearest(sq[i], rgb) + 1;
        set(pic, across, 0, sq, rgb);
    }

    /** Starts a picture cut into areas. An area too thin to tap starts coloured, so it reads as a drawn line. So does white, which is the paper. */
    void areas(int pic, Regions r) {
        int[] colour = new int[Math.min(r.n, cell.length)];
        for (int i = 0; i < colour.length; i++) colour[i] = r.colour[i] | (r.room[i] < Regions.THIN || Regions.light(r.rgb[r.colour[i] - 1]) >= 2450 ? DONE : 0);
        set(pic, r.w, r.h, colour, r.rgb);
    }

    /** Whether a loaded save belongs to these areas. It does not when the picture is gone or was cut differently. */
    boolean fits(Regions r) {
        if (r.n > cell.length || r.w != v[ACROSS] || r.h != v[DOWN]) return false;
        for (int i = 0; i < cell.length; i++) if ((cell[i].c[0] & ~DONE) != (i < r.n ? r.colour[i] : 0)) return false;
        return true;
    }

    int across() { return v[ACROSS]; }

    int down() { return (level == 0 ? across() * across() : cell.length) / across(); }

    /** Positions come from the saved state, because a save may hold a picture of another shape than the one the constructor made. */
    private void lay(boolean wide) {
        // Areas are not piles on the table: the screen draws the picture inside a frame 40 units on its long side.
        float across = areas ? Math.min(40, 40f * v[ACROSS] / v[DOWN]) : across(), down = areas ? Math.min(40, 40f * v[DOWN] / v[ACROSS]) : down();
        int lines = (crayon.length + per - 1) / per;
        float big = (wide ? down : across) / per;
        if (level > 0 || areas) {
            zoomW = across;
            zoomH = down;
        }
        if (areas) zoomMost = 8;
        cols = wide ? across + .3f + lines * big : across;
        rows = wide ? down : down + .3f + lines * big;
        for (int i = 0; i < cell.length; i++) {
            cell[i].x = !areas && i < across() * down() ? i % across() : -1;
            cell[i].y = areas ? 0 : i / across();
        }
        for (int k = 0; k < crayon.length; k++) {
            crayon[k].size = big;
            crayon[k].x = wide ? across + .3f + k / per * big : k % per * big;
            crayon[k].y = wide ? k % per * big : down + .3f + k / per * big;
        }
    }

    /** The crayons stand beside the picture, in columns. */
    @Override void layoutWide() { lay(true); }

    // ponytail: assumes a save is loaded before the screen first asks for a layout, which is how GameActivity opens one. There is no Undo to load later.
    @Override void load(String s) {
        super.load(s);
        lay(false);
    }

    /** Squares still waiting for this crayon. */
    int left(int colour) {
        int n = 0;
        for (Pile p : cell) if (p.c[0] == colour) n++;
        return n;
    }

    int left() {
        int n = 0;
        for (Pile p : cell) if (p.c[0] != 0 && (p.c[0] & DONE) == 0) n++;
        return n;
    }

    /** The lowest crayon that still has squares to fill, or 0. */
    int next() {
        for (int k = 1; k <= crayon.length; k++) if (left(k) > 0) return k;
        return 0;
    }

    int rgb(int colour) { return crayon[colour - 1].c[1]; }

    /** A square that the crayon in hand can colour. The screen colours along a stroke that starts on one, and moves a zoomed picture otherwise. */
    @Override boolean canGrab(Pile p, int i) { return v[PICK] != 0 && p.c[0] == v[PICK]; }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || result() != 0) return false;
        int c = p.c[0];
        if ((c & CRAYON) != 0) {
            c &= ~CRAYON;
            if (c == v[PICK] || left(c) == 0) return false;
            v[PICK] = c;
            return true;
        }
        if (c == 0 || (c & DONE) != 0) return false;
        if (c != v[PICK]) {
            toast = (areas ? t("That area takes colour ", "Quella zona vuole il colore ") : t("That square takes colour ", "Quel quadretto vuole il colore ")) + c;
            return false;
        }
        p.c[0] |= DONE;
        if (left(c) == 0) v[PICK] = next(); // a crayon with nothing left hands over to the next one
        return true;
    }

    @Override boolean won() { return left() == 0; }

    @Override String status() {
        if (!won()) return (areas ? t("Areas left: ", "Zone da colorare: ") : t("Squares left: ", "Quadretti da colorare: ")) + left();
        if (areas) return t("Every area is coloured", "Tutte le zone sono colorate");
        return level == 0 ? t(PICS[v[PIC]][0], PICS[v[PIC]][1]) : t("Every square is coloured", "Tutti i quadretti sono colorati");
    }

    @Override boolean selected(Pile p, int i) { return p.c[0] == (v[PICK] | CRAYON); }

    @Override void hint() {
        if (result() != 0) return;
        if (left(v[PICK]) == 0) v[PICK] = next();
        for (Pile p : cell)
            if (p.c[0] == v[PICK]) {
                mark(p, 0);
                toast = areas ? t("Colour the lit area", "Colora la zona illuminata") : t("Colour the lit square", "Colora il quadretto illuminato");
                return;
            }
    }

    @Override int tileFill(Pile p) {
        int c = p.c[0];
        if (c == 0) return 0;
        if ((c & CRAYON) != 0) return left(c & ~CRAYON) == 0 ? p.c[1] & 0x40FFFFFF : p.c[1]; // a crayon with no work fades
        if ((c & DONE) != 0) return rgb(c & ~DONE);
        return c == v[PICK] ? PICKED : faint(c);
    }

    /** Squares and areas for the crayon in hand stand out in pale blue, which no grey of the faint picture comes near. */
    static final int PICKED = 0xFFA9CBEA;

    /** The picture shows in pale grey under the numbers, as light or dark as each colour is, and takes its colours as the player paints. It stays pale so the numbers read. */
    int faint(int colour) {
        // The darkest crayon gives the darkest grey and the lightest the lightest, or a dull painting would show as one flat grey.
        int low = 2550, high = 0;
        for (Pile p : crayon) {
            low = Math.min(low, Regions.light(p.c[1]));
            high = Math.max(high, Regions.light(p.c[1]));
        }
        int grey = 150 + (Regions.light(rgb(colour)) - low) * 100 / Math.max(1, high - low);
        return 0xFF000000 | grey * 0x010101;
    }

    @Override int tileInk(Pile p) {
        int rgb = tileFill(p);
        return ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 10 > 140 ? 0xFF1E2A24 : 0xFFFFFFFF;
    }

    /** A painted square loses its number, and so does a crayon with nothing left to fill. */
    @Override String tileText(Pile p) {
        int c = p.c[0];
        if ((c & CRAYON) != 0) return left(c & ~CRAYON) > 0 ? String.valueOf(c & ~CRAYON) : "";
        return c == 0 || (c & DONE) != 0 ? "" : String.valueOf(c);
    }
}

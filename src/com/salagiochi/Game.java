package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/** Shared table model. No Android imports, so rules can be tested on the desktop JVM. */
abstract class Game {
    static boolean IT;
    static Random rnd = new Random();
    static final int UP = 64, SEL = 128;

    /** Card = suit*13 + rank-1, plus UP when face up. Suits: 0 spades, 1 hearts, 2 clubs, 3 diamonds. */
    static int suit(int c) { return (c & 63) / 13; }
    static int rank(int c) { return (c & 63) % 13 + 1; }
    static boolean red(int c) { return suit(c) % 2 == 1; }
    static boolean up(int c) { return (c & UP) != 0; }
    /** Jokers are ids 52 and 53, so suit() gives 4. */
    static boolean joker(int c) { return (c & 63) >= 52; }
    static String t(String en, String it) { return IT ? it : en; }

    /** Positions and fan offsets are in card-width units. x < 0 means the pile is not drawn. */
    static final class Pile {
        float x, y, dx, dy;
        /** Right limit for the fan, in card widths. 0 means the screen edge. */
        float maxX;
        /** Bottom limit for the fan, in card widths. 0 means the screen edge. */
        float maxY;
        /** Cards per row when the pile needs several rows. 0 means one row. */
        int wrap;
        /** When set, only the last this many cards spread out. Older ones sit in a stack under them. */
        int fan;
        boolean slot = true;
        /** Draws the badge high on the top card, where a row of piles below does not cover it. */
        boolean badgeHigh;
        /** Tile size as a multiple of the usual one. */
        float size = 1;
        final int[] c = new int[110];
        int n;

        Pile(float x, float y, float dx, float dy) { this.x = x; this.y = y; this.dx = dx; this.dy = dy; }
        /** Moves the pile, leaving a hidden pile hidden. */
        void at(float newX, float newY) {
            if (x < 0) return;
            x = newX;
            y = newY;
        }
        int top() { return c[n - 1]; }
        void add(int v) { c[n++] = v; }
        int pop() { return c[--n]; }
        int removeAt(int i) {
            int v = c[i];
            System.arraycopy(c, i + 1, c, i, --n - i);
            return v;
        }
    }

    final ArrayList<Pile> piles = new ArrayList<>();
    final ArrayList<String> history = new ArrayList<>();
    /** All game-specific state lives here, so save/undo need no per-game code. */
    final int[] v = new int[16];
    float cols = 7, rows = 8;
    /** Card width as a share of a column. */
    float cardWidth = .94f;
    /** Card height as a multiple of its width. */
    float cardRatio = 1.4f;
    /** Sudoku and Minesweeper: piles are square cells drawn from the tile methods. Nothing slides or drags. */
    boolean tiles;
    /** Tiles that slide between piles like cards do. */
    boolean slides;
    /** Tiles drawn with a dark edge, for tiles that lie on other tiles. */
    boolean edges;
    /** Colouring: every tile the finger crosses is tapped at once, and a selected tile gets a ring. */
    boolean paints;
    /** When above zero, tiles of the usual size can be zoomed and moved inside this many columns and rows from the corner. Larger tiles stay put. */
    float zoomW, zoomH;
    /** How far the picture may be zoomed. 0 lets the screen choose from the tile size. */
    float zoomMost;
    /** Briscola: face-up cards use the Piacentine images. Jack, queen and king stand for Fante, Cavallo and Re. */
    boolean italian;
    boolean center, undoable = true;
    /** The bits of a card or tile value that say which one it is. The screen uses them to follow it as it slides. */
    int idMask = 63;
    /** 0 easy, 1 normal, 2 hard. Set before any game's constructor runs. */
    static int nextLevel = 1;
    int level = nextLevel;
    static final int UNDO_LIMIT = 200;

    /** True while working out a hint: computer logic makes no deliberate mistakes and plays nothing. */
    boolean advising;
    int noise() { return advising ? 0 : rnd.nextInt(level == 0 ? 30 : level == 1 ? 8 : 2); }
    /** An easy opponent sometimes misses its chance. */
    boolean slack() { return level == 0 && !advising && rnd.nextInt(3) == 0; }

    /** How many cards a fresh deal puts out: everything except the stacks still undealt. */
    int dealt() {
        if (tiles) return 0;
        int n = 0;
        for (Pile p : piles) if (p.n == 1 || p.dx != 0 || p.dy != 0) n += p.n;
        return n;
    }

    void remember(String state) {
        history.add(state);
        if (history.size() > UNDO_LIMIT) history.remove(0);
    }

    /** One-shot messages for the screen: a brief hint and a dialog. */
    String toast, notice;
    /** One-shot hints for the slide animation: where cards that leave the table go, and where new ones come from. */
    Pile sweep, arrive;
    /**
     * One-shot: the rules say themselves how tiles moved, instead of the screen working it out. Each entry is
     * {from pile, to pile, value shown on the way}. An entry {-1, pile, 0} is a new tile that grows in after the
     * slide, and {-2, pile, 0} is a tile that swells for a moment, because two became one there.
     */
    ArrayList<int[]> glide;
    /** One-shot: new tiles drop in from above their own column, without a sound. */
    boolean fallIn;
    /** One-shot: stars earned for the room by something short of winning the game. */
    int earned;
    /** Time between computer steps. */
    int stepMs = 700;

    private float[][] tall;
    private float tallCols, tallRows;
    private boolean tallCenter;

    /** Switches between the portrait layout set by the constructor and the landscape one. Positions are not saved. */
    void orient(boolean wide) {
        if (tall == null) {
            tall = new float[piles.size()][];
            for (int i = 0; i < tall.length; i++) {
                Pile p = piles.get(i);
                tall[i] = new float[]{p.x, p.y, p.dx, p.dy, p.maxX, p.maxY, p.wrap, p.size};
            }
            tallCols = cols;
            tallRows = rows;
            tallCenter = center;
        }
        for (int i = 0; i < tall.length; i++) {
            Pile p = piles.get(i);
            float[] f = tall[i];
            p.x = f[0];
            p.y = f[1];
            p.dx = f[2];
            p.dy = f[3];
            p.maxX = f[4];
            p.maxY = f[5];
            p.wrap = (int) f[6];
            p.size = f[7];
        }
        cols = tallCols;
        rows = tallRows;
        center = tallCenter;
        if (wide) {
            center = true;
            layoutWide();
        }
        place();
    }

    /** Landscape positions. A game whose portrait layout already suits a wide screen need not override this. */
    void layoutWide() {}

    /** Moves piles that depend on what is on the table. Runs after every change and every turn of the phone. */
    void place() {}

    /** The player's own melds, which the screen draws on a pale panel so they can be told apart from the computer's. */
    Pile[] ownMelds() { return null; }

    /**
     * Lays out meld piles in a grid of lines rows inside left..right, from top down, step apart. It uses the fewest
     * columns, at least min, that hold every meld up to the first free pile, so melds stay wide until the table fills.
     */
    static void grid(Pile[] ms, int min, int lines, float left, float right, float top, float step) {
        int last = -1, free = ms.length - 1;
        for (int i = ms.length - 1; i >= 0; i--) {
            if (ms[i].n > 0 && last < 0) last = i;
            if (ms[i].n == 0) free = i;
        }
        int k = Math.max(min, (Math.max(last, free) + lines) / lines);
        float w = (right - left) / k;
        for (int i = 0; i < ms.length; i++) {
            int j = Math.min(i, k * lines - 1);
            ms[i].x = left + j % k * w;
            ms[i].y = top + j / k * step;
            ms[i].maxX = ms[i].x + w - .1f;
        }
    }

    /** Landscape for columns with reserve piles on the left and foundations on the right. */
    void sides(Pile[] left, Pile[] tab, Pile[] right) {
        cols = tab.length + 4.4f;
        rows = 5.4f;
        for (int i = 0; i < left.length; i++) left[i].at(i % 2, i / 2 * 1.5f);
        for (int i = 0; i < tab.length; i++) tab[i].at(2.2f + i, 0);
        for (int i = 0; i < right.length; i++) right[i].at(tab.length + 2.4f + i % 2, i / 2 * 1.5f);
    }

    Pile pile(float x, float y, float dx, float dy) {
        Pile p = new Pile(x, y, dx, dy);
        piles.add(p);
        return p;
    }

    static boolean in(Pile[] a, Pile p) { return Arrays.asList(a).contains(p); }

    void deck(Pile p, int copies, int suits) {
        for (int k = 0; k < copies; k++)
            for (int s = 0; s < suits; s++)
                for (int r = 0; r < 13; r++) p.add(s * 13 + r);
        shuffle(p);
    }

    void shuffle(Pile p) {
        for (int i = p.n - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1), x = p.c[i];
            p.c[i] = p.c[j];
            p.c[j] = x;
        }
    }

    void deal(Pile from, Pile to, boolean faceUp) { to.add(faceUp ? from.pop() | UP : from.pop() & ~UP); }

    void move(Pile a, int i, Pile b) {
        System.arraycopy(a.c, i, b.c, b.n, a.n - i);
        b.n += a.n - i;
        a.n = i;
    }

    // Rules: games override what they use.
    boolean canGrab(Pile p, int i) { return false; }
    boolean canDrop(Pile a, int i, Pile b) { return false; }
    void settle() {}
    boolean won() { return false; }
    /** 0 running, 1 won, 2 lost, 3 draw. */
    int result() { return won() ? 1 : 0; }
    String status() { return ""; }
    boolean selected(Pile p, int i) { return false; }
    /** Whether a tile game draws a gold ring on this pile, such as a square a piece can move to. */
    boolean ringed(Pile p) { return false; }
    /** Label of the extra toolbar button, or null for none. */
    /** Short text drawn on the pile's top card, or null. */
    String badge(Pile p) { return null; }
    int tileFill(Pile p) { return 0; }
    int tileInk(Pile p) { return 0; }
    String tileText(Pile p) { return ""; }
    /** Small digits drawn in the square: bit 0 is 1, bit 8 is 9. */
    int tileNotes(Pile p) { return 0; }
    /** Small text in the corner of a tile that shows a shape, or null. */
    String tileLabel(Pile p) { return null; }
    /** Small text in the top left corner of a tile that shows text, such as a crossword clue number, or null. */
    String tileCorner(Pile p) { return null; }
    /** Arrows at the tile's edges: 1 pointing along its row, 2 along its column, 0 none. */
    int tileArrows(Pile p) { return 0; }
    /** Index into GameActivity.SHAPES drawn instead of the text, or -1. */
    int tileShape(Pile p) { return -1; }
    /** How the player's hand is sorted in the games with a Sort button: false by suit, true by value. The button flips it, and the screen remembers it per menu tile. Canasta starts by value on the screen. */
    static boolean byValue;
    /** True when the Sort button can reorder the player's hand. */
    boolean sorts;
    /** Puts the player's hand in the order the Sort button chose. */
    void tidy() {}

    /** Sorts by suit then value, or by value then suit. Jokers go last. */
    static void sort(Pile p, boolean byValue) {
        for (int i = 1; i < p.n; i++) {
            int x = p.c[i], j = i;
            for (; j > 0 && sortKey(p.c[j - 1], byValue) > sortKey(x, byValue); j--) p.c[j] = p.c[j - 1];
            p.c[j] = x;
        }
    }

    static int sortKey(int c, boolean byValue) {
        c &= 63;
        return c >= 52 ? 900 + c : byValue ? c % 13 * 4 + c / 13 : c;
    }

    String actionLabel() { return null; }
    boolean action() { return false; }
    /** Runs one opponent step. Returns false when nothing is left to do. */
    boolean aiStep() { return false; }

    /** What hint() lights up, as {pile index, card index} pairs. A hint on an empty pile uses card 0. */
    final ArrayList<int[]> marks = new ArrayList<>();
    void mark(Pile p, int i) { marks.add(new int[]{piles.indexOf(p), i}); }
    void markTop(Pile p) { mark(p, Math.max(0, p.n - 1)); }

    void suggest() {
        marks.clear();
        advising = true;
        try {
            hint();
        } finally {
            advising = false;
        }
    }

    String waitTurn() { return t("Wait for your turn", "Aspetta il tuo turno"); }

    /** How good a move is for the Hint button. 0 means it is not worth suggesting. */
    int worth(Pile a, int i, Pile b) { return 0; }
    /** The stock to tap when no move is worth making, or null. */
    Pile drawHint() { return null; }

    /** Sets marks and toast. May only change what is selected. This default suits games played by moving cards. */
    void hint() {
        int best = 0, at = 0;
        Pile from = null, to = null;
        for (Pile p : piles)
            for (int i = p.n - 1; i >= 0; i--) {
                if (!canGrab(p, i)) continue;
                for (Pile q : piles) {
                    if (q == p || q.x < 0 || !canDrop(p, i, q) || worth(p, i, q) <= best) continue;
                    best = worth(p, i, q);
                    from = p;
                    at = i;
                    to = q;
                }
            }
        if (from != null) {
            for (int k = at; k < from.n; k++) mark(from, k);
            markTop(to);
            toast = t("Move the card to the lit place", "Sposta la carta sul posto illuminato");
        } else if (drawHint() != null) {
            markTop(drawHint());
            toast = t("Tap the stock", "Tocca il mazzo");
        } else toast = t("No useful move found", "Nessuna mossa utile");
    }

    /** Selects these cards in a hand. A card id can appear twice, so each one takes the next unselected copy. */
    static void select(Pile h, int[] cs) {
        for (int c : cs)
            for (int i = 0; i < h.n; i++)
                if ((h.c[i] & 63) == (c & 63) && (h.c[i] & SEL) == 0) {
                    h.c[i] |= SEL;
                    break;
                }
    }

    /** Default tap: send the card to the best legal place, occupied targets before empty ones. */
    boolean tap(Pile p, int i) {
        if (i < 0 || !canGrab(p, i)) return false;
        for (int pass = 0; pass < 2; pass++)
            for (Pile q : piles)
                if (q != p && (q.n > 0) == (pass == 0) && canDrop(p, i, q)) {
                    move(p, i, q);
                    settle();
                    return true;
                }
        return false;
    }

    boolean userTap(Pile p, int i) {
        String before = save();
        if (!tap(p, i)) return false;
        if (undoable) remember(before);
        return true;
    }

    boolean userDrop(Pile a, int i, Pile b) {
        if (a == b || !canGrab(a, i) || !canDrop(a, i, b)) return false;
        if (undoable) remember(save());
        move(a, i, b);
        settle();
        return true;
    }

    /** A finger moved across a tile. Games that do not use the direction treat it as a tap. */
    boolean swipe(Pile p, int i, int dx, int dy) { return userTap(p, i); }

    void undo() { if (!history.isEmpty()) load(history.remove(history.size() - 1)); }

    String save() {
        StringBuilder b = new StringBuilder();
        for (int x : v) b.append(x).append(',');
        for (Pile p : piles) {
            b.append('|');
            for (int i = 0; i < p.n; i++) b.append(p.c[i]).append(',');
        }
        return b.toString();
    }

    void load(String s) {
        String[] a = s.split("\\|", -1);
        parse(a[0], v);
        // A save from before a game gained piles lacks the last ones, which start empty.
        for (int i = 0; i < piles.size(); i++) piles.get(i).n = i + 1 < a.length ? parse(a[i + 1], piles.get(i).c) : 0;
    }

    private static int parse(String s, int[] out) {
        int n = 0;
        for (String x : s.split(",")) if (!x.isEmpty()) out[n++] = Integer.parseInt(x);
        return n;
    }

    String dump() { return save() + "\n" + String.join("\n", history); }

    void restore(String s) {
        String[] lines = s.split("\n");
        load(lines[0]);
        history.clear();
        history.addAll(Arrays.asList(lines).subList(1, lines.length));
    }

    static final String[] IDS = {"klondike", "freecell", "spider1", "spider2", "spider4", "pyramid", "tripeaks", "briscola", "hearts", "scala40", "canasta", "burraco2", "burraco4", "castle", "sudoku", "minesweeper", "tris", "fila", "fiori", "jigsaw", "jigsaww", "colori", "dipingi", "scopa", "machiavelli", "pinnacola", "dama", "quattro", "cinque", "mahjong", "memory", "doppio", "parola", "cruciverba"};

    static String title(String id) {
        switch (id) {
            case "klondike": return "Klondike";
            case "freecell": return "FreeCell";
            case "spider1": return t("Spider, 1 suit", "Spider, 1 seme");
            case "spider2": return t("Spider, 2 suits", "Spider, 2 semi");
            case "spider4": return t("Spider, 4 suits", "Spider, 4 semi");
            case "pyramid": return t("Pyramid", "Piramide");
            case "tripeaks": return "TriPeaks";
            case "castle": return "Castle";
            case "sudoku": return "Sudoku";
            case "minesweeper": return "Minesweeper";
            case "tris": return t("Triples", "Tris");
            case "fila": return t("Match Three", "Tre in Fila");
            case "fiori": return t("Flower Sort", "Ordina i Fiori");
            case "jigsaw": case "jigsaww": return t("Jigsaw", "Puzzle");
            case "colori": return t("Colour by Number", "Colora con i Numeri");
            case "dipingi": return t("Paint by Numbers", "Dipingi con i Numeri");
            case "briscola": return "Briscola";
            case "scopa": return "Scopa";
            case "machiavelli": return "Machiavelli";
            case "pinnacola": return "Pinnacola";
            case "dama": return t("Checkers", "Dama");
            case "quattro": return t("Four in a Row", "Quattro in Fila");
            case "cinque": return t("Five in a Row", "Cinque in Fila");
            case "mahjong": return "Mahjong";
            case "memory": return "Memory";
            case "doppio": return t("Doubles", "Raddoppia");
            case "parola": return t("Guess the Word", "Indovina la Parola");
            case "cruciverba": return t("Crossword", "Cruciverba");
            case "spider": return "Spider";
            case "burraco": return "Burraco";
            case "scala40": return "Scala 40";
            case "canasta": return "Canasta";
            case "burraco2": return t("Burraco, 2 players", "Burraco, 2 giocatori");
            case "burraco4": return t("Burraco, 4 players", "Burraco, 4 giocatori");
            default: return "Hearts";
        }
    }

    /** The games shown in the menu. Spider and Burraco each cover several variants. */
    static final String[] TILES = {"klondike", "freecell", "spider", "pyramid", "tripeaks", "castle", "briscola", "scopa", "hearts", "scala40", "machiavelli", "pinnacola", "canasta", "burraco", "dama", "quattro", "cinque", "sudoku", "minesweeper", "tris", "fila", "fiori", "mahjong", "memory", "doppio", "parola", "cruciverba", "jigsaw", "colori", "dipingi"};

    /** Choices for a new game, indexed by level. Null means that level is not offered. */
    static String[] levels(String tile) {
        String easy = t("Easy", "Facile"), normal = t("Normal", "Normale"), hard = t("Hard", "Difficile");
        switch (tile) {
            case "klondike": return new String[]{easy + t(": draw 1, unlimited passes", ": pesca 1, giri illimitati"), normal + t(": draw 1, 3 passes", ": pesca 1, 3 giri"), hard + t(": draw 3", ": pesca 3")};
            case "freecell": return new String[]{null, normal + t(": 4 free cells", ": 4 celle"), hard + t(": 3 free cells", ": 3 celle")};
            case "spider": return new String[]{easy + t(": 1 suit", ": 1 seme"), normal + t(": 2 suits", ": 2 semi"), hard + t(": 4 suits", ": 4 semi")};
            case "pyramid": return new String[]{easy + t(": unlimited passes", ": giri illimitati"), normal + t(": 3 passes", ": 3 giri"), hard + t(": 1 pass", ": 1 giro")};
            case "tripeaks": return new String[]{easy + t(": stock reused once", ": mazzo riusato una volta"), normal + t(": one pass", ": un giro"), null};
            case "castle": return new String[]{easy + t(": 3 free cells", ": 3 celle"), normal + t(": 1 free cell", ": 1 cella"), hard + t(": no free cells", ": nessuna cella")};
            case "minesweeper": return new String[]{easy + t(": 10 mines", ": 10 mine"), normal + t(": 18 mines", ": 18 mine"), hard + t(": 30 mines", ": 30 mine")};
            case "fiori": return new String[]{easy + t(": 5 colours", ": 5 colori"), normal + t(": 7 colours", ": 7 colori"), hard + t(": 9 colours", ": 9 colori")};
            case "jigsaw": return new String[]{easy + t(": 24 pieces", ": 24 pezzi"), normal + t(": 48 pieces", ": 48 pezzi"), hard + t(": 96 pieces", ": 96 pezzi")};
            case "colori": return new String[]{easy + t(": small drawing", ": disegno piccolo"), normal + t(": painting, 1200 squares", ": quadro, 1200 quadretti"), hard + t(": painting, 2700 squares", ": quadro, 2700 quadretti")};
            case "dipingi": return new String[]{easy + t(": 10 colours, large areas", ": 10 colori, zone grandi"), normal + t(": 16 colours", ": 16 colori"), hard + t(": 24 colours, small areas", ": 24 colori, zone piccole")};
            case "mahjong": return new String[]{easy + t(": 18 kinds of tile", ": 18 figure diverse"), normal + t(": 24 kinds", ": 24 figure"), hard + t(": 36 kinds", ": 36 figure")};
            case "memory": return new String[]{easy + t(": 8 pairs", ": 8 coppie"), normal + t(": 12 pairs", ": 12 coppie"), hard + t(": 18 pairs", ": 18 coppie")};
            case "doppio": return new String[]{easy + t(": reach 512", ": arriva a 512"), normal + t(": reach 1024", ": arriva a 1024"), hard + t(": reach 2048", ": arriva a 2048")};
            case "parola": return new String[]{easy + t(": 8 tries", ": 8 tentativi"), normal + t(": 6 tries", ": 6 tentativi"), hard + t(": 5 tries", ": 5 tentativi")};
            case "cruciverba": return new String[]{easy + t(": small, mistakes show at once", ": piccolo, gli errori si vedono subito"), normal + t(": medium, mistakes show when a word is full", ": medio, gli errori si vedono a parola finita"), hard + t(": large, mistakes show at the end", ": grande, gli errori si vedono alla fine")};
            default: return new String[]{easy, normal, hard};
        }
    }

    /** Whether a new game of this kind starts in the picture gallery. */
    static boolean gallery(String tile, int level) { return tile.equals("jigsaw") || tile.equals("dipingi") || tile.equals("colori") && level > 0; }

    static int defaultLevel(String tile) { return tile.equals("spider") ? 0 : 1; }

    /** The concrete game id for a menu tile and the player's choices. */
    static String variant(String tile, int level, int seats) {
        if (tile.equals("spider")) return "spider" + new int[]{1, 2, 4}[level];
        if (tile.equals("jigsaw")) return Jigsaw.nextWide ? "jigsaww" : "jigsaw";
        return tile.equals("burraco") ? "burraco" + seats : tile;
    }

    static Game make(String id, int lvl) {
        nextLevel = lvl;
        try {
            return make(id);
        } finally {
            nextLevel = 1;
        }
    }

    static Game make(String id) {
        switch (id) {
            case "klondike": return new Klondike();
            case "freecell": return new FreeCell();
            case "spider1": return new Spider(1);
            case "spider2": return new Spider(2);
            case "spider4": return new Spider(4);
            case "pyramid": return new Pyramid();
            case "tripeaks": return new TriPeaks();
            case "castle": return new Castle();
            case "sudoku": return new Sudoku();
            case "minesweeper": return new Minesweeper();
            case "tris": return new Tris();
            case "fila": return new Fila();
            case "fiori": return new Fiori();
            case "jigsaw": return new Jigsaw(false);
            case "jigsaww": return new Jigsaw(true);
            case "colori": return new Colori(false);
            case "dipingi": return new Colori(true);
            case "briscola": return new Briscola();
            case "scopa": return new Scopa();
            case "machiavelli": return new Machiavelli();
            case "pinnacola": return new Pinnacola();
            case "dama": return new Dama();
            case "quattro": return new InFila(4);
            case "cinque": return new InFila(5);
            case "mahjong": return new Mahjong();
            case "memory": return new Memory();
            case "doppio": return new Doppio();
            case "parola": return new Parola();
            case "cruciverba": return new Cruciverba();
            case "scala40": return new Scala();
            case "canasta": return new Canasta();
            case "burraco2": return new Burraco(2);
            case "burraco4": return new Burraco(4);
            default: return new Hearts();
        }
    }
}

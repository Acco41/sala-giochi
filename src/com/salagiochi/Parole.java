package com.salagiochi;

import java.util.ArrayList;
import java.util.Arrays;

/** Games played with a letter keyboard drawn on the table. A key holds its letter, 1 for A to 26 for Z, or ERASE or ENTER. */
abstract class Lettere extends Game {
    static final String[] ROWS = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
    static final int ERASE = 27, ENTER = 28;
    final ArrayList<Pile> keys = new ArrayList<>();

    /** Makes the keys on first use, and puts the keyboard with its corner at x, y. It is ten squares wide and three tall. */
    void keyboard(float x, float y, boolean enter) {
        boolean make = keys.isEmpty();
        int k = 0;
        for (int row = 0; row < 3; row++)
            for (int i = 0; i < ROWS[row].length(); i++) key(make, k++, ROWS[row].charAt(i) - 'A' + 1, x + i + new float[]{0, .5f, 1.5f}[row], y + row);
        key(make, k++, ERASE, x + 8.75f, y + 2);
        if (enter) key(make, k, ENTER, x + .25f, y + 2);
    }

    private void key(boolean make, int k, int value, float x, float y) {
        if (make) {
            keys.add(pile(x, y, 0, 0));
            keys.get(k).add(value);
        } else keys.get(k).at(x, y);
    }

    Pile keyFor(int letter) {
        for (Pile p : keys) if (p.c[0] == letter) return p;
        return null;
    }

    static String keyText(int k) { return k == ERASE ? "←" : k == ENTER ? "OK" : String.valueOf((char) ('A' + k - 1)); }
}

/** Guess the five-letter word, with only real words as guesses. Square value: the letter, plus how it was judged times 32 once its row is entered. */
final class Parola extends Lettere {
    static final int ROW = 0, COL = 1, OVER = 2, WORD = 3, LANG = 8, ABSENT = 1, PRESENT = 2, RIGHT = 3;
    static final int[] SHADE = {0xFF123D2A, 0xFF6F6F6F, 0xFFC9A227, 0xFF2E7D32};
    static final String[] IT_WORDS = ("AMORE ACQUA ALTRO AMICO ANIMA ARENA BACIO BALLO BANCA BARCA BASSO BELLO BOCCA BOSCO BRAVO BUONO BURRO CALDO CAMPO CANTO "
            + "CARNE CARTA CESTO CIELO CORPO CORSA CORTO COSTA CUORE DANZA DENTE DOLCE DONNA FARRO FESTA FIORE FIUME FOLLA FONDO FORNO "
            + "FORTE FORZA FRASE FUOCO GATTO GIOCO GONNA GRANO GUIDA LATTE LEGNO LETTO LIBRO LUOGO MADRE MAGIA MASSA MENTE METRO MONDO "
            + "MONTE MORSO MUSEO NONNA NONNO NOTTE NUOVO OLIVA OPERA PADRE PAESE PALLA PANNA PARCO PASTA PATTO PAURA PENNA PESCA PESCE "
            + "PIANO PIZZA PORTA PORTO POSTO PRATO PUNTO RADIO RAGNO REGNO ROSSO RUOTA SALTO SCALA SEDIA SEGNO SERRA SOGNO SOLDI SPOSA "
            + "SUONO TEMPO TERRA TESTA TORRE TORTA TRENO VENTO VERDE VIGNA VISTA VOLPE ZAINO ZUPPA PIEDE SPIGA SALSA BIRRA FETTA GAMBA "
            + "GOMMA LAMPO LENTO LISTA MAGRO MARZO MEZZO MOLLA OMBRA PACCO PALCO PANCA PEZZO PIUMA POLLO PONTE RICCO SACCO SANTO SASSO "
            + "SCUSA SECCO SPAGO SPESA STUFA TAPPO TASCA TAZZA TETTO TIGRE TURNO VALLE VASCA VETRO VIOLA CIGNO CERVO CAPRA MUCCA LEPRE").split(" ");
    static final String[] EN_WORDS = ("APPLE BREAD CHAIR TABLE HOUSE WATER LIGHT MUSIC PLANT RIVER STONE GRASS CLOUD SMILE HEART HORSE MOUSE TIGER SHEEP EAGLE "
            + "GREEN WHITE BLACK BROWN SWEET SUGAR LEMON GRAPE PEACH BERRY ONION PASTA PIZZA CREAM HONEY JUICE SALAD SPOON KNIFE PLATE "
            + "GLASS CLOCK PHONE PAPER STORY WORLD EARTH OCEAN BEACH SHORE NIGHT DREAM SLEEP HAPPY LAUGH DANCE PARTY DRESS SHIRT SCARF "
            + "GLOVE PEARL CROWN QUEEN TRAIN PLANE WHEEL MONEY PRICE SHELF FLOOR DAISY TULIP BLOOM FRUIT MELON OLIVE BASIL SPICE TOAST "
            + "BAKER NURSE UNCLE CHILD WOMAN YOUTH MONTH TODAY EARLY QUIET SUNNY STORM FROST WHEAT FIELD NORTH SOUTH PIANO FLUTE CHESS "
            + "PRIZE MEDAL PUPPY BUNNY GOOSE ROBIN SNAIL WHALE SHARK ZEBRA CAMEL PANDA OTTER CANDY COCOA BACON STEAK").split(" ");
    final int tries = new int[]{8, 6, 5}[level];
    final Pile[] cell = new Pile[tries * 5];

    Parola() {
        cols = 10;
        rows = tries + 3.5f;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        undoable = false;
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile(2.5f + i % 5, i / 5, 0, 0);
            cell[i].add(0);
        }
        keyboard(0, tries + .4f, true);
        v[LANG] = IT ? 1 : 0;
        String[] list = IT ? IT_WORDS : EN_WORDS;
        String word = list[rnd.nextInt(list.length)];
        for (int i = 0; i < 5; i++) v[WORD + i] = word.charAt(i) - 'A' + 1;
    }

    @Override void layoutWide() {
        cols = 15.7f;
        rows = Math.max(tries, 3);
        for (int i = 0; i < cell.length; i++) cell[i].at(i % 5, i / 5);
        keyboard(5.7f, (rows - 3) / 2, true);
    }

    /** Whether a guess is a word of the language the hidden word was drawn in. */
    boolean real(String word) {
        boolean italian = v[LANG] == 1;
        return Words.has(italian ? Words.IT : Words.EN, word) || Arrays.asList(italian ? IT_WORDS : EN_WORDS).contains(word);
    }

    /** Right letters first, then letters that are in the word elsewhere, each letter of the word counted once. */
    void judge() {
        int row = v[ROW];
        int[] left = new int[27];
        boolean all = true;
        for (int i = 0; i < 5; i++) {
            Pile p = cell[row * 5 + i];
            if (p.c[0] == v[WORD + i]) p.c[0] |= RIGHT << 5;
            else {
                left[v[WORD + i]]++;
                all = false;
            }
        }
        for (int i = 0; i < 5; i++) {
            Pile p = cell[row * 5 + i];
            if (p.c[0] >> 5 != 0) continue;
            if (left[p.c[0]] > 0) {
                left[p.c[0]]--;
                p.c[0] |= PRESENT << 5;
            } else p.c[0] |= ABSENT << 5;
        }
        v[ROW]++;
        v[COL] = 0;
        if (all) v[OVER] = 1;
        else if (v[ROW] == tries) v[OVER] = 2;
    }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || v[OVER] != 0 || !keys.contains(p)) return false;
        int k = p.c[0], at = v[ROW] * 5 + v[COL];
        if (k == ERASE) {
            if (v[COL] == 0) return false;
            cell[at - 1].c[0] = 0;
            v[COL]--;
        } else if (k == ENTER) {
            if (v[COL] < 5) {
                toast = t("Write five letters first", "Scrivi prima cinque lettere");
                return false;
            }
            StringBuilder guess = new StringBuilder();
            for (int j = 0; j < 5; j++) guess.append(keyText(cell[v[ROW] * 5 + j].c[0]));
            if (!real(guess.toString())) {
                toast = t("That word is not in the list", "Questa parola non è nell'elenco");
                return false;
            }
            judge();
        } else {
            if (v[COL] == 5) return false;
            cell[at].c[0] = k;
            v[COL]++;
        }
        return true;
    }

    /** Spells the word: the next letter, or the erase key when a letter of this row is wrong. */
    @Override void hint() {
        if (v[OVER] != 0) return;
        for (int i = 0; i < v[COL]; i++)
            if (cell[v[ROW] * 5 + i].c[0] != v[WORD + i]) {
                mark(keyFor(ERASE), 0);
                toast = t("A letter in this row is wrong: erase it", "Una lettera di questa riga è sbagliata: cancellala");
                return;
            }
        mark(keyFor(v[COL] == 5 ? ENTER : v[WORD + v[COL]]), 0);
        toast = v[COL] == 5 ? t("Press OK", "Premi OK") : t("Tap the lit letter", "Tocca la lettera illuminata");
    }

    /** The best that is known about a letter from the rows entered. */
    int known(int letter) {
        int best = 0;
        for (Pile p : cell) if ((p.c[0] & 31) == letter) best = Math.max(best, p.c[0] >> 5);
        return best;
    }

    @Override int result() { return v[OVER]; }

    @Override String status() {
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < 5; i++) word.append((char) ('A' + v[WORD + i] - 1));
        if (v[OVER] == 2) return t("The word was ", "La parola era ") + word;
        if (v[OVER] == 1) return t("The word is ", "La parola è ") + word;
        return t("Try ", "Tentativo ") + (v[ROW] + 1) + t(" of ", " di ") + tries + "\n" + t("Green: right place. Gold: in the word, another place.", "Verde: posto giusto. Oro: c'è, ma in un altro posto.");
    }

    @Override int tileFill(Pile p) {
        if (keys.contains(p)) return p.c[0] > 26 ? 0xFF7A5C12 : SHADE[known(p.c[0])];
        return p.c[0] >> 5 == 0 ? 0xFFFBF3DF : SHADE[p.c[0] >> 5];
    }

    @Override int tileInk(Pile p) { return keys.contains(p) || p.c[0] >> 5 != 0 ? 0xFFFBF3DF : 0xFF1E2A24; }

    @Override String tileText(Pile p) { return keys.contains(p) ? keyText(p.c[0]) : (p.c[0] & 31) == 0 ? "" : keyText(p.c[0] & 31); }
}

/**
 * A small crossword, built anew each game from the words and clues in Clues. Square value: 0 for a black square,
 * otherwise the right letter plus the letter written times 32. The words pile holds three numbers per word:
 * its place in the list, its first square, and 0 across or 1 down.
 */
final class Cruciverba extends Lettere {
    static final int PICK = 0, DOWN = 1, LANG = 2;
    final int side = new int[]{7, 9, 10}[level], want = new int[]{5, 8, 12}[level];
    final Pile[] cell = new Pile[side * side];
    final Pile words = pile(-1, 0, 0, 0);

    Cruciverba() {
        cols = 10;
        rows = side + 3.5f;
        cardWidth = .96f;
        cardRatio = 1;
        center = true;
        tiles = true;
        undoable = false;
        for (int i = 0; i < cell.length; i++) {
            cell[i] = pile((10 - side) / 2f + i % side, i / side, 0, 0);
            cell[i].add(0);
        }
        keyboard(0, side + .4f, false);
        v[LANG] = IT ? 1 : 0;
        build();
    }

    @Override void layoutWide() {
        cols = side + 10.6f;
        rows = side;
        for (int i = 0; i < cell.length; i++) cell[i].at(i % side, i / side);
        keyboard(side + .6f, (side - 3) / 2f, false);
    }

    String entry(int k) { return (v[LANG] == 1 ? Clues.IT : Clues.EN)[words.c[k * 3]]; }
    static String word(String entry) { return entry.substring(0, entry.indexOf('=')); }
    int count() { return words.n / 3; }
    int step(int k) { return words.c[k * 3 + 2] == 0 ? 1 : side; }

    /** The word through this square in the direction given, or -1. */
    int wordAt(int at, int down) {
        for (int k = 0; k < count(); k++) {
            if (words.c[k * 3 + 2] != down) continue;
            int far = at - words.c[k * 3 + 1];
            if (far >= 0 && far % step(k) == 0 && far / step(k) < word(entry(k)).length() && (down == 1 || at / side == words.c[k * 3 + 1] / side)) return k;
        }
        return -1;
    }

    static boolean filled(int[] g, int side, int r, int c) { return r >= 0 && c >= 0 && r < side && c < side && g[r * side + c] != 0; }

    /** Whether the word can go here: it must cross a word already placed, and touch no other. */
    static boolean fits(int[] g, int[] used, int side, String w, int r, int c, int down) {
        int dr = down, dc = 1 - down, len = w.length(), er = r + dr * (len - 1), ec = c + dc * (len - 1), cross = 0;
        if (er >= side || ec >= side || filled(g, side, r - dr, c - dc) || filled(g, side, er + dr, ec + dc)) return false;
        for (int j = 0; j < len; j++) {
            int rr = r + dr * j, cc = c + dc * j, at = rr * side + cc;
            if (g[at] != 0) {
                if (g[at] != w.charAt(j) - 'A' + 1 || (used[at] >> down & 1) != 0) return false;
                cross++;
            } else if (filled(g, side, rr + dc, cc + dr) || filled(g, side, rr - dc, cc - dr)) return false;
        }
        return cross > 0 && cross < len;
    }

    static void put(int[] g, int[] used, int side, String w, int start, int down) {
        for (int j = 0; j < w.length(); j++) {
            int at = start + j * (down == 0 ? 1 : side);
            g[at] = w.charAt(j) - 'A' + 1;
            used[at] |= 1 << down;
        }
    }

    /** Lays words that cross until there are enough. Keeps the fullest of several tries. */
    void build() {
        String[] list = v[LANG] == 1 ? Clues.IT : Clues.EN;
        int[] bestGrid = null;
        ArrayList<int[]> best = null;
        for (int attempt = 0; attempt < 40 && (best == null || best.size() < want); attempt++) {
            int[] g = new int[side * side], used = new int[side * side];
            ArrayList<int[]> placed = new ArrayList<>();
            int[] order = new int[list.length];
            for (int i = 0; i < order.length; i++) order[i] = i;
            for (int i = order.length - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1), x = order[i];
                order[i] = order[j];
                order[j] = x;
            }
            for (int round = 0; round < 2; round++)
                for (int o = 0; o < order.length && placed.size() < want; o++) {
                    String w = word(list[order[o]]);
                    boolean taken = w.length() > side;
                    for (int[] p : placed) taken |= p[0] == order[o];
                    if (taken) continue;
                    int start = -1, down = 0;
                    if (placed.isEmpty()) start = side / 2 * side + (side - w.length()) / 2;
                    for (int d = 0; d < 2 && start < 0 && !placed.isEmpty(); d++)
                        for (int at = 0; at < g.length && start < 0; at++)
                            if (fits(g, used, side, w, at / side, at % side, d)) {
                                start = at;
                                down = d;
                            }
                    if (start < 0) continue;
                    put(g, used, side, w, start, down);
                    placed.add(new int[]{order[o], start, down});
                }
            if (best == null || placed.size() > best.size()) {
                best = placed;
                bestGrid = g;
            }
        }
        for (int i = 0; i < cell.length; i++) cell[i].c[0] = bestGrid[i];
        for (int[] p : best) for (int x : p) words.add(x);
    }

    /** A save from a build with other word lists does not fit them: refusing it starts a new game instead. */
    @Override void load(String s) {
        super.load(s);
        String[] list = v[LANG] == 1 ? Clues.IT : Clues.EN;
        for (int k = 0; k < count(); k++) {
            if (words.c[k * 3] >= list.length) throw new IllegalStateException("crossword word");
            String w = word(entry(k));
            for (int j = 0; j < w.length(); j++) {
                int at = words.c[k * 3 + 1] + j * step(k);
                if (at >= cell.length || sol(at) != w.charAt(j) - 'A' + 1) throw new IllegalStateException("crossword grid");
            }
        }
    }

    /** The clue number of a square where a word starts, counted row by row as in a printed crossword, or 0. */
    int number(int at) {
        int n = 0;
        for (int i = 0; i <= at; i++) {
            boolean starts = false;
            for (int k = 0; k < count(); k++) starts |= words.c[k * 3 + 1] == i;
            if (starts) n++;
            else if (i == at) return 0;
        }
        return n;
    }

    String clue(int k) {
        String entry = entry(k);
        return number(words.c[k * 3 + 1]) + ". " + entry.substring(entry.indexOf('=') + 1) + " (" + word(entry).length() + ")";
    }

    @Override String actionLabel() { return t("Clues", "Definizioni"); }

    /** Every clue by number, across and then down. */
    @Override boolean action() {
        StringBuilder b = new StringBuilder();
        for (int down = 0; down < 2; down++) {
            b.append(down == 0 ? t("ACROSS", "ORIZZONTALI") : "\n" + t("DOWN", "VERTICALI"));
            for (int at = 0; at < cell.length; at++) {
                int k = wordAt(at, down);
                if (k >= 0 && words.c[k * 3 + 1] == at) b.append('\n').append(clue(k));
            }
        }
        notice = b.toString();
        return true;
    }

    @Override String tileCorner(Pile p) {
        int at = Arrays.asList(cell).indexOf(p);
        return at < 0 || p.c[0] == 0 || number(at) == 0 ? null : String.valueOf(number(at));
    }

    int sol(int at) { return cell[at].c[0] & 31; }
    int typed(int at) { return cell[at].c[0] >> 5; }

    @Override boolean tap(Pile p, int i) {
        if (i < 0 || won()) return false;
        int a = Arrays.asList(cell).indexOf(p);
        if (a >= 0) {
            if (p.c[0] == 0) return false;
            if (v[PICK] == a + 1) {
                if (wordAt(a, 1 - v[DOWN]) < 0) return false;
                v[DOWN] ^= 1;
                return true;
            }
            v[PICK] = a + 1;
            if (wordAt(a, v[DOWN]) < 0) v[DOWN] ^= 1;
            return true;
        }
        if (!keys.contains(p)) return false;
        if (v[PICK] == 0) {
            toast = t("Tap a square first", "Tocca prima una casella");
            return false;
        }
        int at = v[PICK] - 1, k = wordAt(at, v[DOWN]), step = step(k), pos = (at - words.c[k * 3 + 1]) / step;
        boolean last = pos == word(entry(k)).length() - 1;
        if (p.c[0] == ERASE) {
            if (typed(at) == 0) {
                if (pos == 0) return false;
                at -= step;
                v[PICK] = at + 1;
            }
            cell[at].c[0] = sol(at);
            return true;
        }
        if (typed(at) == p.c[0] && last) return false;
        cell[at].c[0] = sol(at) | p.c[0] << 5;
        if (!last) v[PICK] += step;
        return true;
    }

    /** Whether a wrong letter shows red yet: at once on Easy, when its word is full on Normal, when the grid is full on Hard. */
    boolean wrong(int at) {
        if (typed(at) == 0 || typed(at) == sol(at)) return false;
        if (level == 0) return true;
        if (level == 2) {
            for (int i = 0; i < cell.length; i++) if (sol(i) != 0 && typed(i) == 0) return false;
            return true;
        }
        for (int down = 0; down < 2; down++) {
            int k = wordAt(at, down);
            boolean full = k >= 0;
            for (int j = 0; full && j < word(entry(k)).length(); j++) full = typed(words.c[k * 3 + 1] + j * step(k)) != 0;
            if (full) return true;
        }
        return false;
    }

    @Override void hint() {
        if (won()) return;
        int at = v[PICK] - 1;
        if (at < 0 || typed(at) == sol(at))
            for (at = 0; sol(at) == 0 || typed(at) == sol(at); at++);
        v[PICK] = at + 1;
        if (wordAt(at, v[DOWN]) < 0) v[DOWN] ^= 1;
        mark(keyFor(sol(at)), 0);
        toast = t("Tap the lit letter", "Tocca la lettera illuminata");
    }

    @Override boolean won() {
        for (int i = 0; i < cell.length; i++) if (typed(i) != sol(i)) return false;
        return true;
    }

    @Override String status() {
        if (won()) return "";
        if (v[PICK] == 0) return t("Tap a square to read its clue", "Tocca una casella per leggere la definizione");
        return (v[DOWN] == 1 ? t("Down ", "Verticale ") : t("Across ", "Orizzontale ")) + clue(wordAt(v[PICK] - 1, v[DOWN]));
    }

    @Override int tileFill(Pile p) {
        if (keys.contains(p)) return p.c[0] > 26 ? 0xFF7A5C12 : 0xFF123D2A;
        if (p.c[0] == 0) return 0xFF1E2A24;
        int a = Arrays.asList(cell).indexOf(p), pick = v[PICK] - 1;
        if (a == pick) return 0xFFFFC107;
        return pick >= 0 && wordAt(a, v[DOWN]) >= 0 && wordAt(a, v[DOWN]) == wordAt(pick, v[DOWN]) ? 0xFFF5DD9A : 0xFFFBF3DF;
    }

    @Override int tileInk(Pile p) {
        if (keys.contains(p)) return 0xFFFBF3DF;
        return wrong(Arrays.asList(cell).indexOf(p)) ? 0xFFC62828 : 0xFF1F3F86;
    }

    @Override String tileText(Pile p) { return keys.contains(p) ? keyText(p.c[0]) : p.c[0] >> 5 == 0 ? "" : keyText(p.c[0] >> 5); }
}

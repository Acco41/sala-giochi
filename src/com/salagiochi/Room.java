package com.salagiochi;

import java.util.ArrayList;

/** The room the player furnishes with stars: what the shop sells, what the player owns and where it stands. No Android imports. */
final class Room {
    static final float SIZE = 3.2f, WALL = 1.3f, SNAP = .05f;
    /** Lengths of the fixed view: one unit along x or z, and straight up, as they appear on screen. */
    static final float ACROSS = .7071f, DOWN = .4082f, UP = .8165f, TOWARD = .5774f;

    static final int FLOOR = 0, ON_WALL = 1, ON_TABLE = 2, TABLE = 3;
    static final int SEATS = 0, TABLES = 1, LIGHTS = 2, RUGS = 3, DECOR = 4, GROUPS = 5;
    static final int[] PALETTE = {0xE8524A, 0xE88A3C, 0xE8C468, 0x6FA51E, 0x3F8A4B, 0x3C9EA0, 0x3C6E9E, 0x6A4FA0, 0xD97BA0, 0x8A5A2B, 0xF2EEE0, 0x4A4A4A};

    static String group(int g) {
        switch (g) {
            case SEATS: return Game.t("Sofas and chairs", "Divani e sedie");
            case TABLES: return Game.t("Tables and shelves", "Tavoli e scaffali");
            case LIGHTS: return Game.t("Lamps", "Lampade");
            case RUGS: return Game.t("Rugs", "Tappeti");
            default: return Game.t("Decorations", "Decorazioni");
        }
    }

    /** One thing the shop sells. */
    static final class Goods {
        final int group, price, where;
        final String model, en, it;

        Goods(int group, String model, String en, String it, int price, int where) {
            this.group = group;
            this.model = model;
            this.en = en;
            this.it = it;
            this.price = price;
            this.where = where;
        }

        String name() { return Game.t(en, it); }
    }

    private static Goods g(int group, String model, String en, String it, int price, int where) { return new Goods(group, model, en, it, price, where); }

    /** tools/furniture.py reads the model names from these lines. */
    static final Goods[] SHOP = {
            g(SEATS, "chair", "Wooden chair", "Sedia di legno", 3, FLOOR),
            g(SEATS, "chairCushion", "Cushioned chair", "Sedia imbottita", 4, FLOOR),
            g(SEATS, "chairRounded", "Round-back chair", "Sedia tonda", 4, FLOOR),
            g(SEATS, "stoolBar", "Stool", "Sgabello", 3, FLOOR),
            g(SEATS, "benchCushion", "Bench", "Panca", 6, FLOOR),
            g(SEATS, "loungeSofaOttoman", "Footstool", "Pouf", 5, FLOOR),
            g(SEATS, "loungeChair", "Armchair", "Poltrona", 8, FLOOR),
            g(SEATS, "loungeChairRelax", "Reclining chair", "Poltrona relax", 10, FLOOR),
            g(SEATS, "loungeDesignChair", "Modern armchair", "Poltrona moderna", 8, FLOOR),
            g(SEATS, "loungeSofa", "Sofa", "Divano", 14, FLOOR),
            g(SEATS, "loungeDesignSofa", "Modern sofa", "Divano moderno", 14, FLOOR),
            g(SEATS, "loungeSofaLong", "Long sofa", "Divano lungo", 16, FLOOR),
            g(SEATS, "loungeSofaCorner", "Corner sofa", "Divano angolare", 18, FLOOR),
            g(SEATS, "bedSingle", "Single bed", "Letto singolo", 12, FLOOR),
            g(SEATS, "bedDouble", "Double bed", "Letto matrimoniale", 16, FLOOR),
            g(TABLES, "tableCoffeeSquare", "Square coffee table", "Tavolino quadrato", 5, TABLE),
            g(TABLES, "tableCoffee", "Coffee table", "Tavolino", 6, TABLE),
            g(TABLES, "tableCoffeeGlass", "Glass coffee table", "Tavolino di vetro", 7, TABLE),
            g(TABLES, "cabinetBedDrawerTable", "Bedside table", "Comodino", 4, TABLE),
            g(TABLES, "sideTable", "Side table", "Tavolo da parete", 5, TABLE),
            g(TABLES, "sideTableDrawers", "Chest of drawers", "Cassettiera", 7, TABLE),
            g(TABLES, "cabinetTelevision", "Low cabinet", "Mobile basso", 7, TABLE),
            g(TABLES, "table", "Dining table", "Tavolo da pranzo", 8, TABLE),
            g(TABLES, "tableCloth", "Table with cloth", "Tavolo con tovaglia", 9, TABLE),
            g(TABLES, "tableRound", "Round table", "Tavolo rotondo", 8, TABLE),
            g(TABLES, "desk", "Desk", "Scrivania", 8, TABLE),
            g(TABLES, "bookcaseOpenLow", "Low bookcase", "Libreria bassa", 5, TABLE),
            g(TABLES, "bookcaseOpen", "Bookcase", "Libreria", 8, TABLE),
            g(TABLES, "bookcaseClosedWide", "Wide bookcase", "Libreria larga", 10, TABLE),
            g(LIGHTS, "lampRoundTable", "Round table lamp", "Lampada da tavolo tonda", 3, ON_TABLE),
            g(LIGHTS, "lampSquareTable", "Square table lamp", "Lampada da tavolo quadrata", 3, ON_TABLE),
            g(LIGHTS, "lampRoundFloor", "Round floor lamp", "Lampada da terra tonda", 6, FLOOR),
            g(LIGHTS, "lampSquareFloor", "Square floor lamp", "Lampada da terra quadrata", 6, FLOOR),
            g(RUGS, "rugDoormat", "Doormat", "Zerbino", 2, FLOOR),
            g(RUGS, "rugRound", "Round rug", "Tappeto rotondo", 6, FLOOR),
            g(RUGS, "rugSquare", "Square rug", "Tappeto quadrato", 6, FLOOR),
            g(RUGS, "rugRectangle", "Large rug", "Tappeto grande", 8, FLOOR),
            g(RUGS, "rugRounded", "Large soft rug", "Tappeto grande morbido", 8, FLOOR),
            g(DECOR, "frame", "Photo frame", "Cornice", 4, ON_WALL),
            g(DECOR, "plantSmall1", "Small plant", "Piantina", 2, ON_TABLE),
            g(DECOR, "plantSmall2", "Small fern", "Felce piccola", 2, ON_TABLE),
            g(DECOR, "plantSmall3", "Small cactus", "Piccolo cactus", 2, ON_TABLE),
            g(DECOR, "pottedPlant", "Large plant", "Pianta grande", 5, FLOOR),
            g(DECOR, "books", "Books", "Libri", 2, ON_TABLE),
            g(DECOR, "radio", "Radio", "Radio", 4, ON_TABLE),
            g(DECOR, "televisionVintage", "Old television", "Televisore d'epoca", 8, ON_TABLE),
            g(DECOR, "televisionModern", "Flat television", "Televisore piatto", 10, ON_TABLE),
            g(DECOR, "speaker", "Speaker", "Altoparlante", 5, FLOOR),
            g(DECOR, "coatRackStanding", "Coat stand", "Appendiabiti", 4, FLOOR),
            g(DECOR, "bathroomMirror", "Mirror", "Specchio", 4, ON_WALL),
            g(DECOR, "bear", "Bear trophy", "Trofeo orso", 6, ON_WALL),
            g(DECOR, "wallWindow", "Window", "Finestra", 8, ON_WALL),
            g(DECOR, "fireplace", "Fireplace", "Camino", 12, FLOOR),
            g(DECOR, "cat", "Cat", "Gatto", 16, FLOOR),
    };

    static Goods goods(String model) {
        for (Goods x : SHOP) if (x.model.equals(model)) return x;
        return null;
    }

    /** Something the player owns. */
    static final class Item {
        final Goods goods;
        final int id;
        float x, y, z;
        int turn, color = -1;
        boolean placed = true;

        Item(Goods goods, int id) {
            this.goods = goods;
            this.id = id;
        }

        Mesh mesh() { return Mesh.of(goods.model); }
        float hx() { return turn % 2 == 0 ? mesh().hx : mesh().hz; }
        float hz() { return turn % 2 == 0 ? mesh().hz : mesh().hx; }
        boolean photo() { return goods.model.equals("frame"); }
        boolean wall() { return goods.where == ON_WALL; }

        /** The colour a material of this item shows. */
        int colorOf(int material) {
            Mesh m = mesh();
            if (color < 0 || m.shade[material] <= 0) return m.color[material];
            int c = PALETTE[color], s = m.shade[material];
            return Math.min(255, (c >> 16 & 255) * s / 100) << 16 | Math.min(255, (c >> 8 & 255) * s / 100) << 8 | Math.min(255, (c & 255) * s / 100);
        }
    }

    /** Fits the whole room in a view: pixels per unit, then the pixel where the back corner of the floor falls. */
    static float[] fit(int w, int h) {
        float halfWidth = (SIZE + .1f) * ACROSS, top = WALL * UP + .09f, bottom = -2 * SIZE * DOWN - .1f * UP;
        float unit = Math.min(w / (2 * halfWidth), h / (top - bottom)) * .97f;
        return new float[]{unit, w / 2f, h / 2f + (top + bottom) / 2 * unit};
    }

    int stars, nextId = 1;
    final ArrayList<Item> items = new ArrayList<>();

    boolean empty() {
        for (Item it : items) if (it.placed) return false;
        return true;
    }

    /** Pays and stands the new item in the room. Null if the player cannot pay. */
    Item buy(Goods goods) {
        if (stars < goods.price) return null;
        stars -= goods.price;
        Item it = new Item(goods, nextId++);
        items.add(it);
        putOut(it);
        return it;
    }

    /** Something the player owns that is not in the room, or null. */
    Item boxed(Goods goods) {
        for (Item it : items) if (it.goods == goods && !it.placed) return it;
        return null;
    }

    void putOut(Item it) {
        it.placed = true;
        if (it.wall()) {
            it.turn = 0;
            it.z = it.hz();
            it.x = SIZE / 2;
            it.y = (WALL - it.mesh().h) * .6f;
        } else it.x = it.z = SIZE / 2;
        keepInside(it);
        settle();
    }

    void putAway(Item it) {
        it.placed = false;
        settle();
    }

    void turn(Item it) {
        if (it.wall()) return;
        it.turn = (it.turn + 1) % 4;
        keepInside(it);
        settle();
    }

    /** Where an item's handle is on screen: its foot, wherever it rests, or its middle for one on a wall. */
    float[] handle(Item it) {
        float y = it.wall() ? it.y + it.mesh().h / 2 : it.goods.where == ON_TABLE ? it.y : 0;
        return new float[]{(it.x - it.z) * ACROSS, y * UP - (it.x + it.z) * DOWN};
    }

    /** Moves an item so its handle is at this point of the screen. */
    void place(Item it, float sx, float sy) {
        if (it.wall()) {
            it.turn = sx >= 0 ? 0 : 1;
            float along = Math.abs(sx) / ACROSS;
            it.y = snap((sy + along * DOWN) / UP - it.mesh().h / 2);
            if (it.turn == 0) {
                it.x = snap(along);
                it.z = it.hz();
            } else {
                it.z = snap(along);
                it.x = it.hx();
            }
        } else if (!placeOnTop(it, sx, sy)) {
            float difference = sx / ACROSS, sum = -sy / DOWN;
            it.x = snap((sum + difference) / 2);
            it.z = snap((sum - difference) / 2);
        }
        keepInside(it);
        settle();
    }

    /** Puts a small thing on the highest table or bookcase top under the finger. False if there is none. */
    private boolean placeOnTop(Item it, float sx, float sy) {
        if (it.goods.where != ON_TABLE) return false;
        Item best = null;
        float x = 0, z = 0, difference = sx / ACROSS;
        for (Item t : items) {
            if (!t.placed || t.goods.where != TABLE || (best != null && t.mesh().h <= best.mesh().h)) continue;
            float sum = (t.mesh().h * UP - sy) / DOWN, px = (sum + difference) / 2, pz = (sum - difference) / 2;
            if (Math.abs(px - t.x) > t.hx() || Math.abs(pz - t.z) > t.hz()) continue;
            best = t;
            x = px;
            z = pz;
        }
        if (best == null) return false;
        float roomX = Math.max(0, best.hx() - it.hx()), roomZ = Math.max(0, best.hz() - it.hz());
        it.x = Math.max(best.x - roomX, Math.min(best.x + roomX, snap(x)));
        it.z = Math.max(best.z - roomZ, Math.min(best.z + roomZ, snap(z)));
        return true;
    }

    private static float snap(float v) { return Math.round(v / SNAP) * SNAP; }

    private void keepInside(Item it) {
        if (it.wall()) {
            it.y = Math.max(0, Math.min(WALL - it.mesh().h, it.y));
            if (it.turn == 0) it.x = clamp(it.x, it.hx());
            else it.z = clamp(it.z, it.hz());
        } else {
            it.x = clamp(it.x, it.hx());
            it.z = clamp(it.z, it.hz());
        }
    }

    private static float clamp(float v, float half) { return Math.max(half, Math.min(SIZE - half, v)); }

    /** Lets small things rest on whatever table is under them. */
    void settle() {
        for (Item it : items) {
            if (it.goods.where != ON_TABLE) continue;
            it.y = 0;
            for (Item t : items)
                if (t.placed && t.goods.where == TABLE && Math.abs(it.x - t.x) <= t.hx() && Math.abs(it.z - t.z) <= t.hz()) it.y = Math.max(it.y, t.mesh().h);
        }
    }

    /** The item nearest the viewer at this point of the screen, or null. */
    Item pick(float sx, float sy) {
        float difference = sx / ACROSS, sum = -sy / DOWN, pad = .04f, best = Float.NEGATIVE_INFINITY;
        float[] from = {(sum + difference) / 2, 0, (sum - difference) / 2}, way = {TOWARD * .7071f * 1.4142f, TOWARD, TOWARD * .7071f * 1.4142f};
        Item found = null;
        for (Item it : items) {
            if (!it.placed) continue;
            float[] low = {it.x - it.hx() - pad, it.y - pad, it.z - it.hz() - pad}, high = {it.x + it.hx() + pad, it.y + it.mesh().h + pad, it.z + it.hz() + pad};
            float enter = Float.NEGATIVE_INFINITY, leave = Float.POSITIVE_INFINITY;
            for (int a = 0; a < 3; a++) {
                enter = Math.max(enter, (low[a] - from[a]) / way[a]);
                leave = Math.min(leave, (high[a] - from[a]) / way[a]);
            }
            if (enter <= leave && leave > best) {
                best = leave;
                found = it;
            }
        }
        return found;
    }

    String dump() {
        StringBuilder b = new StringBuilder().append(stars).append('|').append(nextId).append('|');
        for (Item it : items) b.append(it.goods.model).append(',').append(it.x).append(',').append(it.y).append(',').append(it.z).append(',').append(it.turn).append(',').append(it.color).append(',').append(it.placed).append(',').append(it.id).append(';');
        return b.toString();
    }

    /** A missing or damaged save gives an empty room rather than a crash. A save from the old room keeps its stars. */
    static Room parse(String s) {
        Room room = new Room();
        if (s == null) return room;
        try {
            String[] parts = s.split("\\|", -1);
            room.stars = Integer.parseInt(parts[0].split(",")[0]);
            if (parts.length < 3) return room;
            room.nextId = Integer.parseInt(parts[1]);
            for (String one : parts[2].split(";")) {
                if (one.isEmpty()) continue;
                String[] f = one.split(",");
                Goods goods = goods(f[0]);
                if (goods == null) continue;
                Item it = new Item(goods, Integer.parseInt(f[7]));
                it.x = Float.parseFloat(f[1]);
                it.y = Float.parseFloat(f[2]);
                it.z = Float.parseFloat(f[3]);
                it.turn = Integer.parseInt(f[4]) & 3;
                it.color = Integer.parseInt(f[5]);
                if (it.color >= PALETTE.length) it.color = -1;
                it.placed = Boolean.parseBoolean(f[6]);
                room.items.add(it);
            }
        } catch (RuntimeException e) {
            return new Room();
        }
        return room;
    }
}

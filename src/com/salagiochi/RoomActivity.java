package com.salagiochi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** The room as a little game of its own: buy things in the shop, then place, turn and recolour them. */
public final class RoomActivity extends Activity implements RoomGL.Owner {
    Room room;
    RoomGL view;
    TextView stars, hint;
    Button questsButton, turn, colour, photo, away;
    LinearLayout tools;

    static void loadModels(Context c) {
        try {
            Mesh.load(c.getAssets().open("furniture.bin"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static File photoFile(Context c, int id) { return new File(c.getFilesDir(), "photo_" + id + ".jpg"); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Settings.load(this);
        Sounds.init(this);
        loadModels(this);
        room = Settings.room(this);

        stars = text("", 20, Style.GOLD);
        questsButton = button("", v -> quests());
        Button shop = button(Game.t("Shop", "Negozio"), v -> shop());
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        int gap = Style.dp(this, 8);
        top.setPadding(gap, gap, gap, gap);
        top.addView(stars, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(questsButton);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(-2, -2);
        right.leftMargin = gap;
        top.addView(shop, right);

        view = new RoomGL(this, room, this, Style.TABLES[Settings.table][1]);
        hint = text("", 17, Style.CREAM);
        hint.setGravity(Gravity.CENTER);

        turn = button(Game.t("Turn", "Ruota"), v -> {
            Sounds.play(Sounds.SELECT);
            Room.Item it = view.selected;
            view.edit(() -> room.turn(it));
        });
        colour = button(Game.t("Colour", "Colore"), v -> colours());
        photo = button(Game.t("Photo", "Foto"), v -> pickPhoto());
        away = button(Game.t("Put away", "Metti via"), v -> {
            Sounds.play(Sounds.SELECT);
            Room.Item it = view.selected;
            view.edit(() -> room.putAway(it));
            view.select(null);
        });
        tools = new LinearLayout(this);
        tools.setPadding(gap, 0, gap, gap);
        for (Button b : new Button[]{turn, colour, photo, away}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.leftMargin = gap / 2;
            lp.rightMargin = gap / 2;
            tools.addView(b, lp);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackground(Style.table(this));
        root.addView(top);
        root.addView(view, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(hint);
        root.addView(tools);
        setContentView(root);
        selectionChanged();
    }

    @Override protected void onResume() {
        super.onResume();
        view.onResume();
    }

    @Override protected void onPause() {
        view.onPause();
        super.onPause();
    }

    Button button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(16);
        Style.button(b);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(click);
        return b;
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Style.serif());
        t.setPadding(0, 0, 0, Style.dp(this, 6));
        return t;
    }

    static String starWord(int n) { return n + " " + (n == 1 ? Game.t("star", "stella") : Game.t("stars", "stelle")); }

    @Override public void selectionChanged() {
        Room.Item it = view.selected;
        stars.setText(Game.t("Stars: ", "Stelle: ") + room.stars);
        questsButton.setText(Game.t("Quests ", "Missioni ") + Settings.quests(this).completed() + "/" + Quests.COUNT);
        hint.setText(it != null ? it.goods.name() + ": " + Game.t("drag to move", "trascina per spostare")
                : room.empty() ? Game.t("Open the shop to buy your first item", "Apri il negozio per il primo acquisto")
                : Game.t("Tap an item to change it", "Tocca un oggetto per cambiarlo"));
        tools.setVisibility(it == null ? View.INVISIBLE : View.VISIBLE); // keeps its height, so the room does not jump
        if (it == null) return;
        turn.setVisibility(it.wall() ? View.GONE : View.VISIBLE);
        photo.setVisibility(it.photo() ? View.VISIBLE : View.GONE);
    }

    @Override public void roomEdited() {
        synchronized (room) {
            Settings.saveRoom(this, room);
        }
        selectionChanged();
    }

    void shop() {
        Sounds.play(Sounds.SELECT);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(this, 16);
        box.setPadding(pad, pad / 2, pad, pad / 2);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(Game.t("Shop", "Negozio") + " - " + starWord(room.stars)).setView(scroll).setNegativeButton(Game.t("Close", "Chiudi"), Sounds.CLICK).create();
        for (int g = 0; g < Room.GROUPS; g++) {
            box.addView(text(Room.group(g), 20, Style.GOLD));
            for (Room.Goods goods : Room.SHOP) if (goods.group == g) box.addView(shopRow(goods, dialog));
        }
        dialog.show();
    }

    View shopRow(Room.Goods goods, AlertDialog dialog) {
        Room.Item boxed = room.boxed(goods);
        boolean can = boxed != null || room.stars >= goods.price;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setAlpha(can ? 1 : .5f);
        int size = Style.dp(this, 64);
        ImageView picture = new ImageView(this);
        picture.setImageBitmap(thumb(goods));
        row.addView(picture, new LinearLayout.LayoutParams(size, size));
        TextView label = text(goods.name() + "\n" + (boxed != null ? Game.t("Yours, put away: free", "Tua, messa via: gratis") : starWord(goods.price)), 17, Style.CREAM);
        label.setPadding(Style.dp(this, 12), 0, 0, 0);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        row.setOnClickListener(v -> {
            if (boxed != null) {
                Sounds.play(Sounds.SELECT);
                dialog.dismiss();
                view.edit(() -> room.putOut(boxed));
                view.select(boxed);
            } else if (!can) {
                Sounds.play(Sounds.REFUSE);
                Toast.makeText(this, Game.t("Stars still needed: ", "Stelle ancora necessarie: ") + (goods.price - room.stars), Toast.LENGTH_SHORT).show();
            } else buy(goods, dialog);
        });
        return row;
    }

    void buy(Room.Goods goods, AlertDialog shop) {
        Sounds.play(Sounds.SELECT);
        new AlertDialog.Builder(this)
                .setMessage(goods.name() + ": " + Game.t("buy for ", "comprare per ") + starWord(goods.price) + "?")
                .setPositiveButton(Game.t("Buy", "Compra"), (d, w) -> {
                    Sounds.play(Sounds.WIN);
                    shop.dismiss();
                    Room.Item[] bought = new Room.Item[1];
                    view.edit(() -> bought[0] = room.buy(goods));
                    view.select(bought[0]);
                })
                .setNegativeButton(Game.t("Cancel", "Annulla"), Sounds.CLICK).show();
    }

    void colours() {
        Sounds.play(Sounds.SELECT);
        Room.Item it = view.selected;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int size = Style.dp(this, 52), gap = Style.dp(this, 6);
        box.setPadding(gap, gap * 2, gap, 0);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(Game.t("Colour", "Colore")).setView(box)
                .setPositiveButton(Game.t("Original", "Originale"), (d, w) -> {
                    Sounds.play(Sounds.SELECT);
                    view.edit(() -> it.color = -1);
                })
                .setNegativeButton(Game.t("Cancel", "Annulla"), Sounds.CLICK).create();
        LinearLayout row = null;
        for (int i = 0; i < Room.PALETTE.length; i++) {
            if (i % 4 == 0) box.addView(row = new LinearLayout(this));
            final int chosen = i;
            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(0xFF000000 | Room.PALETTE[i]);
            swatch.setStroke(Style.dp(this, 2), Style.GOLD);
            View v = new View(this);
            v.setBackground(swatch);
            v.setOnClickListener(x -> {
                Sounds.play(Sounds.SELECT);
                dialog.dismiss();
                view.edit(() -> it.color = chosen);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(gap, gap, gap, gap);
            row.addView(v, lp);
        }
        dialog.show();
    }

    void quests() {
        Sounds.play(Sounds.INFO);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(this, 16);
        box.setPadding(pad, pad, pad, 0);
        fillQuests(box);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this).setTitle(Game.t("Daily quests", "Missioni del giorno")).setView(scroll).setPositiveButton("OK", Sounds.CLICK).show();
    }

    void fillQuests(LinearLayout box) {
        box.removeAllViews();
        Quests q = Settings.quests(this);
        for (int i = 0; i < Quests.COUNT; i++) box.addView(questRow(q, i, box));
    }

    /** Any quest not yet done can be swapped for another with the same reward, as often as the player likes. */
    View questRow(Quests q, int i, LinearLayout box) {
        boolean done = q.complete(i);
        String progress = done ? Game.t("Done! ", "Fatto! ") : q.count(i) + " / " + q.target(i) + "   ";
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, Style.dp(this, 8));
        row.addView(text(q.text(i) + "\n" + progress + starWord(q.stars(i)), 17, done ? Style.GOLD : Style.CREAM), new LinearLayout.LayoutParams(0, -2, 1));
        if (done) return row;
        row.addView(button(Game.t("Change", "Cambia"), v -> {
            q.roll(i);
            Settings.saveQuests(this, q);
            Sounds.play(Sounds.SELECT);
            fillQuests(box);
        }));
        return row;
    }

    void pickPhoto() {
        Sounds.play(Sounds.SELECT);
        try {
            startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), view.selected.id);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, Game.t("No photo app found", "Nessuna app per le foto"), Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int id, int result, Intent data) {
        super.onActivityResult(id, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return; // a cancelled picker changes nothing
        try {
            savePhoto(this, data.getData(), photoFile(this, id), 512);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            Toast.makeText(this, Game.t("That picture could not be opened", "Impossibile aprire questa foto"), Toast.LENGTH_SHORT).show();
            return;
        }
        view.photoChanged(id);
    }

    /** Keeps a copy inside the app, turned the right way up and at least `side` pixels on its short side, so it survives the original being moved. */
    static void savePhoto(Context c, Uri uri, File to, int side) throws IOException {
        File temp = new File(c.getCacheDir(), "picked");
        try (InputStream in = c.getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(temp)) {
            if (in == null) throw new IOException("no stream");
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        }
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(temp.getPath(), o);
            if (o.outWidth <= 0) throw new IOException("not a picture");
            o.inJustDecodeBounds = false;
            o.inSampleSize = Math.max(1, Math.min(o.outWidth, o.outHeight) / side);
            Bitmap b = BitmapFactory.decodeFile(temp.getPath(), o);
            if (b == null) throw new IOException("not a picture");
            int turn = turn(new ExifInterface(temp.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL));
            if (turn != 0) {
                Matrix m = new Matrix();
                m.postRotate(turn);
                b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            }
            try (OutputStream out = new FileOutputStream(to)) {
                b.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
        } finally {
            temp.delete();
        }
    }

    static int turn(int orientation) {
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: return 90;
            case ExifInterface.ORIENTATION_ROTATE_180: return 180;
            case ExifInterface.ORIENTATION_ROTATE_270: return 270;
            default: return 0;
        }
    }

    private static final Map<Room.Goods, Bitmap> thumbs = new HashMap<>();

    /** A picture of something the shop sells, drawn from its model. */
    Bitmap thumb(Room.Goods goods) {
        Bitmap b = thumbs.get(goods);
        if (b != null) return b;
        int size = Style.dp(this, 64);
        Mesh m = Mesh.of(goods.model);
        float x0 = 99, x1 = -99, y0 = 99, y1 = -99;
        for (int i = 0; i < m.data.length; i += Mesh.STRIDE) {
            float sx = (m.data[i] - m.data[i + 2]) * Room.ACROSS, sy = m.data[i + 1] * Room.UP - (m.data[i] + m.data[i + 2]) * Room.DOWN;
            x0 = Math.min(x0, sx);
            x1 = Math.max(x1, sx);
            y0 = Math.min(y0, sy);
            y1 = Math.max(y1, sy);
        }
        float unit = size * .92f / Math.max(x1 - x0, y1 - y0);
        b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Sketch.mesh(new Canvas(b), m, new Room.Item(goods, 0), 0, 0, 0, 0, unit, size / 2f - (x0 + x1) / 2 * unit, size / 2f + (y0 + y1) / 2 * unit);
        thumbs.put(goods, b);
        return b;
    }
}

/** Draws models on an ordinary canvas, farthest triangles first, for the small pictures outside the 3D room. */
final class Sketch {
    private static final int[] COS = {1, 0, -1, 0}, SIN = {0, 1, 0, -1};
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();

    static void mesh(Canvas c, Mesh m, Room.Item it, float x, float y, float z, int turn, float unit, float ox, float oy) {
        int triangles = m.data.length / Mesh.STRIDE / 3;
        float[] points = new float[triangles * 6];
        int[] colors = new int[triangles];
        long[] order = new long[triangles];
        int shown = 0, cos = COS[turn], sin = SIN[turn];
        for (int mat = 0; mat < m.color.length; mat++) {
            int color = it == null ? m.color[mat] : it.colorOf(mat);
            for (int v = m.first[mat]; v < m.first[mat] + m.count[mat]; v += 3) {
                int at = v * Mesh.STRIDE;
                float nx = m.data[at + 3] * cos + m.data[at + 5] * sin, ny = m.data[at + 4], nz = -m.data[at + 3] * sin + m.data[at + 5] * cos;
                if (nx + ny + nz <= 0) continue; // faces away from the viewer
                float depth = 0;
                for (int k = 0; k < 3; k++) {
                    int p = at + k * Mesh.STRIDE;
                    float wx = m.data[p] * cos + m.data[p + 2] * sin + x, wy = m.data[p + 1] + y, wz = -m.data[p] * sin + m.data[p + 2] * cos + z;
                    points[shown * 6 + k * 2] = ox + (wx - wz) * Room.ACROSS * unit;
                    points[shown * 6 + k * 2 + 1] = oy - (wy * Room.UP - (wx + wz) * Room.DOWN) * unit;
                    depth += wx + wy + wz;
                }
                float light = .62f + .38f * Math.max(0, nx * .32f + ny * .77f + nz * .55f);
                colors[shown] = 0xFF000000 | (int) ((color >> 16 & 255) * light) << 16 | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light);
                order[shown] = it == null ? shown : (long) (depth * 4096) << 20 | shown; // the room shell is already in painting order
                shown++;
            }
        }
        Arrays.sort(order, 0, shown);
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        paint.setStrokeWidth(1); // closes the hairlines between neighbouring triangles
        paint.setStrokeJoin(Paint.Join.ROUND);
        for (int n = 0; n < shown; n++) {
            int i = (int) (order[n] & 0xFFFFF);
            path.rewind();
            path.moveTo(points[i * 6], points[i * 6 + 1]);
            path.lineTo(points[i * 6 + 2], points[i * 6 + 3]);
            path.lineTo(points[i * 6 + 4], points[i * 6 + 5]);
            path.close();
            paint.setColor(colors[i]);
            c.drawPath(path, paint);
        }
    }
}

/** The room as a picture on the games menu, with the player's stars and quests. */
final class RoomBanner extends View {
    private final Room room;
    private final int questsDone;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Mesh shell = Mesh.shell();

    RoomBanner(Context c, Room room, int questsDone) {
        super(c);
        this.room = room;
        this.questsDone = questsDone;
        RoomActivity.loadModels(c);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, Math.min(w * 2 / 3, Style.dp(getContext(), 240)));
    }

    @Override protected void onDraw(Canvas c) {
        float[] f = Room.fit(getWidth(), getHeight());
        Sketch.mesh(c, shell, null, 0, 0, 0, 0, f[0], f[1], f[2]);
        ArrayList<Room.Item> items = new ArrayList<>();
        for (Room.Item it : room.items) if (it.placed) items.add(it);
        java.util.Collections.sort(items, (a, b) -> Float.compare(a.mesh().h < .05f ? -9 : a.x + a.z + a.y, b.mesh().h < .05f ? -9 : b.x + b.z + b.y));
        for (Room.Item it : items) Sketch.mesh(c, it.mesh(), it, it.x, it.y, it.z, it.turn, f[0], f[1], f[2]);
        text.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        text.setTextSize(Style.dp(getContext(), 17));
        text.setColor(Style.GOLD);
        float top = text.getTextSize() * 1.1f;
        c.drawText(Game.t("Stars: ", "Stelle: ") + room.stars, 0, top, text);
        String quests = Game.t("Quests ", "Missioni ") + questsDone + "/" + Quests.COUNT;
        c.drawText(quests, getWidth() - text.measureText(quests), top, text);
        if (!room.empty()) return;
        String hint = Game.t("Win games, then decorate your room", "Vinci stelle e arreda la tua sala");
        text.setColor(Style.INK);
        text.setTextSize(Style.dp(getContext(), 14));
        c.drawText(hint, (getWidth() - text.measureText(hint)) / 2, f[2] + f[0] * Room.SIZE * Room.DOWN * 1.05f, text);
    }
}

package com.salagiochi;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;

/**
 * Chooses the picture for a new jigsaw, or one to colour or paint by numbers, then starts the game. Pictures are numbered: 0 and up are the
 * assets puzzle_<n>.jpg, and below 0 are the player's own photos, where -1 - n is the file jigsaw_<n>.jpg. From DRAWING up they are the
 * clip art drawings disegno_<n - DRAWING>.png, which only Paint by Numbers offers.
 */
public final class PuzzleActivity extends Activity {
    final ArrayList<Integer> pics = new ArrayList<>();
    final LruCache<Integer, Bitmap> thumbs = new LruCache<>(60);
    GridView grid;
    static final int DRAWING = 1000;

    static File file(Context c, int n) { return new File(c.getFilesDir(), "jigsaw_" + n + ".jpg"); }

    /** The picture, shrunk by `sample`, or null when it is missing or damaged. */
    static Bitmap load(Context c, int pic, int sample) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        if (pic < 0) return BitmapFactory.decodeFile(file(c, -1 - pic).getPath(), o);
        try (InputStream in = c.getAssets().open(pic >= DRAWING ? "disegno_" + (pic - DRAWING) + ".png" : "puzzle_" + pic + ".jpg")) {
            return BitmapFactory.decodeStream(in, null, o);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Title, artist, date and the museum's short story for a built-in painting, or null for the player's own photos.
     * Each line of assets/paintings.txt is number|date|data|title|titolo|artist|artista|story|storia, written by tools/paintings.py.
     */
    static String about(Context c, int pic) {
        if (pic < 0 || pic >= DRAWING) return null;
        try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(c.getAssets().open("paintings.txt"), "UTF-8"))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] f = line.split("\\|", -1);
                if (f.length < 9 || !f[0].equals(String.valueOf(pic))) continue;
                int it = Game.IT ? 1 : 0;
                String date = f[1 + it], story = f[7 + it];
                return f[3 + it] + "\n" + f[5 + it] + (date.isEmpty() ? "" : ", " + date) + (story.isEmpty() ? "" : "\n\n" + story);
            }
        } catch (IOException e) {
            // no text then: the win message falls back to the count of pieces
        }
        return null;
    }

    /** The number in a name such as puzzle_12.jpg, or -1 when the name is something else. */
    static int number(String name, String prefix) {
        if (name == null || !name.startsWith(prefix) || !name.endsWith(prefix.equals("disegno_") ? ".png" : ".jpg")) return -1;
        try {
            return Integer.parseInt(name.substring(prefix.length(), name.length() - 4));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Settings.load(this);
        Sounds.init(this);
        Button own = new Button(this);
        own.setText(Game.t("Use one of your photos", "Usa una tua foto"));
        own.setTextSize(18);
        Style.button(own);
        own.setOnClickListener(v -> {
            Sounds.play(Sounds.SELECT);
            try {
                startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 1);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, Game.t("No photo app found", "Nessuna app per le foto"), Toast.LENGTH_SHORT).show();
            }
        });

        int gap = Style.dp(this, 8);
        grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Style.dp(this, 104));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(gap);
        grid.setVerticalSpacing(gap);
        grid.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return pics.size(); }
            @Override public Object getItem(int i) { return pics.get(i); }
            @Override public long getItemId(int i) { return pics.get(i); }
            @Override public View getView(int i, View old, ViewGroup parent) {
                ImageView view = old != null ? (ImageView) old : new ImageView(PuzzleActivity.this);
                view.setLayoutParams(new GridView.LayoutParams(-1, Style.dp(PuzzleActivity.this, 130)));
                int pic = pics.get(i);
                Bitmap b = thumbs.get(pic);
                if (b == null) { // ponytail: decoded on the main thread, about 10 ms each. Move to a worker thread if scrolling stutters on a slow phone.
                    b = load(PuzzleActivity.this, pic, 4);
                    if (b != null) thumbs.put(pic, b);
                }
                view.setImageBitmap(b);
                view.setBackgroundColor(pic >= DRAWING ? 0xFFFFFFFF : 0); // a drawing is clear around its subject
                view.setScaleType(pic >= DRAWING ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                return view;
            }
        });
        grid.setOnItemClickListener((parent, view, i, id) -> play(pics.get(i)));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackground(Style.table(this));
        // Margins, not padding: fitting the system bars replaces the root's padding on newer Android.
        LinearLayout.LayoutParams top = new LinearLayout.LayoutParams(-1, -2);
        top.setMargins(gap, gap, gap, gap);
        root.addView(own, top);
        LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(-1, 0, 1);
        rest.setMargins(gap, 0, gap, 0);
        root.addView(grid, rest);
        setContentView(root);
        list();
    }

    /** The player's photos first, newest at the top, then the built-in pictures in order. */
    void list() {
        pics.clear();
        ArrayList<Integer> mine = new ArrayList<>(), builtIn = new ArrayList<>(), drawn = new ArrayList<>();
        String[] files = getFilesDir().list();
        if (files != null) for (String name : files) if (number(name, "jigsaw_") >= 0) mine.add(-1 - number(name, "jigsaw_"));
        try {
            for (String name : getAssets().list("")) {
                if (number(name, "puzzle_") >= 0) builtIn.add(number(name, "puzzle_"));
                if (number(name, "disegno_") >= 0 && "dipingi".equals(getIntent().getStringExtra("tile"))) drawn.add(DRAWING + number(name, "disegno_"));
            }
        } catch (IOException e) {
            // no built-in pictures then
        }
        Collections.sort(mine);
        Collections.sort(builtIn);
        Collections.sort(drawn);
        pics.addAll(mine);
        pics.addAll(drawn);
        pics.addAll(builtIn);
        ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
    }

    void play(int pic) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        if (pic < 0) BitmapFactory.decodeFile(file(this, -1 - pic).getPath(), o);
        else try (InputStream in = getAssets().open(pic >= DRAWING ? "disegno_" + (pic - DRAWING) + ".png" : "puzzle_" + pic + ".jpg")) {
            BitmapFactory.decodeStream(in, null, o);
        } catch (IOException e) {
            return;
        }
        Sounds.play(Sounds.SELECT);
        startActivity(new Intent(this, GameActivity.class).putExtra("tile", getIntent().getStringExtra("tile")).putExtra("fresh", true)
                .putExtra("level", getIntent().getIntExtra("level", 1)).putExtra("pic", pic).putExtra("wide", o.outWidth > o.outHeight));
        finish();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return; // a cancelled picker changes nothing
        int n = 0;
        while (file(this, n).exists()) n++;
        try {
            RoomActivity.savePhoto(this, data.getData(), file(this, n), 1080);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            Toast.makeText(this, Game.t("That picture could not be opened", "Impossibile aprire questa foto"), Toast.LENGTH_SHORT).show();
            return;
        }
        play(-1 - n); // straight into the game: the player chose it to play it
    }
}

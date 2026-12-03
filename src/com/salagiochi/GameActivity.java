package com.salagiochi;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;

public final class GameActivity extends Activity {
    static final long SLIDE_MS = 220;
    /** Suits as shapes in a 100x100 box. Font glyphs render as orange emoji on Android 6. */
    static final Path[] SHAPES = {spade(), heart(), club(), diamond(), star(), flag(), crown(), flower(), moon(), drop(), leaf(), sun(), disc()};
    static final Path CROWN = crown();

    static Path disc() {
        Path p = new Path();
        p.addCircle(50, 50, 50, Path.Direction.CW);
        return p;
    }

    static Path flag() {
        Path p = new Path();
        p.addRect(42, 8, 50, 84, Path.Direction.CW);
        p.moveTo(50, 8);
        p.lineTo(90, 28);
        p.lineTo(50, 48);
        p.close();
        p.addRect(24, 84, 68, 94, Path.Direction.CW);
        return p;
    }

    static Path flower() {
        Path p = new Path();
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5 - Math.PI / 2;
            p.addCircle(50 + 28 * (float) Math.cos(a), 52 + 28 * (float) Math.sin(a), 20, Path.Direction.CW);
        }
        p.addCircle(50, 52, 16, Path.Direction.CW);
        return p;
    }

    static Path moon() {
        Path p = new Path();
        p.moveTo(62, 4);
        p.cubicTo(30, 8, 8, 30, 8, 54);
        p.cubicTo(8, 80, 30, 96, 56, 96);
        p.cubicTo(72, 96, 86, 90, 94, 76);
        p.cubicTo(60, 84, 38, 62, 42, 38);
        p.cubicTo(44, 24, 52, 12, 62, 4);
        p.close();
        return p;
    }

    static Path drop() {
        Path p = new Path();
        p.moveTo(50, 2);
        p.cubicTo(44, 16, 14, 42, 14, 64);
        p.cubicTo(14, 84, 30, 98, 50, 98);
        p.cubicTo(70, 98, 86, 84, 86, 64);
        p.cubicTo(86, 42, 56, 16, 50, 2);
        p.close();
        return p;
    }

    static Path leaf() {
        Path p = new Path();
        p.moveTo(10, 92);
        p.cubicTo(4, 40, 40, 6, 94, 6);
        p.cubicTo(96, 60, 62, 96, 10, 92);
        p.close();
        return p;
    }

    static Path sun() {
        Path p = new Path();
        p.addCircle(50, 50, 24, Path.Direction.CW);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            p.moveTo(50 + 48 * (float) Math.cos(a), 50 + 48 * (float) Math.sin(a));
            p.lineTo(50 + 30 * (float) Math.cos(a + .28), 50 + 30 * (float) Math.sin(a + .28));
            p.lineTo(50 + 30 * (float) Math.cos(a - .28), 50 + 30 * (float) Math.sin(a - .28));
            p.close();
        }
        return p;
    }

    static Path crown() {
        Path p = new Path();
        p.moveTo(10, 90);
        p.lineTo(4, 28);
        p.lineTo(30, 54);
        p.lineTo(50, 12);
        p.lineTo(70, 54);
        p.lineTo(96, 28);
        p.lineTo(90, 90);
        p.close();
        return p;
    }

    static Path star() {
        Path p = new Path();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * i / 5 - Math.PI / 2;
            float r = i % 2 == 0 ? 50 : 20, x = 50 + r * (float) Math.cos(a), y = 53 + r * (float) Math.sin(a);
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    static Path stem(Path p) {
        p.moveTo(50, 55);
        p.lineTo(34, 100);
        p.lineTo(66, 100);
        p.close();
        return p;
    }

    static Path spade() {
        Path p = new Path();
        p.moveTo(50, 0);
        p.cubicTo(15, 32, 3, 48, 3, 62);
        p.cubicTo(3, 76, 14, 84, 26, 84);
        p.cubicTo(36, 84, 44, 79, 50, 70);
        p.cubicTo(56, 79, 64, 84, 74, 84);
        p.cubicTo(86, 84, 97, 76, 97, 62);
        p.cubicTo(97, 48, 85, 32, 50, 0);
        p.close();
        return stem(p);
    }

    static Path heart() {
        Path p = new Path();
        p.moveTo(50, 96);
        p.cubicTo(15, 65, 2, 45, 2, 28);
        p.cubicTo(2, 12, 15, 3, 28, 3);
        p.cubicTo(38, 3, 46, 9, 50, 18);
        p.cubicTo(54, 9, 62, 3, 72, 3);
        p.cubicTo(85, 3, 98, 12, 98, 28);
        p.cubicTo(98, 45, 85, 65, 50, 96);
        p.close();
        return p;
    }

    static Path club() {
        Path p = new Path();
        p.addCircle(50, 25, 23, Path.Direction.CCW);
        p.addCircle(25, 58, 23, Path.Direction.CCW);
        p.addCircle(75, 58, 23, Path.Direction.CCW);
        p.addCircle(50, 50, 14, Path.Direction.CCW);
        return stem(p);
    }

    static Path diamond() {
        Path p = new Path();
        p.moveTo(50, 0);
        p.lineTo(12, 50);
        p.lineTo(50, 100);
        p.lineTo(88, 50);
        p.close();
        return p;
    }

    Game g;
    String tile, id, lastSaved;
    int level, lastLang;
    Board board;
    LinearLayout root, bar, buttons;
    TextView status;
    Button undo, zoom, whole;
    /** A finger is colouring: the save waits until it lifts. */
    boolean stroke;
    /** Paint by Numbers: the areas of the picture in play. Area i is pile i. */
    Regions cut;
    SharedPreferences saves;
    boolean endShown;
    /** The last hint's instruction, shown until the game changes. */
    String hintText;
    final Handler handler = new Handler(Looper.getMainLooper());
    final Runnable step = () -> {
        boolean more = g.aiStep();
        changed();
        if (more) handler.postDelayed(this.step, g.stepMs);
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Settings.load(this);
        Sounds.init(this);
        lastLang = Settings.lang;
        tile = getIntent().getStringExtra("tile");
        saves = Settings.game(this, tile);
        Game.byValue = saves.getBoolean("by_value", "canasta".equals(tile));
        if (state == null && getIntent().getBooleanExtra("fresh", false)) {
            level = getIntent().getIntExtra("level", Game.defaultLevel(tile));
            Jigsaw.nextPic = getIntent().getIntExtra("pic", 0);
            Jigsaw.nextWide = getIntent().getBooleanExtra("wide", false);
            id = Game.variant(tile, level, getIntent().getIntExtra("seats", 2));
            Settings.started(this, tile);
            g = Game.make(id, level);
            mosaic(getIntent().getIntExtra("pic", 0), true);
            Sounds.deal(g.dealt());
        } else if (!open("") && !open("manual_")) {
            level = Game.defaultLevel(tile);
            id = Game.variant(tile, level, 2);
            Settings.started(this, tile);
            g = Game.make(id, level);
            mosaic(0, true);
        }

        Button menu = button("Menu");
        menu.setOnClickListener(v -> {
            Sounds.play(Sounds.SELECT);
            showMenu();
        });
        undo = button(Game.t("Undo", "Annulla"));
        undo.setOnClickListener(v -> {
            g.undo();
            board.tapped = true;
            changed();
        });
        status = new TextView(this);
        status.setTextColor(Style.CREAM);
        status.setTextSize(18);
        status.setTypeface(Style.serif());
        status.setGravity(Gravity.CENTER);

        Button rules = button(Game.t("Rules", "Regole"));
        rules.setOnClickListener(v -> showRules());

        buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        int gap = Style.dp(this, 6);
        buttons.setDividerDrawable(new android.graphics.drawable.ColorDrawable(0) {
            @Override public int getIntrinsicWidth() { return gap; }
            @Override public int getIntrinsicHeight() { return gap; }
        });
        buttons.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        buttons.addView(menu);
        buttons.addView(undo);
        if (g.actionLabel() != null) {
            Button action = button(g.actionLabel());
            action.setOnClickListener(v -> {
                board.tapped = true;
                if (g.action()) acted();
                else changed();
            });
            buttons.addView(action);
        }
        if (g.sorts) {
            Button sort = button(Game.t("Sort", "Ordina"));
            sort.setOnClickListener(v -> {
                Game.byValue = !Game.byValue;
                saves.edit().putBoolean("by_value", Game.byValue).apply();
                g.tidy();
                g.toast = Game.byValue ? Game.t("Sorted by value", "Carte ordinate per valore") : Game.t("Sorted by suit", "Carte ordinate per seme");
                changed();
            });
            buttons.addView(sort);
        }
        zoom = button("Zoom");
        zoom.setOnClickListener(v -> {
            Sounds.play(Sounds.SELECT);
            board.zoomButton();
        });
        buttons.addView(zoom);
        whole = button(Game.t("Picture", "Figura"));
        whole.setOnClickListener(v -> showPicture());
        buttons.addView(whole);
        Button hint = button(Game.t("Hint", "Aiuto"));
        hint.setOnClickListener(v -> giveHint());
        buttons.addView(hint);
        buttons.addView(rules);

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(0x33000000);
        bar.setPadding(gap, gap, gap, gap / 2);
        bar.addView(buttons);
        bar.addView(status);

        root = new LinearLayout(this);
        root.setFitsSystemWindows(true);
        root.setBackground(Style.table(this));
        board = new Board(this);
        root.addView(bar);
        root.addView(board);
        arrange();
        setContentView(root);
        changed();
    }

    /** Toolbar on top in portrait, down the left side in landscape, where height is scarce. */
    void arrange() {
        boolean wide = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        g.orient(wide);
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        buttons.setOrientation(wide ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        for (int i = 0; i < buttons.getChildCount(); i++)
            buttons.getChildAt(i).setLayoutParams(wide ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1));
        bar.setLayoutParams(wide ? new LinearLayout.LayoutParams(Style.dp(this, 130), -1) : new LinearLayout.LayoutParams(-1, -2));
        board.setLayoutParams(wide ? new LinearLayout.LayoutParams(0, -1, 1) : new LinearLayout.LayoutParams(-1, 0, 1));
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        arrange();
        board.reset();
    }

    Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        Style.button(b);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(Style.dp(this, 42));
        b.setMinimumHeight(Style.dp(this, 42));
        int side = Style.dp(this, 4);
        b.setPadding(side, 0, side, 0);
        b.setSingleLine(true);
        float base = b.getTextSize();
        b.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            // A row of four is narrow: a label that does not fit shrinks, and grows back when there is room again.
            float room = b.getWidth() - b.getCompoundPaddingLeft() - b.getCompoundPaddingRight();
            android.graphics.Paint measure = new android.graphics.Paint(b.getPaint());
            measure.setTextSize(base);
            float want = measure.measureText(b.getText().toString()), size = room > 0 && want > room ? base * room / want : base;
            if (Math.abs(size - b.getTextSize()) > .5f) b.post(() -> b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size));
        });
        return b;
    }

    void giveHint() {
        g.suggest();
        board.glow.clear();
        board.glow.addAll(g.marks);
        board.glowFor = g.save();
        if (!g.marks.isEmpty()) board.show(g.piles.get(g.marks.get(0)[0]));
        hintText = g.toast; // in the status line, because a toast would cover the hand
        g.toast = null;
        board.tapped = true;
        changed();
    }

    void showRules() {
        Sounds.play(Sounds.INFO);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(this, 20);
        box.setPadding(pad, pad / 2, pad, pad / 2);
        String[] levels = Game.levels(tile);
        if (levels[level] != null) box.addView(rulesText(levels[level], Style.GOLD, 16));

        ArrayList<Rules.Part> parts = Rules.parts(g);
        ImageView picture = new ImageView(this);
        picture.setImageBitmap(board.picture(parts));
        picture.setAdjustViewBounds(true);
        picture.setMaxHeight(Style.dp(this, 320));
        box.addView(picture, new LinearLayout.LayoutParams(-1, -2));
        StringBuilder legend = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) legend.append(i + 1).append("  ").append(parts.get(i).label).append('\n');
        box.addView(rulesText(legend.toString().trim(), Style.CREAM, 16));

        String[] text = Rules.text(tile);
        String[] headings = {Game.t("Goal", "Scopo"), Game.t("Rules", "Regole"), Game.t("Controls", "Comandi")};
        for (int i = 0; i < 3; i++) {
            box.addView(rulesText(headings[i], Style.GOLD, 20));
            box.addView(rulesText(i == 0 ? text[i] : "•  " + text[i].replace("\n", "\n•  "), Style.CREAM, 17));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this).setTitle(Game.title(id)).setView(scroll).setPositiveButton("OK", Sounds.CLICK).show();
    }

    /** Whether this game is played on a picture from the gallery: a jigsaw, or a painting, photo or drawing to colour. */
    boolean pictured() { return g instanceof Jigsaw || g.zoomW > 0; }

    /** The whole picture as it will look when finished, to play from. */
    void showPicture() {
        Sounds.play(Sounds.INFO);
        int pic = g.v[g instanceof Jigsaw ? Jigsaw.PIC : Colori.PIC];
        ImageView picture = new ImageView(this);
        picture.setImageBitmap(PuzzleActivity.load(this, pic, 1));
        picture.setAdjustViewBounds(true);
        if (pic >= PuzzleActivity.DRAWING) picture.setBackgroundColor(0xFFFFFFFF); // a drawing is clear around its subject
        int pad = Style.dp(this, 12);
        picture.setPadding(pad, pad, pad, 0);
        new AlertDialog.Builder(this).setView(picture).setPositiveButton("OK", Sounds.CLICK).show();
    }

    TextView rulesText(String s, int color, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setPadding(0, Style.dp(this, 6), 0, Style.dp(this, 2));
        return t;
    }

    /** Loads a save ("" for the autosave, "manual_" for the player's own). False if missing or damaged. */
    boolean open(String prefix) {
        String saved = saves.getString(prefix.isEmpty() ? "auto" : "manual", null), savedId = saves.getString(prefix + "id", null);
        if (saved == null || savedId == null) return false;
        int savedLevel = saves.getInt(prefix + "level", 1);
        try {
            Game loaded = Game.make(savedId, savedLevel);
            loaded.restore(saved);
            g = loaded;
            id = savedId;
            level = savedLevel;
            mosaic(0, false);
            return true;
        } catch (RuntimeException e) {
            Log.w("Carte", "damaged save for " + tile, e);
            return false;
        }
    }

    /**
     * Brings the picture to a colouring game: squares of a few colours for Colour by Number above Easy, areas for Paint by Numbers.
     * A fresh game starts the picture. A loaded one only needs its areas found again, and starts over if they no longer fit the save.
     */
    void mosaic(int pic, boolean fresh) {
        cut = null;
        if (!(g instanceof Colori)) return;
        Colori c = (Colori) g;
        if (!c.areas && (level == 0 || !fresh)) return;
        if (!fresh) pic = c.v[Colori.PIC];
        Bitmap art = PuzzleActivity.load(this, pic, pic >= PuzzleActivity.DRAWING ? 1 : 2);
        if (art == null && c.areas) art = PuzzleActivity.load(this, pic = 0, 2); // areas cannot be played without a picture
        if (art == null) return; // Colour by Number keeps its random squares
        int[] px = new int[art.getWidth() * art.getHeight()];
        art.getPixels(px, 0, art.getWidth(), 0, 0, art.getWidth(), art.getHeight());
        if (!c.areas) {
            c.picture(pic, px, art.getWidth(), art.getHeight());
            return;
        }
        // ponytail: found on the main thread, about half a second on a desktop. Move to a worker thread with a "please wait" if a slow phone stalls here.
        cut = new Regions(px, art.getWidth(), art.getHeight(), c.crayon.length, Colori.LEAST[level], Colori.MOST[level]);
        if (fresh || !c.fits(cut)) c.areas(pic, cut);
    }

    void persist() {
        if (stroke) return;
        boolean over = g.result() != 0;
        String now = over ? null : g.dump();
        if (now != null && now.equals(lastSaved)) return;
        lastSaved = now;
        SharedPreferences.Editor e = saves.edit();
        if (over) e.remove("auto");
        else e.putString("auto", now).putString("id", id).putInt("level", level);
        e.apply();
    }

    void newGame() {
        MainActivity.askNew(this, tile, (lvl, seats) -> {
            if (Game.gallery(tile, lvl)) { // the picture is chosen on its own screen, which starts the game afresh
                startActivity(new Intent(this, PuzzleActivity.class).putExtra("tile", tile).putExtra("level", lvl));
                finish();
                return;
            }
            handler.removeCallbacks(step);
            level = lvl;
            id = Game.variant(tile, lvl, seats);
            Settings.started(this, tile);
            g = Game.make(id, lvl);
            reloaded();
            Sounds.deal(g.dealt());
        });
    }

    void reloaded() {
        endShown = false;
        arrange();
        board.reset();
        acted();
    }

    void showMenu() {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        labels.add(Game.t("New game", "Nuova partita"));
        actions.add(this::newGame);
        labels.add(Game.t("Save game", "Salva partita"));
        actions.add(() -> {
            saves.edit().putString("manual", g.dump()).putString("manual_id", id).putInt("manual_level", level)
                    .putLong("manual_time", System.currentTimeMillis()).apply();
            Toast.makeText(this, Game.t("Game saved", "Partita salvata"), Toast.LENGTH_SHORT).show();
        });
        if (saves.contains("manual")) {
            labels.add(Game.t("Load saved game", "Carica partita") + " (" + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(saves.getLong("manual_time", 0))) + ")");
            actions.add(() -> new AlertDialog.Builder(this)
                    .setMessage(Game.t("Replace this game with your saved one?", "Sostituire questa partita con quella salvata?"))
                    .setPositiveButton(Game.t("Load", "Carica"), (d, w) -> {
                        Sounds.play(Sounds.SELECT);
                        handler.removeCallbacks(step);
                        if (open("manual_")) reloaded();
                        else Toast.makeText(this, Game.t("That save is damaged", "Salvataggio danneggiato"), Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton(Game.t("Cancel", "Annulla"), Sounds.CLICK).show());
        }
        labels.add(Game.t("Settings", "Impostazioni"));
        actions.add(() -> startActivity(new Intent(this, SettingsActivity.class)));
        labels.add(Game.t("Back to games", "Torna ai giochi"));
        actions.add(this::finish);
        new AlertDialog.Builder(this)
                .setItems(labels.toArray(new String[0]), (d, w) -> {
                    Sounds.play(Sounds.SELECT);
                    actions.get(w).run();
                })
                .show();
    }

    void acted() {
        handler.removeCallbacks(step);
        handler.postDelayed(step, g.stepMs);
        changed();
    }

    void changed() {
        g.place();
        if (g.notice != null) board.oldN = -1; // a fresh deal should appear, not fly in from the last round
        if (hintText != null && !g.save().equals(board.glowFor)) {
            board.glow.clear();
            hintText = null;
        }
        boolean moved = board.slide(), quiet = g.fallIn;
        board.stale = true;
        g.sweep = g.arrive = null;
        g.glide = null;
        g.fallIn = false;
        board.invalidate();
        String line = hintText != null ? hintText : g.status();
        status.setText(line);
        status.setVisibility(line.isEmpty() ? View.GONE : View.VISIBLE);
        undo.setVisibility(g.undoable ? View.VISIBLE : View.GONE);
        zoom.setVisibility(g.zoomW > 0 ? View.VISIBLE : View.GONE);
        whole.setVisibility(pictured() ? View.VISIBLE : View.GONE);
        persist();
        if (g.notice != null && g.dealt() == 0) Sounds.play(Sounds.INFO);
        else if (g.notice != null) Sounds.deal(g.dealt());
        else if (board.drawn > 0) Sounds.deal(board.drawn);
        else if (moved && !quiet) Sounds.play(Sounds.SELECT);
        else if (g.toast != null) Sounds.play(Sounds.REFUSE);
        else if (board.tapped) Sounds.play(Sounds.SELECT);
        board.tapped = false;
        if (g.toast != null) {
            Toast.makeText(this, g.toast, Toast.LENGTH_SHORT).show();
            g.toast = null;
        }
        if (g.earned > 0) {
            earned(g.earned);
            quest(Quests.STAGES);
        }
        g.earned = 0;
        if (g.notice != null && !isFinishing()) {
            new AlertDialog.Builder(this).setMessage(g.notice).setPositiveButton("OK", Sounds.CLICK).show();
            g.notice = null;
        }
        int r = g.result();
        if (r == 0 || endShown || isFinishing()) return;
        endShown = true;
        Settings.finished(this, tile, r);
        if (r == 1) {
            earned(1);
            quest(Quests.WINS);
        }
        Sounds.play(r == 1 ? Sounds.WIN : Sounds.LOSE);
        if (r == 1) board.celebrate();
        String[] text ={"", Game.t("You won!", "Hai vinto!"), Game.t("You lost", "Hai perso"), Game.t("Draw", "Pareggio")};
        String about = g instanceof Jigsaw ? PuzzleActivity.about(this, g.v[Jigsaw.PIC]) : g.zoomW > 0 ? PuzzleActivity.about(this, g.v[Colori.PIC]) : null;
        board.zoom = 1; // the whole picture, for the dialog and behind it
        AlertDialog.Builder end = new AlertDialog.Builder(this);
        Bitmap shot = g instanceof Jigsaw ? board.art : g.paints ? board.picture(new ArrayList<>()) : null;
        if (shot != null) { // the dialog covers the finished picture, so it shows it
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = Style.dp(this, 20);
            box.setPadding(pad, pad / 2, pad, 0);
            ImageView picture = new ImageView(this);
            picture.setImageBitmap(shot);
            picture.setAdjustViewBounds(true);
            picture.setMaxHeight(Style.dp(this, 260));
            box.addView(picture, new LinearLayout.LayoutParams(-1, -2));
            box.addView(rulesText(about != null ? about : g.status(), Style.CREAM, 16));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(box);
            end.setView(scroll);
        } else end.setMessage(g.status());
        end
                .setTitle(text[r])
                .setCancelable(false)
                .setPositiveButton(Game.t("New game", "Nuova partita"), (d, w) -> {
                    Sounds.play(Sounds.SELECT);
                    newGame();
                })
                .setNegativeButton(Game.t("Menu", "Menu"), (d, w) -> {
                    Sounds.play(Sounds.SELECT);
                    finish();
                })
                .show();
    }

    void earned(int stars) {
        Settings.award(this, stars);
        Toast.makeText(this, Game.t("A star for your room!", "Una stella per la tua sala!"), Toast.LENGTH_SHORT).show();
    }

    void quest(int what) {
        int stars = Settings.quest(this, what, Arrays.asList(Game.TILES).indexOf(tile));
        if (stars == 0) return;
        Sounds.play(Sounds.WIN);
        Toast.makeText(this, Game.t("Daily quest done! Stars: ", "Missione completata! Stelle: ") + stars, Toast.LENGTH_LONG).show();
    }

    @Override protected void onResume() {
        super.onResume();
        Settings.load(this);
        if (Settings.lang != lastLang) {
            recreate();
            return;
        }
        root.setBackground(Style.table(this)); // settings may have changed while away
        board.back = null;
        board.invalidate();
        handler.postDelayed(step, g.stepMs);
    }

    @Override protected void onPause() {
        super.onPause();
        Sounds.deal(0); // a deal still sounding would play over the menu's sounds
        handler.removeCallbacks(step);
        persist();
    }

    final class Board extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), smooth = new Paint(Paint.FILTER_BITMAP_FLAG);
        final LruCache<Integer, Bitmap> faces = new LruCache<>(10);
        final RectF rect = new RectF(), panel = new RectF();
        Bitmap back;
        /** What the last hint lit up, kept until the game changes. */
        final ArrayList<int[]> glow = new ArrayList<>();
        String glowFor;
        final float[] oldX = new float[120], oldY = new float[120], newX = new float[120], newY = new float[120];
        final int[] oldId = new int[120], oldPile = new int[120], newId = new int[120], newPile = new int[120];
        int oldN = -1;
        final ArrayList<float[]> flights = new ArrayList<>();
        /** Stands in for the pile of a tile in flight, which may already be gone from the table. */
        final Game.Pile ghost = new Game.Pile(0, 0, 0, 0);
        boolean[][] flying = new boolean[g.piles.size()][111];
        final ArrayList<float[]> confetti = new ArrayList<>();
        float confettiTime;
        float progress, flyX, flyY;
        Game.Pile flyPile;
        int flyIndex;
        ValueAnimator anim;
        final float[] xs = new float[111], ys = new float[111];
        final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        float unit, left, top, w, h;
        Game.Pile held;
        int heldIndex;
        boolean moved, tapped;
        /** Face-down cards that the last slide took off a stack, so they count as dealt. */
        int drawn;
        float downX, downY, fingerX, fingerY;

        Board(Context c) { super(c); }

        /** Call after g is replaced: variants can have a different number of piles. */
        void reset() {
            if (anim != null) anim.cancel();
            flying = new boolean[g.piles.size()][111];
            oldN = -1;
            zoom = 1;
            panX = panY = 0;
            stale = true;
            confetti.clear();
        }

        boolean glows(int pile, int i) {
            for (int[] m : glow) if (m[0] == pile && m[1] == i) return true;
            return false;
        }

        void ring(Canvas c, float x, float y) {
            rect.set(x, y, x + w, y + h);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(w * .14f);
            paint.setColor(0x55FFC107);
            c.drawRoundRect(rect, w * .08f, w * .08f, paint);
            paint.setStrokeWidth(w * .06f);
            paint.setColor(0xFFFFC107);
            c.drawRoundRect(rect, w * .08f, w * .08f, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        /** A pale panel behind the player's own melds, from g.ownMelds(). */
        void panel(Canvas c) {
            Game.Pile[] ps = g.ownMelds();
            if (ps == null) return;
            float x0 = Float.MAX_VALUE, y0 = x0, x1 = -x0, y1 = -x0;
            for (Game.Pile p : ps) {
                if (p.n == 0 || p.x < 0) continue;
                place(p);
                x0 = Math.min(x0, xs[0]);
                y0 = Math.min(y0, ys[0]);
                x1 = Math.max(x1, xs[p.n - 1] + w);
                y1 = Math.max(y1, ys[p.n - 1] + h);
            }
            if (x1 < x0) return;
            float pad = w * .12f;
            rect.set(x0 - pad, y0 - pad, x1 + pad, y1 + pad);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x33FFFFFF);
            c.drawRoundRect(rect, pad * 2, pad * 2, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(w * .04f);
            paint.setColor(0x99FFFFFF);
            c.drawRoundRect(rect, pad * 2, pad * 2, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        /** The table as it is now, at half size, with numbered gold markers on the given parts. */
        Bitmap picture(ArrayList<Rules.Part> parts) {
            measure();
            float used = 0; // the empty felt below the cards would only push the text down
            for (Game.Pile p : g.piles) {
                if (p.x < 0) continue;
                place(p);
                used = Math.max(used, ys[Math.max(0, p.n - 1)] + h);
            }
            Bitmap b = Bitmap.createBitmap(Math.max(1, getWidth() / 2), Math.max(1, Math.min(getHeight(), (int) used + 8) / 2), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            android.graphics.drawable.Drawable felt = Style.table(getContext());
            felt.setBounds(0, 0, b.getWidth(), b.getHeight());
            felt.draw(c);
            c.scale(.5f, .5f);
            draw(c);
            measure();
            float radius = Math.max(unit * .3f, getWidth() * .04f);
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(radius * 1.25f);
            for (int i = 0; i < parts.size(); i++) {
                place(parts.get(i).pile);
                float x = xs[0] + w / 2, y = ys[0] + h / 2;
                paint.setColor(0xFF111111);
                c.drawCircle(x, y, radius * 1.1f, paint);
                paint.setColor(0xFFFFC107);
                c.drawCircle(x, y, radius, paint);
                paint.setColor(0xFF111111);
                String number = String.valueOf(i + 1);
                c.drawText(number, x - paint.measureText(number) / 2, y - (paint.ascent() + paint.descent()) / 2, paint);
            }
            return b;
        }

        /** Brief shower of suits behind the win dialog. */
        void celebrate() {
            if (!Settings.anim) return;
            confetti.clear();
            for (int i = 0; i < 60; i++)
                confetti.add(new float[]{(float) Math.random() * getWidth(), -(float) Math.random() * getHeight() * .6f,
                        (float) Math.random() * 120 - 60, .9f + (float) Math.random() * .5f, i % 4, 10 + (float) Math.random() * 16});
            ValueAnimator shower = ValueAnimator.ofFloat(0, 1).setDuration(2200);
            shower.addUpdateListener(u -> {
                confettiTime = (float) u.getAnimatedValue();
                invalidate();
            });
            shower.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator x) {
                    confetti.clear();
                    invalidate();
                }
            });
            shower.start();
        }

        void drawConfetti(Canvas c) {
            float density = getResources().getDisplayMetrics().density;
            for (float[] f : confetti) {
                float size = f[5] * density, x = f[0] + f[2] * confettiTime * density, y = f[1] + f[3] * confettiTime * getHeight() * 1.3f;
                paint.setColor(new int[]{Style.GOLD, 0xFFC62828, Style.CREAM, 0xFFD9B45B}[(int) f[4]]);
                paint.setAlpha((int) (255 * Math.min(1, (1 - confettiTime) * 4)));
                suit(c, (int) f[4], x, y, size);
            }
            paint.setAlpha(255);
        }

        void measure() {
            unit = Math.min(getWidth() / g.cols, getHeight() / g.rows);
            left = (getWidth() - g.cols * unit) / 2;
            top = g.center ? (getHeight() - g.rows * unit) / 2 : 0;
            w = unit * g.cardWidth;
            h = w * g.cardRatio;
            int bw = Math.max(1, Math.round(w));
            if (back == null || back.getWidth() != bw) back = makeBack(bw, Math.max(1, Math.round(h)));
        }

        /** Fills xs/ys with pixel positions, squeezing fans that would leave the screen. */
        void place(Game.Pile p) {
            float z = zooms(p) ? zoom : 1;
            w = unit * g.cardWidth * p.size * z;
            h = w * g.cardRatio;
            float x = left + p.x * unit * z, y = top + p.y * unit * z, ex = 0, ey = 0;
            if (z > 1) {
                x += panX;
                y += panY;
            }
            if (p.wrap > 0 && p.n > p.wrap) {
                float step = unit * .75f, y0 = Math.min(y, getHeight() - h - (p.n - 1) / p.wrap * step);
                for (int i = 0; i < p.n; i++) {
                    xs[i] = x + i % p.wrap * p.dx * unit;
                    ys[i] = y0 + i / p.wrap * step;
                }
                return;
            }
            for (int i = 1; i < p.n; i++) {
                if (stacked(p, i)) continue;
                ex += p.dx * unit;
                ey += p.dy * unit * (Game.up(p.c[i - 1]) ? 1 : .4f);
            }
            float sx = ex > 0 ? Math.min(1, (left + (p.maxX > 0 ? p.maxX : g.cols) * unit - w - x) / ex) : 1;
            float sy = ey > 0 ? Math.min(1, ((p.maxY > 0 ? top + p.maxY * unit : getHeight()) - h - y) / ey) : 1;
            xs[0] = x;
            ys[0] = y;
            for (int i = 1; i < p.n; i++) {
                boolean still = stacked(p, i);
                xs[i] = xs[i - 1] + (still ? 0 : p.dx * unit * sx);
                ys[i] = ys[i - 1] + (still ? 0 : p.dy * unit * sy * (Game.up(p.c[i - 1]) ? 1 : .4f));
            }
        }

        boolean stacked(Game.Pile p, int i) { return p.fan > 0 && i <= p.n - p.fan; }

        boolean inside(float px, float py, float x, float y) { return px >= x && px <= x + w && py >= y && py <= y + h; }

        void hit(float px, float py) {
            held = null;
            boolean outside = g.zoomW > 0 && (px < left || py < top || px > left + g.zoomW * unit || py > top + g.zoomH * unit);
            if (cut != null && !outside) { // an area is found from the picture's pixels, not from a pile's place
                float s = g.zoomW * unit * zoom / cut.w;
                int x = (int) ((px - left - panX) / s), y = (int) ((py - top - panY) / s);
                int id = x >= 0 && y >= 0 && x < cut.w && y < cut.h ? cut.at[y * cut.w + x] : -1;
                if (id >= 0 && id < ((Colori) g).cell.length) {
                    held = g.piles.get(id);
                    heldIndex = 0;
                }
                return;
            }
            for (int a = g.piles.size() - 1; a >= 0; a--) {
                Game.Pile p = g.piles.get(a);
                if (p.x < 0 || outside && zooms(p)) continue; // a zoomed picture reaches past its frame, where it is not drawn
                place(p);
                if (p.n == 0 && p.slot && inside(px, py, xs[0], ys[0])) {
                    held = p;
                    heldIndex = -1;
                    return;
                }
                for (int i = p.n - 1; i >= 0; i--)
                    if (inside(px, py, xs[i], ys[i])) {
                        held = p;
                        heldIndex = i;
                        return;
                    }
            }
        }

        Game.Pile dropTarget() {
            for (Game.Pile q : g.piles) {
                if (q == held || q.x < 0 || !g.canDrop(held, heldIndex, q)) continue;
                place(q);
                if (g.tiles) { // tiles sit edge to edge, so only the one under the finger counts
                    if (inside(fingerX, fingerY, xs[0], ys[0])) return q;
                    continue;
                }
                float y = ys[Math.max(0, q.n - 1)];
                if (fingerX > xs[0] - unit * .1f && fingerX < xs[0] + w + unit * .1f
                        && fingerY > ys[0] - unit * .3f && fingerY < y + h + unit * .6f) return q;
            }
            return null;
        }

        boolean dragging() { return held != null && moved && heldIndex >= 0 && g.canGrab(held, heldIndex); }

        /** How far the picture is zoomed, and where its corner has moved to, in pixels. Crayons stay put. */
        float zoom = 1, panX, panY;
        static final int PAINT = 0, PAN = 1, PINCH = 2;
        int mode;
        float lastX, lastY, lastSpan;
        boolean counted;

        boolean zooms(Game.Pile p) { return g.zoomW > 0 && p.size == 1; }

        /** Zooms about a point on the screen, then moves the picture, and keeps it covering its frame. */
        void zoomBy(float ratio, float x, float y, float dx, float dy) {
            measure();
            float most = g.zoomMost > 0 ? g.zoomMost : Math.max(1, Style.dp(getContext(), 44) / (unit * g.cardWidth)), z = Math.max(1, Math.min(most, zoom * ratio));
            panX = x - left - (x - left - panX) * z / zoom + dx;
            panY = y - top - (y - top - panY) * z / zoom + dy;
            zoom = z;
            panX = Math.min(0, Math.max(panX, g.zoomW * unit * (1 - zoom)));
            panY = Math.min(0, Math.max(panY, g.zoomH * unit * (1 - zoom)));
            invalidate();
        }

        /** The Zoom button: in to squares large enough to read, or back out to the whole picture. */
        void zoomButton() {
            measure();
            float x = left + g.zoomW * unit / 2, y = top + g.zoomH * unit / 2;
            zoomBy(zoom > 1 ? 1 / zoom : g.zoomMost > 0 ? 3 : Math.max(2, Style.dp(getContext(), 30) / (unit * g.cardWidth)), x, y, 0, 0);
        }

        /** Brings a square or an area of a zoomed picture to the middle. */
        void show(Game.Pile p) {
            if (zoom == 1 || !zooms(p)) return;
            measure();
            int id = g.piles.indexOf(p);
            boolean area = cut != null && id < cut.n;
            float x = area ? cut.x[id] * g.zoomW / cut.w : p.x + .5f, y = area ? cut.y[id] * g.zoomH / cut.h : p.y + .5f;
            zoomBy(1, 0, 0, g.zoomW * unit / 2 - x * unit * zoom - panX, g.zoomH * unit / 2 - y * unit * zoom - panY);
        }

        /** Paint by Numbers: the picture as pixels, redone when the game changes. */
        Bitmap sheet;
        int[] ink;
        boolean stale = true;

        void repaint() {
            Colori c = (Colori) g;
            int n = Math.min(cut.n, c.cell.length), pick = c.v[Colori.PICK], w = cut.w;
            int[] fill = new int[cut.n];
            boolean[] done = new boolean[cut.n];
            for (int i = 0; i < n; i++) {
                int v = c.cell[i].c[0];
                done[i] = (v & Colori.DONE) != 0;
                fill[i] = done[i] ? c.rgb(v & ~Colori.DONE) : glows(i, 0) ? 0xFFFFC107 : v == pick ? Colori.PICKED : v > 0 ? c.faint(v) : 0xFFFDFBF4;
            }
            if (ink == null || ink.length != cut.at.length) {
                ink = new int[cut.at.length];
                sheet = Bitmap.createBitmap(w, cut.h, Bitmap.Config.ARGB_8888);
            }
            for (int i = 0; i < ink.length; i++) {
                int id = cut.at[i], right = i % w < w - 1 ? cut.at[i + 1] : id, below = i < ink.length - w ? cut.at[i + w] : id;
                // A line between two areas goes once both are coloured, so the finished picture is clean.
                boolean line = right != id && !(done[id] && done[right]) || below != id && !(done[id] && done[below]);
                ink[i] = line ? 0xFF7A7468 : fill[id];
            }
            sheet.setPixels(ink, 0, w, 0, 0, w, cut.h);
            stale = false;
        }

        /** The picture inside its frame, and the number of each area still to colour that has room for one at this zoom. */
        void areas(Canvas c) {
            if (stale || sheet == null) repaint();
            float s = g.zoomW * unit * zoom / cut.w, x0 = left + panX, y0 = top + panY;
            rect.set(x0, y0, x0 + cut.w * s, y0 + cut.h * s);
            c.drawBitmap(sheet, null, rect, smooth);
            Colori game = (Colori) g;
            float least = Style.dp(getContext(), 7), most = Style.dp(getContext(), 18);
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setColor(0xFF1E2A24);
            for (int i = 0; i < Math.min(cut.n, game.cell.length); i++) {
                int v = game.cell[i].c[0];
                float room = cut.room[i] * s, x = x0 + (cut.x[i] + .5f) * s, y = y0 + (cut.y[i] + .5f) * s;
                if ((v & Colori.DONE) != 0 || room < least || c.quickReject(x - room, y - room, x + room, y + room, Canvas.EdgeType.BW)) continue;
                String text = String.valueOf(v);
                paint.setTextSize(Math.min(most, room * (text.length() > 1 ? 1f : 1.3f)));
                c.drawText(text, x - paint.measureText(text) / 2, y - (paint.ascent() + paint.descent()) / 2, paint);
            }
        }

        void touch(boolean first) {
            if (g.userTap(held, heldIndex)) {
                tapped = true;
                if (!counted) quest(Quests.MOVES); // a stroke is one move, however many squares it fills
                counted = true;
                acted();
            } else if (first) changed();
            else g.toast = null; // a stroke passing over other colours is not a mistake
        }

        /**
         * Colouring. One finger colours every square it crosses. On a zoomed picture, a finger that starts
         * off a square it could colour moves the picture instead. Two fingers zoom and move it.
         */
        boolean brush(MotionEvent e) {
            int action = e.getActionMasked();
            boolean end = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
            if (e.getPointerCount() > 1 && g.zoomW > 0) {
                float span = (float) Math.hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1)), x = (e.getX(0) + e.getX(1)) / 2, y = (e.getY(0) + e.getY(1)) / 2;
                if (mode == PINCH && action == MotionEvent.ACTION_MOVE && lastSpan > 1) zoomBy(span / lastSpan, x, y, x - lastX, y - lastY);
                mode = PINCH;
                lastSpan = action == MotionEvent.ACTION_MOVE ? span : 0; // a finger arriving or leaving shifts the middle, so the next move starts afresh
                lastX = x;
                lastY = y;
            } else if (action == MotionEvent.ACTION_DOWN) {
                stroke = true;
                moved = counted = false;
                downX = lastX = fingerX;
                downY = lastY = fingerY;
                hit(fingerX, fingerY);
                mode = zoom > 1 && (held == null || zooms(held) && !g.canGrab(held, 0)) ? PAN : PAINT;
                if (mode == PAINT && held != null && (held.size != 1 || g.canGrab(held, 0))) touch(true);
            } else if (action == MotionEvent.ACTION_MOVE && mode == PAN) {
                moved |= Math.hypot(fingerX - downX, fingerY - downY) > slop;
                if (moved) zoomBy(1, 0, 0, fingerX - lastX, fingerY - lastY);
                lastX = fingerX;
                lastY = fingerY;
            } else if (action == MotionEvent.ACTION_MOVE && mode == PAINT) {
                moved |= Math.hypot(fingerX - downX, fingerY - downY) > slop;
                Game.Pile was = held;
                hit(fingerX, fingerY);
                if (held != null && held != was) touch(false);
            } else if (action == MotionEvent.ACTION_UP && !moved && held != null && held.size == 1 && !g.canGrab(held, 0)) touch(true); // a tap, not a stroke, on a square of another colour: say which
            if (end) {
                held = null;
                mode = PAINT;
                stroke = false;
                persist(); // once per stroke: a large picture is too much to write for every square
            }
            return true;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            measure();
            fingerX = e.getX();
            fingerY = e.getY();
            if (g.paints) return brush(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = fingerX;
                    downY = fingerY;
                    moved = false;
                    hit(fingerX, fingerY);
                    break;
                case MotionEvent.ACTION_MOVE:
                    moved |= Math.hypot(fingerX - downX, fingerY - downY) > slop;
                    if (dragging()) invalidate();
                    break;
                case MotionEvent.ACTION_UP:
                    if (held != null) {
                        boolean done;
                        if (!moved) done = g.userTap(held, heldIndex);
                        else if (g.tiles && !dragging()) {
                            float mx = fingerX - downX, my = fingerY - downY;
                            boolean sideways = Math.abs(mx) > Math.abs(my);
                            done = g.swipe(held, heldIndex, sideways ? (mx > 0 ? 1 : -1) : 0, sideways ? 0 : (my > 0 ? 1 : -1));
                        } else if (dragging()) {
                            // A dropped card starts its slide from the finger, not from its old pile.
                            flyPile = held;
                            flyIndex = heldIndex;
                            flyX = fingerX - downX;
                            flyY = fingerY - downY;
                            Game.Pile q = dropTarget();
                            done = q != null && g.userDrop(held, heldIndex, q);
                        } else done = false;
                        tapped = done;
                        if (done) {
                            quest(Quests.MOVES);
                            acted();
                        } else changed();
                    }
                    held = null;
                    invalidate();
                    break;
                case MotionEvent.ACTION_CANCEL:
                    held = null;
                    invalidate();
                    break;
            }
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            if (oldN < 0) oldN = capture(oldX, oldY, oldId, oldPile);
            measure();
            boolean drag = dragging();
            int a = -1;
            boolean framed = g.zoomW > 0;
            if (framed) {
                c.save();
                c.clipRect(left, top, left + g.zoomW * unit, top + g.zoomH * unit);
                if (cut != null) areas(c);
            }
            panel(c);
            for (Game.Pile p : g.piles) {
                a++;
                if (p.x < 0) continue;
                if (framed && !zooms(p)) { // the zoomed picture's piles come first, then the ones that stay put
                    c.restore();
                    framed = false;
                }
                place(p);
                if (framed && c.quickReject(xs[0], ys[0], xs[0] + w, ys[0] + h, Canvas.EdgeType.BW)) continue;
                if (g.tiles) {
                    if (p.n > 0 && !flying[a][0] && !(drag && p == held)) {
                        float pop = popScale(a);
                        if (pop != 1) {
                            c.save();
                            c.scale(pop, pop, xs[0] + w / 2, ys[0] + h / 2);
                        }
                        tile(c, xs[0], ys[0], p);
                        if (pop != 1) c.restore();
                    }
                    else if (p.n == 0 && p.slot) slot(c, xs[0], ys[0]);
                    if (glows(a, 0) || g.paints && g.selected(p, 0) || g.ringed(p)) ring(c, xs[0], ys[0]);
                    continue;
                }
                int end = drag && p == held ? heldIndex : p.n;
                while (end > 0 && flying[a][end - 1]) end--; // a pile shows what is under a card leaving it
                if (end == 0 && p.slot) slot(c, xs[0], ys[0]);
                if (end == 0 && glows(a, 0)) ring(c, xs[0], ys[0]);
                boolean flat = p.dx == 0 && p.dy == 0;
                for (int i = flat ? Math.max(0, end - 1) : Math.max(0, p.fan > 0 ? end - p.fan : 0); i < end; i++) {
                    if (flying[a][i]) continue;
                    boolean sel = g.selected(p, i) || glows(a, i);
                    card(c, xs[i], ys[i] - (sel && p.dx > 0 ? unit * .25f : 0), p.c[i], sel, flat || i == end - 1); // raised so a fanned selection is obvious
                }
                String badge = g.badge(p);
                if (badge != null && end > 0) {
                    float s = w * .24f, bx = xs[end - 1] + w * .06f, by = ys[end - 1] + (p.badgeHigh ? w * .42f : h - s * 1.5f);
                    paint.setTextSize(s);
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    rect.set(bx, by, bx + paint.measureText(badge) + s * .6f, by + s * 1.35f);
                    paint.setColor(0xE6222222);
                    c.drawRoundRect(rect, s * .3f, s * .3f, paint);
                    paint.setColor(Color.WHITE);
                    c.drawText(badge, bx + s * .3f, by + s * 1.02f, paint);
                }
            }
            if (framed) c.restore();
            if (drag) {
                place(held);
                float ox = fingerX - downX, oy = fingerY - downY;
                if (g.tiles) tile(c, xs[0] + ox, ys[0] + oy, held);
                else for (int i = heldIndex; i < held.n; i++) card(c, xs[i] + ox, ys[i] + oy, held.c[i], false, i == held.n - 1);
            }
            for (float[] f : flights) {
                float fx = f[0] + (f[2] - f[0]) * progress, fy = f[1] + (f[3] - f[1]) * progress;
                if (g.tiles) {
                    ghost.c[0] = (int) f[4];
                    tile(c, fx, fy, ghost);
                } else card(c, fx, fy, (int) f[4], false, true);
            }
            drawConfetti(c);
        }

        @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
            oldN = -1;
            zoom = 1;
            panX = panY = 0;
        }

        /** Records where every visible card is. Returns the number of cards. */
        int capture(float[] x, float[] y, int[] id, int[] pile) {
            if (g.tiles && !g.slides) return 0;
            measure();
            int n = 0;
            for (int a = 0; a < g.piles.size(); a++) {
                Game.Pile p = g.piles.get(a);
                if (p.x < 0) continue;
                place(p);
                for (int i = 0; i < p.n; i++) {
                    x[n] = xs[i];
                    y[n] = ys[i];
                    id[n] = p.c[i] & (g.idMask | Game.UP);
                    pile[n++] = a * 1000 + i;
                }
            }
            return n;
        }

        /** Compares the table with the last recorded one and slides whatever moved. Rules need not know. */
        boolean slide() {
            if (anim != null) anim.cancel();
            if (pop != null) pop.cancel(); // a fast second swipe must not leave two pops driving popTime
            popTime = 1;
            drawn = 0;
            pops.clear();
            if (oldN < 0 || getWidth() == 0) return false;
            if (g.glide != null) return glide();
            int n = capture(newX, newY, newId, newPile);
            float arriveX = 0, arriveY = 0;
            if (g.arrive != null) {
                place(g.arrive);
                arriveX = xs[0];
                arriveY = ys[0];
            }
            boolean[] used = new boolean[oldN], settled = new boolean[n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < oldN && !settled[i]; j++)
                    if (!used[j] && ((oldId[j] ^ newId[i]) & g.idMask) == 0 && oldPile[j] / 1000 == newPile[i] / 1000
                            && Math.abs(oldX[j] - newX[i]) < 1 && Math.abs(oldY[j] - newY[i]) < 1) used[j] = settled[i] = true;
            for (int i = 0; i < n; i++) {
                if (settled[i]) continue;
                int best = -1; // decks can hold twin cards, so take the nearest one
                float bestDist = Float.MAX_VALUE;
                for (int j = 0; j < oldN; j++) {
                    if (used[j] || ((oldId[j] ^ newId[i]) & g.idMask) != 0) continue;
                    float dist = Math.abs(oldX[j] - newX[i]) + Math.abs(oldY[j] - newY[i]);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = j;
                    }
                }
                if (best < 0 && g.arrive == null && !g.fallIn) continue;
                int pile = newPile[i] / 1000, index = newPile[i] % 1000;
                if (best >= 0) used[best] = true;
                if (best < 0 ? !g.fallIn : (oldId[best] & Game.UP) == 0) drawn++;
                boolean dragged = best >= 0 && flyPile != null && g.piles.get(oldPile[best] / 1000) == flyPile && oldPile[best] % 1000 >= flyIndex;
                float fromX = best < 0 ? (g.fallIn ? newX[i] : arriveX) : oldX[best] + (dragged ? flyX : 0);
                float fromY = best < 0 ? (g.fallIn ? top - h : arriveY) : oldY[best] + (dragged ? flyY : 0);
                flights.add(new float[]{fromX, fromY, newX[i], newY[i], g.piles.get(pile).c[index] & ~Game.SEL});
                flying[pile][index] = true;
            }
            if (g.sweep != null) {
                place(g.sweep);
                int middle = Math.max(0, (g.sweep.n - 1) / 2);
                for (int j = 0; j < oldN; j++)
                    if (!used[j]) flights.add(new float[]{oldX[j], oldY[j], xs[middle], ys[middle], oldId[j]});
            }
            flyPile = null;
            System.arraycopy(newX, 0, oldX, 0, n);
            System.arraycopy(newY, 0, oldY, 0, n);
            System.arraycopy(newId, 0, oldId, 0, n);
            System.arraycopy(newPile, 0, oldPile, 0, n);
            oldN = n;
            if (flights.isEmpty()) return false;
            if (!Settings.anim) {
                land();
                return true;
            }
            progress = 0;
            anim = ValueAnimator.ofFloat(0, 1).setDuration(SLIDE_MS);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(u -> {
                progress = (float) u.getAnimatedValue();
                invalidate();
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator x) { land(); }
                @Override public void onAnimationCancel(Animator x) { land(); }
            });
            anim.start();
            return true;
        }

        /** Piles whose tile grows in (1) or swells (2) once a slide named by the rules has landed, and how far that has come. */
        final ArrayList<int[]> pops = new ArrayList<>();
        float popTime = 1;
        ValueAnimator pop;

        /** A slide the rules described: every tile goes where they say, quickly, and then new and joined tiles pop. */
        boolean glide() {
            for (int[] m : g.glide) {
                if (m[1] < 0) continue;
                // What arrives or appears there stays out of sight until the tiles land. A tile that stays put
                // flies too, to its own square: otherwise one that another joins would vanish for the slide.
                flying[m[1]][0] = true;
                if (m[0] < 0) {
                    pops.add(new int[]{m[1], -m[0]});
                    continue;
                }
                place(g.piles.get(m[0]));
                float fromX = xs[0], fromY = ys[0];
                place(g.piles.get(m[1]));
                flights.add(new float[]{fromX, fromY, xs[0], ys[0], m[2]});
            }
            oldN = capture(oldX, oldY, oldId, oldPile);
            if (!Settings.anim) {
                pops.clear();
                land();
                return true;
            }
            progress = 0;
            anim = ValueAnimator.ofFloat(0, 1).setDuration(110);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(u -> {
                progress = (float) u.getAnimatedValue();
                invalidate();
            });
            anim.addListener(new AnimatorListenerAdapter() {
                boolean cut;
                @Override public void onAnimationCancel(Animator x) { cut = true; }
                @Override public void onAnimationEnd(Animator x) {
                    land();
                    if (cut || pops.isEmpty()) return;
                    popTime = 0;
                    pop = ValueAnimator.ofFloat(0, 1).setDuration(140);
                    pop.addUpdateListener(u -> {
                        popTime = (float) u.getAnimatedValue();
                        invalidate();
                    });
                    pop.start();
                }
            });
            anim.start();
            return true;
        }

        /** How large to draw the tile of this pile right now: 1 unless it is popping. */
        float popScale(int pile) {
            if (popTime >= 1) return 1;
            for (int[] p : pops)
                if (p[0] == pile) return p[1] == 1 ? .3f + .7f * popTime : 1 + .18f * (float) Math.sin(Math.PI * popTime);
            return 1;
        }

        void land() {
            flights.clear();
            for (boolean[] row : flying) Arrays.fill(row, false);
            invalidate();
        }

        void suit(Canvas c, int s, float x, float y, float size) {
            c.save();
            c.translate(x, y);
            c.scale(size / 100, size / 100);
            c.drawPath(SHAPES[s], paint);
            c.restore();
        }

        Bitmap art;
        int artOf = Integer.MIN_VALUE;

        /** One piece of the jigsaw picture. Returns false when the picture is missing, so the piece shows its number. */
        boolean piece(Canvas c, float x, float y, Game.Pile p) {
            Jigsaw j = (Jigsaw) g;
            if (artOf != j.v[Jigsaw.PIC]) {
                artOf = j.v[Jigsaw.PIC];
                art = PuzzleActivity.load(getContext(), artOf, 1);
            }
            if (art == null) return false;
            // The middle of the picture, cut to 3 by 4 or 4 by 3.
            float shape = j.wide ? 4f / 3 : 3f / 4, cutW = Math.min(art.getWidth(), art.getHeight() * shape), cutH = cutW / shape;
            float pw = cutW / j.across, ph = cutH / j.down, sx = (art.getWidth() - cutW) / 2, sy = (art.getHeight() - cutH) / 2;
            int k = j.piece(p), at = g.piles.indexOf(p);
            android.graphics.Rect from = new android.graphics.Rect(Math.round(sx + k % j.across * pw), Math.round(sy + k / j.across * ph),
                    Math.round(sx + (k % j.across + 1) * pw), Math.round(sy + (k / j.across + 1) * ph));
            rect.set(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h)); // whole pixels, so pieces at home show no seam
            c.drawBitmap(art, from, rect, smooth);
            if (at == k) return true;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2, w * .025f));
            paint.setColor(0xCC1E2A24);
            rect.inset(paint.getStrokeWidth() / 2, paint.getStrokeWidth() / 2);
            c.drawRect(rect, paint);
            paint.setStyle(Paint.Style.FILL);
            if (at >= 0 && g.selected(p, 0)) ring(c, x, y);
            return true;
        }

        void tile(Canvas c, float x, float y, Game.Pile p) {
            if (g instanceof Jigsaw && piece(c, x, y, p)) return;
            float r = w * .1f;
            rect.set(x, y, x + w, y + h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(g.tileFill(p));
            c.drawRoundRect(rect, r, r, paint);
            if (g.slides || g.edges) { // stacked tiles need an edge to tell them apart
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1, w * .02f));
                paint.setColor(0x66000000);
                c.drawRoundRect(rect, r, r, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            paint.setColor(g.tileInk(p));
            int shape = g.tileShape(p);
            if (shape >= 0) {
                float s = w * .62f;
                suit(c, shape, x + (w - s) / 2, y + (h - s) / 2, s);
                int arrows = g.tileArrows(p);
                if (arrows != 0) arrows(c, x, y, arrows == 1);
                String label = g.tileLabel(p);
                if (label == null) return;
                paint.setColor(0xFF1E2A24);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(w * .3f);
                c.drawText(label, x + w - paint.measureText(label) - w * .06f, y + h - w * .08f, paint);
                return;
            }
            if (g.paints && w < Style.dp(getContext(), 15)) return; // too small to read: zooming in brings the numbers
            String text = g.tileText(p);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(w * .62f);
            if (paint.measureText(text) > w * .86f) paint.setTextSize(w * .62f * w * .86f / paint.measureText(text)); // long numbers shrink to fit
            c.drawText(text, x + (w - paint.measureText(text)) / 2, y + (h - paint.ascent() - paint.descent()) / 2, paint);
            String corner = g.tileCorner(p);
            if (corner != null) {
                paint.setTypeface(Typeface.DEFAULT);
                paint.setTextSize(w * .28f);
                c.drawText(corner, x + w * .07f, y + w * .3f, paint);
            }
            int notes = g.tileNotes(p);
            if (notes == 0) return;
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(w * .27f);
            for (int d = 0; d < 9; d++) {
                if ((notes >> d & 1) == 0) continue;
                String digit = String.valueOf(d + 1);
                c.drawText(digit, x + w * (d % 3 * 2 + 1) / 6 - paint.measureText(digit) / 2, y + h * (d / 3 * 2 + 1) / 6 - (paint.ascent() + paint.descent()) / 2, paint);
            }
        }

        /** Two small triangles at opposite edges, pointing outward. */
        void arrows(Canvas c, float x, float y, boolean across) {
            float m = w / 2, s = w * .12f;
            for (int side = -1; side <= 1; side += 2) {
                float tip = m + side * w * .47f, back = tip - side * s;
                Path a = new Path();
                a.moveTo(x + (across ? tip : m), y + (across ? m : tip));
                a.lineTo(x + (across ? back : m - s), y + (across ? m - s : back));
                a.lineTo(x + (across ? back : m + s), y + (across ? m + s : back));
                a.close();
                c.drawPath(a, paint);
            }
        }

        void slot(Canvas c, float x, float y) {
            rect.set(x, y, x + w, y + h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x2A000000);
            c.drawRoundRect(rect, w * .08f, w * .08f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(w * .015f);
            paint.setColor(0x55FBF3DF);
            c.drawRoundRect(rect, w * .08f, w * .08f, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        /** Card back drawn once per card size, since many are on screen at a time. */
        Bitmap makeBack(int bw, int bh) {
            Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float r = bw * .08f;
            RectF area = new RectF(0, 0, bw, bh);
            p.setColor(Style.CARD);
            c.drawRoundRect(area, r, r, p);
            area.inset(bw * .07f, bw * .07f);
            p.setColor(new int[]{0xFF9A1F33, 0xFF1F3F86, 0xFF1C6B45}[Settings.back]);
            c.drawRoundRect(area, r * .6f, r * .6f, p);
            c.save();
            c.clipRect(area);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, bw * .012f));
            p.setColor(0x66F4D08A);
            float step = bw * .17f;
            for (float d = -bh; d < bw + bh; d += step) {
                c.drawLine(d, 0, d + bh, bh, p);
                c.drawLine(d, 0, d - bh, bh, p);
            }
            c.restore();
            area.inset(bw * .035f, bw * .035f);
            p.setColor(Style.GOLD);
            c.drawRoundRect(area, r * .4f, r * .4f, p);
            p.setStyle(Paint.Style.FILL);
            float size = bw * .34f;
            c.translate((bw - size) / 2, (bh - size) / 2);
            c.scale(size / 100, size / 100);
            c.drawPath(SHAPES[3], p);
            return b;
        }

        /** The pips in the middle of a card, as column and row pairs, like a printed deck. */
        final float[][] pips = {
                {0, 0, 0, 1},
                {0, 0, 0, .5f, 0, 1},
                {-1, 0, 1, 0, -1, 1, 1, 1},
                {-1, 0, 1, 0, 0, .5f, -1, 1, 1, 1},
                {-1, 0, 1, 0, -1, .5f, 1, .5f, -1, 1, 1, 1},
                {-1, 0, 1, 0, 0, .25f, -1, .5f, 1, .5f, -1, 1, 1, 1},
                {-1, 0, 1, 0, 0, .25f, -1, .5f, 1, .5f, 0, .75f, -1, 1, 1, 1},
                {-1, 0, 1, 0, -1, .33f, 1, .33f, 0, .5f, -1, .67f, 1, .67f, -1, 1, 1, 1},
                {-1, 0, 1, 0, 0, .17f, -1, .33f, 1, .33f, -1, .67f, 1, .67f, 0, .83f, -1, 1, 1, 1},
        };

        /** Middle of a card. Only drawn when the card is not hidden by the next one in a fan. */
        void art(Canvas c, float x, float y, int v, int color) {
            int su = Game.suit(v), rank = Game.rank(v);
            float center = x + w * .5f;
            if (Game.joker(v)) {
                float size = w * .66f;
                suit(c, su, center - size / 2, y + h * .55f - size / 2, size);
            } else if (rank == 1) {
                float size = w * .66f;
                suit(c, su, center - size / 2, y + h * .58f - size / 2, size);
            } else if (rank <= 10) {
                float[] p = pips[rank - 2];
                float size = w * .2f;
                for (int i = 0; i < p.length; i += 2)
                    suit(c, su, center + p[i] * w * .24f - size / 2, y + w * (.42f + p[i + 1] * .74f), size);
            } else {
                float r = w * .05f;
                panel.set(x + w * .12f, y + w * .46f, x + w * .88f, y + h - w * .05f);
                paint.setColor(0xFFF8EBC8);
                c.drawRoundRect(panel, r, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(w * .012f);
                paint.setColor(Style.GOLD);
                c.drawRoundRect(panel, r, r, paint);
                paint.setStyle(Paint.Style.FILL);
                float crown = w * (rank == 13 ? .36f : rank == 12 ? .3f : .24f);
                paint.setColor(0xFFC8962B);
                c.save();
                c.translate(center - crown / 2, y + w * .53f);
                c.scale(crown / 100, crown / 100);
                c.drawPath(CROWN, paint);
                c.restore();
                float size = w * .42f;
                paint.setColor(color);
                suit(c, su, center - size / 2, y + w * .88f, size);
            }
        }

        /** Only the few cards on the table are kept in memory. Null if the image cannot be read. */
        Bitmap face(int id) {
            Bitmap b = faces.get(id);
            if (b != null) return b;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            // Files sit directly in assets: aapt2 on Windows stores subfolder paths with a backslash, and Android cannot open those.
            try (InputStream in = getAssets().open("piacentine_" + id + ".jpg")) {
                b = BitmapFactory.decodeStream(in, null, o);
            } catch (IOException e) {
                Log.w("Carte", "missing card image " + id, e);
            }
            if (b != null) faces.put(id, b);
            return b;
        }

        void card(Canvas c, float x, float y, int v, boolean selected, boolean full) {
            float r = w * .08f;
            rect.set(x, y, x + w, y + h);
            paint.setStyle(Paint.Style.FILL);
            // Layered soft shadow. Paint shadows need software rendering before Android 9.
            for (int layer = 2; layer > 0; layer--) {
                float off = w * .022f * layer;
                panel.set(x + off * .5f, y + off, x + w + off * .5f, y + h + off);
                paint.setColor(0x24000000);
                c.drawRoundRect(panel, r, r, paint);
            }
            if (Game.up(v) && g.italian) {
                paint.setColor(Style.CARD);
                c.drawRoundRect(rect, r, r, paint);
                Bitmap image = face(v & 63);
                panel.set(x + w * .08f, y + w * .05f, x + w * .92f, y + h - w * .05f);
                if (image != null) c.drawBitmap(image, null, panel, smooth);
            } else if (Game.up(v)) {
                paint.setColor(Style.CARD);
                c.drawRoundRect(rect, r, r, paint);
                int color = Game.joker(v) ? 0xFF6A1B9A : Game.red(v) ? 0xFFC62828 : 0xFF111111;
                String rank = Game.joker(v) ? "" : "A 2 3 4 5 6 7 8 9 10 J Q K".split(" ")[Game.rank(v) - 1];
                float s = w * .36f, small = w * .26f;
                paint.setColor(color);
                if (full) art(c, x, y, v, color);
                paint.setColor(color);
                paint.setTypeface(Style.serif());
                paint.setTextSize(s);
                c.drawText(rank, x + w * .05f, y + s * .9f, paint); // top strip, visible in vertical fans
                int su = Game.suit(v);
                if (!full) suit(c, su, x + w * .05f, y + w * .4f, small); // left strip, for cards covered in a horizontal fan
                else if (Game.joker(v)) suit(c, su, x + w * .05f, y + w * .06f, small);
                suit(c, su, x + w * .95f - small, y + w * .06f, small);
            } else {
                c.drawBitmap(back, x, y, null);
            }
            paint.setStyle(Paint.Style.STROKE);
            if (selected) { // soft glow outside the gold edge
                paint.setStrokeWidth(w * .14f);
                paint.setColor(0x55FFC107);
                c.drawRoundRect(rect, r, r, paint);
            }
            paint.setStrokeWidth(selected ? w * .06f : Math.max(1, w * .008f));
            paint.setColor(selected ? 0xFFFFC107 : 0x66000000);
            c.drawRoundRect(rect, r, r, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }
}

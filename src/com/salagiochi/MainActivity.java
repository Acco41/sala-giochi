package com.salagiochi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    interface Starter { void start(int level, int seats); }

    @Override protected void onResume() {
        super.onResume();
        Settings.load(this);
        Sounds.init(this);
        build(); // rebuilt each time so "game in progress" and the language stay current
    }

    void build() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Style.dp(this, 16);
        list.setPadding(side, side, side, side);

        TextView title = new TextView(this);
        title.setText("Sala Giochi");
        title.setTextSize(40);
        title.setTextColor(Style.CREAM);
        title.setTypeface(Style.serif());
        title.setGravity(Gravity.CENTER);
        title.setCompoundDrawablesRelative(new Style.SuitIcon(this, 0, Style.GOLD), null, new Style.SuitIcon(this, 1, Style.GOLD), null);
        title.setCompoundDrawablePadding(Style.dp(this, 14));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.gravity = Gravity.CENTER_HORIZONTAL;
        list.addView(title, titleParams);

        RoomBanner banner = new RoomBanner(this, Settings.room(this), Settings.quests(this).completed());
        banner.setOnClickListener(v -> {
            Sounds.play(Sounds.SELECT);
            startActivity(new Intent(this, RoomActivity.class));
        });
        list.addView(banner, tileParams());

        Button settings = new Button(this);
        settings.setText(Game.t("Settings", "Impostazioni"));
        settings.setTextSize(18);
        Style.button(settings);
        settings.setOnClickListener(v -> {
            Sounds.play(Sounds.SELECT);
            startActivity(new Intent(this, SettingsActivity.class));
        });
        Button stats = new Button(this);
        stats.setText(Game.t("Stats", "Statistiche"));
        stats.setTextSize(18);
        Style.button(stats);
        stats.setOnClickListener(v -> showStats());
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1);
        half.rightMargin = Style.dp(this, 8);
        row.addView(settings, half);
        row.addView(stats, new LinearLayout.LayoutParams(0, -2, 1));
        list.addView(row, tileParams());

        for (int i = 0; i < Game.TILES.length; i++) {
            // Groups follow the order of Game.TILES.
            if (i == 0) list.addView(header(Game.t("Solitaire", "Solitari")));
            if (Game.TILES[i].equals("briscola")) list.addView(header(Game.t("Against the computer", "Contro il computer")));
            if (Game.TILES[i].equals("sudoku")) list.addView(header(Game.t("Puzzles", "Rompicapi")));
            String tile = Game.TILES[i];
            Button b = new Button(this);
            String name = Game.title(tile);
            if (Settings.game(this, tile).contains("auto")) {
                String more = Game.t("Game in progress", "Partita in corso");
                SpannableString label = new SpannableString(name + "\n" + more);
                label.setSpan(new RelativeSizeSpan(.65f), name.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                b.setText(label);
            } else b.setText(name);
            b.setTextSize(22);
            Style.tile(b, tile);
            b.setOnClickListener(v -> {
                Sounds.play(Sounds.SELECT);
                if (Settings.game(this, tile).contains("auto")) open(tile);
                else askNew(this, tile, (level, seats) -> startActivity(new Intent(this, Game.gallery(tile, level) ? PuzzleActivity.class : GameActivity.class)
                        .putExtra("tile", tile).putExtra("fresh", true).putExtra("level", level).putExtra("seats", seats)));
            });
            list.addView(b, tileParams());
        }

        ScrollView root = new ScrollView(this);
        root.setFitsSystemWindows(true);
        root.setBackground(Style.table(this));
        root.addView(list);
        setContentView(root);
    }

    void showStats() {
        Sounds.play(Sounds.CHIMES);
        SpannableStringBuilder text = new SpannableStringBuilder();
        for (String tile : Game.TILES) {
            int start = text.length();
            text.append(Game.title(tile));
            text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append("\n").append(Settings.stats(this, tile)).append("\n\n");
        }
        new AlertDialog.Builder(this).setTitle(Game.t("Stats", "Statistiche")).setMessage(text).setPositiveButton("OK", Sounds.CLICK).show();
    }

    void open(String tile) { startActivity(new Intent(this, GameActivity.class).putExtra("tile", tile)); }

    LinearLayout.LayoutParams tileParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Style.dp(this, 8);
        return lp;
    }

    TextView header(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18);
        t.setTextColor(Style.GOLD);
        t.setTypeface(Style.serif());
        int gap = Style.dp(this, 8);
        t.setPadding(gap, gap * 2, gap, gap);
        return t;
    }

    /** Asks for difficulty (and players, for Burraco), remembers the choice, then starts. */
    static void askNew(Activity a, String tile, Starter s) {
        SharedPreferences prefs = Settings.game(a, tile);
        String[] labels = Game.levels(tile);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(a, 20);
        box.setPadding(pad, pad / 2, pad, 0);
        RadioGroup levels = new RadioGroup(a);
        int chosen = prefs.getInt("choice", Game.defaultLevel(tile));
        for (int i = 0; i < labels.length; i++) {
            if (labels[i] == null) continue;
            levels.addView(option(a, i + 1, labels[i], i == chosen));
        }
        box.addView(levels);
        RadioGroup players = new RadioGroup(a);
        boolean burraco = tile.equals("burraco");
        if (burraco) {
            int seats = prefs.getInt("seats", 2);
            players.setOrientation(RadioGroup.HORIZONTAL);
            players.setPadding(0, pad / 2, 0, 0);
            players.addView(option(a, 2, Game.t("2 players", "2 giocatori"), seats == 2));
            players.addView(option(a, 4, Game.t("4 players", "4 giocatori"), seats == 4));
            box.addView(players);
        }
        new AlertDialog.Builder(a)
                .setTitle(Game.title(tile))
                .setView(box)
                .setPositiveButton(Game.t("Play", "Gioca"), (d, w) -> {
                    Sounds.play(Sounds.SELECT);
                    int level = levels.getCheckedRadioButtonId() - 1, seats = burraco ? players.getCheckedRadioButtonId() : 2;
                    prefs.edit().putInt("choice", level).putInt("seats", seats).apply();
                    s.start(level, seats);
                })
                .setNegativeButton(Game.t("Cancel", "Annulla"), Sounds.CLICK)
                .show();
    }

    static RadioButton option(Activity a, int id, String label, boolean on) {
        RadioButton r = new RadioButton(a);
        r.setId(id);
        r.setText(label);
        r.setTextSize(18);
        r.setTextColor(Style.CREAM);
        r.setButtonTintList(ColorStateList.valueOf(Style.GOLD));
        r.setChecked(on);
        r.setOnClickListener(v -> Sounds.play(Sounds.SELECT));
        return r;
    }
}

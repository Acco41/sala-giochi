package com.salagiochi;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class SettingsActivity extends Activity {
    interface Pick { void accept(int value); }

    LinearLayout list;
    ScrollView root;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Settings.load(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Style.dp(this, 16);
        list.setPadding(side, side, side, side);

        TextView title = text(Game.t("Settings", "Impostazioni"), 30, Style.CREAM);
        list.addView(title);
        toggle(Game.t("Sounds", "Suoni"), Settings.sound, (b, on) -> { Settings.sound = on; Settings.save(this); });
        toggle(Game.t("Card animations", "Animazioni delle carte"), Settings.anim, (b, on) -> { Settings.anim = on; Settings.save(this); });
        choice(Game.t("Table color", "Colore del tavolo"), new String[]{Game.t("Green", "Verde"), Game.t("Blue", "Blu"), Game.t("Wine", "Vino")}, Settings.table, v -> { Settings.table = v; apply(); });
        choice(Game.t("Card back", "Dorso delle carte"), new String[]{Game.t("Red", "Rosso"), Game.t("Blue", "Blu"), Game.t("Green", "Verde")}, Settings.back, v -> { Settings.back = v; apply(); });
        choice(Game.t("Language", "Lingua"), new String[]{"Auto", "Italiano", "English"}, Settings.lang, v -> {
            Settings.lang = v;
            Settings.save(this);
            recreate();
        });

        root = new ScrollView(this);
        root.setFitsSystemWindows(true);
        root.addView(list);
        setContentView(root);
        root.setBackground(Style.table(this));
    }

    void apply() {
        Settings.save(this);
        root.setBackground(Style.table(this));
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Style.serif());
        int gap = Style.dp(this, 8);
        t.setPadding(0, gap, 0, gap);
        return t;
    }

    void toggle(String label, boolean on, CompoundButton.OnCheckedChangeListener l) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(20);
        s.setTextColor(Style.CREAM);
        s.setTypeface(Style.serif());
        int gap = Style.dp(this, 12);
        s.setPadding(0, gap, 0, gap);
        s.setThumbTintList(ColorStateList.valueOf(Style.GOLD));
        s.setChecked(on);
        s.setOnCheckedChangeListener(l);
        s.setOnClickListener(v -> Sounds.play(Sounds.SELECT));
        list.addView(s);
    }

    void choice(String label, String[] options, int current, Pick pick) {
        list.addView(text(label, 18, Style.GOLD));
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < options.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setId(i + 1);
            // Rows share these ids. Android must not restore them on a reload, or one row overwrites the others.
            r.setSaveEnabled(false);
            r.setText(options[i]);
            r.setTextSize(18);
            r.setTextColor(Style.CREAM);
            r.setButtonTintList(ColorStateList.valueOf(Style.GOLD));
            r.setChecked(i == current);
            r.setOnClickListener(v -> Sounds.play(Sounds.SELECT));
            g.addView(r, new RadioGroup.LayoutParams(0, -2, 1));
        }
        g.setOnCheckedChangeListener((group, id) -> pick.accept(id - 1));
        list.addView(g);
    }
}

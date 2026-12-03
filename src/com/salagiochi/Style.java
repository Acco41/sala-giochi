package com.salagiochi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.DisplayMetrics;
import android.widget.Button;
import java.util.Random;

/** Shared look of the screens. Everything is drawn in code, so the app needs no image files. */
final class Style {
    static final int CREAM = 0xFFFBF3DF, GOLD = 0xFFD9B45B, INK = 0xFF1E2A24, CARD = 0xFFFFFDF6;

    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static Typeface serif() { return Typeface.create(Typeface.SERIF, Typeface.BOLD); }

    static final int[][] TABLES = {
            {0xFF1E8F54, 0xFF10703F, 0xFF07482A},
            {0xFF2A6FA8, 0xFF1A5484, 0xFF0D3355},
            {0xFF8E2F45, 0xFF6E2033, 0xFF46121F},
    };
    private static Bitmap grain;

    /** Felt: lighter in the middle, darker toward the edges, with a fine woven grain on top. */
    static Drawable table(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, TABLES[Settings.table]);
        DisplayMetrics m = c.getResources().getDisplayMetrics();
        d.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        d.setGradientCenter(.5f, .42f);
        d.setGradientRadius(Math.max(m.widthPixels, m.heightPixels) * .72f);
        if (grain == null) {
            Random r = new Random(4);
            int size = 128;
            int[] px = new int[size * size];
            for (int i = 0; i < px.length; i++) px[i] = (r.nextInt(18) << 24) | (r.nextBoolean() ? 0xFFFFFF : 0);
            grain = Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888);
        }
        BitmapDrawable felt = new BitmapDrawable(c.getResources(), grain);
        felt.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        return new LayerDrawable(new Drawable[]{d, felt});
    }

    static GradientDrawable rounded(Context c, int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, 10));
        d.setStroke(dp(c, 1), stroke);
        return d;
    }

    static Drawable states(Context c, int fill, int pressed, int stroke) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, rounded(c, pressed, stroke));
        s.addState(new int[]{}, rounded(c, fill, stroke));
        return s;
    }

    /** Toolbar button: dark green with a gold edge. */
    static void button(Button b) {
        Context c = b.getContext();
        b.setAllCaps(false);
        b.setTextColor(CREAM);
        b.setTypeface(serif());
        b.setBackground(states(c, 0xFF1B4A33, 0xFF2C6B4B, GOLD));
        b.setStateListAnimator(null);
        b.setPadding(dp(c, 14), 0, dp(c, 14), 0);
    }

    /** Menu entry: looks like a playing card laid on the table. */
    static void tile(Button b, String game) {
        Context c = b.getContext();
        b.setAllCaps(false);
        b.setTextColor(INK);
        b.setTypeface(serif());
        b.setBackground(states(c, CARD, 0xFFEFE3C4, 0x66000000));
        b.setStateListAnimator(null);
        b.setElevation(dp(c, 3));
        b.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        b.setCompoundDrawablePadding(dp(c, 14));
        b.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        b.setCompoundDrawablesRelative(new GameIcon(c, game), null, null, null);
    }

    /** A card suit as a drawable, for the title. */
    static class SuitIcon extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int suit, size;

        SuitIcon(Context c, int suit, int color) { this(c, suit, color, 24); }

        SuitIcon(Context c, int suit, int color, int sizeDp) {
            this.suit = suit;
            size = dp(c, sizeDp);
            paint.setColor(color);
            setBounds(0, 0, size, size);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override public void draw(Canvas c) {
            c.save();
            c.translate(getBounds().left, getBounds().top);
            c.scale(getBounds().width() / 100f, getBounds().height() / 100f);
            art(c);
            c.restore();
        }

        /** Draws in a 100 by 100 box. */
        void art(Canvas c) { c.drawPath(GameActivity.SHAPES[suit], paint); }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** The picture beside each game in the menu. */
    static final class GameIcon extends SuitIcon {
        static final int RED = 0xFFC62828, BLUE = 0xFF1F3F86, BROWN = 0xFFA9743A, DARK_GOLD = 0xFFC8962B;
        final String game;
        final RectF box = new RectF();

        GameIcon(Context c, String game) {
            super(c, 0, INK, 38);
            this.game = game;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        void fill(int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
        }

        void stroke(int color, float width) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setColor(color);
        }

        static Path poly(float... xy) {
            Path p = new Path();
            p.moveTo(xy[0], xy[1]);
            for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
            p.close();
            return p;
        }

        void card(Canvas c, float l, float t, float r, float b) {
            box.set(l, t, r, b);
            fill(Color.WHITE);
            c.drawRoundRect(box, 4, 4, paint);
            stroke(INK, 3);
            c.drawRoundRect(box, 4, 4, paint);
        }

        void suit(Canvas c, int s, float centerX, float centerY, float size, int color) {
            fill(color);
            c.save();
            c.translate(centerX - size / 2, centerY - size / 2);
            c.scale(size / 100, size / 100);
            c.drawPath(GameActivity.SHAPES[s], paint);
            c.restore();
        }

        void digit(Canvas c, String d, float centerX, float centerY, int color) {
            fill(color);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(23);
            c.drawText(d, centerX - paint.measureText(d) / 2, centerY + 8, paint);
        }

        @Override void art(Canvas c) {
            switch (game) {
                case "klondike": klondike(c); break;
                case "freecell": freecell(c); break;
                case "spider": spider(c); break;
                case "pyramid": pyramid(c); break;
                case "tripeaks": tripeaks(c); break;
                case "castle": castle(c); break;
                case "briscola": cup(c); break;
                case "hearts": suit(c, 1, 50, 50, 92, RED); break;
                case "scala40": scala(c); break;
                case "canasta": canasta(c); break;
                case "burraco": burraco(c); break;
                case "sudoku": sudoku(c); break;
                case "tris": tris(c); break;
                case "fila": fila(c); break;
                case "fiori": fiori(c); break;
                case "jigsaw": jigsaw(c); break;
                case "colori": colori(c); break;
                case "dipingi": dipingi(c); break;
                case "scopa": scopa(c); break;
                case "machiavelli": machiavelli(c); break;
                case "pinnacola": pinnacola(c); break;
                case "dama": dama(c); break;
                case "quattro": row(c, 4); break;
                case "cinque": row(c, 5); break;
                case "mahjong": mahjong(c); break;
                case "memory": memory(c); break;
                case "doppio": doppio(c); break;
                case "parola": parola(c); break;
                case "cruciverba": cruciverba(c); break;
                default: mine(c);
            }
        }

        /** A sheet cut into areas, two coloured and two still showing their numbers. */
        void dipingi(Canvas c) {
            card(c, 8, 8, 92, 92);
            fill(RED);
            c.drawPath(poly(10, 10, 52, 10, 40, 46, 10, 56), paint);
            fill(BLUE);
            c.drawPath(poly(40, 46, 90, 60, 90, 90, 48, 90), paint);
            stroke(INK, 3);
            c.drawPath(poly(52, 10, 40, 46, 90, 60), paint);
            c.drawPath(poly(10, 56, 40, 46, 48, 90), paint);
            stroke(INK, 3);
            box.set(8, 8, 92, 92);
            c.drawRoundRect(box, 4, 4, paint);
            digit(c, "1", 70, 30, INK);
            digit(c, "2", 26, 72, INK);
        }

        /** A small mosaic, with one square still waiting for its colour. */
        void colori(Canvas c) {
            int[] colors = {RED, DARK_GOLD, RED, DARK_GOLD, 0, BLUE, RED, BLUE, 0xFF1C7A45};
            for (int i = 0; i < 9; i++) {
                float l = 8 + i % 3 * 29, t = 8 + i / 3 * 29;
                if (i == 4) {
                    card(c, l, t, l + 26, t + 26);
                    digit(c, "2", l + 13, t + 13, INK);
                    continue;
                }
                fill(colors[i]);
                box.set(l, t, l + 26, t + 26);
                c.drawRoundRect(box, 4, 4, paint);
            }
        }

        /** A picture in four pieces, the last one still on its way. */
        void jigsaw(Canvas c) {
            int[] colors = {BLUE, DARK_GOLD, 0xFF1C7A45, RED};
            for (int i = 0; i < 4; i++) {
                float l = 8 + i % 2 * 40 + (i == 3 ? 10 : 0), t = 8 + i / 2 * 40 + (i == 3 ? 10 : 0);
                fill(colors[i]);
                box.set(l, t, l + 38, t + 38);
                c.drawRoundRect(box, 4, 4, paint);
            }
        }

        /** Two vases, one sorted and one not. */
        void fiori(Canvas c) {
            for (int k = 0; k < 2; k++) {
                card(c, 12 + k * 42, 4, 46 + k * 42, 96);
                for (int i = 0; i < 3; i++) suit(c, 7, 29 + k * 42, 20 + i * 30, 26, k == 0 || i == 1 ? RED : BLUE);
            }
        }

        /** A column of overlapping cards. */
        void klondike(Canvas c) {
            for (int i = 0; i < 4; i++) card(c, 14 + i * 8, 4 + i * 11, 62 + i * 8, 62 + i * 11);
            suit(c, 1, 62, 68, 30, RED);
        }

        /** Free cells: one holds a card, the others wait empty. */
        void freecell(Canvas c) {
            stroke(0xFF8A8370, 3);
            for (int i = 1; i < 4; i++) {
                float l = 10 + i % 2 * 44, t = 4 + i / 2 * 48;
                box.set(l, t, l + 36, t + 44);
                c.drawRoundRect(box, 4, 4, paint);
            }
            card(c, 10, 4, 46, 48);
            suit(c, 0, 28, 26, 24, INK);
        }

        void spider(Canvas c) {
            stroke(INK, 5);
            float[][] legs = {{38, 44, 18, 26, 8, 6}, {36, 52, 12, 44, 2, 30}, {36, 60, 12, 66, 4, 84}, {40, 68, 22, 84, 16, 98}};
            for (float[] l : legs)
                for (int side = -1; side <= 1; side += 2) {
                    c.drawLine(50 + side * (50 - l[0]), l[1], 50 + side * (50 - l[2]), l[3], paint);
                    c.drawLine(50 + side * (50 - l[2]), l[3], 50 + side * (50 - l[4]), l[5], paint);
                }
            fill(INK);
            box.set(35, 42, 65, 84);
            c.drawOval(box, paint);
            c.drawCircle(50, 34, 11, paint);
            fill(RED);
            c.drawPath(poly(50, 52, 57, 62, 50, 74, 43, 62), paint);
        }

        /** Rows of cards, narrowing to the top. */
        void pyramid(Canvas c) {
            for (int row = 0; row < 3; row++)
                for (int i = 0; i <= row; i++) {
                    float l = 39 - row * 12 + i * 24;
                    card(c, l, 4 + row * 30, l + 22, 34 + row * 30);
                }
        }

        void tripeaks(Canvas c) {
            fill(0xFF6F8AA8);
            c.drawPath(poly(4, 92, 28, 38, 52, 92), paint);
            c.drawPath(poly(48, 92, 72, 38, 96, 92), paint);
            fill(0xFF3E5F85);
            c.drawPath(poly(26, 92, 50, 8, 74, 92), paint);
            fill(CREAM);
            c.drawPath(poly(50, 8, 43, 33, 50, 28, 57, 33), paint);
            c.drawPath(poly(28, 38, 21, 54, 28, 50, 33, 49), paint);
            c.drawPath(poly(72, 38, 79, 54, 72, 50, 67, 49), paint);
        }

        void castle(Canvas c) {
            fill(0xFF7A7467);
            c.drawRect(8, 26, 30, 92, paint);
            c.drawRect(70, 26, 92, 92, paint);
            c.drawRect(30, 42, 70, 92, paint);
            for (int i = 0; i < 3; i++) {
                c.drawRect(8 + i * 8, 16, 14 + i * 8, 27, paint);
                c.drawRect(70 + i * 8, 16, 76 + i * 8, 27, paint);
                c.drawRect(34 + i * 12, 32, 42 + i * 12, 43, paint);
            }
            fill(INK);
            c.drawRect(40, 66, 60, 92, paint);
            c.drawCircle(50, 66, 10, paint);
        }

        /** A goblet, as on the Italian cups suit. */
        void cup(Canvas c) {
            Path p = new Path();
            p.moveTo(22, 8);
            p.lineTo(78, 8);
            p.cubicTo(78, 38, 66, 56, 54, 58);
            p.lineTo(54, 76);
            p.lineTo(72, 90);
            p.lineTo(72, 95);
            p.lineTo(28, 95);
            p.lineTo(28, 90);
            p.lineTo(46, 76);
            p.lineTo(46, 58);
            p.cubicTo(34, 56, 22, 38, 22, 8);
            p.close();
            fill(DARK_GOLD);
            c.drawPath(p, paint);
            fill(0xFFF4D08A);
            c.drawRect(22, 8, 78, 15, paint);
            fill(RED);
            c.drawCircle(50, 33, 9, paint);
        }

        /** "Scala" means both a staircase and a run of cards. */
        void scala(Canvas c) {
            fill(BLUE);
            c.drawPath(poly(6, 92, 6, 72, 27, 72, 27, 52, 48, 52, 48, 32, 69, 32, 69, 12, 94, 12, 94, 92), paint);
        }

        /** "Canasta" means basket. */
        void canasta(Canvas c) {
            stroke(BROWN, 6);
            box.set(22, 10, 78, 84);
            c.drawArc(box, 180, 180, false, paint);
            fill(BROWN);
            c.drawPath(poly(16, 46, 84, 46, 74, 94, 26, 94), paint);
            stroke(0xFF6E4A22, 3);
            c.drawLine(19, 62, 81, 62, paint);
            c.drawLine(22, 78, 78, 78, paint);
            for (int i = 0; i < 4; i++) c.drawLine(32 + i * 12, 48, 36 + i * 10, 92, paint);
            fill(0xFF6E4A22);
            box.set(11, 41, 89, 50);
            c.drawRoundRect(box, 4, 4, paint);
        }

        /** A fan of cards in sequence, the run that makes a burraco. */
        void burraco(Canvas c) {
            for (int i = -2; i <= 2; i++) {
                c.save();
                c.rotate(i * 12, 50, 96);
                card(c, 35, 16, 65, 76);
                if (i == 2) suit(c, 4, 50, 40, 24, DARK_GOLD);
                c.restore();
            }
        }

        /** A line of three stars among other tiles. */
        void fila(Canvas c) {
            for (int i = 0; i < 3; i++) {
                suit(c, i == 1 ? 3 : 1, 18 + i * 32, 18, 26, i == 1 ? BLUE : RED);
                suit(c, 4, 18 + i * 32, 50, 30, DARK_GOLD);
                suit(c, i == 1 ? 1 : 3, 18 + i * 32, 82, 26, i == 1 ? RED : BLUE);
            }
        }

        /** Three alike in the tray. */
        /** The seven of coins. */
        void scopa(Canvas c) {
            card(c, 22, 6, 78, 94);
            fill(DARK_GOLD);
            c.drawCircle(50, 64, 17, paint);
            stroke(INK, 3);
            c.drawCircle(50, 64, 17, paint);
            digit(c, "7", 50, 24, INK);
        }

        /** Two groups on the table. */
        void machiavelli(Canvas c) {
            for (int i = 0; i < 3; i++) card(c, 6 + i * 16, 6, 40 + i * 16, 48);
            for (int i = 0; i < 3; i++) card(c, 28 + i * 16, 52, 62 + i * 16, 94);
            suit(c, 1, 55, 28, 22, RED);
            suit(c, 0, 77, 74, 22, INK);
        }

        /** A long run climbing. */
        void pinnacola(Canvas c) {
            for (int i = 0; i < 5; i++) card(c, 4 + i * 14, 44 - i * 9, 40 + i * 14, 92 - i * 9);
            suit(c, 3, 78, 34, 22, RED);
        }

        /** Four squares of a board with a piece of each side. */
        void dama(Canvas c) {
            for (int i = 0; i < 4; i++) {
                fill(i == 0 || i == 3 ? BROWN : Color.WHITE);
                box.set(8 + i % 2 * 42, 8 + i / 2 * 42, 50 + i % 2 * 42, 50 + i / 2 * 42);
                c.drawRect(box, paint);
            }
            stroke(INK, 3);
            box.set(8, 8, 92, 92);
            c.drawRect(box, paint);
            fill(RED);
            c.drawCircle(29, 29, 15, paint);
            fill(Color.WHITE);
            c.drawCircle(71, 71, 15, paint);
            stroke(INK, 3);
            c.drawCircle(29, 29, 15, paint);
            c.drawCircle(71, 71, 15, paint);
        }

        /** A blue board with a diagonal line of red pieces. */
        void row(Canvas c, int n) {
            fill(BLUE);
            box.set(4, 4, 96, 96);
            c.drawRoundRect(box, 8, 8, paint);
            float step = 88f / n, r = step * .38f;
            for (int y = 0; y < n; y++)
                for (int x = 0; x < n; x++) {
                    fill(x + y == n - 1 ? RED : x + y == n ? DARK_GOLD : 0xFF16306A);
                    c.drawCircle(6 + step * (x + .5f), 6 + step * (y + .5f), r, paint);
                }
        }

        /** Two tiles, one lying on the other. */
        void mahjong(Canvas c) {
            card(c, 26, 26, 86, 96);
            card(c, 12, 6, 72, 76);
            suit(c, 7, 42, 41, 40, RED);
        }

        /** Two tiles turned up alike, and two still face down. */
        void memory(Canvas c) {
            for (int i = 0; i < 4; i++) {
                float l = 8 + i % 2 * 44, t = 8 + i / 2 * 44;
                if (i == 0 || i == 3) {
                    card(c, l, t, l + 40, t + 40);
                    suit(c, 4, l + 20, t + 20, 26, DARK_GOLD);
                } else {
                    fill(BLUE);
                    box.set(l, t, l + 40, t + 40);
                    c.drawRoundRect(box, 4, 4, paint);
                }
            }
        }

        /** A 2 beside the 4 it can become. */
        void doppio(Canvas c) {
            card(c, 6, 30, 44, 68);
            digit(c, "2", 25, 49, INK);
            fill(DARK_GOLD);
            box.set(54, 28, 96, 70);
            c.drawRoundRect(box, 4, 4, paint);
            digit(c, "4", 75, 49, Color.WHITE);
        }

        /** Three letters, judged green, gold and grey. */
        void parola(Canvas c) {
            int[] colors = {0xFF2E7D32, DARK_GOLD, 0xFF6F6F6F};
            for (int i = 0; i < 3; i++) {
                fill(colors[i]);
                box.set(4 + i * 32, 34, 32 + i * 32, 66);
                c.drawRoundRect(box, 4, 4, paint);
                digit(c, "ABC".substring(i, i + 1), 18 + i * 32, 50, Color.WHITE);
            }
        }

        /** Two words crossing. */
        void cruciverba(Canvas c) {
            for (int i = 0; i < 3; i++) card(c, 6 + i * 30, 36, 34 + i * 30, 64);
            card(c, 36, 6, 64, 34);
            card(c, 36, 66, 64, 94);
            digit(c, "A", 50, 50, INK);
        }

        void tris(Canvas c) {
            for (int i = 0; i < 3; i++) {
                card(c, 4 + i * 32, 32, 32 + i * 32, 68);
                suit(c, 1, 18 + i * 32, 50, 22, RED);
            }
        }

        void sudoku(Canvas c) {
            fill(Color.WHITE);
            box.set(6, 6, 94, 94);
            c.drawRoundRect(box, 5, 5, paint);
            stroke(INK, 3);
            for (int i = 1; i < 3; i++) {
                float at = 6 + i * 88 / 3f;
                c.drawLine(at, 6, at, 94, paint);
                c.drawLine(6, at, 94, at, paint);
            }
            stroke(INK, 5);
            c.drawRoundRect(box, 5, 5, paint);
            digit(c, "5", 21, 21, INK);
            digit(c, "7", 50, 50, BLUE);
            digit(c, "2", 79, 21, INK);
            digit(c, "9", 21, 79, BLUE);
            digit(c, "4", 79, 79, INK);
        }

        void mine(Canvas c) {
            stroke(INK, 8);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4;
                c.drawLine(50, 50, 50 + 42 * (float) Math.cos(a), 50 + 42 * (float) Math.sin(a), paint);
            }
            fill(INK);
            c.drawCircle(50, 50, 29, paint);
            fill(Color.WHITE);
            c.drawCircle(40, 40, 7, paint);
        }
    }
}

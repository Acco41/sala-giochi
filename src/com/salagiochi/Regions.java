package com.salagiochi;

import java.util.Arrays;
import java.util.HashMap;

/**
 * Cuts a picture into areas of one colour each, as a paint-by-numbers kit does. The same pixels always give
 * the same areas in the same order, which is how a saved game finds its picture again. No Android imports.
 */
final class Regions {
    /** The long side of the picture the areas are cut from, in pixels. */
    static final int LONG = 640;
    /** An area with less room than this around its middle is too thin to tap, so it starts coloured. */
    static final int THIN = 3;

    final int w, h;
    /** How many areas there are. */
    int n;
    /** The area each pixel belongs to, along the rows. */
    final int[] at;
    /** The crayon number of each area, from 1. */
    int[] colour;
    /** The colour of each crayon, lightest first. */
    final int[] rgb;
    /** Where each area's number goes: the pixel farthest from the area's edge, and how far that is. */
    int[] x, y, room;

    /**
     * @param px ARGB pixels along the rows. Clear pixels count as white paper.
     * @param k crayons to use
     * @param least areas smaller than this many pixels join a neighbour
     * @param most the largest number of areas allowed. Small areas go on joining neighbours until it holds.
     */
    Regions(int[] px, int pw, int ph, int k, int least, int most) {
        w = pw >= ph ? LONG : Math.max(1, LONG * pw / ph);
        h = pw >= ph ? Math.max(1, LONG * ph / pw) : LONG;
        at = new int[w * h];
        int[] pic = shrink(px, pw, ph, w, h), sample = new int[(pic.length + 3) / 4];
        for (int i = 0; i < sample.length; i++) sample[i] = pic[i * 4];
        rgb = palette(sample, k);
        int[] c = new int[w * h];
        for (int i = 0; i < c.length; i++) c[i] = nearest(pic[i], rgb);
        for (int pass = 0; pass < 2; pass++) c = commonest(c, k);
        label(c);
        // Small areas join the neighbour they share the longest edge with, smallest first, until none is small and there are few enough.
        for (int round = 0; round < 60; round++) {
            int[] area = new int[n];
            for (int r : at) area[r]++;
            boolean small = false;
            for (int a : area) small |= a < least;
            if (!small) {
                if (n <= most) break;
                least = least * 3 / 2 + 1;
                continue;
            }
            HashMap<Long, Integer> edge = new HashMap<>();
            for (int i = 0; i < at.length; i++) {
                if (i % w < w - 1) touch(edge, area, least, at[i], at[i + 1]);
                if (i < at.length - w) touch(edge, area, least, at[i], at[i + w]);
            }
            int[] best = new int[n], bestLength = new int[n];
            Arrays.fill(best, -1);
            for (java.util.Map.Entry<Long, Integer> e : edge.entrySet()) {
                int a = (int) (e.getKey() >> 32), b = (int) (long) e.getKey(), length = e.getValue();
                if (length > bestLength[a] || length == bestLength[a] && b < best[a]) { // the tie rule keeps the result the same on every run
                    bestLength[a] = length;
                    best[a] = b;
                }
            }
            Integer[] order = new Integer[n];
            for (int r = 0; r < n; r++) order[r] = r;
            Arrays.sort(order, (a, b) -> area[a] != area[b] ? area[a] - area[b] : a - b);
            boolean[] used = new boolean[n];
            int[] colourOf = new int[n];
            for (int i = 0; i < at.length; i++) colourOf[at[i]] = c[i];
            for (int r : order) {
                if (area[r] >= least || best[r] < 0 || used[r] || used[best[r]]) continue;
                colourOf[r] = colourOf[best[r]];
                used[r] = used[best[r]] = true;
            }
            for (int i = 0; i < at.length; i++) c[i] = colourOf[at[i]];
            label(c); // also joins two areas of one colour that a vanished area used to keep apart
        }
        colour = new int[n];
        for (int i = 0; i < at.length; i++) colour[at[i]] = c[i] + 1;
        middles();
    }

    /** Notes one pixel of shared edge, for whichever of the two areas is small. */
    private static void touch(HashMap<Long, Integer> edge, int[] area, int least, int a, int b) {
        if (a == b) return;
        for (int turn = 0; turn < 2; turn++) { // HashMap.merge would be shorter, but it needs Android 7
            long key = turn == 0 ? (long) a << 32 | b : (long) b << 32 | a;
            if (area[turn == 0 ? a : b] >= least) continue;
            Integer old = edge.get(key);
            edge.put(key, old == null ? 1 : old + 1);
        }
    }

    /** Numbers the areas along the rows: pixels of one colour that touch by a side make one area. */
    private void label(int[] c) {
        Arrays.fill(at, -1);
        int[] todo = new int[at.length], step = {-1, 1, -w, w};
        n = 0;
        for (int start = 0; start < at.length; start++) {
            if (at[start] >= 0) continue;
            int count = 0;
            todo[count++] = start;
            at[start] = n;
            while (count > 0) {
                int i = todo[--count];
                for (int side = 0; side < 4; side++) {
                    if (side == 0 && i % w == 0 || side == 1 && i % w == w - 1 || side == 2 && i < w || side == 3 && i >= at.length - w) continue;
                    int j = i + step[side];
                    if (at[j] >= 0 || c[j] != c[start]) continue;
                    at[j] = n;
                    todo[count++] = j;
                }
            }
            n++;
        }
    }

    /** For each area, the pixel farthest from its edge, counting steps along rows and columns. */
    private void middles() {
        int[] far = new int[at.length];
        for (int i = 0; i < at.length; i++) {
            boolean left = i % w > 0 && at[i - 1] == at[i], up = i >= w && at[i - w] == at[i];
            far[i] = left && up ? Math.min(far[i - 1], far[i - w]) + 1 : 1;
        }
        for (int i = at.length - 1; i >= 0; i--) {
            boolean right = i % w < w - 1 && at[i + 1] == at[i], down = i < at.length - w && at[i + w] == at[i];
            far[i] = Math.min(far[i], right && down ? Math.min(far[i + 1], far[i + w]) + 1 : 1);
        }
        x = new int[n];
        y = new int[n];
        room = new int[n];
        for (int i = 0; i < at.length; i++)
            if (far[i] > room[at[i]]) {
                room[at[i]] = far[i];
                x[at[i]] = i % w;
                y[at[i]] = i / w;
            }
    }

    /** Each pixel takes the colour most common in the 5 by 5 around it, which clears specks and smooths edges. */
    private int[] commonest(int[] c, int k) {
        int[] out = new int[c.length], count = new int[k];
        for (int py = 0; py < h; py++)
            for (int px = 0; px < w; px++) {
                Arrays.fill(count, 0);
                for (int qy = Math.max(0, py - 2); qy <= Math.min(h - 1, py + 2); qy++)
                    for (int qx = Math.max(0, px - 2); qx <= Math.min(w - 1, px + 2); qx++) count[c[qy * w + qx]]++;
                int best = c[py * w + px];
                for (int j = 0; j < k; j++) if (count[j] > count[best]) best = j;
                out[py * w + px] = best;
            }
        return out;
    }

    /** The picture at another size: each new pixel is the average of the part it covers, over white where the picture is clear. */
    static int[] shrink(int[] px, int pw, int ph, int w, int h) {
        int[] out = new int[w * h];
        for (int i = 0; i < out.length; i++) {
            int left = i % w * pw / w, top = i / w * ph / h, right = Math.max(left + 1, (i % w + 1) * pw / w), bottom = Math.max(top + 1, (i / w + 1) * ph / h);
            long r = 0, g = 0, b = 0;
            for (int y = top; y < bottom; y++)
                for (int x = left; x < right; x++) {
                    int c = px[y * pw + x], a = c >>> 24;
                    r += ((c >> 16 & 255) * a + 255 * (255 - a)) / 255;
                    g += ((c >> 8 & 255) * a + 255 * (255 - a)) / 255;
                    b += ((c & 255) * a + 255 * (255 - a)) / 255;
                }
            int count = (right - left) * (bottom - top);
            out[i] = 0xFF000000 | (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
        }
        return out;
    }

    static int light(int c) { return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255); }

    /** How unlike two colours look. */
    static int gap(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), blue = (a & 255) - (b & 255);
        // Lightness, then red against green, then yellow against blue. A change of hue counts for more than the same change
        // of lightness, or a pale blue sky and a beige wall of the same lightness share one grey crayon.
        int light = (r * 3 + g * 6 + blue) / 10, redGreen = r - g, yellowBlue = (r + g) / 2 - blue;
        return light * light * 4 + redGreen * redGreen * 3 + yellowBlue * yellowBlue * 3;
    }

    static int nearest(int c, int[] palette) {
        int best = 0;
        for (int j = 1; j < palette.length; j++) if (gap(c, palette[j]) < gap(c, palette[best])) best = j;
        return best;
    }

    /**
     * The k colours that serve these pixels best, lightest first. They start on pixels as unlike each other as can
     * be found, so a small patch of red is not lost among browns. Then each moves to the average of the pixels nearest to it.
     */
    static int[] palette(int[] px, int k) {
        int[] mean = new int[k], apart = new int[px.length];
        Arrays.fill(apart, Integer.MAX_VALUE);
        for (int j = 0, pick = 0; j < k; j++) {
            mean[j] = px[pick];
            int far = 0;
            for (int i = 0; i < px.length; i++) {
                apart[i] = Math.min(apart[i], gap(px[i], mean[j]));
                if (apart[i] > apart[far]) far = i;
            }
            pick = far;
        }
        for (int round = 0; round < 12; round++) {
            long[][] sum = new long[k][4];
            for (int c : px) {
                long[] s = sum[nearest(c, mean)];
                s[0] += c >> 16 & 255;
                s[1] += c >> 8 & 255;
                s[2] += c & 255;
                s[3]++;
            }
            for (int j = 0; j < k; j++)
                if (sum[j][3] > 0) mean[j] = 0xFF000000 | (int) (sum[j][0] / sum[j][3]) << 16 | (int) (sum[j][1] / sum[j][3]) << 8 | (int) (sum[j][2] / sum[j][3]);
        }
        Integer[] order = new Integer[k];
        for (int j = 0; j < k; j++) order[j] = j;
        Arrays.sort(order, (a, b) -> light(mean[b]) != light(mean[a]) ? light(mean[b]) - light(mean[a]) : a - b);
        int[] out = new int[k];
        for (int j = 0; j < k; j++) out[j] = mean[order[j]];
        return out;
    }
}

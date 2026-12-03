package com.salagiochi;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** One 3D model. The file format is described in tools/furniture.py. No Android imports. */
final class Mesh {
    private static final Map<String, Mesh> ALL = new HashMap<>();
    static final int STRIDE = 6;

    /** Position then normal of each vertex. Three vertices make a triangle. */
    final float[] data;
    final int[] color, shade, first, count;
    float hx, hz, h;

    private Mesh(int materials, int triangles) {
        data = new float[triangles * 3 * STRIDE];
        color = new int[materials];
        shade = new int[materials];
        first = new int[materials];
        count = new int[materials];
    }

    static Mesh of(String model) { return ALL.get(model); }

    static synchronized void load(InputStream in) throws IOException {
        try (DataInputStream d = new DataInputStream(new BufferedInputStream(in))) {
            if (!ALL.isEmpty()) return;
            for (int n = d.readInt(); n > 0; n--) {
                String name = d.readUTF();
                int materials = d.readShort(), triangles = d.readShort();
                Mesh m = new Mesh(materials, triangles);
                for (int i = 0, at = 0; i < materials; i++) {
                    m.color[i] = d.readInt();
                    m.shade[i] = d.readByte();
                    m.first[i] = at;
                    m.count[i] = d.readShort() * 3;
                    at += m.count[i];
                }
                float[] t = new float[9];
                for (int tri = 0; tri < triangles; tri++) {
                    for (int i = 0; i < 9; i++) t[i] = d.readShort() / 4096f;
                    m.triangle(tri, t);
                }
                ALL.put(name, m);
            }
        }
    }

    private void triangle(int tri, float[] t) {
        float ax = t[3] - t[0], ay = t[4] - t[1], az = t[5] - t[2], bx = t[6] - t[0], by = t[7] - t[1], bz = t[8] - t[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len == 0) len = 1;
        for (int v = 0; v < 3; v++) {
            int at = (tri * 3 + v) * STRIDE;
            data[at] = t[v * 3];
            data[at + 1] = t[v * 3 + 1];
            data[at + 2] = t[v * 3 + 2];
            data[at + 3] = nx / len;
            data[at + 4] = ny / len;
            data[at + 5] = nz / len;
            hx = Math.max(hx, Math.abs(t[v * 3]));
            h = Math.max(h, t[v * 3 + 1]);
            hz = Math.max(hz, Math.abs(t[v * 3 + 2]));
        }
    }

    /** The floor and two back walls, built from coloured boxes. */
    static Mesh shell() {
        float s = Room.SIZE, w = Room.WALL, t = .1f;
        int[] colors = {0x6E4A2C, 0xC49A6C, 0xB98D60, 0xEFE3C8, 0xFFFDF6}; // in the order a flat picture paints them
        ArrayList<float[]> boxes = new ArrayList<>();
        boxes.add(new float[]{-t, -t, -t, s, -.01f, s, 0});
        for (int i = 0; i < 8; i++) boxes.add(new float[]{i * s / 8, -.01f, 0, (i + 1) * s / 8, 0, s, 1 + i % 2});
        boxes.add(new float[]{-t, 0, -t, 0, w, s, 3});
        boxes.add(new float[]{0, 0, -t, s, w, 0, 3});
        boxes.add(new float[]{0, 0, 0, .015f, .09f, s, 4});
        boxes.add(new float[]{0, 0, 0, s, .09f, .015f, 4});
        Mesh m = new Mesh(colors.length, boxes.size() * 12);
        int tri = 0;
        for (int mat = 0; mat < colors.length; mat++) {
            m.color[mat] = colors[mat];
            m.first[mat] = tri * 3;
            for (float[] b : boxes) {
                if (b[6] != mat) continue;
                float[][] faces = {{b[0], b[1], b[2], b[0], b[4], b[2], b[3], b[4], b[2], b[3], b[1], b[2]}, {b[0], b[1], b[5], b[3], b[1], b[5], b[3], b[4], b[5], b[0], b[4], b[5]},
                        {b[0], b[1], b[2], b[0], b[1], b[5], b[0], b[4], b[5], b[0], b[4], b[2]}, {b[3], b[1], b[2], b[3], b[4], b[2], b[3], b[4], b[5], b[3], b[1], b[5]},
                        {b[0], b[4], b[2], b[0], b[4], b[5], b[3], b[4], b[5], b[3], b[4], b[2]}, {b[0], b[1], b[2], b[3], b[1], b[2], b[3], b[1], b[5], b[0], b[1], b[5]}};
                for (float[] f : faces) {
                    m.triangle(tri++, new float[]{f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8]});
                    m.triangle(tri++, new float[]{f[0], f[1], f[2], f[6], f[7], f[8], f[9], f[10], f[11]});
                }
            }
            m.count[mat] = tri * 3 - m.first[mat];
        }
        return m;
    }
}

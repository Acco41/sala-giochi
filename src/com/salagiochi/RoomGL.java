package com.salagiochi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewConfiguration;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** The room in 3D, seen from one fixed corner. Touch picks and drags what the player owns. */
final class RoomGL extends GLSurfaceView implements GLSurfaceView.Renderer {
    /** Is told when the selection changes or something has moved. */
    interface Owner {
        void selectionChanged();
        void roomEdited();
    }

    private static final String VERTEX = "attribute vec3 p;attribute vec3 n;uniform vec2 rot;uniform vec3 at;uniform vec3 scale;uniform vec4 fit;uniform mediump float mode;varying float light;varying vec2 uv;"
            + "void main(){vec3 q=p*scale;vec3 w=vec3(q.x*rot.x+q.z*rot.y,q.y,-q.x*rot.y+q.z*rot.x)+at;vec3 m=vec3(n.x*rot.x+n.z*rot.y,n.y,-n.x*rot.y+n.z*rot.x);"
            + "light=.62+.38*max(dot(m,vec3(.32,.77,.55)),0.);uv=mode>1.5?p.xz*2.:vec2(p.x/.24+.5,1.-(p.y-.04)/.3);"
            + "float sx=(w.x-w.z)*.7071;float sy=w.y*.8165-(w.x+w.z)*.4082;float d=(w.x+w.z+w.y)*.5774;gl_Position=vec4(sx*fit.x+fit.z,sy*fit.y+fit.w,-d*.15,1.);}";
    private static final String FRAGMENT = "precision mediump float;uniform vec4 color;uniform float mode;uniform sampler2D tex;varying float light;varying vec2 uv;"
            + "void main(){if(mode>1.5)gl_FragColor=vec4(color.rgb,color.a*(1.-smoothstep(.55,1.,length(uv))));"
            + "else if(mode>.5)gl_FragColor=vec4(texture2D(tex,uv).rgb*light,1.);else gl_FragColor=vec4(color.rgb*light,1.);}";
    private static final int[] COS = {1, 0, -1, 0}, SIN = {0, 1, 0, -1};
    private static final float MAX_ZOOM = 3;

    final Room room;
    private final Owner owner;
    private final int background;
    /** Guarded by room, like everything the two threads share. */
    Room.Item selected;
    private Room.Item held;
    private float grabX, grabY, downX, downY, lastX, lastY;
    private boolean moved, panned, pinched;
    private final float slop;
    private final ScaleGestureDetector pinch;
    /** The fitted view, then what zooming and panning make of it. Guarded by room. */
    private float baseUnit = 1, baseCx, baseCy, zoom = 1, panX, panY, unit = 1, cx, cy;
    private int width = 1, height = 1;

    private final Map<Mesh, FloatBuffer> buffers = new HashMap<>();
    private final Map<Integer, Integer> textures = new HashMap<>();
    private final Mesh shell = Mesh.shell();
    private FloatBuffer quad;
    private int program, aP, aN, uRot, uAt, uScale, uFit, uMode, uColor;

    RoomGL(Context c, Room room, Owner owner, int background) {
        super(c);
        this.room = room;
        this.owner = owner;
        this.background = background;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        pinch = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoomAt(d.getFocusX(), d.getFocusY(), d.getScaleFactor());
                return true;
            }
        });
        setEGLContextClientVersion(2);
        setEGLConfigChooser(RoomGL::chooseConfig);
        setPreserveEGLContextOnPause(true);
        setRenderer(this);
        setRenderMode(RENDERMODE_WHEN_DIRTY);
    }

    /** Smooth edges where the phone offers them, plain ones otherwise. */
    private static EGLConfig chooseConfig(EGL10 egl, javax.microedition.khronos.egl.EGLDisplay display) {
        EGLConfig[] configs = new EGLConfig[1];
        int[] found = new int[1];
        for (int samples : new int[]{4, 0}) {
            int[] want = {EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_SAMPLE_BUFFERS, samples > 0 ? 1 : 0, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE};
            if (egl.eglChooseConfig(display, want, configs, 1, found) && found[0] > 0) return configs[0];
        }
        throw new IllegalArgumentException("no usable display format");
    }

    /** Applies a change from the screen thread. */
    void edit(Runnable change) {
        synchronized (room) {
            change.run();
        }
        requestRender();
        owner.roomEdited();
    }

    void select(Room.Item it) {
        synchronized (room) {
            selected = it;
        }
        requestRender();
        owner.selectionChanged();
    }

    void photoChanged(int id) {
        queueEvent(() -> {
            Integer old = textures.remove(id);
            if (old != null) GLES20.glDeleteTextures(1, new int[]{old}, 0);
            requestRender();
        });
    }

    /** Zooms about a point of the view, which stays under the fingers. */
    private void zoomAt(float fx, float fy, float factor) {
        synchronized (room) {
            float sx = (fx - cx) / unit, sy = (cy - fy) / unit;
            zoom = Math.max(1, Math.min(MAX_ZOOM, zoom * factor));
            panX = fx - sx * baseUnit * zoom - baseCx;
            panY = fy + sy * baseUnit * zoom - baseCy;
            applyView();
        }
        requestRender();
    }

    private void panBy(float dx, float dy) {
        synchronized (room) {
            panX += dx;
            panY += dy;
            applyView();
        }
        requestRender();
    }

    /** Keeps the room on screen: fully zoomed out, it sits exactly where it was fitted. */
    private void applyView() {
        float reachX = width * (zoom - 1) / 2, reachY = height * (zoom - 1) / 2;
        float middleX = (baseCx - width / 2f) * (zoom - 1), middleY = (baseCy - height / 2f) * (zoom - 1);
        panX = Math.max(middleX - reachX, Math.min(middleX + reachX, panX));
        panY = Math.max(middleY - reachY, Math.min(middleY + reachY, panY));
        unit = baseUnit * zoom;
        cx = baseCx + panX;
        cy = baseCy + panY;
    }

    private void endDrag() {
        if (moved) owner.roomEdited();
        held = null;
        moved = false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        pinch.onTouchEvent(e);
        if (e.getPointerCount() > 1 || pinch.isInProgress()) {
            pinched = true; // two fingers zoom: whatever one finger had started stops here
            endDrag();
            return true;
        }
        float sx = (e.getX() - cx) / unit, sy = (cy - e.getY()) / unit;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX();
                downY = lastY = e.getY();
                moved = panned = pinched = false;
                synchronized (room) {
                    held = room.pick(sx, sy);
                    if (held != null) {
                        float[] h = room.handle(held);
                        grabX = h[0] - sx;
                        grabY = h[1] - sy;
                    }
                }
                if (held != null) select(held);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pinched) return true;
                boolean far = Math.hypot(e.getX() - downX, e.getY() - downY) > slop;
                if (held != null && (moved || far)) {
                    moved = true;
                    synchronized (room) {
                        room.place(held, sx + grabX, sy + grabY);
                    }
                    requestRender();
                } else if (held == null && (panned || far)) {
                    panned = true;
                    panBy(e.getX() - lastX, e.getY() - lastY);
                }
                lastX = e.getX();
                lastY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                if (held == null && !panned && !pinched) select(null);
                endDrag();
                return true;
            case MotionEvent.ACTION_CANCEL:
                endDrag();
                return true;
            default:
                return true;
        }
    }

    @Override public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        textures.clear();
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, shader(GLES20.GL_VERTEX_SHADER, VERTEX));
        GLES20.glAttachShader(program, shader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT));
        GLES20.glLinkProgram(program);
        GLES20.glUseProgram(program);
        aP = GLES20.glGetAttribLocation(program, "p");
        aN = GLES20.glGetAttribLocation(program, "n");
        uRot = GLES20.glGetUniformLocation(program, "rot");
        uAt = GLES20.glGetUniformLocation(program, "at");
        uScale = GLES20.glGetUniformLocation(program, "scale");
        uFit = GLES20.glGetUniformLocation(program, "fit");
        uMode = GLES20.glGetUniformLocation(program, "mode");
        uColor = GLES20.glGetUniformLocation(program, "color");
        GLES20.glEnableVertexAttribArray(aP);
        GLES20.glEnableVertexAttribArray(aN);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glClearColor((background >> 16 & 255) / 255f, (background >> 8 & 255) / 255f, (background & 255) / 255f, 1);
        quad = buffer(new float[]{-.5f, 0, -.5f, 0, 1, 0, -.5f, 0, .5f, 0, 1, 0, .5f, 0, .5f, 0, 1, 0, -.5f, 0, -.5f, 0, 1, 0, .5f, 0, .5f, 0, 1, 0, .5f, 0, -.5f, 0, 1, 0});
    }

    private static int shader(int type, String source) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, source);
        GLES20.glCompileShader(s);
        return s;
    }

    private static FloatBuffer buffer(float[] data) {
        FloatBuffer b = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(data).position(0);
        return b;
    }

    @Override public void onSurfaceChanged(GL10 unused, int w, int h) {
        GLES20.glViewport(0, 0, w, h);
        float[] f = Room.fit(w, h);
        synchronized (room) {
            width = w;
            height = h;
            baseUnit = f[0];
            baseCx = f[1];
            baseCy = f[2];
            applyView();
        }
    }

    @Override public void onDrawFrame(GL10 unused) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        synchronized (room) {
            GLES20.glUniform4f(uFit, 2 * unit / width, 2 * unit / height, 2 * cx / width - 1, 1 - 2 * cy / height);
        }
        GLES20.glUniform3f(uScale, 1, 1, 1);
        GLES20.glUniform1f(uMode, 0);
        GLES20.glUniform2f(uRot, 1, 0);
        GLES20.glUniform3f(uAt, 0, 0, 0);
        bind(buffer(shell));
        for (int i = 0; i < shell.color.length; i++) {
            color(shell.color[i], false);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, shell.first[i], shell.count[i]);
        }
        synchronized (room) {
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glDepthMask(false);
            bind(quad);
            GLES20.glUniform1f(uMode, 2);
            for (Room.Item it : room.items) {
                if (!it.placed || it.wall() || it.y > 0) continue;
                boolean chosen = it == selected;
                float grow = chosen ? 1.5f : 1.3f;
                if (chosen) GLES20.glUniform4f(uColor, .95f, .75f, .25f, .9f);
                else GLES20.glUniform4f(uColor, 0, 0, 0, .3f);
                GLES20.glUniform3f(uAt, it.x, .002f, it.z);
                GLES20.glUniform3f(uScale, it.hx() * 2 * grow, 1, it.hz() * 2 * grow);
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6);
            }
            GLES20.glDepthMask(true);
            GLES20.glDisable(GLES20.GL_BLEND);
            GLES20.glUniform3f(uScale, 1, 1, 1);
            for (Room.Item it : room.items) if (it.placed) item(it);
        }
    }

    private void item(Room.Item it) {
        Mesh m = it.mesh();
        GLES20.glUniform2f(uRot, COS[it.turn], SIN[it.turn]);
        GLES20.glUniform3f(uAt, it.x, it.y, it.z);
        bind(buffer(m));
        boolean chosen = it == selected;
        for (int i = 0; i < m.color.length; i++) {
            int photo = m.shade[i] < 0 ? photo(it.id) : 0;
            GLES20.glUniform1f(uMode, photo != 0 ? 1 : 0);
            if (photo != 0) GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, photo);
            color(it.colorOf(i), chosen);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, m.first[i], m.count[i]);
        }
    }

    private FloatBuffer buffer(Mesh m) {
        FloatBuffer b = buffers.get(m);
        if (b == null) buffers.put(m, b = buffer(m.data));
        return b;
    }

    private void bind(FloatBuffer b) {
        b.position(0);
        GLES20.glVertexAttribPointer(aP, 3, GLES20.GL_FLOAT, false, Mesh.STRIDE * 4, b);
        b.position(3);
        GLES20.glVertexAttribPointer(aN, 3, GLES20.GL_FLOAT, false, Mesh.STRIDE * 4, b);
    }

    private void color(int c, boolean bright) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f, mix = bright ? .2f : 0;
        GLES20.glUniform4f(uColor, r + (1 - r) * mix, g + (1 - g) * mix, b + (1 - b) * mix, 1);
    }

    /** The texture of a frame's picture, cropped to fit, or 0 if none has been chosen. */
    private int photo(int id) {
        Integer known = textures.get(id);
        if (known != null) return known;
        int result = 0;
        Bitmap b = BitmapFactory.decodeFile(RoomActivity.photoFile(getContext(), id).getPath());
        if (b != null) {
            int w = Math.min(b.getWidth(), b.getHeight() * 24 / 30), h = w * 30 / 24;
            Bitmap cropped = Bitmap.createBitmap(b, (b.getWidth() - w) / 2, (b.getHeight() - h) / 2, w, h);
            int[] t = new int[1];
            GLES20.glGenTextures(1, t, 0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t[0]);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, cropped, 0);
            result = t[0];
        }
        textures.put(id, result);
        return result;
    }
}

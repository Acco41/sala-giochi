package com.salagiochi;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.IOException;

/** Plays the wav files in assets. A device without working audio just stays silent. */
final class Sounds {
    static final int SELECT = 0, DEAL = 1, INFO = 2, WIN = 3, REFUSE = 4, LOSE = 5, CHIMES = 6;
    /** For dialog buttons that only close the dialog. */
    static final DialogInterface.OnClickListener CLICK = (d, w) -> play(SELECT);
    private static final String[] FILES = {"select.wav", "deal.wav", "info.wav", "tada.wav", "refuse.wav", "lose.wav", "chimes.wav"};
    /** A whole deal never takes longer than this, however many cards it has. */
    private static final int DEAL_MS = 3000, MAX_GAP_MS = 120;
    private static final int[] ids = new int[FILES.length];
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static SoundPool pool;
    private static int left, gap;
    private static final Runnable next = () -> {
        play(DEAL);
        if (--left > 0) Sounds.handler.postDelayed(Sounds.next, gap);
    };

    static void init(Context c) {
        if (pool != null) return;
        pool = new SoundPool.Builder().setMaxStreams(8)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .build();
        for (int i = 0; i < FILES.length; i++)
            try (AssetFileDescriptor f = c.getAssets().openFd(FILES[i])) {
                ids[i] = pool.load(f, 1);
            } catch (IOException e) {
                Log.w("Carte", "sound unavailable", e);
            }
    }

    static void play(int sound) {
        if (Settings.sound && pool != null && ids[sound] != 0) pool.play(ids[sound], 1, 1, 1, 0, 1);
    }

    /** One deal sound per card, close enough together that a big deal stays short. */
    static void deal(int cards) {
        handler.removeCallbacks(next);
        if (cards <= 0) return;
        left = cards;
        gap = Math.min(MAX_GAP_MS, DEAL_MS / cards);
        next.run();
    }
}

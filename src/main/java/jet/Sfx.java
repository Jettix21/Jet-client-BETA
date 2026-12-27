package jet;

import javax.sound.sampled.*;
import java.util.Random;
import java.util.concurrent.*;
import java.util.function.DoubleUnaryOperator;

/** Jet's own sounds, generated in code. */
public class Sfx {
    private static final int RATE = 22050;
    private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "jet-sfx");
        t.setDaemon(true);
        return t;
    });
    private static final ConcurrentHashMap<String, Clip> CLIPS = new ConcurrentHashMap<>();
    private static Clip music;

    private static byte[] pcm(double seconds, DoubleUnaryOperator wave) {
        byte[] out = new byte[(int) (seconds * RATE) * 2];
        for (int i = 0; i < out.length / 2; i++) {
            int v = (int) (Math.max(-1, Math.min(1, wave.applyAsDouble(i / (double) RATE))) * 32000);
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }

    private static Clip open(byte[] data) throws Exception {
        Clip clip = AudioSystem.getClip();
        clip.open(new AudioFormat(RATE, 16, 1, true, false), data, 0, data.length);
        return clip;
    }

    private static void play(String name, java.util.function.Supplier<byte[]> make) {
        PLAYER.execute(() -> {
            try {
                Clip clip = CLIPS.get(name);
                if (clip == null) CLIPS.put(name, clip = open(make.get()));
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    private static double tone(double f, double t) { return Math.sin(2 * Math.PI * f * t); }

    public static final String[] KEY_STYLES = {"Creamy", "Clacky", "Bubbly", "Thocky"};

    /** A quiet, rounded tap for menu clicks. */
    public static void pop(int step) {
        play("tap", () -> pcm(0.07, t -> (tone(520 - 1400 * t, t) * 0.22 + tone(260, t) * 0.1)
                * Math.min(1, t / 0.006) * Math.exp(-t * 60)));
    }

    public static void key(int variant) {
        int style = JetClient.CFG.keyStyle;
        play("key" + style + "-" + variant, () -> {
            Random r = new Random(variant);
            double[] soft = {0};
            double v = 1 + variant * 0.05;
            return switch (style) {
                case 1 -> pcm(0.06, t -> (r.nextDouble() * 2 - 1) * 0.45 * Math.exp(-t * 300)
                        + tone(3100 * v, t) * 0.2 * Math.exp(-t * 160) + tone(900 * v, t) * 0.2 * Math.exp(-t * 110));
                case 2 -> pcm(0.09, t -> tone((380 + 3800 * t) * v, t) * 0.5 * Math.min(1, t / 0.004) * Math.exp(-t * 45));
                case 3 -> pcm(0.11, t -> tone(110 * v, t) * 0.75 * Math.min(1, t / 0.002) * Math.exp(-t * 48)
                        + tone(330 * v, t) * 0.18 * Math.exp(-t * 90) + (r.nextDouble() * 2 - 1) * 0.2 * Math.exp(-t * 600));
                default -> pcm(0.09, t -> {
                    soft[0] += 0.22 * ((r.nextDouble() * 2 - 1) - soft[0]); // muffled noise
                    return soft[0] * 0.8 * Math.exp(-t * 130) + tone(240 * v, t) * 0.4 * Math.exp(-t * 75);
                });
            };
        });
    }

    public static void ring() {
        play("ring", () -> pcm(1.2, t -> (tone(440, t) + tone(480, t)) * 0.18 * (t % 0.6 < 0.4 ? 1 : 0)));
    }

    /** Starts or stops the calm AirPods loop. */
    public static void music(boolean on) {
        PLAYER.execute(() -> {
            try {
                if (!on) { if (music != null) music.stop(); return; }
                if (music == null) music = open(loop());
                if (!music.isRunning()) music.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    private static byte[] loop() {
        double[][] chords = {{174.6, 220, 261.6, 329.6}, {164.8, 196, 246.9, 293.7}, {146.8, 174.6, 220, 261.6}, {130.8, 164.8, 196, 246.9}};
        double[] tune = {659, 0, 523, 0, 587, 0, 494, 0, 523, 440, 0, 0, 494, 0, 392, 0};
        return pcm(13.6, t -> {
            double bar = t % 3.4, v = 0;
            for (double f : chords[(int) (t / 3.4) % 4]) v += (tone(f, bar) + 0.2 * tone(f * 2, bar)) * 0.06;
            v *= Math.min(1, bar / 0.05) * Math.exp(-bar * 0.45) * Math.min(1, (3.4 - bar) / 0.1);
            double beat = t % 0.85, f = tune[(int) (t / 0.85) % 16];
            if (f > 0) v += tone(f, beat) * 0.09 * Math.min(1, beat / 0.01) * Math.exp(-beat * 4);
            v += tone(55, beat) * 0.22 * Math.exp(-beat * 14);
            return v;
        });
    }
}

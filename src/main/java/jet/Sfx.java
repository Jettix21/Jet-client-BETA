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

    public static final String[] KEY_STYLES = {"Aula F75", "Creamy", "Clacky", "Bubbly", "Thocky"};

    /** Noise pushed through a resonant filter: the body of a real key hit. */
    private static double[] knock(double[] out, double at, double freq, double q, double decay, double gain, Random r) {
        double w = 2 * Math.PI * freq / RATE, alpha = Math.sin(w) / (2 * q), a0 = 1 + alpha;
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        for (int i = (int) (at * RATE); i < out.length; i++) {
            double t = i / (double) RATE - at;
            double x = (r.nextDouble() * 2 - 1) * Math.exp(-t * decay);
            double y = (alpha * x - alpha * x2 + 2 * Math.cos(w) * y1 - (1 - alpha) * y2) / a0;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            out[i] += y * gain;
        }
        return out;
    }

    private static byte[] wave(double[] s, double volume) {
        double peak = 0.0001;
        for (double v : s) peak = Math.max(peak, Math.abs(v));
        double k = volume / peak;
        return pcm(s.length / (double) RATE, t -> s[Math.min(s.length - 1, (int) (t * RATE))] * k);
    }

    /** A short two-part "tick-pop" for menu clicks. */
    public static void pop(int step) {
        play("tap", () -> {
            Random r = new Random(7);
            double[] s = new double[(int) (0.09 * RATE)];
            knock(s, 0, 3200, 2, 900, 1.2, r);
            for (int i = 0; i < s.length; i++) {
                double t = i / (double) RATE - 0.008;
                if (t > 0) s[i] += tone(620 + 900 * Math.min(t, 0.03), t) * 0.3 * Math.min(1, t / 0.002) * Math.exp(-t * 75);
            }
            return wave(s, 0.45);
        });
    }

    public static void key(int variant) {
        int style = JetClient.CFG.keyStyle;
        java.nio.file.Path own = Config.DIR.resolve("sounds").resolve((style == 0 ? "f75" : KEY_STYLES[style].toLowerCase()) + ".wav");
        if (java.nio.file.Files.exists(own)) {
            PLAYER.execute(() -> {
                try {
                    Clip clip = CLIPS.get(own.toString());
                    if (clip == null) {
                        clip = AudioSystem.getClip();
                        clip.open(AudioSystem.getAudioInputStream(own.toFile()));
                        CLIPS.put(own.toString(), clip);
                    }
                    clip.stop();
                    clip.setFramePosition(0);
                    clip.start();
                } catch (Exception e) { e.printStackTrace(); }
            });
            return;
        }
        play("key" + style + "-" + variant, () -> {
            Random r = new Random(31 + variant);
            double v = 1 + (variant - 1.5) * 0.045;
            double[] s = new double[(int) (0.16 * RATE)];
            switch (style) {
                case 0 -> { // F75 style: deep, soft and creamy, with a quiet release
                    knock(s, 0.001, 340 * v, 2.5, 150, 1.5, r);
                    knock(s, 0.003, 720 * v, 3.5, 210, 0.75, r);
                    knock(s, 0.002, 1500 * v, 2, 520, 0.22, r);
                    knock(s, 0.006, 190 * v, 5, 110, 0.6, r);
                    knock(s, 0.082, 620 * v, 4, 330, 0.2, r);
                }
                case 2 -> { // clacky: bright and hard
                    knock(s, 0, 2600 * v, 4, 420, 1.0, r);
                    knock(s, 0.002, 4800 * v, 6, 600, 0.7, r);
                    knock(s, 0.004, 900 * v, 5, 260, 0.5, r);
                    knock(s, 0.085, 3400 * v, 5, 700, 0.25, r); // release
                }
                case 3 -> { // bubbly: a rising droplet
                    for (int i = 0; i < s.length; i++) {
                        double t = i / (double) RATE;
                        s[i] = Math.sin(2 * Math.PI * v * (320 * t + 4200 * t * t)) * Math.min(1, t / 0.004) * Math.exp(-t * 42);
                    }
                    knock(s, 0, 1500 * v, 8, 500, 0.3, r);
                }
                case 4 -> { // thocky: deep and woody
                    knock(s, 0, 240 * v, 6, 90, 1.6, r);
                    knock(s, 0.003, 520 * v, 5, 170, 0.7, r);
                    knock(s, 0.001, 1800 * v, 2, 700, 0.15, r);
                    knock(s, 0.09, 380 * v, 5, 300, 0.2, r);
                }
                default -> { // creamy: soft, rounded, no sharp edge
                    knock(s, 0.001, 480 * v, 3, 130, 1.3, r);
                    knock(s, 0.004, 1100 * v, 4, 220, 0.6, r);
                    knock(s, 0.007, 750 * v, 7, 150, 0.5, r);
                    knock(s, 0.088, 900 * v, 4, 350, 0.18, r);
                }
            }
            return wave(s, 0.7);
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

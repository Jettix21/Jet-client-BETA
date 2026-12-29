package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** The Jet phone: camera, photos, pretend calls and two games. */
public class PhoneScreen extends Screen {
    private static int photoDelay;
    private static final Path PHOTOS = Config.DIR.resolve("photos");
    private String app = "home", contact = "";
    private long callStart;
    private int ticks, dir = 1, nextDir = 1;
    private final List<int[]> snake = new ArrayList<>();
    private int[] food = {8, 8};
    private final int[] board = new int[9];
    private final Random random = new Random();
    private int[][] photo;

    public PhoneScreen() { super(Component.literal("Jet Phone")); }

    private int px() { return width / 2 - 70; }
    private int py() { return height / 2 - 115; }

    private void add(int x, int y, int w, String label, Runnable r) {
        addRenderableWidget(new JetButton(x, y, w, 18, label, false, false, r));
    }

    @Override
    protected void init() {
        int x = px() + 10, y = py() + 30;
        switch (app) {
            case "home" -> {
                add(x, y + 20, 120, "Camera", () -> {
                    photoDelay = 4;
                    minecraft.gui.setScreen(null);
                });
                add(x, y + 42, 120, "Photos", () -> { loadPhoto(); show("photos"); });
                add(x, y + 64, 120, "Phone", () -> show("contacts"));
                add(x, y + 86, 120, "Snake", () -> { resetSnake(); show("snake"); });
                add(x, y + 108, 120, "Tic Tac Toe", () -> { Arrays.fill(board, 0); show("ttt"); });
            }
            case "contacts" -> {
                String[] names = {"Santa", "Best Friend", "Pizza Shop"};
                for (int i = 0; i < names.length; i++) {
                    String n = names[i];
                    add(x, y + 20 + i * 22, 120, "Call " + n, () -> {
                        contact = n;
                        callStart = System.currentTimeMillis();
                        Sfx.ring();
                        show("call");
                    });
                }
            }
            case "ttt" -> {
                for (int i = 0; i < 9; i++) {
                    int cell = i;
                    add(x + 6 + i % 3 * 37, y + 30 + i / 3 * 22, 34, board[i] == 1 ? "X" : board[i] == 2 ? "O" : " ", () -> turn(cell));
                }
                add(x + 20, y + 106, 80, "New game", () -> { Arrays.fill(board, 0); rebuildWidgets(); });
            }
            default -> {}
        }
        if (!app.equals("home")) add(x + 20, py() + 196, 80, app.equals("call") ? "Hang up" : "Back", () -> show("home"));
    }

    private void show(String next) {
        app = next;
        rebuildWidgets();
    }

    private void turn(int cell) {
        if (board[cell] != 0 || winner() != 0) return;
        board[cell] = 1;
        if (winner() == 0) {
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < 9; i++) if (board[i] == 0) free.add(i);
            if (!free.isEmpty()) board[free.get(random.nextInt(free.size()))] = 2;
        }
        rebuildWidgets();
    }

    private int winner() {
        int[][] lines = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
        for (int[] l : lines)
            if (board[l[0]] != 0 && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) return board[l[0]];
        return 0;
    }

    private void resetSnake() {
        snake.clear();
        snake.add(new int[]{4, 6});
        snake.add(new int[]{3, 6});
        dir = nextDir = 1;
        food = new int[]{9, 6};
    }

    @Override
    public void tick() {
        if (!app.equals("snake") || ++ticks % 3 != 0) return;
        dir = nextDir; // 0 up, 1 right, 2 down, 3 left
        int[] head = snake.get(0);
        int[] next = {head[0] + (dir == 1 ? 1 : dir == 3 ? -1 : 0), head[1] + (dir == 2 ? 1 : dir == 0 ? -1 : 0)};
        boolean dead = next[0] < 0 || next[0] > 11 || next[1] < 0 || next[1] > 14
                || snake.stream().anyMatch(p -> p[0] == next[0] && p[1] == next[1]);
        if (dead) { resetSnake(); return; }
        snake.add(0, next);
        if (next[0] == food[0] && next[1] == food[1]) {
            food = new int[]{random.nextInt(12), random.nextInt(15)};
            Sfx.pop(8);
        } else snake.remove(snake.size() - 1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (app.equals("snake")) {
            int k = event.key(), d = -1;
            if (k == InputConstants.KEY_UP || k == InputConstants.KEY_W) d = 0;
            if (k == InputConstants.KEY_RIGHT || k == InputConstants.KEY_D) d = 1;
            if (k == InputConstants.KEY_DOWN || k == InputConstants.KEY_S) d = 2;
            if (k == InputConstants.KEY_LEFT || k == InputConstants.KEY_A) d = 3;
            if (d >= 0) {
                if (d != (dir + 2) % 4) nextDir = d;
                return true;
            }
        }
        return super.keyPressed(event);
    }

    /** Called every tick: takes the picture once the phone is off the screen. */
    public static void cameraTick(Minecraft mc) {
        if (photoDelay == 0 || --photoDelay > 0) return;
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                Files.createDirectories(PHOTOS);
                image.writeToFile(PHOTOS.resolve("photo-" + System.currentTimeMillis() + ".png"));
                Sfx.key(3);
            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    private void loadPhoto() {
        photo = null;
        try (var files = Files.list(PHOTOS)) {
            Path newest = files.max(Comparator.comparing(p -> p.getFileName().toString())).orElse(null);
            if (newest == null) return;
            BufferedImage in = ImageIO.read(newest.toFile());
            photo = new int[68][120];
            for (int y = 0; y < 68; y++)
                for (int x = 0; x < 120; x++) photo[y][x] = 0xFF000000 | in.getRGB(x * in.getWidth() / 120, y * in.getHeight() / 68);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = px(), y = py();
        g.fill(0, 0, width, height, 0x60000000);
        JetClient.glass(g, x - 4, y - 4, 148, 234, 0xFF2A2C33, 0xFF9A9CA6);
        JetClient.glass(g, x, y, 140, 226, 0xFF0C1410, 0xFF000000);
        g.fill(x + 50, y + 3, x + 90, y + 9, 0xFF000000);
        g.centeredText(font, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), x + 70, y + 14, 0xFFFFFFFF);
        if (app.equals("snake")) {
            int ox = x + 10, oy = y + 32;
            g.fill(ox, oy, ox + 120, oy + 150, 0xFF10261A);
            for (int[] p : snake) g.fill(ox + p[0] * 10 + 1, oy + p[1] * 10 + 1, ox + p[0] * 10 + 9, oy + p[1] * 10 + 9, 0xFF5CFF7A);
            g.fill(ox + food[0] * 10 + 1, oy + food[1] * 10 + 1, ox + food[0] * 10 + 9, oy + food[1] * 10 + 9, 0xFFFF4D5E);
        }
        if (app.equals("call")) {
            long s = (System.currentTimeMillis() - callStart) / 1000;
            g.centeredText(font, contact, x + 70, y + 60, 0xFFFFFFFF);
            g.centeredText(font, s < 3 ? "Ringing..." : String.format("%d:%02d", (s - 3) / 60, (s - 3) % 60), x + 70, y + 76, 0xFF9FE8B0);
            g.centeredText(font, "(pretend call)", x + 70, y + 92, 0xFF808890);
        }
        if (app.equals("ttt") && winner() != 0) g.centeredText(font, winner() == 1 ? "You win!" : "Phone wins", x + 70, y + 42, 0xFFFFD54F);
        if (app.equals("photos")) {
            if (photo == null) g.centeredText(font, "No photos yet", x + 70, y + 90, 0xFFFFFFFF);
            else for (int j = 0; j < 68; j++)
                for (int i = 0; i < 120; i++) g.fill(x + 10 + i, y + 60 + j, x + 11 + i, y + 61 + j, photo[j][i]);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

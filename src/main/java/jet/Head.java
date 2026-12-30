package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

/** Your Minecraft head, drawn from your skin. */
public class Head {
    private static int[][] face;
    private static boolean asked;

    public static void draw(GuiGraphicsExtractor g, int x, int y, int px) {
        if (!asked) {
            asked = true;
            String name = Minecraft.getInstance().getUser().getName();
            Thread.startVirtualThread(() -> {
                try {
                    BufferedImage skin = ImageIO.read(new ByteArrayInputStream(Textures.fetchSkin(name).png()));
                    int[][] f = new int[8][8];
                    for (int j = 0; j < 8; j++)
                        for (int i = 0; i < 8; i++) {
                            int hat = skin.getRGB(40 + i, 8 + j);
                            f[j][i] = (hat >>> 24) > 128 ? hat : 0xFF000000 | skin.getRGB(8 + i, 8 + j);
                        }
                    face = f;
                } catch (Exception e) { e.printStackTrace(); }
            });
        }
        int[][] f = face;
        for (int j = 0; j < 8; j++)
            for (int i = 0; i < 8; i++)
                g.fill(x + i * px, y + j * px, x + (i + 1) * px, y + (j + 1) * px,
                        f != null ? f[j][i] : (j == 3 && (i == 2 || i == 5) ? 0xFF303840 : 0xFFB98F6E));
    }
}

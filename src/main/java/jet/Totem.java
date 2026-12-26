package jet;

import net.minecraft.client.Minecraft;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.*;

/** Turns a player's skin into the totem texture with a small resource pack. */
public class Totem {
    public static volatile String status = "";
    private static final String PACK = "JetTotem";

    public static void steal(String name) {
        if (!name.matches("[A-Za-z0-9_]{1,16}")) { status = "Not a valid username"; return; }
        status = "Looking up " + name + "...";
        Thread.startVirtualThread(() -> {
            try {
                BufferedImage skin = ImageIO.read(new ByteArrayInputStream(Textures.fetchSkin(name).png()));
                BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = out.createGraphics();
                boolean modern = skin.getHeight() >= 64;
                part(g, skin, 8, 8, 8, 8, 4, 0, 8, 8);      // head
                part(g, skin, 40, 8, 8, 8, 4, 0, 8, 8);     // hat
                part(g, skin, 20, 20, 8, 12, 4, 8, 8, 5);   // body
                part(g, skin, 44, 20, 4, 12, 2, 8, 2, 5);   // arms
                part(g, skin, modern ? 36 : 44, modern ? 52 : 20, 4, 12, 12, 8, 2, 5);
                part(g, skin, 4, 20, 4, 12, 4, 13, 4, 3);   // legs
                part(g, skin, modern ? 20 : 4, modern ? 52 : 20, 4, 12, 8, 13, 4, 3);
                g.dispose();

                Minecraft mc = Minecraft.getInstance();
                Path pack = mc.getResourcePackDirectory().resolve(PACK);
                Path item = pack.resolve("assets/minecraft/textures/item");
                Files.createDirectories(item);
                Files.writeString(pack.resolve("pack.mcmeta"),
                        "{\"pack\":{\"description\":\"Jet Client totem\",\"min_format\":84,\"max_format\":2048}}");
                ImageIO.write(out, "png", item.resolve("totem_of_undying.png").toFile());
                mc.execute(() -> {
                    apply(true);
                    status = "Your totem is now " + name;
                });
            } catch (Exception e) {
                status = "Couldn't get that skin (check the name)";
            }
        });
    }

    private static void part(Graphics2D g, BufferedImage s, int sx, int sy, int sw, int sh, int x, int y, int w, int h) {
        g.drawImage(s, x, y, x + w, y + h, sx, sy, sx + sw, sy + sh, null);
    }

    public static void apply(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        var repo = mc.getResourcePackRepository();
        repo.reload();
        String id = "file/" + PACK;
        boolean was = repo.getSelectedIds().contains(id);
        if (on) repo.addPack(id); else repo.removePack(id);
        mc.options.updateResourcePacks(repo);
        if (on && was) mc.reloadResourcePacks();
    }
}

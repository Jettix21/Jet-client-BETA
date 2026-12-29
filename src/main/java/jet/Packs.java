package jet;

import net.minecraft.client.Minecraft;
import java.nio.file.*;
import java.util.*;

/** Small resource packs for the font and the small totem. */
public class Packs {
    public static volatile String status = "";

    private static Path start(String name, String description) throws Exception {
        Path pack = Minecraft.getInstance().getResourcePackDirectory().resolve(name);
        Files.createDirectories(pack);
        Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"" + description + "\",\"min_format\":84,\"max_format\":2048}}");
        return pack;
    }

    public static void smallTotem(boolean on) {
        try {
            if (on) {
                Path dir = start("JetSmallTotem", "Jet Client small totem").resolve("assets/minecraft/models/item");
                Files.createDirectories(dir);
                String hand = "{\"rotation\":[0,-90,25],\"translation\":[1.13,2.0,1.13],\"scale\":[0.34,0.34,0.34]}";
                Files.writeString(dir.resolve("totem_of_undying.json"), "{\"parent\":\"minecraft:item/generated\","
                        + "\"textures\":{\"layer0\":\"minecraft:item/totem_of_undying\"},\"display\":{"
                        + "\"firstperson_righthand\":" + hand + ",\"firstperson_lefthand\":" + hand + ","
                        + "\"fixed\":{\"scale\":[0.5,0.5,0.5]}}}");
            }
            apply("JetSmallTotem", on);
        } catch (Exception e) {
            status = "Could not change the totem";
            e.printStackTrace();
        }
    }

    public static void apply(String name, boolean on) {
        Minecraft mc = Minecraft.getInstance();
        var repo = mc.getResourcePackRepository();
        repo.reload();
        String id = "file/" + name;
        boolean was = repo.getSelectedIds().contains(id);
        if (on) repo.addPack(id); else repo.removePack(id);
        mc.options.updateResourcePacks(repo);
        if (on && was) mc.reloadResourcePacks();
    }
}

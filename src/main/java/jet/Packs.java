package jet;

import net.minecraft.client.Minecraft;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

/** Small resource packs for the font and the small totem. */
public class Packs {
    public static volatile String status = "";
    public static final String[] FONTS = {"Minecraft", "Poppins", "Serif", "Mono"};

    private static Path start(String name, String description) throws Exception {
        Path pack = Minecraft.getInstance().getResourcePackDirectory().resolve(name);
        Files.createDirectories(pack);
        Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"" + description + "\",\"min_format\":84,\"max_format\":2048}}");
        return pack;
    }

    public static List<String> fonts() {
        List<String> out = new ArrayList<>(Arrays.asList(FONTS));
        try (var files = Files.list(Config.DIR.resolve("fonts"))) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".ttf")).sorted().forEach(out::add);
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public static void font(String name) {
        try {
            if (name.equals("Minecraft")) { apply("JetFont", false); return; }
            Path pack = start("JetFont", "Jet Client font");
            boolean whole = JetClient.CFG.fontWholeGame;
            String ns = whole ? "minecraft" : "jetclient";
            Path dir = pack.resolve("assets/" + ns + "/font");
            Files.createDirectories(dir);
            Path ttf = dir.resolve("jet.ttf");
            if (name.endsWith(".ttf")) {
                Files.copy(Config.DIR.resolve("fonts").resolve(name), ttf, StandardCopyOption.REPLACE_EXISTING);
            } else {
                try (InputStream in = Packs.class.getResourceAsStream("/assets/jetclient/fonts/" + name.toLowerCase(Locale.ROOT) + ".ttf")) {
                    Files.copy(in, ttf, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Files.deleteIfExists(pack.resolve("assets/" + (whole ? "jetclient/font/jet.json" : "minecraft/font/default.json")));
            Files.writeString(dir.resolve(whole ? "default.json" : "jet.json"), "{\"providers\":["
                    + "{\"type\":\"ttf\",\"file\":\"" + ns + ":jet.ttf\",\"size\":10,\"oversample\":4,\"shift\":[0,0.5]},"
                    + "{\"type\":\"reference\",\"id\":\"minecraft:include/space\"},"
                    + "{\"type\":\"reference\",\"id\":\"minecraft:include/default\"},"
                    + "{\"type\":\"reference\",\"id\":\"minecraft:include/unifont\"}]}");
            apply("JetFont", true);
            status = "Font: " + name;
        } catch (Exception e) {
            status = "Could not set that font";
            e.printStackTrace();
        }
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

package jet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.io.InputStream;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Textures {
    public static Identifier skin, cape;
    public static String status = "";
    public static final String[] BUILT_IN = {"Jet Black", "Jet Blue", "Jet Sunset"};

    public static List<String> list(String folder) {
        List<String> out = new ArrayList<>();
        out.add("");
        if (folder.equals("capes")) out.addAll(Arrays.asList(BUILT_IN));
        try (var files = Files.list(Config.DIR.resolve(folder))) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".png")).sorted().forEach(out::add);
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public static void loadSaved() {
        skin = load("skins", JetClient.CFG.skin);
        cape = load("capes", JetClient.CFG.cape);
    }

    private static Identifier load(String folder, String name) {
        if (name.isEmpty()) return null;
        try {
            NativeImage img;
            int built = Arrays.asList(BUILT_IN).indexOf(name);
            if (folder.equals("capes") && built >= 0) {
                img = gradient(built);
            } else {
                try (InputStream in = Files.newInputStream(Config.DIR.resolve(folder).resolve(name))) {
                    img = NativeImage.read(in);
                }
                int w = img.getWidth(), h = img.getHeight();
                boolean ok = folder.equals("skins") ? w == 64 && h == 64 : w == h * 2;
                if (!ok) {
                    img.close();
                    status = folder.equals("skins") ? "Skin must be 64x64" : "Cape must be 64x32 shaped";
                    return null;
                }
            }
            Identifier id = Identifier.fromNamespaceAndPath("jetclient", folder);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "jet " + folder, img));
            return id;
        } catch (Exception e) {
            status = "Could not load " + name;
            return null;
        }
    }

        private static NativeImage gradient(int style) {
        NativeImage img = new NativeImage(64, 32, true);
        int[][] ends = {{10, 10, 14, 60, 60, 75}, {10, 20, 60, 40, 170, 255}, {60, 10, 80, 255, 130, 60}};
        int[] e = ends[style];
        for (int x = 0; x < 64; x++) for (int y = 0; y < 32; y++) {
            float t = Math.min(1f, y / 17f);
            int r = (int) (e[0] + (e[3] - e[0]) * t), g = (int) (e[1] + (e[4] - e[1]) * t), b = (int) (e[2] + (e[5] - e[2]) * t);
            img.setPixel(x, y, 0xFF000000 | r << 16 | g << 8 | b);
        }
        return img;
    }

    private static <T> T get(String url, HttpResponse.BodyHandler<T> handler) throws Exception {
        var res = Online.HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), handler);
        if (res.statusCode() != 200) throw new Exception("HTTP " + res.statusCode());
        return res.body();
    }

    private static JsonObject json(String s) { return JsonParser.parseString(s).getAsJsonObject(); }

    public record Skin(byte[] png, boolean slim) {}

    public static Skin fetchSkin(String name) throws Exception {
        String id = json(get("https://api.mojang.com/users/profiles/minecraft/" + name,
                HttpResponse.BodyHandlers.ofString())).get("id").getAsString();
        String value = json(get("https://sessionserver.mojang.com/session/minecraft/profile/" + id,
                HttpResponse.BodyHandlers.ofString()))
                .getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
        JsonObject tex = json(new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8))
                .getAsJsonObject("textures").getAsJsonObject("SKIN");
        byte[] png = get(tex.get("url").getAsString().replace("http://", "https://"),
                HttpResponse.BodyHandlers.ofByteArray());
        return new Skin(png, tex.has("metadata"));
    }

    public static void steal(String name) {
        if (!name.matches("[A-Za-z0-9_]{1,16}")) { status = "Not a valid username"; return; }
        status = "Looking up " + name + "...";
        Thread.startVirtualThread(() -> {
            try {
                Skin found = fetchSkin(name);
                Files.write(Config.DIR.resolve("skins").resolve(name + ".png"), found.png());
                Minecraft.getInstance().execute(() -> {
                    JetClient.CFG.skin = name + ".png";
                    JetClient.CFG.slim = found.slim();
                    JetClient.CFG.save();
                    status = "Now wearing " + name + "'s skin";
                    loadSaved();
                });
            } catch (Exception e) {
                status = "Couldn't get that skin (check the name)";
            }
        });
    }
}

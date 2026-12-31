package jet;

/** Four colours per theme: main, light, deep and background. */
public record Theme(String name, int accent, int light, int deep, int base) {
    private static final Theme[] BUILT = {
            new Theme("Limelight", 0xB8FF00, 0xE8FA66, 0x00FF7F, 0x1A1F06), new Theme("Sunset", 0xFF0A73, 0xFF6A08, 0xB02CFF, 0x22062A),
            new Theme("Electric", 0x2F6BFF, 0x08BFFF, 0x6478FF, 0x0C1438), new Theme("Nebula", 0xA050FF, 0xC67CFF, 0x5B18C8, 0x180434),
            new Theme("Goldrush", 0xFFBE0A, 0xFFDA6A, 0xFF9808, 0x2C1A0A), new Theme("Emerald", 0x06E090, 0x32F8B4, 0x08A070, 0x0C241C),
            new Theme("Christmas", 0xE23E3A, 0xFFD247, 0x2FAA4C, 0x0E2814), new Theme("Crimson", 0xFF3664, 0xFF765C, 0xD4000A, 0x200208)};
    public static final int COUNT = BUILT.length + 4;

    public static Theme get(int index) {
        int i = Math.floorMod(index, COUNT);
        if (i < BUILT.length) return BUILT[i];
        int n = i - BUILT.length;
        int c = JetClient.hex(JetClient.CFG.custom[n], 0x4C9CFF);
        return new Theme("Custom " + (n + 1), c, mix(c, 0xFFFFFF, .3f), mix(c, 0x000000, .35f), mix(c, 0x000000, .82f));
    }

    public static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        return r << 16 | g << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }

    public static Theme current() { return get(JetClient.CFG.themeIndex); }
    public int window() { return mix(base, 0x10121A, .45f); }
    public int side() { return mix(base, 0x07080D, .35f); }
}

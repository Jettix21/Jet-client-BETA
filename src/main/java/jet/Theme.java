package jet;

public record Theme(String name, int accent, int window, int side) {
    public static final Theme[] ALL = {
            new Theme("Midnight", 0x5B8CFF, 0x1B1D26, 0x14151C), new Theme("Graphite", 0xE8E8EC, 0x1C1D20, 0x151618),
            new Theme("Lime", 0xB6FF1A, 0x171C10, 0x11150C), new Theme("Ocean", 0x2FD6E8, 0x10222B, 0x0B1920),
            new Theme("Rose", 0xFF6FA8, 0x261721, 0x1D1119), new Theme("Violet", 0xB18CFF, 0x1E1830, 0x171225),
            new Theme("Ember", 0xFF8A3D, 0x241912, 0x1B120D), new Theme("Forest", 0x4CE08A, 0x12231A, 0x0D1A13),
            new Theme("Gold", 0xFFC94A, 0x221E12, 0x1A170D), new Theme("Crimson", 0xFF4D5E, 0x241317, 0x1B0E11),
            new Theme("Christmas", 0xFF4D5E, 0x13271C, 0x0E1D15), new Theme("Black", 0xFFFFFF, 0x0A0A0C, 0x050506)};

    public static Theme current() {
        return ALL[Math.floorMod(JetClient.CFG.themeIndex, ALL.length)];
    }
}

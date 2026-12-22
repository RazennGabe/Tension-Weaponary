package me.gv0id.arbalests.util;

/// Stand-in for `net.minecraft.util.ARGB` (added in 1.21.2); the build swaps the import on older versions.
public final class ARGB {
    private ARGB() {}

    public static int alpha(int color) { return color >>> 24; }
    public static int red(int color) { return color >> 16 & 0xFF; }
    public static int green(int color) { return color >> 8 & 0xFF; }
    public static int blue(int color) { return color & 0xFF; }
    public static int color(int alpha, int red, int green, int blue) { return alpha << 24 | red << 16 | green << 8 | blue; }
    public static int opaque(int color) { return color | 0xFF000000; }
    public static int white(float alpha) { return as8BitChannel(alpha) << 24 | 0xFFFFFF; }
    public static int colorFromFloat(float alpha, float red, float green, float blue) {
        return color(as8BitChannel(alpha), as8BitChannel(red), as8BitChannel(green), as8BitChannel(blue));
    }
    private static int as8BitChannel(float value) { return (int) Math.floor(value * 255.0F); }
}

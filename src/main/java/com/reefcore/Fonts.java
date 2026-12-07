package com.reefcore;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Smooth text. Uses the bundled TrueType font (assets/reefclient/font/ui.ttf) when "Smooth font" is on,
 * and falls back to Minecraft's normal font if it can't be loaded.
 */
public final class Fonts {
    private static Style fontStyle;
    private static boolean tried;

    private Fonts() {}

    /** The style that selects our font, built once from a tiny piece of text JSON. */
    private static Style style() {
        if (!Theme.smoothFont) return Style.EMPTY;
        if (!tried) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.world == null) return Style.EMPTY;   // try again once a world is loaded
            tried = true;
            try {
                JsonObject o = new JsonObject();
                o.addProperty("text", "");
                o.addProperty("font", "reefclient:ui");
                Text t = Text.Serialization.fromJson(o.toString(), mc.world.getRegistryManager());
                if (t != null) fontStyle = t.getStyle();
            } catch (Throwable ignored) {}
        }
        return fontStyle == null ? Style.EMPTY : fontStyle;
    }

    public static Text of(String s) { return Text.literal(s).setStyle(style()); }

    public static Text bold(String s) { return Text.literal(s).setStyle(style().withFormatting(Formatting.BOLD)); }

    public static int width(TextRenderer tr, String s) { return tr.getWidth(of(s)); }

    public static int boldWidth(TextRenderer tr, String s) { return tr.getWidth(bold(s)); }

    public static void draw(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        c.drawText(tr, of(s), x, y, color, shadow);
    }

    public static void drawBold(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        c.drawText(tr, bold(s), x, y, color, shadow);
    }

    public static void centered(DrawContext c, TextRenderer tr, String s, int cx, int y, int color, boolean shadow) {
        draw(c, tr, s, cx - width(tr, s) / 2, y, color, shadow);
    }

    /** Shortens s with ".." so it fits in maxW pixels. */
    public static String trim(TextRenderer tr, String s, int maxW) {
        if (width(tr, s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && width(tr, t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }
}

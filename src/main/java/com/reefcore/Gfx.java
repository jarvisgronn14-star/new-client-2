package com.reefcore;

import net.minecraft.client.gui.DrawContext;

public final class Gfx {
    private Gfx() {}

    /** Filled rounded rectangle. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** A HUD panel: dark body with a coloured edge. With bg=false only the text shows. */
    public static void panel(DrawContext c, int x, int y, int w, int h, int accent, boolean bg) {
        if (!bg) return;
        rrect(c, x, y, w, h, 3, Theme.panelBg());
        c.fill(x, y + 2, x + 2, y + h - 2, accent);
    }

    public static void panel(DrawContext c, int x, int y, int w, int h, int accent) { panel(c, x, y, w, h, accent, true); }

    /** "Attack Cooldown" -> "AC" */
    public static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String w : name.split("[ /]+")) {
            if (w.isEmpty()) continue;
            char ch = w.charAt(0);
            if (Character.isLetterOrDigit(ch)) sb.append(Character.toUpperCase(ch));
            if (sb.length() >= 2) break;
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }
}

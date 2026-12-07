package com.reefcore.mods;

import com.reefcore.Gfx;
import com.reefcore.Section;
import com.reefcore.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** One-line panel: a coloured label followed by a value. Return null from value() to hide it. */
public abstract class TextHud extends HudModule {
    protected TextHud(String id, String name, String desc, Section s, int x, int y, boolean on) {
        super(id, name, desc, s, x, y, on);
    }

    protected abstract String label();
    protected abstract String value(MinecraftClient mc);
    protected int accentColor() { return accent(); }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        String v = value(mc);
        if (v == null) return;
        String l = label();
        TextRenderer tr = mc.textRenderer;
        int lw = tr.getWidth(l), vw = tr.getWidth(v);
        w = lw + vw + 18; h = 16;
        Gfx.panel(ctx, x, y, w, h, accentColor(), bg);
        ctx.drawText(tr, l, x + 6, y + 4, accentColor(), Theme.shadow);
        ctx.drawText(tr, v, x + 12 + lw, y + 4, Theme.TEXT, Theme.shadow);
    }
}

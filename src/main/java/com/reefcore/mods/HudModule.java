package com.reefcore.mods;

import com.reefcore.Section;
import com.reefcore.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class HudModule extends Module {
    public int x, y;
    public final int defX, defY;
    public int w = 70, h = 16;          // refreshed whenever the panel draws; used for dragging
    public boolean bg = true;           // per-module option: draw the panel background
    public int colorIdx = -1;           // per-module option: -1 = use the global accent

    protected HudModule(String id, String name, String desc, Section s, int x, int y, boolean on) {
        super(id, name, desc, s, on);
        this.x = x; this.y = y; this.defX = x; this.defY = y;
    }

    public abstract void render(DrawContext ctx, MinecraftClient mc);

    protected int accent() {
        return (colorIdx >= 0 && colorIdx < Theme.ACCENTS.length) ? Theme.ACCENTS[colorIdx] : Theme.accent();
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}

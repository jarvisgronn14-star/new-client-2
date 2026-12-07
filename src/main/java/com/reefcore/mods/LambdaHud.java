package com.reefcore.mods;

import com.reefcore.Section;
import net.minecraft.client.MinecraftClient;

import java.util.function.Function;

/** Lets simple modules be declared in one line. Errors inside the lambda just hide the panel. */
public class LambdaHud extends TextHud {
    private final String label;
    private final Function<MinecraftClient, String> fn;

    public LambdaHud(String id, String name, String desc, Section s, int x, int y, boolean on,
                     String label, Function<MinecraftClient, String> fn) {
        super(id, name, desc, s, x, y, on);
        this.label = label; this.fn = fn;
    }

    @Override protected String label() { return label; }

    @Override protected String value(MinecraftClient mc) {
        try { return fn.apply(mc); } catch (Exception e) { return null; }
    }
}

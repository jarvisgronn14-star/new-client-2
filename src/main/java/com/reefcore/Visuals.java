package com.reefcore;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Everything the Visuals and Packs pages do to the game's own settings. */
public final class Visuals {
    private Visuals() {}

    public static void save() { MinecraftClient.getInstance().options.write(); }

    private static String pretty(String s) {
        String t = s.toLowerCase().replace('_', ' ');
        return t.substring(0, 1).toUpperCase() + t.substring(1);
    }

    public static String enumName(SimpleOption<?> o) {
        Object v = o.getValue();
        return v instanceof Enum<?> e ? pretty(e.name()) : String.valueOf(v);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void cycle(SimpleOption opt) {
        Object v = opt.getValue();
        if (v instanceof Enum e) {
            Object[] all = e.getDeclaringClass().getEnumConstants();
            opt.setValue(all[(e.ordinal() + 1) % all.length]);
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void setEnum(SimpleOption opt, String name) {
        Object v = opt.getValue();
        if (v instanceof Enum e) {
            for (Object c : e.getDeclaringClass().getEnumConstants()) {
                if (((Enum) c).name().equalsIgnoreCase(name)) { opt.setValue(c); return; }
            }
        }
    }

    /** 0 = Performance, 1 = Balanced, 2 = Cinematic */
    public static void preset(int n) {
        var o = MinecraftClient.getInstance().options;
        if (n == 0) {
            setEnum(o.getGraphicsMode(), "FAST");
            setEnum(o.getParticles(), "MINIMAL");
            o.getViewDistance().setValue(8);
            o.getEntityShadows().setValue(false);
            o.getBobView().setValue(false);
            o.getBiomeBlendRadius().setValue(1);
            o.getMaxFps().setValue(260);
        } else if (n == 1) {
            setEnum(o.getGraphicsMode(), "FANCY");
            setEnum(o.getParticles(), "ALL");
            o.getViewDistance().setValue(12);
            o.getEntityShadows().setValue(true);
            o.getBobView().setValue(true);
            o.getBiomeBlendRadius().setValue(2);
            o.getMaxFps().setValue(144);
        } else {
            setEnum(o.getGraphicsMode(), "FANCY");
            setEnum(o.getParticles(), "ALL");
            o.getViewDistance().setValue(24);
            o.getEntityShadows().setValue(true);
            o.getBobView().setValue(true);
            o.getBiomeBlendRadius().setValue(5);
            o.getFovEffectScale().setValue(1.0);
            o.getDistortionEffectScale().setValue(1.0);
        }
    }

    // ---------------- resource packs ----------------
    public static List<ResourcePackProfile> packs() {
        ResourcePackManager m = MinecraftClient.getInstance().getResourcePackManager();
        List<ResourcePackProfile> out = new ArrayList<>();
        for (ResourcePackProfile p : m.getProfiles()) {
            if (!p.isRequired() && !p.isPinned()) out.add(p);
        }
        out.sort(Comparator.comparing((ResourcePackProfile p) -> p.getDisplayName().getString().toLowerCase()));
        return out;
    }

    public static boolean packOn(String id) {
        ResourcePackManager m = MinecraftClient.getInstance().getResourcePackManager();
        for (ResourcePackProfile p : m.getEnabledProfiles()) {
            if (p.getId().equals(id)) return true;
        }
        return false;
    }

    public static void setPack(String id, boolean on) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ResourcePackManager m = mc.getResourcePackManager();
        List<String> ids = new ArrayList<>();
        for (ResourcePackProfile p : m.getEnabledProfiles()) ids.add(p.getId());
        ids.remove(id);
        if (on) ids.add(id);          // last in the list = highest priority
        m.setEnabledProfiles(ids);
        mc.options.refreshResourcePacks(m);   // saves the choice and reloads the game's resources
    }

    public static void rescan() {
        MinecraftClient.getInstance().getResourcePackManager().scanPacks();
    }
}

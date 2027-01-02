package com.reefcore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.reefcore.mods.Module;
import com.reefcore.mods.HudModule;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Named client setups. Built-in profiles are deterministic; Custom stores the current module and visual state. */
public final class Profiles {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fishlad-profiles.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final class Snapshot {
        Map<String, ModuleState> modules = new LinkedHashMap<>();
        int accent, opacity, sky, worldSky, trailStyle, trailColor;
        float hudScale;
        boolean shadow, smoothFont, trailEnabled;
    }

    private static final class ModuleState { boolean enabled, bg; int x, y, color; float scale; }

    private Profiles() {}

    public static void apply(String name) {
        if ("Custom".equalsIgnoreCase(name)) { loadCustom(); return; }
        for (Module m : Modules.all()) m.enabled = false;
        if ("Crystal PvP".equals(name)) {
            enable("cps", "keystrokes", "armor", "pvpitems", "target", "range",
                    "targetarmor", "cooldown", "hits", "coords", "fps", "ping", "speed",
                    "totemcount", "crystalcount", "obsidiancount", "anchorcount", "pearlcount",
                    "gapplecount", "xpcount", "armorpercent", "totemoffhand", "offhand");
            Visuals.preset(0);
            WorldEffects.worldSky = 1;
            WorldEffects.trailEnabled = true;
            WorldEffects.trailStyle = 2;
            Theme.accentIndex = 0;
        } else if ("Survival".equals(name)) {
            enable("fps", "coords", "ping", "direction", "biome", "clock", "day", "server", "health",
                    "hunger", "xp", "air", "gamemode", "chunk", "portal", "session", "helditem",
                    "speed", "movement", "itemcount", "helddur", "freeslots", "potions",
                    "pitch", "yaw", "velocity", "dimension", "worldtime", "foodlevel", "absorption");
            Visuals.preset(1);
            WorldEffects.trailEnabled = false;
            Theme.accentIndex = 3;
        } else if ("Performance".equals(name)) {
            enable("fps", "coords", "ping");
            Visuals.preset(0);
            WorldEffects.trailEnabled = false;
            Theme.accentIndex = 2;
        }
        Config.save();
    }

    private static void enable(String... ids) {
        for (String id : ids) for (Module m : Modules.all()) if (m.id.equalsIgnoreCase(id)) m.enabled = true;
    }

    private static Snapshot capture() {
        Snapshot s = new Snapshot();
        for (Module m : Modules.all()) {
            ModuleState state = new ModuleState();
            state.enabled = m.enabled;
            if (m instanceof HudModule h) {
                state.x = h.x; state.y = h.y; state.bg = h.bg; state.color = h.colorIdx; state.scale = h.scale;
            }
            s.modules.put(m.id, state);
        }
        s.accent = Theme.accentIndex; s.opacity = Theme.opacity; s.sky = Theme.skyIndex;
        s.worldSky = WorldEffects.worldSky; s.trailEnabled = WorldEffects.trailEnabled;
        s.trailStyle = WorldEffects.trailStyle; s.trailColor = WorldEffects.trailColor;
        s.hudScale = Theme.hudScale; s.shadow = Theme.shadow; s.smoothFont = Theme.smoothFont;
        return s;
    }

    public static void saveCustom() {
        try { Files.writeString(FILE, GSON.toJson(capture())); }
        catch (Exception e) { System.err.println("[Fishlad Client] Could not save profile: " + e); }
    }

    public static void loadCustom() {
        try {
            if (!Files.exists(FILE)) return;
            Snapshot s = GSON.fromJson(Files.readString(FILE), Snapshot.class);
            if (s == null) return;
            for (Module m : Modules.all()) {
                ModuleState state = s.modules == null ? null : s.modules.get(m.id);
                if (state == null) continue;
                m.enabled = state.enabled;
                if (m instanceof HudModule h) {
                    h.x = state.x; h.y = state.y; h.bg = state.bg; h.colorIdx = state.color;
                    h.scale = Math.max(0.5f, Math.min(2f, state.scale <= 0 ? 1f : state.scale));
                }
            }
            Theme.accentIndex = Math.max(0, Math.min(Theme.ACCENTS.length - 1, s.accent));
            Theme.opacity = Math.max(30, Math.min(255, s.opacity));
            Theme.skyIndex = Math.max(0, s.sky);
            WorldEffects.worldSky = Math.max(0, Math.min(9, s.worldSky));
            Theme.hudScale = Math.max(0.5f, Math.min(2f, s.hudScale));
            Theme.shadow = s.shadow; Theme.smoothFont = s.smoothFont;
            WorldEffects.trailEnabled = s.trailEnabled;
            WorldEffects.trailStyle = Math.max(0, Math.min(5, s.trailStyle));
            WorldEffects.trailColor = Math.max(0, Math.min(5, s.trailColor));
            Config.save();
        } catch (Exception e) { System.err.println("[Fishlad Client] Could not load profile: " + e); }
    }
}
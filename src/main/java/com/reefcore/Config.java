package com.reefcore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.reefcore.mods.HudModule;
import com.reefcore.mods.Module;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("reefcore.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static class Entry { public boolean enabled; public int x, y; public boolean bg = true; public int color = -1; public float scale = 1f; }
    public static class Root {
        public Map<String, Entry> modules = new LinkedHashMap<>();
        public int accent = 0;
        public int opacity = 150;
        public boolean shadow = true;
        public int sky = 8;
        public float hudScale = 1f;
        public boolean smoothFont = true;
        public boolean trailEnabled = false;
        public int trailStyle = 0;
        public int trailColor = 0;
        public int worldSky = 0;
        public float skyIntensity = 0.5f;
        public boolean skyParticles = true;
        public boolean skyDomeEnabled = true;
        public int skyQuality = 1;
        public boolean playerFxEnabled = false;
        public boolean playerFxSelf = true;
        public int playerFxStyle = 0;
        public int playerFxColor = 0;
    }

    private Config() {}

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Root r = GSON.fromJson(Files.readString(FILE), Root.class);
            if (r == null) return;
            Theme.accentIndex = r.accent;
            Theme.opacity = Math.max(30, Math.min(255, r.opacity));
            Theme.shadow = r.shadow;
            Theme.skyIndex = Math.max(0, r.sky);
            Theme.hudScale = Math.max(0.5f, Math.min(2f, r.hudScale));
            Theme.smoothFont = r.smoothFont;
            WorldEffects.trailEnabled = r.trailEnabled;
            WorldEffects.trailStyle = Math.max(0, Math.min(5, r.trailStyle));
            WorldEffects.trailColor = Math.max(0, Math.min(5, r.trailColor));
            WorldEffects.worldSky = Math.max(0, Math.min(9, r.worldSky));
            WorldEffects.skyIntensity = Math.max(0f, Math.min(1f, r.skyIntensity));
            WorldEffects.skyParticles = r.skyParticles;
            WorldEffects.skyDomeEnabled = r.skyDomeEnabled;
            WorldEffects.skyQuality = Math.max(0, Math.min(2, r.skyQuality));
            WorldEffects.playerFxEnabled = r.playerFxEnabled;
            WorldEffects.playerFxSelf = r.playerFxSelf;
            WorldEffects.playerFxStyle = Math.max(0, Math.min(3, r.playerFxStyle));
            WorldEffects.playerFxColor = Math.max(0, Math.min(5, r.playerFxColor));
            if (r.modules == null) return;
            for (Module m : Modules.all()) {
                Entry e = r.modules.get(m.id);
                if (e == null) continue;
                m.enabled = e.enabled;
                if (m instanceof HudModule h) { h.x = e.x; h.y = e.y; h.bg = e.bg; h.colorIdx = e.color; h.scale = Math.max(0.5f, Math.min(2f, e.scale <= 0 ? 1f : e.scale)); }
            }
        } catch (Exception ex) {
            System.err.println("[Fishlads] Could not load config: " + ex);
        }
    }

    public static void save() {
        try {
            Root r = new Root();
            r.accent = Theme.accentIndex; r.opacity = Theme.opacity; r.shadow = Theme.shadow; r.sky = Theme.skyIndex; r.hudScale = Theme.hudScale; r.smoothFont = Theme.smoothFont;
            r.trailEnabled = WorldEffects.trailEnabled; r.trailStyle = WorldEffects.trailStyle; r.trailColor = WorldEffects.trailColor; r.worldSky = WorldEffects.worldSky;
            r.skyIntensity = WorldEffects.skyIntensity; r.skyParticles = WorldEffects.skyParticles;
            r.skyDomeEnabled = WorldEffects.skyDomeEnabled; r.skyQuality = WorldEffects.skyQuality;
            r.playerFxEnabled = WorldEffects.playerFxEnabled; r.playerFxSelf = WorldEffects.playerFxSelf;
            r.playerFxStyle = WorldEffects.playerFxStyle; r.playerFxColor = WorldEffects.playerFxColor;
            for (Module m : Modules.all()) {
                Entry e = new Entry();
                e.enabled = m.enabled;
                if (m instanceof HudModule h) { e.x = h.x; e.y = h.y; e.bg = h.bg; e.color = h.colorIdx; e.scale = h.scale; }
                r.modules.put(m.id, e);
            }
            Files.writeString(FILE, GSON.toJson(r));
        } catch (Exception ex) {
            System.err.println("[Fishlads] Could not save config: " + ex);
        }
    }
}

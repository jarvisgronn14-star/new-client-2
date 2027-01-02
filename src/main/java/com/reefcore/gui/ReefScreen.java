package com.reefcore.gui;

import com.reefcore.Config;
import com.reefcore.Fonts;
import com.reefcore.Gfx;
import com.reefcore.Modules;
import com.reefcore.Profiles;
import com.reefcore.Section;
import com.reefcore.Theme;
import com.reefcore.Visuals;
import com.reefcore.WorldEffects;
import com.reefcore.mods.HudModule;
import com.reefcore.mods.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The Fishlads menu: section rail, module tiles, settings pages, per-module options and an Edit HUD mode. */
public class ReefScreen extends Screen {
    private static final int BASE_RAIL = 160;
    private static final Set<String> FAVORITES = new LinkedHashSet<>();
    private static final List<String> RECENT = new ArrayList<>();

    private static class Tile { int x, y, w, h; Module m; int ox, oy, ow, oh; }

    /** kinds: 0 toggle, 1 slider, 2 cycle, 3 button, 4 heading, 5 swatches, 7 choice, 8 preview */
    private static class Row {
        int x, y, w, h, kind;
        String label, btn;
        BooleanSupplier getB; Consumer<Boolean> setB;
        DoubleSupplier get01; DoubleConsumer set01;
        Supplier<String> text; Runnable click;
        IntSupplier sel; IntConsumer pick;
    }

    private Section current = Section.COMBAT;
    private boolean edit = false;
    private boolean searchFocused = false;
    private String moduleSearch = "";
    // 0 = all, 1 = favourites, 2 = enabled, 3 = recently used
    private int moduleFilter = 0;
    private int scroll = 0, maxScroll = 0;
    private HudModule dragging;
    private int dragDX, dragDY;
    private Row draggingRow;
    private boolean modalSliding = false;
    private boolean draggingScrollBar = false;
    private Module optionsFor;
    private int wx, wy, ww, wh;
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Float> animMap = new HashMap<>();
    private long lastNs = 0;

    public ReefScreen() {
        super(Text.literal("Fishlad Client"));
        Sky.refresh();
    }

    // ---------------- small helpers ----------------
    private float anim(String key, float target, float dt) {
        float v = animMap.getOrDefault(key, target);
        v += (target - v) * Math.min(1f, dt * 14f);
        animMap.put(key, v);
        return v;
    }
    private int tw(String s) { return Fonts.width(textRenderer, s); }
    private void txt(DrawContext c, String s, int x, int y, int color) { Fonts.draw(c, textRenderer, s, x, y, color, false); }
    private void txs(DrawContext c, String s, int x, int y, int color) { Fonts.draw(c, textRenderer, s, x, y, color, true); }
    private void ctr(DrawContext c, String s, int cx, int y, int color) { Fonts.centered(c, textRenderer, s, cx, y, color, true); }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void drawSwitch(DrawContext ctx, int x, int y, float t) {
        int accent = Theme.accent();
        int w = 26, h = 14;
        Gfx.rrectGrad(ctx, x, y, w, h, 7,
                Gfx.lerp(0xFF4B3A82, Gfx.lighten(accent, 0.2f), t), Gfx.lerp(0xFF2C1F58, Gfx.darken(accent, 0.25f), t));
        int kx = x + 2 + (int) ((w - 14) * t);
        Gfx.rrect(ctx, kx, y + 3, 10, 10, 5, 0x44000000);
        Gfx.rrectGrad(ctx, kx, y + 2, 10, 10, 5, 0xFFFFFFFF, 0xFFD8CEF5);
    }

    // ---------------- layout ----------------
    private void layout() {
        int margin = Math.min(12, Math.max(2, Math.min(width, height) / 30));
        ww = Math.max(1, Math.min(width - margin * 2, Math.min(1240, (int) (width * 0.94f))));
        wh = Math.max(1, Math.min(height - margin * 2, Math.min(760, (int) (height * 0.94f))));
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
    }
    private int railWidth() { return Math.min(BASE_RAIL, Math.max(92, ww / 3)); }
    private int cx() { return wx + railWidth() + 10; }
    private int cy() { return wy + 68; }
    private int cw() { return Math.max(1, ww - railWidth() - 20); }
    private int columns() { return cw() >= 520 ? 3 : (cw() >= 330 ? 2 : 1); }
    private int ch() { return wh - 68 - 8; }
    private int railStep() {
        // Fit every category inside the rail, including short laptop and windowed layouts.
        int available = Math.max(1, wh - 104);
        return Math.max(9, Math.min(38, available / Section.values().length));
    }
    private int railY(int i) { return wy + 76 + i * railStep(); }
    private int editX() { return wx + ww - 228; }
    private int editY() { return wy + 9; }

    // ---------------- module tiles ----------------
    private void buildTiles() {
        tiles.clear();
        int cols = columns(), gap = 8, th = 68, tw = (cw() - gap * (cols - 1)) / cols;
        for (Module m : Modules.bySection(current)) {
            if (!moduleSearch.isBlank()) {
                String q = moduleSearch.toLowerCase();
                if (!m.name.toLowerCase().contains(q) && !m.description.toLowerCase().contains(q)) continue;
            }
            if (moduleFilter == 1 && !FAVORITES.contains(m.id)) continue;
            if (moduleFilter == 2 && !m.enabled) continue;
            if (moduleFilter == 3 && !RECENT.contains(m.id)) continue;
            Tile t = new Tile(); t.m = m; tiles.add(t);
        }
        int nRows = (tiles.size() + cols - 1) / cols;
        int total = nRows * (th + gap) - gap;
        maxScroll = Math.max(0, total - ch());
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        for (int k = 0; k < tiles.size(); k++) {
            Tile t = tiles.get(k);
            t.x = cx() + (k % cols) * (tw + gap);
            t.y = cy() + (k / cols) * (th + gap) - scroll;
            t.w = tw; t.h = th;
            if (t.m instanceof HudModule) {
                t.ow = tw("EDIT"); t.oh = 10;
                t.ox = t.x + t.w - 44; t.oy = t.y + 50;
            } else { t.ow = 0; t.oh = 0; }
        }
    }

    // ---------------- settings-page rows ----------------
    private void header(String t) { Row r = new Row(); r.kind = 4; r.label = t; rows.add(r); }
    private void toggleRow(String label, BooleanSupplier g, Consumer<Boolean> st) { Row r = new Row(); r.kind = 0; r.label = label; r.getB = g; r.setB = st; rows.add(r); }
    private void sliderRow(String label, DoubleSupplier g, DoubleConsumer st, Supplier<String> txt) { Row r = new Row(); r.kind = 1; r.label = label; r.get01 = g; r.set01 = st; r.text = txt; rows.add(r); }
    private void cycleRow(String label, Supplier<String> txt, Runnable c) { Row r = new Row(); r.kind = 2; r.label = label; r.text = txt; r.click = c; rows.add(r); }
    private void buttonRow(String label, String btn, Runnable c) { Row r = new Row(); r.kind = 3; r.label = label; r.btn = btn; r.click = c; rows.add(r); }
    private void swatchRow(String label, IntSupplier sel, IntConsumer pick) { Row r = new Row(); r.kind = 5; r.label = label; r.sel = sel; r.pick = pick; rows.add(r); }
    private void choiceRow(String label, BooleanSupplier sel, Runnable pick) { Row r = new Row(); r.kind = 7; r.label = label; r.getB = sel; r.click = pick; rows.add(r); }
    private void previewRow() { Row r = new Row(); r.kind = 8; r.label = ""; rows.add(r); }

    private void buildRows() {
        rows.clear();
        var o = MinecraftClient.getInstance().options;
        switch (current) {
            case PROFILES -> {
                header("Quick setups - switch your whole client style");
                buttonRow("Crystal PvP - combat HUD and performance focus", "LOAD", () -> Profiles.apply("Crystal PvP"));
                buttonRow("Survival - useful information and balanced visuals", "LOAD", () -> Profiles.apply("Survival"));
                buttonRow("Performance - lightweight settings for higher FPS", "LOAD", () -> Profiles.apply("Performance"));
                buttonRow("Save current setup to Custom", "SAVE", () -> Profiles.saveCustom());
                buttonRow("Load your saved Custom setup", "LOAD", () -> Profiles.loadCustom());
                header("Profiles change client modules, HUD and visual settings.");
            }
            case VISUALS -> {
                header("Presets - set many options at once");
                buttonRow("Performance  (short distance, minimal particles)", "APPLY", () -> { Visuals.preset(0); Visuals.save(); });
                buttonRow("Balanced  (good looks, steady FPS)", "APPLY", () -> { Visuals.preset(1); Visuals.save(); });
                buttonRow("Cinematic  (far distance, full effects)", "APPLY", () -> { Visuals.preset(2); Visuals.save(); });
                header("Graphics quality");
                cycleRow("Particles", () -> Visuals.enumName(o.getParticles()), () -> { Visuals.cycle(o.getParticles()); Visuals.save(); });
                toggleRow("View bobbing", () -> o.getBobView().getValue(), v -> o.getBobView().setValue(v));
                toggleRow("Entity shadows", () -> o.getEntityShadows().getValue(), v -> o.getEntityShadows().setValue(v));
                header("Adjust");
                sliderRow("Field of view", () -> (o.getFov().getValue() - 30) / 80.0,
                        v -> o.getFov().setValue(30 + (int) Math.round(v * 80)), () -> String.valueOf(o.getFov().getValue()));
                sliderRow("Brightness", () -> o.getGamma().getValue(),
                        v -> o.getGamma().setValue(v), () -> (int) Math.round(o.getGamma().getValue() * 100) + "%");
                sliderRow("Render distance", () -> (o.getViewDistance().getValue() - 2) / 30.0,
                        v -> o.getViewDistance().setValue(2 + (int) Math.round(v * 30)), () -> o.getViewDistance().getValue() + " chunks");
                sliderRow("Max FPS", () -> (o.getMaxFps().getValue() - 10) / 250.0,
                        v -> o.getMaxFps().setValue(10 + (int) Math.round(v * 25) * 10),
                        () -> o.getMaxFps().getValue() >= 260 ? "Unlimited" : String.valueOf(o.getMaxFps().getValue()));
                sliderRow("Biome blend", () -> o.getBiomeBlendRadius().getValue() / 7.0,
                        v -> o.getBiomeBlendRadius().setValue((int) Math.round(v * 7)), () -> String.valueOf(o.getBiomeBlendRadius().getValue()));
                sliderRow("FOV effects", () -> o.getFovEffectScale().getValue(),
                        v -> o.getFovEffectScale().setValue(v), () -> (int) Math.round(o.getFovEffectScale().getValue() * 100) + "%");
                sliderRow("Distortion effects", () -> o.getDistortionEffectScale().getValue(),
                        v -> o.getDistortionEffectScale().setValue(v), () -> (int) Math.round(o.getDistortionEffectScale().getValue() * 100) + "%");
            }
            case TRAILS -> {
                header("Movement trail");
                toggleRow("Enable sprint trail", () -> WorldEffects.trailEnabled, v -> { WorldEffects.trailEnabled = v; Config.save(); });
                cycleRow("Trail style", () -> WorldEffects.trailNames()[WorldEffects.trailStyle],
                        () -> { WorldEffects.trailStyle = (WorldEffects.trailStyle + 1) % WorldEffects.trailNames().length; Config.save(); });
                cycleRow("Trail colour", () -> new String[] { "Particle default", "Purple", "Pink", "Blue", "Mint", "Orange" }[WorldEffects.trailColor],
                        () -> { WorldEffects.trailColor = (WorldEffects.trailColor + 1) % 6; Config.save(); });
                previewRow();
                header("Your trail appears behind you while sprinting. Only you see this cosmetic effect.");
            }
            case PLAYER_FX -> {
                header("Player cosmetics - client-side visual effects");
                toggleRow("Enable player effects", () -> WorldEffects.playerFxEnabled, v -> { WorldEffects.playerFxEnabled = v; Config.save(); });
                cycleRow("Effect style", () -> WorldEffects.playerFxNames()[WorldEffects.playerFxStyle], () -> { WorldEffects.playerFxStyle = (WorldEffects.playerFxStyle + 1) % WorldEffects.playerFxNames().length; Config.save(); });
                cycleRow("Effect colour", () -> WorldEffects.playerFxColors()[WorldEffects.playerFxColor], () -> { WorldEffects.playerFxColor = (WorldEffects.playerFxColor + 1) % WorldEffects.playerFxColors().length; Config.save(); });
                toggleRow("Show effects on yourself", () -> WorldEffects.playerFxSelf, v -> { WorldEffects.playerFxSelf = v; Config.save(); });
                previewRow();
                header("Glass Shimmer uses a translucent player render pass with a cool crystal tint, plus nearby particle highlights.");
            }
            case SKY -> {
                header("Live world atmosphere preview");
                toggleRow("Custom 3D sky dome", () -> WorldEffects.skyDomeEnabled, v -> { WorldEffects.skyDomeEnabled = v; Config.save(); });
                cycleRow("Starfield quality", () -> WorldEffects.skyQualityNames()[WorldEffects.skyQuality], () -> { WorldEffects.skyQuality = (WorldEffects.skyQuality + 1) % 3; Config.save(); });
                previewRow();
                header("World sky - affects the in-game sky, fog and horizon");
                toggleRow("Ambient sky particles", () -> WorldEffects.skyParticles, v -> { WorldEffects.skyParticles = v; Config.save(); });
                sliderRow("Atmosphere intensity", () -> WorldEffects.skyIntensity,
                        v -> { WorldEffects.skyIntensity = (float) v; Config.save(); }, () -> Math.round(WorldEffects.skyIntensity * 100) + "%");
                String[] worldSkies = WorldEffects.skyNames();
                for (int i = 0; i < worldSkies.length; i++) {
                    final int idx = i;
                    choiceRow(worldSkies[i], () -> WorldEffects.worldSky == idx, () -> { WorldEffects.worldSky = idx; Config.save(); });
                }
                header("Menu background - only changes this menu");
                List<String> names = Sky.names();
                for (int i = 0; i < names.size(); i++) {
                    final int idx = i;
                    choiceRow(names.get(i), () -> Theme.skyIndex == idx, () -> { Theme.skyIndex = idx; Config.save(); });
                }
                if (Sky.imageCount() == 0) header("Your own pictures: add sky1.png, sky2.png ... to the mod (see the guide).");
                else header("The last " + Sky.imageCount() + " in this list are your own pictures.");
            }
            case PACKS -> {
                header("Click a pack to turn it on or off. The game reloads each time.");
                List<ResourcePackProfile> packs = Visuals.packs();
                if (packs.isEmpty()) header("No extra packs found. Put .zip packs in your resourcepacks folder, then Rescan.");
                for (ResourcePackProfile p : packs) {
                    final String id = p.getId();
                    toggleRow(p.getDisplayName().getString(), () -> Visuals.packOn(id), v -> Visuals.setPack(id, v));
                }
                buttonRow("Look for newly added packs", "RESCAN", Visuals::rescan);
                header("Shader packs need the Iris mod, which is separate from this.");
            }
            default -> {   // STYLE
                header("Accent colour");
                swatchRow("Colour", () -> Theme.accentIndex, i -> { Theme.accentIndex = i; Config.save(); });
                header("HUD panels");
                sliderRow("HUD size (all panels)", () -> (Theme.hudScale - 0.5) / 1.5,
                        v -> Theme.hudScale = 0.5f + (float) v * 1.5f, () -> Math.round(Theme.hudScale * 100) + "%");
                sliderRow("Panel opacity", () -> (Theme.opacity - 30) / 225.0,
                        v -> Theme.opacity = 30 + (int) Math.round(v * 225), () -> (Theme.opacity * 100 / 255) + "%");
                toggleRow("Text shadow", () -> Theme.shadow, v -> { Theme.shadow = v; Config.save(); });
                toggleRow("Smooth font", () -> Theme.smoothFont, v -> { Theme.smoothFont = v; Config.save(); });
                header("Preview");
                previewRow();
            }
        }
        int y = cy() - scroll, start = y;
        for (Row r : rows) {
            r.x = cx(); r.w = cw();
            r.h = r.kind == 4 ? 17 : (r.kind == 5 ? 28 : (r.kind == 8 ? (current == Section.TRAILS ? 64 : (current == Section.SKY ? 76 : (current == Section.PLAYER_FX ? 64 : 30))) : 26));
            r.y = y;
            y += r.h + 3;
        }
        maxScroll = Math.max(0, (y - start - 3) - ch());
        scroll = Math.max(0, Math.min(maxScroll, scroll));
    }

    private static int sliderX(Row r) { return r.x + r.w - 100 - 64; }

    private void setRowSlider(Row r, double mx) {
        double v = Math.max(0, Math.min(1, (mx - sliderX(r)) / 100.0));
        r.set01.accept(v);
    }

    // ---------------- background ----------------
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (edit) { ctx.fill(0, 0, width, height, 0x55000A12); return; }
        Sky.draw(ctx, width, height, (System.currentTimeMillis() % 1000000L) / 1000f, Theme.skyIndex);
    }

    // ---------------- render ----------------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1e9f);
        lastNs = now;

        super.render(ctx, mx, my, delta);
        layout();
        if (edit) { renderEdit(ctx, mx, my); return; }

        int accent = Theme.accent();
        int hx = optionsFor != null ? -1000 : mx, hy = optionsFor != null ? -1000 : my;

        // window: soft shadow, faint coloured glow, glass gradient, bright top edge
        Gfx.shadow(ctx, wx, wy, ww, wh, 10, 0x44);
        Gfx.glow(ctx, wx, wy, ww, wh, 10, accent & 0xFFFFFF, 0x34);
        Gfx.rrectGrad(ctx, wx, wy, ww, wh, 10, 0xF0181728, 0xF00C0B16);
        ctx.fill(wx + 10, wy + 1, wx + ww - 10, wy + 2, 0x34FFFFFF);

        // rail
        Gfx.rrectGrad(ctx, wx, wy, railWidth(), wh, 10, 0xF01C1A30, 0xF0141224);
        ctx.fillGradient(wx + railWidth() - 10, wy, wx + railWidth(), wy + wh, 0xE4180C38, 0xEA0A0420);
        ctx.fill(wx + railWidth(), wy + 10, wx + railWidth() + 1, wy + wh - 10, 0x26FFFFFF);
        Fonts.drawBold(ctx, textRenderer, "FISHLAD", wx + 20, wy + 18, 0xFFFFFFFF, true);
        txt(ctx, "CLIENT  /  1.0", wx + 20, wy + 35, Gfx.lighten(accent, 0.2f));
        txt(ctx, "FEATURES", wx + 20, wy + 56, Theme.DIM);
        ctx.fill(wx + 20, wy + 68, wx + railWidth() - 20, wy + 69, 0x28FFFFFF);

        Section[] secs = Section.values();
        int step = railStep(), ih = step - 3, iw = railWidth() - 20;
        for (int i = 0; i < secs.length; i++) {
            Section s = secs[i];
            boolean sel = s == current;
            boolean hov = in(hx, hy, wx + 10, railY(i), iw, ih);
            float hv = anim("rail" + i, (sel || hov) ? 1f : 0f, dt);
            int iy = railY(i);
            if (hv > 0.02f) Gfx.rrectGrad(ctx, wx + 10, iy, iw, ih, 6, Gfx.argb((int) (sel ? 0x58 : 0x30 * hv), s.color), Gfx.argb((int) (sel ? 0x22 : 0x14 * hv), s.color));
            if (sel) Gfx.rrect(ctx, wx + 10, iy + 4, 3, ih - 8, 1, s.color);
            drawSectionGlyph(ctx, s, wx + 20, iy + (ih - 14) / 2, Gfx.lerp(0xFFAAA3BE, 0xFFFFFFFF, hv + (sel ? 0.35f : 0f)));
            Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, s.title, Math.max(24, railWidth() - 62)), wx + 46, iy + (ih - 10) / 2, sel ? 0xFFFFFFFF : Gfx.lerp(Theme.DIM, 0xFFEDE9F8, hv), false);
        }

        // header
        Fonts.drawBold(ctx, textRenderer, current.title, cx(), wy + 10, 0xFFFFFFFF, true);
        txt(ctx, current.subtitle, cx(), wy + 23, Theme.DIM);
        boolean hovEdit = in(hx, hy, editX(), editY(), 72, 18);
        float he = anim("edit", hovEdit ? 1f : 0f, dt);
        Gfx.glow(ctx, editX(), editY(), 72, 18, 6, accent & 0xFFFFFF, (int) (0x2A + 0x30 * he));
        Gfx.rrectGrad(ctx, editX(), editY(), 72, 18, 6, Gfx.lighten(accent, 0.22f + 0.18f * he), Gfx.darken(accent, 0.28f));
        ctx.fill(editX() + 6, editY() + 1, editX() + 66, editY() + 2, 0x44FFFFFF);
        ctr(ctx, "Edit HUD", editX() + 36, editY() + 5, 0xFFFFFFFF);
        if (current.hasModules()) {
            int sw = searchWidth(), sx = cx() + cw() - sw, sy = wy + 8;
            Gfx.rrectGrad(ctx, sx, sy, sw, 22, 6, searchFocused ? 0xFF302A4A : 0xCC211F32, 0xCC171625);
            txt(ctx, moduleSearch.isEmpty() ? Fonts.trim(textRenderer, "Search...", Math.max(1, sw - 16)) : Fonts.trim(textRenderer, moduleSearch, Math.max(1, sw - 16)),
                    sx + 8, sy + 7, moduleSearch.isEmpty() ? Theme.DIM : Theme.TEXT);
        }
        ctx.fill(cx(), wy + 36, cx() + cw(), wy + 37, 0x28FFFFFF);
        if (current.hasModules()) drawModuleFilters(ctx, mx, my);
        int enabledCount = (int) Modules.all().stream().filter(m -> m.enabled).count();
        String status = enabledCount + " ENABLED  /  " + Modules.all().size() + " MODULES";
        txt(ctx, status, wx + 18, wy + wh - 18, 0xFF8F89A7);
        if (ww >= 480) txt(ctx, "RIGHT SHIFT  •  OPEN MENU", wx + ww - 188, wy + wh - 18, 0xFF777487);

        if (current.hasModules()) { buildTiles(); renderTiles(ctx, hx, hy, dt); }
        else { buildRows(); renderRows(ctx, hx, hy, dt); }

        if (optionsFor != null) renderModal(ctx, mx, my);
    }

    private int[] filterWidths() { return cw() < 240 ? new int[] { 26, 28, 24, 28 } : new int[] { 42, 78, 62, 54 }; }
    private String[] filterLabels() { return cw() < 240 ? new String[] { "ALL", "FAV", "ON", "REC" } : new String[] { "ALL", "FAVOURITES", "ENABLED", "RECENT" }; }
    private int searchWidth() { return Math.max(1, Math.min(136, cw())); }

    private void drawModuleFilters(DrawContext ctx, int mx, int my) {
        String[] labels = filterLabels();
        int[] widths = filterWidths();
        int x = cx(), y = wy + 42;
        for (int i = 0; i < labels.length; i++) {
            boolean selected = moduleFilter == i;
            boolean hovered = in(mx, my, x, y, widths[i], 19);
            int bg = selected ? Gfx.argb(0xD0, Theme.accent()) : (hovered ? 0xCC37334A : 0x88302C40);
            Gfx.rrectGrad(ctx, x, y, widths[i], 19, 6, bg, selected ? Gfx.darken(Theme.accent(), 0.22f) : 0x88201D2C);
            if (selected) ctx.fill(x + 7, y + 2, x + widths[i] - 7, y + 3, 0x66FFFFFF);
            ctr(ctx, labels[i], x + widths[i] / 2, y + 6, selected ? 0xFFFFFFFF : 0xFFB5AFC8);
            x += widths[i] + 5;
        }
    }

    /** Compact pixel glyphs keep the navigation readable without generic coloured dots. */
    private void drawSectionGlyph(DrawContext ctx, Section section, int x, int y, int color) {
        String[] p = switch (section) {
            case COMBAT -> new String[] { "1000001", "0100010", "0010100", "0001000", "0010100", "0100010", "1000001" };
            case GEAR -> new String[] { "0001000", "0011100", "0111110", "1111111", "1111111", "0111110", "0010100" };
            case HUD -> new String[] { "1000001", "1000001", "1010001", "1010101", "1010101", "1110111", "1111111" };
            case UTILITY -> new String[] { "0001000", "0011000", "0110000", "1111111", "0001100", "0011000", "0010000" };
            case VISUALS -> new String[] { "0001000", "0111110", "1100011", "1010101", "1100011", "0111110", "0001000" };
            case TRAILS -> new String[] { "1000000", "0100010", "0010100", "0001000", "0010100", "0100010", "0000001" };
            case PLAYER_FX -> new String[] { "0011100", "0100010", "1001001", "1011101", "1001001", "0100010", "0011100" };
            case SKY -> new String[] { "0001000", "0101010", "0011100", "1111111", "0011100", "0101010", "0001000" };
            case PACKS -> new String[] { "0011100", "0100010", "1000001", "1010101", "1001001", "0100010", "0011100" };
            case STYLE -> new String[] { "0111110", "1100011", "1010101", "1011101", "1010101", "1100011", "0111110" };
            case PROFILES -> new String[] { "1111111", "1100000", "1000000", "1011110", "1011110", "1011110", "1111111" };
        };
        for (int row = 0; row < p.length; row++)
            for (int col = 0; col < p[row].length(); col++)
                if (p[row].charAt(col) == '1')
                    ctx.fill(x + col * 2, y + row * 2, x + col * 2 + 2, y + row * 2 + 2, color);
    }

    /** Draw a tiny pixel-art symbol chosen from the module's purpose. */
    private void drawModuleGlyph(DrawContext ctx, Module module, int x, int y, int color) {
        String n = module.name.toLowerCase();
        String[] p;
        if (n.contains("totem") || n.contains("health") || n.contains("absorption") || n.contains("life"))
            p = new String[] { "0011100", "0111110", "1111111", "1111111", "0111110", "0011100", "0001000" };
        else if (n.contains("crystal") || n.contains("pearl") || n.contains("ender"))
            p = new String[] { "0001000", "0011100", "0111110", "1111111", "0111110", "0011100", "0001000" };
        else if (n.contains("armor") || n.contains("shield") || n.contains("durability"))
            p = new String[] { "0001000", "0011100", "0111110", "1111111", "0111110", "0011100", "0001000" };
        else if (n.contains("anchor") || n.contains("obsidian") || n.contains("block") || n.contains("chunk"))
            p = new String[] { "0111110", "0100010", "0101010", "0101010", "0100010", "0111110", "0000000" };
        else if (n.contains("potion") || n.contains("effect"))
            p = new String[] { "0001000", "0011100", "0001000", "0011100", "0111110", "0111110", "0011100" };
        else if (n.contains("compass") || n.contains("direction") || n.contains("yaw") || n.contains("pitch"))
            p = new String[] { "0001000", "0011100", "0111110", "1101011", "0111110", "0011100", "0001000" };
        else if (n.contains("clock") || n.contains("time") || n.contains("session") || n.contains("day"))
            p = new String[] { "0011100", "0100010", "1001011", "1001011", "1000011", "0100010", "0011100" };
        else if (n.contains("speed") || n.contains("movement") || n.contains("sprint") || n.contains("velocity"))
            p = new String[] { "0000011", "0000110", "0001100", "0011110", "0111110", "1101100", "1001000" };
        else if (n.contains("target") || n.contains("reach") || n.contains("attack") || n.contains("hit") || n.contains("kill") || n.contains("crit") || n.contains("cps") || n.contains("hurt"))
            p = new String[] { "0011100", "0100010", "1001001", "1011101", "1001001", "0100010", "0011100" };
        else if (n.contains("fps") || n.contains("ping") || n.contains("memory") || n.contains("counter") || n.contains("count"))
            p = new String[] { "1000001", "1100011", "1010101", "1001001", "1010101", "1100011", "1000001" };
        else if (n.contains("food") || n.contains("hunger") || n.contains("apple"))
            p = new String[] { "0001000", "0011100", "0111110", "1111111", "1111111", "0111110", "0011100" };
        else if (n.contains("weather") || n.contains("biome") || n.contains("world") || n.contains("dimension"))
            p = new String[] { "0011100", "0100010", "1000001", "1011101", "1000001", "0100010", "0011100" };
        else if (n.contains("coordinate") || n.contains("position") || n.contains("portal"))
            p = new String[] { "1000001", "0100010", "0010100", "0001000", "0010100", "0100010", "1000001" };
        else if (n.contains("bow") || n.contains("arrow"))
            p = new String[] { "1000000", "0100000", "0010000", "0001000", "0010000", "0100000", "1000000" };
        else
            p = new String[] { "0011100", "0100010", "1000001", "1001001", "1000001", "0100010", "0011100" };

        for (int row = 0; row < p.length; row++) {
            for (int col = 0; col < p[row].length(); col++) {
                if (p[row].charAt(col) == '1') ctx.fill(x + col * 2, y + row * 2, x + col * 2 + 2, y + row * 2 + 2, color);
            }
        }
    }

    private void renderTiles(DrawContext ctx, int mx, int my, float dt) {
        int accent = Theme.accent();
        ctx.enableScissor(cx() - 4, cy(), cx() + cw() + 4, cy() + ch());
        for (Tile t : tiles) {
            if (t.y + t.h < cy() - 4 || t.y > cy() + ch() + 4) continue;
            boolean hov = in(mx, my, t.x, t.y, t.w, t.h) && my >= cy() && my < cy() + ch();
            float hv = anim("h" + t.m.id, hov ? 1f : 0f, dt);
            float on = anim("o" + t.m.id, t.m.enabled ? 1f : 0f, dt);

            Gfx.shadow(ctx, t.x, t.y, t.w, t.h, 7, 0x2C);
            if (on > 0.02f) Gfx.glow(ctx, t.x, t.y, t.w, t.h, 7, accent & 0xFFFFFF, (int) (0x34 * on));
            Gfx.rrectGrad(ctx, t.x, t.y, t.w, t.h, 7,
                    Gfx.lerp(0xE01B1A2B, 0xF027243C, hv), Gfx.lerp(0xE0141323, 0xF01D1A31, hv));
            ctx.fill(t.x + 7, t.y + 1, t.x + t.w - 7, t.y + 2, 0x28FFFFFF);
            if (on > 0.02f) Gfx.rrect(ctx, t.x + 1, t.y + 8, 2, t.h - 16, 1, Gfx.argb((int) (255 * on), accent));

            // icon badge
            int bx = t.x + 8, by = t.y + 22, bs = 24;
            int ic = current.color | 0xFF000000;
            if (on > 0.02f) Gfx.glow(ctx, bx, by, bs, bs, 8, current.color & 0xFFFFFF, (int) (0x46 * on));
            Gfx.rrectGrad(ctx, bx, by, bs, bs, 8,
                    Gfx.lerp(0x68503A8C, Gfx.lighten(ic, 0.35f), on), Gfx.lerp(0x68261552, Gfx.darken(ic, 0.15f), on));
            ctx.fill(bx + 6, by + 1, bx + bs - 6, by + 2, 0x38FFFFFF);
            drawModuleGlyph(ctx, t.m, bx + 4, by + 4, Gfx.lerp(0xFFE8E2FF, 0xFFFFFFFF, on));

            int textX = t.x + 40;
            int titleW = Math.max(30, t.w - 96);
            int descW = Math.max(40, t.w - 52);
            Fonts.drawBold(ctx, textRenderer, Fonts.trim(textRenderer, t.m.name, titleW), textX, t.y + 7, Theme.TEXT, false);
            txt(ctx, Fonts.trim(textRenderer, t.m.description, descW), textX, t.y + 24, Theme.DIM);
            txt(ctx, t.m.enabled ? "ENABLED" : "DISABLED", textX, t.y + 50, t.m.enabled ? Gfx.lighten(accent, 0.35f) : 0xFF89859A);
            int starX = t.x + t.w - 51, starY = t.y + 10;
            boolean favourite = FAVORITES.contains(t.m.id);
            int starColor = favourite ? 0xFFFFD778 : 0xFF817B94;
            for (int[] p : new int[][] { {2,0},{1,1},{2,1},{3,1},{0,2},{1,2},{2,2},{3,2},{4,2},{1,3},{2,3},{3,3},{2,4} })
                ctx.fill(starX + p[0], starY + p[1], starX + p[0] + 2, starY + p[1] + 2, starColor);
            drawSwitch(ctx, t.x + t.w - 31, t.y + 6, on);

            if (t.ow > 0) {
                boolean ho = in(mx, my, t.ox, t.oy - 1, t.ow, t.oh + 2);
                txt(ctx, "EDIT", t.ox, t.oy, ho ? 0xFFFFFFFF : Gfx.lighten(accent, 0.25f));
                if (ho) ctx.fill(t.ox, t.oy + 10, t.ox + t.ow, t.oy + 11, Gfx.argb(0xAA, 0xFFFFFF));
            }
        }
        ctx.disableScissor();
        scrollbar(ctx);
    }

    private void scrollbar(DrawContext ctx) {
        if (maxScroll <= 0) return;
        int trackX = cx() + cw() + 2;
        int barH = Math.max(24, ch() * ch() / (ch() + maxScroll));
        int barY = cy() + (int) ((ch() - barH) * (scroll / (float) maxScroll));
        Gfx.rrect(ctx, trackX, cy(), 6, ch(), 3, 0x33222222);
        Gfx.rrectGrad(ctx, trackX, barY, 6, barH, 3, Gfx.lighten(Theme.accent(), 0.28f), Theme.accent());
    }

    private void renderRows(DrawContext ctx, int mx, int my, float dt) {
        int accent = Theme.accent();
        ctx.enableScissor(cx() - 4, cy(), cx() + cw() + 4, cy() + ch());
        int ri = 0;
        for (Row r : rows) {
            ri++;
            if (r.y + r.h < cy() - 4 || r.y > cy() + ch() + 4) continue;
            if (r.kind == 4) {
                Fonts.drawBold(ctx, textRenderer, Fonts.trim(textRenderer, r.label, r.w), r.x, r.y + 4, Gfx.lighten(Theme.DIM, 0.12f), true);
                continue;
            }
            boolean hov = in(mx, my, r.x, r.y, r.w, r.h) && my >= cy() && my < cy() + ch() && r.kind != 8;
            float hv = anim("r" + current.ordinal() + "_" + ri, hov ? 1f : 0f, dt);
            Gfx.shadow(ctx, r.x, r.y, r.w, r.h, 6, 0x22);
            Gfx.rrectGrad(ctx, r.x, r.y, r.w, r.h, 6, Gfx.lerp(0xE01B1A2B, 0xF027243C, hv), Gfx.lerp(0xE0141323, 0xF01D1A31, hv));
            ctx.fill(r.x + 6, r.y + 1, r.x + r.w - 6, r.y + 2, 0x22FFFFFF);
            int labelW = r.kind == 1 ? r.w - 200 : r.w - 90;
            if (r.kind != 8) Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, r.label, labelW), r.x + 14, r.y + (r.h - 10) / 2, Theme.TEXT, false);
            int midY = r.y + r.h / 2;
            switch (r.kind) {
                case 0 -> {
                    float on = anim("s" + current.ordinal() + "_" + ri, r.getB.getAsBoolean() ? 1f : 0f, dt);
                    drawSwitch(ctx, r.x + r.w - 34, midY - 7, on);
                }
                case 1 -> {
                    int tx = sliderX(r);
                    double v = Math.max(0, Math.min(1, r.get01.getAsDouble()));
                    Gfx.rrectGrad(ctx, tx, midY - 3, 100, 6, 3, 0xFF170E34, 0xFF2C1F52);
                    int fw = Math.max(6, (int) (100 * v));
                    Gfx.rrectGrad(ctx, tx, midY - 3, fw, 6, 3, Gfx.lighten(accent, 0.25f), accent);
                    int kx = tx + (int) (90 * v);
                    Gfx.glow(ctx, kx, midY - 5, 10, 10, 5, accent & 0xFFFFFF, 0x40);
                    Gfx.rrect(ctx, kx, midY - 4, 10, 10, 5, 0x44000000);
                    Gfx.rrectGrad(ctx, kx, midY - 5, 10, 10, 5, 0xFFFFFFFF, 0xFFD8CEF5);
                    String t = r.text.get();
                    txt(ctx, t, r.x + r.w - 10 - tw(t), midY - 4, Theme.DIM);
                }
                case 2 -> {
                    String t = r.text.get() + "  >";
                    txt(ctx, t, r.x + r.w - 10 - tw(t), midY - 4, Gfx.lighten(accent, 0.25f));
                }
                case 3 -> {
                    int bw = tw(r.btn) + 18, bx = r.x + r.w - 8 - bw, by = midY - 9;
                    Gfx.rrectGrad(ctx, bx, by, bw, 18, 7, Gfx.argb((int) (0x80 + 0x40 * hv), accent), Gfx.argb(0x48, accent));
                    ctr(ctx, r.btn, bx + bw / 2, by + 5, 0xFFFFFFFF);
                }
                case 5 -> {
                    int sel = r.sel.getAsInt();
                    for (int i = 0; i < Theme.ACCENTS.length; i++) {
                        int sx = r.x + r.w - 8 - (Theme.ACCENTS.length - i) * 26 + 4;
                        if (i == sel) Gfx.rrect(ctx, sx - 2, midY - 10, 26, 20, 6, 0xFFFFFFFF);
                        Gfx.rrectGrad(ctx, sx, midY - 8, 22, 16, 5, Gfx.lighten(Theme.ACCENTS[i], 0.25f), Gfx.darken(Theme.ACCENTS[i], 0.15f));
                    }
                }
                case 7 -> {
                    float on = anim("c" + current.ordinal() + "_" + ri, r.getB.getAsBoolean() ? 1f : 0f, dt);
                    int px = r.x + r.w - 22, py = midY - 7;
                    Gfx.rrectGrad(ctx, px, py, 14, 14, 7, 0xFF4B3A82, 0xFF2C1F58);
                    if (on > 0.02f) {
                        Gfx.glow(ctx, px + 3, py + 3, 8, 8, 4, accent & 0xFFFFFF, (int) (0x50 * on));
                        Gfx.rrect(ctx, px + 3, py + 3, 8, 8, 4, Gfx.argb((int) (255 * on), accent));
                    }
                }
                case 8 -> {
                    if (current == Section.PLAYER_FX) {
                        int px = r.x + 14, py = r.y + 8;
                        Fonts.drawBold(ctx, textRenderer, "PLAYER FX PREVIEW", px, py, 0xFFF3EEFF, false);
                        txt(ctx, WorldEffects.playerFxNames()[WorldEffects.playerFxStyle] + "  /  " + (WorldEffects.playerFxEnabled ? "ACTIVE" : "PAUSED"), px, py + 15, Theme.DIM);
                        int bx = r.x + r.w - 105, by = r.y + 32, col = WorldEffects.playerFxTint();
                        Gfx.rrectGrad(ctx, bx + 36, by - 13, 22, 38, 9, 0xFFE9E9F2, 0xFF8E8CA5);
                        Gfx.rrect(ctx, bx + 39, by - 23, 16, 15, 7, 0xFFE9E9F2);
                        for (int k = 0; k < 12; k++) {
                            double a = k * Math.PI / 6 + System.currentTimeMillis() / 650.0;
                            int sx = bx + 47 + (int)(Math.cos(a) * (24 + (k % 3) * 3));
                            int sy = by + (int)(Math.sin(a) * (15 + (k % 2) * 3));
                            Gfx.rrect(ctx, sx, sy, 3 + k % 2, 3 + k % 2, 2, Gfx.argb(210, col));
                        }
                    } else if (current == Section.SKY) {
                        int px = r.x + 12, py = r.y + 9;
                        int sky = WorldEffects.skyTint();
                        int fog = WorldEffects.fogTint();
                        int horizon = WorldEffects.horizonTint();
                        if (sky == 0) sky = 0xFF33405F;
                        if (fog == 0) fog = 0xFF253047;
                        if (horizon == 0) horizon = 0xFF8296B8;
                        Gfx.rrectGrad(ctx, px, py, r.w - 24, r.h - 18, 7, sky, fog);
                        ctx.fill(px + 1, py + 24, px + r.w - 25, py + r.h - 19, Gfx.argb(0xAA, horizon));
                        long time = System.currentTimeMillis();
                        for (int i = 0; i < 22; i++) {
                            int sx = px + 12 + (i * 37 % Math.max(1, r.w - 50));
                            int sy = py + 5 + (i * 17 % 20);
                            int alpha = 120 + (int)(70 * (0.5 + 0.5 * Math.sin(time / 350.0 + i)));
                            ctx.fill(sx, sy, sx + 2, sy + 2, Gfx.argb(alpha, 0xFFFFFF));
                        }
                        Fonts.drawBold(ctx, textRenderer, WorldEffects.skyNames()[WorldEffects.worldSky], px + 10, py + 8, 0xFFFFFFFF, true);
                        txt(ctx, "LIVE WORLD PRESET PREVIEW  /  ATMOSPHERE + FOG", px + 10, py + 22, 0xFFE4E0F2);
                    } else if (current == Section.TRAILS) {
                        int px = r.x + 14, py = r.y + 8;
                        Fonts.drawBold(ctx, textRenderer, "LIVE PREVIEW", px, py, 0xFFF3EEFF, false);
                        txt(ctx, WorldEffects.trailNames()[WorldEffects.trailStyle] + "  /  " + (WorldEffects.trailEnabled ? "ACTIVE" : "PAUSED"), px, py + 15, Theme.DIM);
                        int baseX = r.x + r.w - 112, baseY = r.y + 33;
                        int rgb = WorldEffects.trailColor == 0 ? accent : WorldEffects.colors()[WorldEffects.trailColor - 1];
                        for (int k = 0; k < 7; k++) {
                            float pulse = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() / 220.0 - k * 0.65));
                            int size = 2 + (k % 3);
                            int xx = baseX + 8 + k * 11;
                            int yy = baseY + (int) (Math.sin(k * 1.3 + System.currentTimeMillis() / 400.0) * 6);
                            Gfx.rrect(ctx, xx, yy, size, size, 1, Gfx.argb((int) (210 * pulse), rgb));
                        }
                        Gfx.rrectGrad(ctx, baseX + 80, baseY - 8, 13, 22, 5, 0xFFE7DFFF, 0xFF8D7BC0);
                        Gfx.rrect(ctx, baseX + 82, baseY - 13, 9, 8, 3, 0xFFE7DFFF);
                    } else {
                        String l = "FPS", v = "240";
                        int pw = tw(l) + tw(v) + 20;
                        Gfx.panel(ctx, r.x + 12, r.y + 6, pw, 17, accent, true);
                        Fonts.draw(ctx, textRenderer, l, r.x + 20, r.y + 10, accent, Theme.shadow);
                        Fonts.draw(ctx, textRenderer, v, r.x + 26 + tw(l), r.y + 10, Theme.TEXT, Theme.shadow);
                    }
                }
                default -> {}
            }
        }
        ctx.disableScissor();
        scrollbar(ctx);
    }

    // ---------------- per-module options ----------------
    private int[] modalBox() {
        int h = (optionsFor instanceof HudModule) ? 172 : 84;
        return new int[] { (width - 240) / 2, (height - h) / 2, 240, h };
    }

    private void renderModal(DrawContext ctx, int mx, int my) {
        int accent = Theme.accent();
        int[] b = modalBox();
        int x0 = b[0], y0 = b[1];
        ctx.fill(0, 0, width, height, 0x99000000);
        Gfx.shadow(ctx, x0, y0, b[2], b[3], 9, 0x55);
        Gfx.glow(ctx, x0, y0, b[2], b[3], 9, accent & 0xFFFFFF, 0x40);
        Gfx.rrectGrad(ctx, x0, y0, b[2], b[3], 9, 0xF2281658, 0xF2120A2C);
        ctx.fill(x0 + 9, y0 + 1, x0 + b[2] - 9, y0 + 2, 0x34FFFFFF);
        Fonts.drawBold(ctx, textRenderer, optionsFor.name, x0 + 14, y0 + 10, 0xFFFFFFFF, true);
        txt(ctx, Fonts.trim(textRenderer, optionsFor.description, b[2] - 28), x0 + 14, y0 + 25, Theme.DIM);

        int by;
        if (optionsFor instanceof HudModule h) {
            // show background
            Gfx.rrectGrad(ctx, x0 + 12, y0 + 42, 216, 22, 6, 0x66342068, 0x5C22134A);
            txs(ctx, "Show background", x0 + 22, y0 + 49, Theme.TEXT);
            drawSwitch(ctx, x0 + 12 + 216 - 34, y0 + 46, h.bg ? 1f : 0f);
            // size
            Gfx.rrectGrad(ctx, x0 + 12, y0 + 70, 216, 22, 6, 0x66342068, 0x5C22134A);
            txs(ctx, "Size", x0 + 22, y0 + 77, Theme.TEXT);
            int tx = x0 + 76, my2 = y0 + 81;
            double v = (h.scale - 0.5) / 1.5;
            Gfx.rrectGrad(ctx, tx, my2 - 3, 100, 6, 3, 0xFF170E34, 0xFF2C1F52);
            Gfx.rrectGrad(ctx, tx, my2 - 3, Math.max(6, (int) (100 * v)), 6, 3, Gfx.lighten(accent, 0.25f), accent);
            int kx = tx + (int) (90 * v);
            Gfx.rrect(ctx, kx, my2 - 4, 10, 10, 5, 0x44000000);
            Gfx.rrectGrad(ctx, kx, my2 - 5, 10, 10, 5, 0xFFFFFFFF, 0xFFD8CEF5);
            String pct = Math.round(h.scale * 100) + "%";
            txt(ctx, pct, x0 + 12 + 216 - 8 - tw(pct), y0 + 77, Theme.DIM);
            // colour
            txt(ctx, "Colour", x0 + 14, y0 + 100, Theme.DIM);
            for (int i = 0; i < 6; i++) {
                int sx = x0 + 12 + i * 36;
                boolean sel = (h.colorIdx + 1) == i;
                if (sel) Gfx.rrect(ctx, sx - 2, y0 + 112, 34, 20, 6, 0xFFFFFFFF);
                if (i == 0) {
                    Gfx.rrectGrad(ctx, sx, y0 + 114, 30, 16, 5, 0xFF54428A, 0xFF30225E);
                    ctr(ctx, "Auto", sx + 15, y0 + 118, 0xFFFFFFFF);
                } else {
                    Gfx.rrectGrad(ctx, sx, y0 + 114, 30, 16, 5, Gfx.lighten(Theme.ACCENTS[i - 1], 0.25f), Gfx.darken(Theme.ACCENTS[i - 1], 0.15f));
                }
            }
            by = y0 + 142;
            boolean hr = in(mx, my, x0 + 12, by, 110, 20);
            Gfx.rrectGrad(ctx, x0 + 12, by, 110, 20, 7, hr ? 0xFF4B3A82 : 0xFF3A2B66, 0xFF24174A);
            ctr(ctx, "Reset position", x0 + 12 + 55, by + 6, 0xFFFFFFFF);
        } else {
            by = y0 + 54;
        }
        boolean hc = in(mx, my, x0 + b[2] - 82, by, 70, 20);
        Gfx.glow(ctx, x0 + b[2] - 82, by, 70, 20, 7, accent & 0xFFFFFF, 0x30);
        Gfx.rrectGrad(ctx, x0 + b[2] - 82, by, 70, 20, 7, Gfx.lighten(accent, hc ? 0.35f : 0.2f), Gfx.darken(accent, 0.25f));
        ctr(ctx, "Done", x0 + b[2] - 47, by + 6, 0xFFFFFFFF);
    }

    private void setModalSize(double mx) {
        int[] b = modalBox();
        double v = Math.max(0, Math.min(1, (mx - (b[0] + 76)) / 100.0));
        ((HudModule) optionsFor).scale = Math.round((0.5f + (float) v * 1.5f) * 20f) / 20f;   // steps of 5%
    }

    private void clickModal(double mx, double my) {
        int[] b = modalBox();
        int x0 = b[0], y0 = b[1];
        if (!in(mx, my, x0, y0, b[2], b[3])) { optionsFor = null; Config.save(); return; }
        int by;
        if (optionsFor instanceof HudModule h) {
            if (in(mx, my, x0 + 12, y0 + 42, 216, 22)) { h.bg = !h.bg; Config.save(); return; }
            if (in(mx, my, x0 + 70, y0 + 70, 112, 22)) { modalSliding = true; setModalSize(mx); return; }
            for (int i = 0; i < 6; i++) {
                if (in(mx, my, x0 + 12 + i * 36, y0 + 114, 30, 16)) { h.colorIdx = i - 1; Config.save(); return; }
            }
            by = y0 + 142;
            if (in(mx, my, x0 + 12, by, 110, 20)) { h.x = h.defX; h.y = h.defY; h.scale = 1f; Config.save(); return; }
        } else {
            by = y0 + 54;
        }
        if (in(mx, my, x0 + b[2] - 82, by, 70, 20)) { optionsFor = null; Config.save(); }
    }

    private void snapDraggedHud() {
        if (dragging == null) return;
        int sw = dragging.sw(), sh = dragging.sh();
        if (Math.abs(dragging.x) <= 7) dragging.x = 0;
        if (Math.abs(width - (dragging.x + sw)) <= 7) dragging.x = width - sw;
        if (Math.abs(width / 2 - (dragging.x + sw / 2)) <= 6) dragging.x = width / 2 - sw / 2;
        if (Math.abs(dragging.y) <= 7) dragging.y = 0;
        if (Math.abs(height - (dragging.y + sh)) <= 7) dragging.y = height - sh;
        if (Math.abs(height / 2 - (dragging.y + sh / 2)) <= 6) dragging.y = height / 2 - sh / 2;
    }

    // ---------------- edit HUD mode ----------------
    private void renderEdit(DrawContext ctx, int mx, int my) {
        ctr(ctx, "Drag a panel to move it  -  scroll over a panel to make it bigger or smaller", width / 2, 12, 0xFFFFFFFF);
        for (HudModule h : Modules.hud()) {
            if (!h.enabled) continue;
            int c = (h == dragging) ? 0xFFFFFFFF : Gfx.argb(0xCC, Theme.accent());
            int sw = h.sw(), sh = h.sh();
            ctx.fill(h.x - 1, h.y - 1, h.x + sw + 1, h.y, c);
            ctx.fill(h.x - 1, h.y + sh, h.x + sw + 1, h.y + sh + 1, c);
            ctx.fill(h.x - 1, h.y, h.x, h.y + sh, c);
            ctx.fill(h.x + sw, h.y, h.x + sw + 1, h.y + sh, c);
            String tag = h.name + "  " + Math.round(h.eff() * 100) + "%";
            int ty = h.y >= 12 ? h.y - 11 : h.y + sh + 2;
            Fonts.draw(ctx, textRenderer, tag, h.x, ty, 0xFFE9E0FF, true);
        }
        int bx = width / 2 - 48, by = height - 34;
        boolean hov = in(mx, my, bx, by, 96, 22);
        Gfx.glow(ctx, bx, by, 96, 22, 7, Theme.accent() & 0xFFFFFF, 0x30);
        Gfx.rrectGrad(ctx, bx, by, 96, 22, 7, Gfx.lighten(Theme.accent(), hov ? 0.35f : 0.2f), Gfx.darken(Theme.accent(), 0.25f));
        ctr(ctx, "Back to menu", width / 2, by + 7, 0xFFFFFFFF);
    }

    // ---------------- input ----------------
    @Override
    public boolean charTyped(CharInput input) {
        if (searchFocused && input.isValidChar() && moduleSearch.length() < 32) {
            moduleSearch += input.asString();
            scroll = 0;
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (searchFocused) {
            if (input.isEscape()) { searchFocused = false; moduleSearch = ""; scroll = 0; return true; }
            if (keyCode == 259 && !moduleSearch.isEmpty()) {
                moduleSearch = moduleSearch.substring(0, moduleSearch.length() - 1);
                scroll = 0;
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 1 && current.hasModules() && !edit && optionsFor == null) {
            layout(); buildTiles();
            for (Tile t : tiles) if (in(mx, my, t.x, t.y, t.w, t.h)) {
                if (!FAVORITES.add(t.m.id)) FAVORITES.remove(t.m.id);
                return true;
            }
            return true;
        }
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        layout();

        if (edit) {
            if (in(mx, my, width / 2 - 48, height - 34, 96, 22)) { edit = false; Config.save(); return true; }
            for (int i = Modules.hud().size() - 1; i >= 0; i--) {
                HudModule h = Modules.hud().get(i);
                if (h.enabled && h.contains(mx, my)) {
                    dragging = h; dragDX = (int) mx - h.x; dragDY = (int) my - h.y;
                    return true;
                }
            }
            return true;
        }

        if (optionsFor != null) { clickModal(mx, my); return true; }
        if (maxScroll > 0 && in(mx, my, cx() + cw() - 2, cy(), 12, ch())) {
            int barH = Math.max(24, ch() * ch() / (ch() + maxScroll));
            int top = cy() + (int) ((ch() - barH) * (scroll / (float) maxScroll));
            if (my < top) scroll = Math.max(0, scroll - ch());
            else if (my > top + barH) scroll = Math.min(maxScroll, scroll + ch());
            else draggingScrollBar = true;
            return true;
        }

        Section[] secs = Section.values();
        for (int i = 0; i < secs.length; i++) {
            if (in(mx, my, wx + 10, railY(i), railWidth() - 20, railStep() - 3)) { current = secs[i]; scroll = 0; searchFocused = false; return true; }
        }
        if (in(mx, my, editX(), editY(), 72, 18)) { edit = true; searchFocused = false; return true; }
        if (current.hasModules() && in(mx, my, cx(), wy + 42, 250, 20)) {
            int x = cx(); int[] widths = filterWidths();
            for (int i = 0; i < widths.length; i++) { if (in(mx, my, x, wy + 42, widths[i], 19)) { moduleFilter = i; scroll = 0; return true; } x += widths[i] + 5; }
        }
        int searchW = searchWidth(), searchX = cx() + cw() - searchW;
        if (current.hasModules() && in(mx, my, searchX, wy + 8, searchW, 22)) { searchFocused = true; return true; }
        searchFocused = false;

        if (my < cy() || my >= cy() + ch()) return true;

        if (current.hasModules()) {
            buildTiles();
            for (Tile t : tiles) {
                if (!in(mx, my, t.x, t.y, t.w, t.h)) continue;
                if (in(mx, my, t.x + t.w - 55, t.y + 5, 22, 24)) { if (!FAVORITES.add(t.m.id)) FAVORITES.remove(t.m.id); return true; }
                if (t.ow > 0 && in(mx, my, t.ox, t.oy - 1, t.ow, t.oh + 2)) { optionsFor = t.m; return true; }
                RECENT.remove(t.m.id); RECENT.add(0, t.m.id);
                while (RECENT.size() > 12) RECENT.remove(RECENT.size() - 1);
                t.m.enabled = !t.m.enabled;
                Config.save();
                return true;
            }
        } else {
            buildRows();
            clickRows(mx, my);
        }
        return true;
    }

    private void clickRows(double mx, double my) {
        for (Row r : rows) {
            if (r.kind == 4 || r.kind == 8 || !in(mx, my, r.x, r.y, r.w, r.h)) continue;
            switch (r.kind) {
                case 0 -> { r.setB.accept(!r.getB.getAsBoolean()); Visuals.save(); Config.save(); }
                case 1 -> {
                    int tx = sliderX(r);
                    if (mx >= tx - 6 && mx <= tx + 106) { draggingRow = r; setRowSlider(r, mx); }
                }
                case 5 -> {
                    int midY = r.y + r.h / 2;
                    for (int i = 0; i < Theme.ACCENTS.length; i++) {
                        int sx = r.x + r.w - 8 - (Theme.ACCENTS.length - i) * 26 + 4;
                        if (in(mx, my, sx, midY - 8, 22, 16)) { r.pick.accept(i); break; }
                    }
                }
                default -> { if (r.click != null) r.click.run(); }
            }
            return;
        }
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingScrollBar) {
            int barH = Math.max(24, ch() * ch() / (ch() + maxScroll));
            double p = Math.max(0, Math.min(1, (click.y() - cy() - barH / 2.0) / Math.max(1, ch() - barH)));
            scroll = (int) Math.round(maxScroll * p);
            return true;
        }
        if (edit && dragging != null) {
            dragging.x = Math.max(0, Math.min(width - dragging.sw(), (int) click.x() - dragDX));
            dragging.y = Math.max(0, Math.min(height - dragging.sh(), (int) click.y() - dragDY));
            return true;
        }
        if (modalSliding && optionsFor instanceof HudModule) { setModalSize(click.x()); return true; }
        if (draggingRow != null) { setRowSlider(draggingRow, click.x()); return true; }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (draggingScrollBar) { draggingScrollBar = false; return true; }
        if (dragging != null || draggingRow != null || modalSliding) {
            snapDraggedHud();
            if (draggingRow != null) Visuals.save();
            draggingRow = null; dragging = null; modalSliding = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (edit) {
            for (int i = Modules.hud().size() - 1; i >= 0; i--) {
                HudModule h = Modules.hud().get(i);
                if (h.enabled && h.contains(mouseX, mouseY)) {
                    float s = h.scale + (float) verticalAmount * 0.05f;
                    h.scale = Math.round(Math.max(0.5f, Math.min(2f, s)) * 20f) / 20f;
                    Config.save();
                    return true;
                }
            }
            return true;
        }
        if (optionsFor == null && mouseX >= cx() - 4 && mouseX <= cx() + cw() + 12 && mouseY >= cy() && mouseY <= cy() + ch()) {
            scroll = (int) Math.max(0, Math.min(maxScroll, scroll - verticalAmount * 24));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        if (optionsFor != null) { optionsFor = null; Config.save(); return; }
        if (edit) { edit = false; Config.save(); return; }
        Config.save();
        super.close();
    }

    @Override public boolean shouldPause() { return false; }
}

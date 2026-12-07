package com.reefcore.gui;

import com.reefcore.Config;
import com.reefcore.Gfx;
import com.reefcore.Modules;
import com.reefcore.Section;
import com.reefcore.Theme;
import com.reefcore.Visuals;
import com.reefcore.mods.HudModule;
import com.reefcore.mods.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The Apex menu: section rail, module tiles, settings pages, per-module options and an Edit HUD mode. */
public class ReefScreen extends Screen {
    private static final int RAIL = 112;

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
    private int scroll = 0, maxScroll = 0;
    private HudModule dragging;
    private int dragDX, dragDY;
    private Row draggingRow;
    private Module optionsFor;
    private int wx, wy, ww, wh;
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();

    public ReefScreen() {
        super(Text.literal("Apex Client"));
        Sky.refresh();
    }

    // ---------------- layout ----------------
    private void layout() {
        ww = Math.min(width - 16, 560);
        wh = Math.min(height - 16, 320);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
    }
    private int cx() { return wx + RAIL + 10; }
    private int cy() { return wy + 42; }
    private int cw() { return ww - RAIL - 20; }
    private int ch() { return wh - 42 - 8; }
    private int railStep() { return Math.max(14, Math.min(22, (wh - 48) / Section.values().length)); }
    private int railY(int i) { return wy + 42 + i * railStep(); }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------------- module tiles ----------------
    private void buildTiles() {
        tiles.clear();
        int gap = 8, th = 44, tw = (cw() - gap) / 2;
        for (Module m : Modules.bySection(current)) { Tile t = new Tile(); t.m = m; tiles.add(t); }
        int nRows = (tiles.size() + 1) / 2;
        int total = nRows * (th + gap) - gap;
        maxScroll = Math.max(0, total - ch());
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        for (int k = 0; k < tiles.size(); k++) {
            Tile t = tiles.get(k);
            t.x = cx() + (k % 2) * (tw + gap);
            t.y = cy() + (k / 2) * (th + gap) - scroll;
            t.w = tw; t.h = th;
            if (t.m instanceof HudModule) {
                t.ow = textRenderer.getWidth("Options"); t.oh = 10;
                t.ox = t.x + 42; t.oy = t.y + 30;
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
            case VISUALS -> {
                header("Presets - set many options at once");
                buttonRow("Performance  (fast graphics, short distance)", "APPLY", () -> { Visuals.preset(0); Visuals.save(); });
                buttonRow("Balanced  (good looks, steady FPS)", "APPLY", () -> { Visuals.preset(1); Visuals.save(); });
                buttonRow("Cinematic  (far distance, full effects)", "APPLY", () -> { Visuals.preset(2); Visuals.save(); });
                header("Quality");
                cycleRow("Graphics", () -> Visuals.enumName(o.getGraphicsMode()), () -> { Visuals.cycle(o.getGraphicsMode()); Visuals.save(); });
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
            case SKY -> {
                header("Pick the sky behind this menu");
                List<String> names = Sky.names();
                for (int i = 0; i < names.size(); i++) {
                    final int idx = i;
                    choiceRow(names.get(i), () -> Theme.skyIndex == idx, () -> { Theme.skyIndex = idx; Config.save(); });
                }
                if (Sky.imageCount() == 0) {
                    header("Your own pictures: add sky1.png, sky2.png ... to the mod (see the guide).");
                } else {
                    header("The last " + Sky.imageCount() + " in this list are your own pictures.");
                }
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
                sliderRow("Panel opacity", () -> (Theme.opacity - 30) / 225.0,
                        v -> Theme.opacity = 30 + (int) Math.round(v * 225), () -> (Theme.opacity * 100 / 255) + "%");
                toggleRow("Text shadow", () -> Theme.shadow, v -> { Theme.shadow = v; Config.save(); });
                header("Preview");
                previewRow();
            }
        }
        int y = cy() - scroll, start = y;
        for (Row r : rows) {
            r.x = cx(); r.w = cw();
            r.h = r.kind == 4 ? 16 : (r.kind == 5 ? 30 : (r.kind == 8 ? 28 : 24));
            r.y = y;
            y += r.h + 5;
        }
        maxScroll = Math.max(0, (y - start - 5) - ch());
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
        if (edit) { ctx.fill(0, 0, width, height, 0x66000A12); return; }
        Sky.draw(ctx, width, height, (System.currentTimeMillis() % 1000000L) / 1000f, Theme.skyIndex);
    }

    // ---------------- render ----------------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        layout();
        if (edit) { renderEdit(ctx, mx, my); return; }

        int accent = Theme.accent();
        int hx = optionsFor != null ? -1000 : mx, hy = optionsFor != null ? -1000 : my;

        Gfx.rrect(ctx, wx - 1, wy - 1, ww + 2, wh + 2, 9, (accent & 0xFFFFFF) | 0x40000000);
        Gfx.rrect(ctx, wx, wy, ww, wh, 8, 0x8C170B30);

        // rail
        Gfx.rrect(ctx, wx, wy, RAIL, wh, 8, 0xB00F0720);
        ctx.fill(wx + RAIL - 8, wy, wx + RAIL, wy + wh, 0xB00F0720);
        ctx.drawText(textRenderer, Text.literal("APEX").formatted(Formatting.BOLD), wx + 14, wy + 11, accent, false);
        ctx.drawText(textRenderer, "CLIENT", wx + 14, wy + 22, Theme.DIM, false);
        Section[] secs = Section.values();
        int step = railStep();
        for (int i = 0; i < secs.length; i++) {
            Section s = secs[i];
            boolean sel = s == current;
            boolean hov = in(hx, hy, wx + 8, railY(i), RAIL - 16, step - 2);
            if (sel) Gfx.rrect(ctx, wx + 8, railY(i), RAIL - 16, step - 2, 5, (s.color & 0xFFFFFF) | 0x38000000);
            else if (hov) Gfx.rrect(ctx, wx + 8, railY(i), RAIL - 16, step - 2, 5, 0x22FFFFFF);
            int isz = Math.min(10, step - 6);
            Gfx.rrect(ctx, wx + 13, railY(i) + (step - 2 - isz) / 2, isz, isz, 3, s.color);
            ctx.drawText(textRenderer, s.title, wx + 28, railY(i) + (step - 2 - 8) / 2 + 1, sel ? 0xFFFFFFFF : Theme.DIM, false);
        }

        // header
        ctx.drawText(textRenderer, Text.literal(current.title).formatted(Formatting.BOLD), cx(), wy + 10, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, current.subtitle, cx(), wy + 22, Theme.DIM, false);
        boolean hovEdit = in(hx, hy, wx + ww - 76, wy + 10, 66, 16);
        Gfx.rrect(ctx, wx + ww - 76, wy + 10, 66, 16, 5, hovEdit ? (accent | 0xFF000000) : ((accent & 0xFFFFFF) | 0x99000000));
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Edit HUD"), wx + ww - 43, wy + 14, 0xFFFFFFFF);
        ctx.fill(cx(), wy + 36, cx() + cw(), wy + 37, 0x22FFFFFF);

        if (current.hasModules()) { buildTiles(); renderTiles(ctx, hx, hy); }
        else { buildRows(); renderRows(ctx, hx, hy); }

        if (optionsFor != null) renderModal(ctx, mx, my);
    }

    private void renderTiles(DrawContext ctx, int mx, int my) {
        int accent = Theme.accent();
        ctx.enableScissor(cx() - 2, cy(), cx() + cw() + 2, cy() + ch());
        for (Tile t : tiles) {
            if (t.y + t.h < cy() || t.y > cy() + ch()) continue;
            boolean hov = in(mx, my, t.x, t.y, t.w, t.h) && my >= cy() && my < cy() + ch();
            boolean on = t.m.enabled;
            Gfx.rrect(ctx, t.x, t.y, t.w, t.h, 6, hov ? 0x90603AA8 : 0x70402480);
            if (on) ctx.fill(t.x, t.y + 7, t.x + 2, t.y + t.h - 7, accent);

            int ic = current.color & 0xFFFFFF;
            Gfx.rrect(ctx, t.x + 8, t.y + 8, 28, 28, 7, (on ? 0xFF000000 : 0x55000000) | ic);
            String ini = Gfx.initials(t.m.name);
            ctx.drawText(textRenderer, ini, t.x + 8 + (28 - textRenderer.getWidth(ini)) / 2, t.y + 18,
                    on ? 0xFF0B0D12 : 0xFFFFFFFF, false);

            ctx.drawText(textRenderer, textRenderer.trimToWidth(t.m.name, t.w - 84), t.x + 42, t.y + 8, Theme.TEXT, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(t.m.description, t.w - 50), t.x + 42, t.y + 19, Theme.DIM, false);

            int pw = 24, ph = 12, px = t.x + t.w - pw - 8, py = t.y + 6;
            Gfx.rrect(ctx, px, py, pw, ph, 6, on ? accent : 0xFF54428A);
            Gfx.rrect(ctx, on ? px + pw - ph + 1 : px + 1, py + 1, ph - 2, ph - 2, 5, 0xFFFFFFFF);

            if (t.ow > 0) {
                boolean ho = in(mx, my, t.ox, t.oy, t.ow, t.oh);
                ctx.drawText(textRenderer, "Options", t.ox, t.oy, ho ? 0xFFFFFFFF : accent, false);
            }
        }
        ctx.disableScissor();
        scrollbar(ctx);
    }

    private void scrollbar(DrawContext ctx) {
        if (maxScroll <= 0) return;
        int barH = Math.max(18, ch() * ch() / (ch() + maxScroll));
        int barY = cy() + (int) ((ch() - barH) * (scroll / (float) maxScroll));
        ctx.fill(cx() + cw() + 3, barY, cx() + cw() + 5, barY + barH, 0x88FFFFFF);
    }

    private void renderRows(DrawContext ctx, int mx, int my) {
        int accent = Theme.accent();
        ctx.enableScissor(cx() - 2, cy(), cx() + cw() + 2, cy() + ch());
        for (Row r : rows) {
            if (r.y + r.h < cy() || r.y > cy() + ch()) continue;
            if (r.kind == 4) {
                ctx.drawText(textRenderer, textRenderer.trimToWidth(r.label, r.w), r.x, r.y + 4, Theme.DIM, false);
                continue;
            }
            boolean hov = in(mx, my, r.x, r.y, r.w, r.h) && my >= cy() && my < cy() + ch();
            Gfx.rrect(ctx, r.x, r.y, r.w, r.h, 5, hov && r.kind != 8 ? 0x90603AA8 : 0x70402480);
            int labelW = r.kind == 1 ? r.w - 190 : r.w - 80;
            if (r.kind != 8) ctx.drawText(textRenderer, textRenderer.trimToWidth(r.label, labelW), r.x + 10, r.y + (r.h - 8) / 2, Theme.TEXT, false);
            int midY = r.y + r.h / 2;
            switch (r.kind) {
                case 0 -> {
                    boolean on = r.getB.getAsBoolean();
                    int pw = 24, ph = 12, px = r.x + r.w - pw - 8, py = midY - ph / 2;
                    Gfx.rrect(ctx, px, py, pw, ph, 6, on ? accent : 0xFF54428A);
                    Gfx.rrect(ctx, on ? px + pw - ph + 1 : px + 1, py + 1, ph - 2, ph - 2, 5, 0xFFFFFFFF);
                }
                case 1 -> {
                    int tx = sliderX(r);
                    double v = Math.max(0, Math.min(1, r.get01.getAsDouble()));
                    Gfx.rrect(ctx, tx, midY - 3, 100, 6, 3, 0xFF2C1F52);
                    Gfx.rrect(ctx, tx, midY - 3, Math.max(6, (int) (100 * v)), 6, 3, accent);
                    Gfx.rrect(ctx, tx + (int) (92 * v), midY - 6, 8, 12, 3, 0xFFFFFFFF);
                    String t = r.text.get();
                    ctx.drawText(textRenderer, t, r.x + r.w - 8 - textRenderer.getWidth(t), midY - 4, Theme.DIM, false);
                }
                case 2 -> {
                    String t = r.text.get() + "  >";
                    ctx.drawText(textRenderer, t, r.x + r.w - 8 - textRenderer.getWidth(t), midY - 4, accent, false);
                }
                case 3 -> ctx.drawText(textRenderer, r.btn, r.x + r.w - 8 - textRenderer.getWidth(r.btn), midY - 4, accent, false);
                case 5 -> {
                    int sel = r.sel.getAsInt();
                    for (int i = 0; i < Theme.ACCENTS.length; i++) {
                        int sx = r.x + r.w - 8 - (Theme.ACCENTS.length - i) * 26 + 4;
                        if (i == sel) Gfx.rrect(ctx, sx - 2, midY - 10, 26, 20, 5, 0xFFFFFFFF);
                        Gfx.rrect(ctx, sx, midY - 8, 22, 16, 4, Theme.ACCENTS[i]);
                    }
                }
                case 7 -> {
                    boolean on = r.getB.getAsBoolean();
                    int px = r.x + r.w - 20, py = midY - 6;
                    Gfx.rrect(ctx, px, py, 12, 12, 6, 0xFF54428A);
                    if (on) Gfx.rrect(ctx, px + 3, py + 3, 6, 6, 3, accent);
                }
                case 8 -> {
                    String l = "FPS", v = "240";
                    int pw = textRenderer.getWidth(l) + textRenderer.getWidth(v) + 18;
                    Gfx.panel(ctx, r.x + 10, r.y + 6, pw, 16, accent, true);
                    ctx.drawText(textRenderer, l, r.x + 16, r.y + 10, accent, Theme.shadow);
                    ctx.drawText(textRenderer, v, r.x + 22 + textRenderer.getWidth(l), r.y + 10, Theme.TEXT, Theme.shadow);
                }
                default -> {}
            }
        }
        ctx.disableScissor();
        scrollbar(ctx);
    }

    // ---------------- per-module options ----------------
    private int[] modalBox() {
        int h = (optionsFor instanceof HudModule) ? 138 : 78;
        return new int[] { (width - 230) / 2, (height - h) / 2, 230, h };
    }

    private void renderModal(DrawContext ctx, int mx, int my) {
        int accent = Theme.accent();
        int[] b = modalBox();
        int x0 = b[0], y0 = b[1];
        ctx.fill(0, 0, width, height, 0x99000000);
        Gfx.rrect(ctx, x0 - 1, y0 - 1, b[2] + 2, b[3] + 2, 8, (accent & 0xFFFFFF) | 0x66000000);
        Gfx.rrect(ctx, x0, y0, b[2], b[3], 7, 0xF01B0F36);
        ctx.drawText(textRenderer, Text.literal(optionsFor.name).formatted(Formatting.BOLD), x0 + 12, y0 + 10, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(optionsFor.description, b[2] - 24), x0 + 12, y0 + 24, Theme.DIM, false);

        int by;
        if (optionsFor instanceof HudModule h) {
            // show background
            Gfx.rrect(ctx, x0 + 12, y0 + 40, b[2] - 24, 22, 5, 0x70402480);
            ctx.drawText(textRenderer, "Show background", x0 + 22, y0 + 47, Theme.TEXT, false);
            int pw = 24, ph = 12, px = x0 + b[2] - 12 - pw - 8, py = y0 + 45;
            Gfx.rrect(ctx, px, py, pw, ph, 6, h.bg ? accent : 0xFF54428A);
            Gfx.rrect(ctx, h.bg ? px + pw - ph + 1 : px + 1, py + 1, ph - 2, ph - 2, 5, 0xFFFFFFFF);
            // colour
            ctx.drawText(textRenderer, "Colour", x0 + 12, y0 + 68, Theme.TEXT, false);
            for (int i = 0; i < 6; i++) {
                int sx = x0 + 12 + i * 36;
                boolean sel = (h.colorIdx + 1) == i;
                if (sel) Gfx.rrect(ctx, sx - 2, y0 + 78, 34, 20, 5, 0xFFFFFFFF);
                if (i == 0) {
                    Gfx.rrect(ctx, sx, y0 + 80, 30, 16, 4, 0xFF54428A);
                    ctx.drawText(textRenderer, "Auto", sx + (30 - textRenderer.getWidth("Auto")) / 2, y0 + 84, 0xFFFFFFFF, false);
                } else {
                    Gfx.rrect(ctx, sx, y0 + 80, 30, 16, 4, Theme.ACCENTS[i - 1]);
                }
            }
            by = y0 + 108;
            boolean hr = in(mx, my, x0 + 12, by, 100, 18);
            Gfx.rrect(ctx, x0 + 12, by, 100, 18, 5, hr ? 0xFF442A80 : 0xFF2D1858);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Reset position"), x0 + 62, by + 5, 0xFFFFFFFF);
        } else {
            by = y0 + 50;
        }
        boolean hc = in(mx, my, x0 + b[2] - 72, by, 60, 18);
        Gfx.rrect(ctx, x0 + b[2] - 72, by, 60, 18, 5, hc ? (accent | 0xFF000000) : ((accent & 0xFFFFFF) | 0xAA000000));
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Done"), x0 + b[2] - 42, by + 5, 0xFFFFFFFF);
    }

    private void clickModal(double mx, double my) {
        int[] b = modalBox();
        int x0 = b[0], y0 = b[1];
        if (!in(mx, my, x0, y0, b[2], b[3])) { optionsFor = null; Config.save(); return; }
        int by;
        if (optionsFor instanceof HudModule h) {
            if (in(mx, my, x0 + 12, y0 + 40, b[2] - 24, 22)) { h.bg = !h.bg; Config.save(); return; }
            for (int i = 0; i < 6; i++) {
                if (in(mx, my, x0 + 12 + i * 36, y0 + 80, 30, 16)) { h.colorIdx = i - 1; Config.save(); return; }
            }
            by = y0 + 108;
            if (in(mx, my, x0 + 12, by, 100, 18)) { h.x = h.defX; h.y = h.defY; Config.save(); return; }
        } else {
            by = y0 + 50;
        }
        if (in(mx, my, x0 + b[2] - 72, by, 60, 18)) { optionsFor = null; Config.save(); }
    }

    // ---------------- edit HUD mode ----------------
    private void renderEdit(DrawContext ctx, int mx, int my) {
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Drag your HUD panels where you want them"), width / 2, 12, 0xFFFFFFFF);
        for (HudModule h : Modules.hud()) {
            if (!h.enabled) continue;
            int c = (h == dragging) ? 0xFFFFFFFF : (Theme.accent() & 0xFFFFFF) | 0xCC000000;
            ctx.fill(h.x - 1, h.y - 1, h.x + h.w + 1, h.y, c);
            ctx.fill(h.x - 1, h.y + h.h, h.x + h.w + 1, h.y + h.h + 1, c);
            ctx.fill(h.x - 1, h.y, h.x, h.y + h.h, c);
            ctx.fill(h.x + h.w, h.y, h.x + h.w + 1, h.y + h.h, c);
            int ty = h.y >= 11 ? h.y - 10 : h.y + h.h + 2;
            ctx.drawText(textRenderer, h.name, h.x, ty, 0xFFCFEFF2, true);
        }
        int bx = width / 2 - 45, by = height - 32;
        boolean hov = in(mx, my, bx, by, 90, 22);
        Gfx.rrect(ctx, bx, by, 90, 22, 6, hov ? (Theme.accent() | 0xFF000000) : (Theme.accent() & 0xFFFFFF) | 0xAA000000);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Back to menu"), width / 2, by + 7, 0xFFFFFFFF);
    }

    // ---------------- input ----------------
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mx = click.x(), my = click.y();
        layout();

        if (edit) {
            if (in(mx, my, width / 2 - 45, height - 32, 90, 22)) { edit = false; Config.save(); return true; }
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

        Section[] secs = Section.values();
        for (int i = 0; i < secs.length; i++) {
            if (in(mx, my, wx + 8, railY(i), RAIL - 16, railStep() - 2)) { current = secs[i]; scroll = 0; return true; }
        }
        if (in(mx, my, wx + ww - 76, wy + 10, 66, 16)) { edit = true; return true; }

        if (my < cy() || my >= cy() + ch()) return true;

        if (current.hasModules()) {
            buildTiles();
            for (Tile t : tiles) {
                if (!in(mx, my, t.x, t.y, t.w, t.h)) continue;
                if (t.ow > 0 && in(mx, my, t.ox, t.oy - 1, t.ow, t.oh + 2)) { optionsFor = t.m; return true; }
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
        if (edit && dragging != null) {
            dragging.x = Math.max(0, Math.min(width - dragging.w, (int) click.x() - dragDX));
            dragging.y = Math.max(0, Math.min(height - dragging.h, (int) click.y() - dragDY));
            return true;
        }
        if (draggingRow != null) { setRowSlider(draggingRow, click.x()); return true; }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null || draggingRow != null) {
            if (draggingRow != null) Visuals.save();
            draggingRow = null; dragging = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!edit && optionsFor == null) {
            scroll = (int) Math.max(0, Math.min(maxScroll, scroll - verticalAmount * 16));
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

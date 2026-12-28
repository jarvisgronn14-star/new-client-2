package com.reefcore.gui;

import com.reefcore.Gfx;
import com.reefcore.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The menu backdrop. A handful of animated skies are built in. Any images named
 * sky1.png ... sky8.png inside assets/reefclient/textures/sky/ show up as extra choices.
 */
public final class Sky {
    private static final String[] BUILTIN = { "Clear Day", "Sunset", "Night", "Aurora", "Overcast", "Dawn", "Minimal Dark", "Galaxy", "Cosmic Drift", "Nebula Bloom", "Aurora Flow" };
    private static List<String> names = new ArrayList<>(List.of(BUILTIN));
    private static List<Integer> images = new ArrayList<>();
    private static final String[] IMAGE_NAMES = { "Nebula", "Spiral Galaxy", "Image 3", "Image 4", "Image 5", "Image 6", "Image 7", "Image 8" };

    private Sky() {}

    private static Identifier imageId(int n) { return Identifier.of("reefclient", "textures/sky/sky" + n + ".png"); }

    /** Re-checks which custom images exist. */
    public static List<String> refresh() {
        images = new ArrayList<>();
        names = new ArrayList<>(List.of(BUILTIN));
        try {
            var rm = MinecraftClient.getInstance().getResourceManager();
            for (int n = 1; n <= 8; n++) {
                if (rm.getResource(imageId(n)).isPresent()) { images.add(n); names.add(IMAGE_NAMES[n - 1]); }
            }
        } catch (Exception ignored) {}
        return names;
    }

    public static List<String> names() { return names; }
    public static int imageCount() { return images.size(); }

    // ---------------- drawing helpers ----------------
    private static void circle(DrawContext c, int cx, int cy, int r, int color) {
        Gfx.rrectFast(c, cx - r, cy - r, r * 2, r * 2, r, color);
    }

    private static void cloud(DrawContext c, int x, int y, float u, int col) {
        Gfx.rrectFast(c, x, y, (int) (60 * u), (int) (14 * u), (int) (7 * u), col);
        Gfx.rrectFast(c, x + (int) (12 * u), y - (int) (8 * u), (int) (30 * u), (int) (16 * u), (int) (8 * u), col);
        Gfx.rrectFast(c, x + (int) (32 * u), y - (int) (5 * u), (int) (26 * u), (int) (13 * u), (int) (6 * u), col);
    }

    private static void clouds(DrawContext c, int W, int H, float t, int col, int n, float topFrac) {
        float u = Math.max(1f, H / 270f);
        for (int k = 0; k < n; k++) {
            int x = (int) ((t * (4 + k * 2) + k * W * 0.37f) % (W + 200)) - 100;
            int y = (int) (H * (topFrac + 0.09f * k));
            cloud(c, x, y, u * (1f - 0.12f * (k % 3)), col);
        }
    }

    private static void stars(DrawContext c, int W, int H, float t, int count) {
        int s = Math.max(1, H / 200);
        for (int i = 0; i < count; i++) {
            int x = (int) ((i * 7919L) % Math.max(1, W));
            int y = (int) ((i * 104729L) % Math.max(1, (int) (H * 0.8f)));
            int a = (int) (110 + 100 * Math.sin(t * 1.5 + i));
            a = Math.max(20, Math.min(255, a));
            c.fill(x, y, x + s, y + s, (a << 24) | 0xFFFFFF);
        }
    }

    private static void hills(DrawContext c, int W, int H, int col1, int col2) {
        Gfx.rrectFast(c, -(int) (W * 0.1f), (int) (H * 0.84f), (int) (W * 0.7f), (int) (H * 0.4f), (int) (H * 0.2f), col1);
        Gfx.rrectFast(c, (int) (W * 0.4f), (int) (H * 0.88f), (int) (W * 0.8f), (int) (H * 0.4f), (int) (H * 0.2f), col2);
    }

    private static void glowBody(DrawContext c, int cx, int cy, int r, int rgb, int core) {
        circle(c, cx, cy, r * 4, 0x0C000000 | rgb);
        circle(c, cx, cy, r * 3, 0x14000000 | rgb);
        circle(c, cx, cy, r * 2, 0x24000000 | rgb);
        circle(c, cx, cy, r, core);
    }

    private static void shooting(DrawContext c, int W, int H, float t) {
        float p = (t % 7.5f) / 7.5f;
        if (p >= 0.10f) return;
        float f = p / 0.10f;
        int hx = (int) (W * (0.15f + 0.55f * f)), hy = (int) (H * (0.08f + 0.28f * f));
        for (int k = 0; k < 14; k++) {
            int a = (int) (230 * (1f - k / 14f) * (1f - f * 0.6f));
            c.fill(hx - k * 3, hy - k, hx - k * 3 + 3, hy - k + 2, (a << 24) | 0xE8DCFF);
        }
    }

    // ---------------- main entry ----------------
    public static void draw(DrawContext c, int W, int H, float t, int index) {
        int idx = Math.max(0, Math.min(index, BUILTIN.length + images.size() - 1));

        if (idx >= BUILTIN.length) {
            int n = images.get(idx - BUILTIN.length);
            // The picture is drawn 12% larger than the screen and slowly panned around, so it drifts gently.
            float zoom = 1.12f;
            int tw = (int) (W * zoom), th = (int) (H * zoom);
            float u = (float) (W * 0.06 * (1 + Math.sin(t * 0.05)));
            float v = (float) (H * 0.06 * (1 + Math.cos(t * 0.037)));
            c.drawTexture(RenderPipelines.GUI_TEXTURED, imageId(n), 0, 0, u, v, W, H, tw, th);
            c.fill(0, 0, W, H, 0x30000000);   // slight darkening so the menu stays readable
            if (n <= 2) { stars(c, W, H, t, 70); shooting(c, W, H, t); }   // sparkle on the space pictures
            return;
        }

        int r = Math.max(8, (int) (H * 0.07f));
        switch (idx) {
            case 0 -> {   // Clear Day
                c.fillGradient(0, 0, W, H, 0xFF1E88E5, 0xFFBFE9FF);
                glowBody(c, (int) (W * 0.74f), (int) (H * 0.26f), r, 0xFFF4C2, 0xFFFFF0A6);
                clouds(c, W, H, t, 0xDDFFFFFF, 4, 0.12f);
            }
            case 1 -> {   // Sunset
                int mid = (int) (H * 0.6f);
                c.fillGradient(0, 0, W, mid, 0xFF241B4F, 0xFFE0527A);
                c.fillGradient(0, mid, W, H, 0xFFE0527A, 0xFFFFB36B);
                glowBody(c, (int) (W * 0.5f), (int) (H * 0.64f), (int) (r * 1.3f), 0xFFB36B, 0xFFFFD27A);
                clouds(c, W, H, t, 0x66FFC0D0, 3, 0.18f);
                hills(c, W, H, 0xFF1A1330, 0xFF140F26);
            }
            case 2 -> {   // Night
                c.fillGradient(0, 0, W, H, 0xFF040814, 0xFF1B2A5A);
                stars(c, W, H, t, 110);
                circle(c, (int) (W * 0.8f), (int) (H * 0.22f), (int) (r * 0.9f), 0xFFEFF2FF);
                circle(c, (int) (W * 0.8f) - r / 3, (int) (H * 0.22f) - r / 4, r / 4, 0x22A0A8C8);
                circle(c, (int) (W * 0.8f) + r / 3, (int) (H * 0.22f) + r / 3, r / 5, 0x22A0A8C8);
            }
            case 3 -> {   // Aurora
                c.fillGradient(0, 0, W, H, 0xFF03060F, 0xFF10203F);
                stars(c, W, H, t, 80);
                for (int x = 0; x < W; x += 3) {
                    float f = x / (float) W;
                    int y0 = (int) (H * (0.16f + 0.10f * Math.sin(f * 5 + t * 0.4)));
                    int y1 = y0 + (int) (H * (0.30f + 0.08f * Math.sin(f * 3 - t * 0.3)));
                    int ym = (y0 + y1) / 2;
                    c.fillGradient(x, y0, x + 3, ym, 0x0034F5A0, 0x6034F5A0);
                    c.fillGradient(x, ym, x + 3, y1, 0x6034F5A0, 0x0034F5A0);
                    int z0 = (int) (H * (0.26f + 0.08f * Math.sin(f * 4 + t * 0.5 + 2)));
                    int z1 = z0 + (int) (H * 0.24f);
                    int zm = (z0 + z1) / 2;
                    c.fillGradient(x, z0, x + 3, zm, 0x007C5CFF, 0x507C5CFF);
                    c.fillGradient(x, zm, x + 3, z1, 0x507C5CFF, 0x007C5CFF);
                }
                hills(c, W, H, 0xFF050A14, 0xFF03060C);
            }
            case 4 -> {   // Overcast
                c.fillGradient(0, 0, W, H, 0xFF4A5560, 0xFFA8B3BD);
                clouds(c, W, H, t, 0xCC7C8791, 5, 0.06f);
                clouds(c, W, H, t * 1.3f + 40, 0x99C5CED6, 4, 0.2f);
            }
            case 5 -> {   // Dawn
                int mid = (int) (H * 0.62f);
                c.fillGradient(0, 0, W, mid, 0xFF3B4A8C, 0xFFE8A0BF);
                c.fillGradient(0, mid, W, H, 0xFFE8A0BF, 0xFFFFE0A8);
                glowBody(c, (int) (W * 0.3f), (int) (H * 0.68f), r, 0xFFD6A0, 0xFFFFEBB8);
                clouds(c, W, H, t, 0x66FFFFFF, 3, 0.16f);
                hills(c, W, H, 0xFF3A3560, 0xFF2B2750);
            }
            case 7, 8, 9, 10 -> {
                // Layered, animated nebulae with a drifting star field and a subtle spiral.
                int variant = idx;
                c.fillGradient(0, 0, W, H, variant == 9 ? 0xFF090817 : 0xFF030713,
                        variant == 8 ? 0xFF101D43 : (variant == 10 ? 0xFF071D2A : 0xFF170B31));
                int[] palette = variant == 10
                        ? new int[] { 0xFF2DE0B2, 0xFF4F83FF, 0xFF80D7FF, 0xFFB45CFF }
                        : variant == 9
                        ? new int[] { 0xFFFF6DB5, 0xFF965BFF, 0xFF4D78FF, 0xFFFFA66B }
                        : new int[] { 0xFF8A55FF, 0xFF4D74FF, 0xFFFF55C8, 0xFF37B9D8 };
                float drift = (float) Math.sin(t * 0.10) * 0.035f;
                for (int k = 0; k < 4; k++) {
                    int bx = (int) (W * (0.18f + k * 0.22f) + Math.sin(t * 0.08 + k * 1.4) * W * 0.035f);
                    int by = (int) (H * (0.22f + (k % 2) * 0.37f) + Math.cos(t * 0.07 + k) * H * 0.035f);
                    int rx = (int) (W * (0.16f + 0.035f * (k % 2)));
                    int ry = (int) (H * (0.12f + 0.025f * (k % 3)));
                    for (int layer = 9; layer >= 1; layer--) {
                        int alpha = 3 + (10 - layer) * 2;
                        int ww = (int) (rx * (0.28f + layer * 0.105f));
                        int hh = (int) (ry * (0.28f + layer * 0.105f));
                        int a = Math.min(34, alpha);
                        Gfx.rrectFast(c, bx - ww, by - hh, ww * 2, hh * 2, Math.min(ww, hh), (a << 24) | (palette[k] & 0xFFFFFF));
                    }
                }
                // Spiral dust arms: fine points, not large flat colour blobs.
                for (int arm = 0; arm < 3; arm++) {
                    for (int i = 0; i < 100; i++) {
                        float f = i / 100f;
                        double angle = f * 5.2 + arm * (Math.PI * 2 / 3) + t * 0.055;
                        float radius = 0.04f + f * 0.42f;
                        int x = (int) (W * (0.52f + Math.cos(angle) * radius));
                        int y = (int) (H * (0.48f + Math.sin(angle) * radius * 0.58f));
                        if (x >= 0 && x < W && y >= 0 && y < H) {
                            int alpha = (int) (18 + 90 * (1f - f));
                            int col = palette[(i / 12 + arm) % palette.length];
                            c.fill(x, y, x + (i % 5 == 0 ? 3 : 1), y + (i % 5 == 0 ? 2 : 1), (alpha << 24) | (col & 0xFFFFFF));
                        }
                    }
                }
                stars(c, W, H, t, variant == 8 ? 230 : 190);
                shooting(c, W, H, t + variant * 1.7f);
            }
            default -> {  // Minimal Dark (tinted by your accent colour)
                c.fillGradient(0, 0, W, H, 0xFF0B0D12, 0xFF1A1F2B);
                int rgb = Theme.accent() & 0xFFFFFF;
                circle(c, (int) (W * 0.2f), (int) (H * 0.3f), (int) (H * 0.5f), 0x0C000000 | rgb);
                circle(c, (int) (W * 0.2f), (int) (H * 0.3f), (int) (H * 0.35f), 0x0E000000 | rgb);
                circle(c, (int) (W * 0.2f), (int) (H * 0.3f), (int) (H * 0.2f), 0x10000000 | rgb);
            }
        }
    }
}

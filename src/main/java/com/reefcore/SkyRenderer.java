package com.reefcore;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/**
 * Lightweight world-space star dome. The geometry is camera-centred but its
 * directions are deterministic, so the stars stay fixed in the sky as players move.
 */
public final class SkyRenderer {
    private static final long SEED = 0xF15A_DC0DEL;
    private SkyRenderer() {}

    public static void render(WorldRenderContext context) {
        if (!WorldEffects.skyDomeEnabled || WorldEffects.worldSky == 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;
        Vec3d camera = mc.gameRenderer.getCamera().getPos();
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer lines = consumers.getBuffer(RenderLayers.linesTranslucent());

        int quality = Math.max(0, Math.min(2, WorldEffects.skyQuality));
        int stars = quality == 0 ? 72 : (quality == 1 ? 150 : 270);
        int dust = quality == 0 ? 22 : (quality == 1 ? 48 : 86);
        Random random = new Random(SEED + WorldEffects.worldSky * 991L);
        long clock = System.currentTimeMillis();
        float pulse = (float)(0.72 + 0.28 * Math.sin(clock / 1800.0));
        int theme = WorldEffects.skyTint();
        int tint = theme == 0 ? 0xFFB9C8FF : theme;
        int tintR = (tint >> 16) & 255, tintG = (tint >> 8) & 255, tintB = tint & 255;

        for (int i = 0; i < stars; i++) {
            double azimuth = random.nextDouble() * Math.PI * 2.0;
            double elevation = 0.04 + random.nextDouble() * 1.48;
            double horizontal = Math.cos(elevation);
            double dx = Math.cos(azimuth) * horizontal;
            double dy = Math.sin(elevation);
            double dz = Math.sin(azimuth) * horizontal;
            double radius = 178.0 + random.nextDouble() * 10.0;
            double x = dx * radius, y = dy * radius, z = dz * radius;
            double size = 0.13 + random.nextDouble() * 0.23;
            int alpha = (int)((125 + random.nextInt(131)) * pulse);
            int r = (int)(220 + (tintR - 220) * 0.22);
            int g = (int)(228 + (tintG - 228) * 0.22);
            int b = (int)(255 + (tintB - 255) * 0.22);
            if (random.nextInt(9) == 0) { r = tintR; g = tintG; b = tintB; }
            cross(lines, entry, x, y, z, size, r, g, b, alpha);
        }

        // Broad, low-alpha dust ribbons give each sky preset a visible nebula band.
        for (int i = 0; i < dust; i++) {
            double t = (i / (double)Math.max(1, dust - 1)) * 2.0 - 1.0;
            double azimuth = 0.55 + t * 1.35 + Math.sin(t * 5.0 + clock / 9000.0) * 0.10;
            double elevation = 0.30 + Math.sin(t * 3.1) * 0.17;
            double spread = (random.nextDouble() - 0.5) * 0.16;
            double el = elevation + spread;
            double dx = Math.cos(azimuth) * Math.cos(el);
            double dy = Math.sin(el);
            double dz = Math.sin(azimuth) * Math.cos(el);
            double radius = 174.0;
            double x = dx * radius, y = dy * radius, z = dz * radius;
            double size = 0.8 + random.nextDouble() * 1.25;
            int alpha = 34 + random.nextInt(46);
            int rr = Math.min(255, (int)(tintR * 0.78 + 50));
            int gg = Math.min(255, (int)(tintG * 0.78 + 40));
            int bb = Math.min(255, (int)(tintB * 0.82 + 45));
            cross(lines, entry, x, y, z, size, rr, gg, bb, alpha);
        }
    }

    private static void cross(VertexConsumer out, MatrixStack.Entry matrix,
                              double x, double y, double z, double size,
                              int red, int green, int blue, int alpha) {
        segment(out, matrix, x - size, y, z, x + size, y, z, red, green, blue, alpha);
        segment(out, matrix, x, y - size, z, x, y + size, z, red, green, blue, alpha);
    }

    private static void segment(VertexConsumer out, MatrixStack.Entry matrix,
                                double x1, double y1, double z1, double x2, double y2, double z2,
                                int red, int green, int blue, int alpha) {
        out.vertex(matrix, (float)x1, (float)y1, (float)z1).color(red, green, blue, alpha).normal(matrix, 0, 1, 0).next();
        out.vertex(matrix, (float)x2, (float)y2, (float)z2).color(red, green, blue, alpha).normal(matrix, 0, 1, 0).next();
    }
}

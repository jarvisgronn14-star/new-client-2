package com.reefcore;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;

/** Client-only cosmetic movement trails and world-sky colour selection. */
public final class WorldEffects {
    public static boolean trailEnabled = false;
    public static int trailStyle = 0;
    public static int trailColor = 0;
    public static int worldSky = 0;
    public static float skyIntensity = 0.5f;
    public static boolean skyParticles = true;
    public static boolean skyDomeEnabled = true;
    public static int skyQuality = 1;
    public static boolean playerFxEnabled = false;
    public static boolean playerFxSelf = true;
    public static int playerFxStyle = 0;
    public static int playerFxColor = 0;
    private static int tick;

    private WorldEffects() {}

    /** Keep cosmetic effects visible even when the player's particle setting is Minimal. */
    private static void spawnParticle(MinecraftClient mc, ParticleEffect effect,
                                      double x, double y, double z,
                                      double velocityX, double velocityY, double velocityZ) {
        if (mc.world != null) mc.world.addParticleClient(effect, false, true,
                x, y, z, velocityX, velocityY, velocityZ);
    }

    public static String[] trailNames() { return new String[] { "Smoke", "Portal", "Stars", "Flames", "Lightning", "Enchanted" }; }
    public static String[] skyNames() { return new String[] { "Vanilla", "Deep Space", "Nebula", "Ember Dusk", "Midnight", "Aurora", "Ocean Depths", "Crimson Void", "Solar Flare", "Arctic Dream" }; }
    public static String[] playerFxNames() { return new String[] { "Glass Shimmer", "Prismatic", "Starlight", "Soft Halo" }; }
    public static String[] playerFxColors() { return new String[] { "Ice", "Violet", "Rose", "Aqua", "Gold", "Theme" }; }
    public static int playerFxTint() { return switch (playerFxColor) { case 1 -> 0xFFB68CFF; case 2 -> 0xFFFF78B8; case 3 -> 0xFF62D9FF; case 4 -> 0xFFFFC36A; case 5 -> Theme.accent(); default -> 0xFFBDEEFF; }; }
    public static String[] skyQualityNames() { return new String[] { "Performance", "Balanced", "Ultra" }; }
    public static int[] colors() { return new int[] { 0xFFB68CFF, 0xFFFF55DD, 0xFF55AAFF, 0xFF55FFAA, 0xFFFFAA44 }; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        tick++;
        var p = mc.player;
        if (skyParticles && worldSky > 0 && tick % 3 == 0) {
            double sx = p.getX() + (Math.random() - 0.5) * 22.0;
            double sy = p.getY() + 10.0 + Math.random() * 12.0;
            double sz = p.getZ() + (Math.random() - 0.5) * 22.0;
            int tint = skyTint();
            int particleColor = tint == 0 ? 0xB68CFF : tint;
            mc.world.addParticleClient(new DustParticleEffect(particleColor & 0xFFFFFF, 0.7f), sx, sy, sz, 0, 0.002, 0);
            if (worldSky == 1 || worldSky == 2 || worldSky == 5 || worldSky == 7)
                mc.world.addParticleClient(ParticleTypes.END_ROD, sx, sy + 0.15, sz, 0, 0.006, 0);
        }
        if (playerFxEnabled && tick % 2 == 0) {
            int tint = playerFxTint();
            int rgb = tint & 0xFFFFFF;
            int seen = 0;
            for (var target : mc.world.getPlayers()) {
                if (target == p && !playerFxSelf) continue;
                if (target.squaredDistanceTo(p) > 24.0 * 24.0 || seen++ >= 12) continue;
                double x = target.getX(), y = target.getY(), z = target.getZ();
                double h = target.getHeight();
                double phase = tick * 0.18 + target.getId();
                if (playerFxStyle == 0) {
                    mc.world.addParticleClient(new DustParticleEffect(rgb, 0.8f), x + Math.sin(phase) * 0.34, y + h * 0.58, z + Math.cos(phase) * 0.34, 0, 0.018, 0);
                    mc.world.addParticleClient(ParticleTypes.END_ROD, x - Math.sin(phase) * 0.3, y + h * 0.28, z - Math.cos(phase) * 0.3, 0, 0.012, 0);
                } else if (playerFxStyle == 1) {
                    for (int k = 0; k < 3; k++) {
                        double a = phase + k * Math.PI * 2.0 / 3.0;
                        mc.world.addParticleClient(new DustParticleEffect(rgb, 0.72f), x + Math.cos(a) * 0.48, y + 0.16 + (k * 0.13), z + Math.sin(a) * 0.48, 0, 0.01, 0);
                    }
                } else if (playerFxStyle == 2) {
                    mc.world.addParticleClient(ParticleTypes.END_ROD, x + Math.sin(phase) * 0.38, y + h * (0.25 + 0.55 * Math.abs(Math.sin(phase * 0.7))), z + Math.cos(phase) * 0.38, 0, 0.018, 0);
                } else {
                    mc.world.addParticleClient(new DustParticleEffect(rgb, 1.05f), x + Math.cos(phase) * 0.55, y + h + 0.08, z + Math.sin(phase) * 0.55, 0, 0.004, 0);
                }
            }
        }
        if (!trailEnabled || !p.isSprinting()) return;
        Vec3d velocity = p.getVelocity();
        Vec3d horizontal = new Vec3d(velocity.x, 0.0, velocity.z);
        if (horizontal.lengthSquared() < 0.0025) return;
        Vec3d back = horizontal.normalize().multiply(-0.38);
        double x = p.getX() + back.x;
        double y = p.getY() + 0.10;
        double z = p.getZ() + back.z;
        double spread = 0.035;
        switch (trailStyle) {
            case 0 -> mc.world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0, 0.025, 0);
            case 1 -> mc.world.addParticleClient(ParticleTypes.PORTAL, x, y, z, 0, 0.035, 0);
            case 2 -> { mc.world.addParticleClient(ParticleTypes.END_ROD, x, y, z, 0, 0.035, 0); mc.world.addParticleClient(ParticleTypes.FIREWORK, x, y + 0.08, z, 0, 0.02, 0); }
            case 3 -> mc.world.addParticleClient(ParticleTypes.FLAME, x, y, z, 0, 0.015, 0);
            case 4 -> { mc.world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.035, 0); mc.world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, x + 0.08, y + 0.05, z - 0.08, 0, 0.025, 0); }
            default -> mc.world.addParticleClient(ParticleTypes.ENCHANT, x, y, z, 0, 0.08, 0);
        }
        if (trailColor > 0) {
            int color = colors()[trailColor - 1];
            mc.world.addParticleClient(new DustParticleEffect(color & 0xFFFFFF, 0.8f),
                    x, y + 0.04, z, 0, 0.015, 0);
        }
    }

    /** Coordinated fog colour for the selected world atmosphere. */
    public static int fogTint() {
        return switch (worldSky) {
            case 1 -> 0xFF17102F;
            case 2 -> 0xFF302044;
            case 3 -> 0xFF8B465A;
            case 4 -> 0xFF101A31;
            case 5 -> 0xFF1B554D;
            case 6 -> 0xFF174A6A;
            case 7 -> 0xFF401B36;
            case 8 -> 0xFF70401D;
            case 9 -> 0xFF244B68;
            default -> 0;
        };
    }

    /** Sunrise and sunset glow colour, coordinated with each sky preset. */
    public static int horizonTint() {
        return switch (worldSky) {
            case 1 -> 0xFF65458F;
            case 2 -> 0xFF9B5CB5;
            case 3 -> 0xFFFF9A72;
            case 4 -> 0xFF394A78;
            case 5 -> 0xFF48C6A4;
            case 6 -> 0xFF54B9D8;
            case 7 -> 0xFFB94B78;
            case 8 -> 0xFFFFC05C;
            case 9 -> 0xFF8DD9F2;
            default -> 0;
        };
    }

    public static int blendTint(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Animated tint applied to the actual in-game sky dome. Zero leaves vanilla unchanged. */
    public static int skyTint() {
        long clock = System.currentTimeMillis();
        float wave = (float) (0.5 + 0.5 * Math.sin(clock / 5200.0));
        return switch (worldSky) {
            case 1 -> blendTint(0xFF30205F, 0xFF493078, wave * 0.35f);
            case 2 -> blendTint(0xFF553078, 0xFF8B438F, wave * 0.48f);
            case 3 -> blendTint(0xFFB85F65, 0xFFDB795A, wave * 0.28f);
            case 4 -> 0xFF182443;
            case 5 -> blendTint(0xFF287A70, 0xFF36A98D, wave);
            case 6 -> blendTint(0xFF23658C, 0xFF3D91B4, wave * 0.45f);
            case 7 -> blendTint(0xFF652B50, 0xFF943B68, wave * 0.38f);
            case 8 -> blendTint(0xFFB95B25, 0xFFFFA83F, wave * 0.65f);
            case 9 -> blendTint(0xFF244B68, 0xFF4385A8, wave * 0.45f);
            default -> 0;
        };
    }
}

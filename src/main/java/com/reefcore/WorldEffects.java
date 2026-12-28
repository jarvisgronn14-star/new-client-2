package com.reefcore;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.DustParticleEffect;
import org.joml.Vector3f;
import net.minecraft.util.math.Vec3d;

/** Client-only cosmetic movement trails and world-sky colour selection. */
public final class WorldEffects {
    public static boolean trailEnabled = false;
    public static int trailStyle = 0;
    public static int trailColor = 0;
    public static int worldSky = 0;
    private static int tick;

    private WorldEffects() {}

    public static String[] trailNames() { return new String[] { "Smoke", "Portal", "Stars", "Flames", "Lightning", "Enchanted" }; }
    public static String[] skyNames() { return new String[] { "Vanilla", "Galaxy", "Sunset", "Midnight", "Aurora", "Ocean" }; }
    public static int[] colors() { return new int[] { 0xFFB68CFF, 0xFFFF55DD, 0xFF55AAFF, 0xFF55FFAA, 0xFFFFAA44 }; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || !trailEnabled || !mc.player.isSprinting()) return;
        if ((tick++ & 1) != 0) return;
        var p = mc.player;
        Vec3d back = p.getRotationVec(1.0f).multiply(-0.28);
        double x = p.getX() + back.x;
        double y = p.getY() + 0.12;
        double z = p.getZ() + back.z;
        double spread = 0.035;
        switch (trailStyle) {
            case 0 -> mc.world.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0, 0.025, 0);
            case 1 -> mc.world.addParticle(ParticleTypes.PORTAL, x, y, z, 0, 0.035, 0);
            case 2 -> mc.world.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.025, 0);
            case 3 -> mc.world.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0.015, 0);
            case 4 -> mc.world.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.025, 0);
            default -> mc.world.addParticle(ParticleTypes.ENCHANT, x, y, z, 0, 0.08, 0);
        }
        if (trailColor > 0) {
            int color = colors()[trailColor - 1];
            float red = ((color >> 16) & 255) / 255.0f;
            float green = ((color >> 8) & 255) / 255.0f;
            float blue = (color & 255) / 255.0f;
            mc.world.addParticle(new DustParticleEffect(new Vector3f(red, green, blue), 0.8f),
                    x, y + 0.04, z, 0, 0.015, 0);
        }
    }

    /** ARGB tint applied to the vanilla sky dome. Zero means leave vanilla unchanged. */
    public static int skyTint() {
        return switch (worldSky) {
            case 1 -> 0xFF583A91;
            case 2 -> 0xFFE47B79;
            case 3 -> 0xFF17264F;
            case 4 -> 0xFF287F77;
            case 5 -> 0xFF287EAA;
            default -> 0;
        };
    }
}

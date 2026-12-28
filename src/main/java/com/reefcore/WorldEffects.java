package com.reefcore;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.DustParticleEffect;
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
    public static String[] skyNames() { return new String[] { "Vanilla", "Deep Space", "Nebula", "Ember Dusk", "Midnight", "Aurora", "Ocean Depths", "Crimson Void" }; }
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
            case 0 -> mc.world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0, 0.025, 0);
            case 1 -> mc.world.addParticleClient(ParticleTypes.PORTAL, x, y, z, 0, 0.035, 0);
            case 2 -> mc.world.addParticleClient(ParticleTypes.END_ROD, x, y, z, 0, 0.025, 0);
            case 3 -> mc.world.addParticleClient(ParticleTypes.FLAME, x, y, z, 0, 0.015, 0);
            case 4 -> mc.world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.025, 0);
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
            default -> 0;
        };
    }

    /** ARGB tint applied to the vanilla sky dome. Zero means leave vanilla unchanged. */
    public static int skyTint() {
        return switch (worldSky) {
            case 1 -> 0xFF30205F;
            case 2 -> 0xFF553078;
            case 3 -> 0xFFB85F65;
            case 4 -> 0xFF182443;
            case 5 -> 0xFF287A70;
            case 6 -> 0xFF23658C;
            case 7 -> 0xFF652B50;
            default -> 0;
        };
    }
}

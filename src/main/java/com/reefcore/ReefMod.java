package com.reefcore;

import com.reefcore.gui.ReefScreen;
import com.reefcore.mods.Combat;
import com.reefcore.mods.HudModule;
import com.reefcore.mods.Module;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ReefMod implements ClientModInitializer {
    public static KeyBinding menuKey;
    public static KeyBinding zoomKey;

    @Override
    public void onInitializeClient() {
        Modules.init();
        Config.load();
        // Fabric recommends this stage for line-based world overlays such as the star dome.
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(SkyRenderer::render);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("reefclient", "core"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.reefcore.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.reefcore.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) mc.setScreen(new ReefScreen());
            WorldEffects.tick(mc);
            for (Module m : Modules.all()) {
                try { m.onTick(mc); } catch (Exception ignored) {}
            }
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("reefclient", "hud"),
                (ctx, tickCounter) -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
                    for (HudModule h : Modules.hud()) {
                        if (!h.enabled) continue;
                        // Draw the panel at the origin inside a scaled, moved coordinate space, then put it back.
                        int ox = h.x, oy = h.y;
                        var m = ctx.getMatrices();
                        m.pushMatrix();
                        m.translate((float) ox, (float) oy);
                        float sc = h.eff();
                        m.scale(sc, sc);
                        h.x = 0; h.y = 0;
                        try { h.render(ctx, mc); } catch (Exception ignored) {}
                        finally { h.x = ox; h.y = oy; m.popMatrix(); }
                    }
                });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                try { Combat.onAttack(player, entity, hit); } catch (Exception ignored) {}
            }
            return ActionResult.PASS;
        });

        Runtime.getRuntime().addShutdownHook(new Thread(Config::save));
    }
}

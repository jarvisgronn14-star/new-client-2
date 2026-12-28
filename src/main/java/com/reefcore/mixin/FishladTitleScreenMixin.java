package com.reefcore.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Selectable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the vanilla title actions with a clean Fishlad Client front page. */
@Mixin(TitleScreen.class)
public abstract class FishladTitleScreenMixin {
    @Invoker("clearChildren") protected abstract void fishlad$clearChildren();
    @Invoker("addDrawableChild") protected abstract <T extends Element & Drawable & Selectable> T fishlad$addDrawableChild(T child);
    @Inject(method = "init", at = @At("TAIL"))
    private void fishlad$init(CallbackInfo ci) {
        TitleScreen self = (TitleScreen)(Object)this;
        MinecraftClient client = MinecraftClient.getInstance();
        ((FishladTitleScreenMixin)(Object)self).fishlad$clearChildren();

        int panelWidth = Math.max(150, self.width / 2);
        int buttonWidth = Math.min(250, Math.max(150, self.width - panelWidth - 32));
        int x = panelWidth + Math.max(12, (self.width - panelWidth - buttonWidth) / 2);
        int buttonHeight = 26;
        int gap = 9;
        int startY = Math.max(48, self.height / 2 - 62);

        ((FishladTitleScreenMixin)(Object)self).fishlad$addDrawableChild(ButtonWidget.builder(Text.literal("SINGLEPLAYER"),
                b -> client.setScreen(new SelectWorldScreen(self)))
                .dimensions(x, startY, buttonWidth, buttonHeight).build());
        ((FishladTitleScreenMixin)(Object)self).fishlad$addDrawableChild(ButtonWidget.builder(Text.literal("MULTIPLAYER"),
                b -> client.setScreen(new MultiplayerScreen(self)))
                .dimensions(x, startY + buttonHeight + gap, buttonWidth, buttonHeight).build());
        ((FishladTitleScreenMixin)(Object)self).fishlad$addDrawableChild(ButtonWidget.builder(Text.literal("OPTIONS"),
                b -> client.setScreen(new OptionsScreen(self, client.options)))
                .dimensions(x, startY + (buttonHeight + gap) * 2, buttonWidth, buttonHeight).build());
        ((FishladTitleScreenMixin)(Object)self).fishlad$addDrawableChild(ButtonWidget.builder(Text.literal("QUIT GAME"),
                b -> client.scheduleStop())
                .dimensions(x, startY + (buttonHeight + gap) * 3, buttonWidth, buttonHeight).build());
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void fishlad$render(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        TitleScreen self = (TitleScreen)(Object)this;
        int panelWidth = Math.max(150, self.width / 2);
        // A restrained dark glass panel leaves the panorama visible on the right.
        context.fill(0, 0, panelWidth, self.height, 0xB90B0A16);
        context.fill(0, 0, 3, self.height, 0xFF9B75FF);
        context.fill(28, 34, 78, 36, 0xFF9B75FF);

        var client = MinecraftClient.getInstance();
        context.drawTextWithShadow(client.textRenderer, Text.literal("FISHLAD"), 28, 51, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("CLIENT"), 28, 68, 0xFFB99BFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("A cleaner way to play."), 28, 91, 0xFFB9B4C8);

        // Draw a custom client-style skin over the functional vanilla button hitboxes.
        int buttonWidth = Math.min(250, Math.max(150, self.width - panelWidth - 32));
        int buttonX = panelWidth + Math.max(12, (self.width - panelWidth - buttonWidth) / 2);
        int buttonHeight = 26;
        int gap = 9;
        int startY = Math.max(48, self.height / 2 - 62);
        String[] labels = {"SINGLEPLAYER", "MULTIPLAYER", "OPTIONS", "QUIT GAME"};
        for (int i = 0; i < labels.length; i++) {
            int by = startY + i * (buttonHeight + gap);
            boolean hovered = mouseX >= buttonX && mouseX < buttonX + buttonWidth
                    && mouseY >= by && mouseY < by + buttonHeight;
            int bg = hovered ? 0xE52C2440 : 0xD9161422;
            context.fill(buttonX, by, buttonX + buttonWidth, by + buttonHeight, bg);
            context.fill(buttonX, by, buttonX + 2, by + buttonHeight,
                    hovered ? 0xFFE0C7FF : 0xFF8E68D8);
            context.fill(buttonX + 2, by, buttonX + buttonWidth, by + 1, 0x557E6B9E);
            int labelWidth = client.textRenderer.getWidth(labels[i]);
            context.drawTextWithShadow(client.textRenderer, Text.literal(labels[i]),
                    buttonX + (buttonWidth - labelWidth) / 2, by + 9,
                    hovered ? 0xFFFFFFFF : 0xFFE1D9F0);
        }

        int footerY = self.height - 34;
        context.fill(28, footerY - 10, Math.min(panelWidth - 24, 210), footerY - 9, 0x665F5875);
        context.drawTextWithShadow(client.textRenderer, Text.literal("FISHLAD CLIENT  •  1.21.11"),
                28, footerY, 0xFF8F899F);
    }
}

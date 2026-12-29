package dev.minesla.rpg.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.minesla.rpg.client.fishing.FishingHud;
import dev.minesla.rpg.client.ClientConfig;
import dev.minesla.rpg.client.HeartRow;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Troca só o desenho dos corações: o jogo continua decidindo quando piscar, e a armadura sobe a partir de {@code leftHeight}. */
@Mixin(Gui.class)
abstract class GuiMixin implements FishingHud.MessageTime {
    @Shadow
    public int leftHeight;
    @Shadow
    private int tickCount;
    @Shadow
    private int overlayMessageTime;

    @Override
    public int minesla$messageTime() {
        return overlayMessageTime;
    }

    @Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
    private void minesla$singleRow(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int wave, float maxHealth, int health,
            int shown, int absorption, boolean blink, CallbackInfo callback) {
        if (!ClientConfig.SINGLE_HEART_ROW.get()) {
            return;
        }
        RenderSystem.enableBlend();
        HeartRow.render(graphics, player, x, y, maxHealth, health, shown, absorption, blink, tickCount);
        RenderSystem.disableBlend();
        // O jogo já reservou uma altura para cada fileira.
        leftHeight = graphics.guiHeight() - y + 10;
        callback.cancel();
    }
}

package dev.minesla.rpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.network.SpeedInputPayload;
import dev.minesla.rpg.stats.SpeedService;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Um toque liga ou desliga a velocidade da Destreza; segurar e girar a roda do mouse muda o limite. */
public final class SpeedKey {
    public static final KeyMapping KEY = new KeyMapping("key.minesla.speed", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.minesla");

    private static boolean pressed;
    private static boolean scrolled;

    private SpeedKey() {}

    static void tick() {
        while (KEY.consumeClick()) {
            pressed = true;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            pressed = false;
            scrolled = false;
        } else if (pressed && !KEY.isDown()) {
            // Só ao soltar dá para saber que não era um ajuste.
            if (!scrolled) {
                PacketDistributor.sendToServer(new SpeedInputPayload(0));
            }
            pressed = false;
            scrolled = false;
        }
    }

    static void onScroll(InputEvent.MouseScrollingEvent event) {
        int steps = (int) Math.signum(event.getScrollDeltaY());
        if (KEY.isDown() && steps != 0 && Minecraft.getInstance().player != null) {
            scrolled = true;
            PacketDistributor.sendToServer(new SpeedInputPayload(steps));
            event.setCanceled(true);
        }
    }

    /** O jogo abre o campo de visão conforme a velocidade. A 4x isso daria enjoo, então a parte da Destreza sai da conta. */
    static void onFov(ComputeFovModifierEvent event) {
        double extra = SpeedService.extra(event.getPlayer());
        float walking = event.getPlayer().getAbilities().getWalkingSpeed();
        if (extra == 1 || extra <= 0 || walking <= 0) {
            return;
        }
        double speed = event.getPlayer().getAttributeValue(Attributes.MOVEMENT_SPEED) / walking;
        double modifier = event.getFovModifier() * (speed / extra + 1) / (speed + 1);
        double scale = Minecraft.getInstance().options.fovEffectScale().get();
        event.setNewFovModifier((float) Mth.lerp(scale, 1, modifier));
    }
}

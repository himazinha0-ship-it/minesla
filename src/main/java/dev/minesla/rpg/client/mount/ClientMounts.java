package dev.minesla.rpg.client.mount;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.network.MountActionPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Teclas, painel e desenho das montarias. */
public final class ClientMounts {
    public static final KeyMapping KEY = new KeyMapping("key.minesla.mount", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H,
            "key.categories.minesla");
    public static final KeyMapping ATTACK_KEY = new KeyMapping("key.minesla.mount_skill", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z,
            "key.categories.minesla");
    /** Segurar por este tempo abre o estábulo. */
    private static final int HOLD_TICKS = 8;

    private static final int WIDTH = 118;
    private static final int BOX = 18;
    private static final int HEALTH = 0xFFE05A5A;
    private static final int BREATH = 0xFF7CD8F0;

    private static int held = -1;

    private ClientMounts() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(KEY);
            event.register(ATTACK_KEY);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> ModEntities.MOUNTS.forEach((kind, type) ->
                event.registerEntityRenderer(type.get(), context -> new MountRenderer(context, kind))));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.HOTBAR, Minesla.id("mount"), ClientMounts::draw));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            held = -1;
            return;
        }
        if (player.getVehicle() instanceof Mount mount) {
            mount.jumpHeld = player.input.jumping;
        }
        while (ATTACK_KEY.consumeClick()) {
            if (player.getVehicle() instanceof Mount mount && mount.cooldown() == 0) {
                PacketDistributor.sendToServer(new MountActionPayload(MountActionPayload.Action.ATTACK));
            }
        }
        while (KEY.consumeClick()) {
            held = Math.max(held, 0);
        }
        if (minecraft.screen != null) {
            held = -1;
        } else if (held >= 0 && !KEY.isDown()) {
            held = -1;
            PacketDistributor.sendToServer(new MountActionPayload(MountActionPayload.Action.TOGGLE));
        } else if (held >= 0 && ++held > HOLD_TICKS) {
            held = -1;
            minecraft.setScreen(new StableScreen());
        }
    }

    /** No canto de baixo, à esquerda: nome, nível, vida, fôlego e o golpe. */
    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !(player.getVehicle() instanceof Mount mount) || !mount.isOwner(player)) {
            return;
        }
        var font = minecraft.font;
        int x = 4;
        int y = graphics.guiHeight() - 34;
        graphics.fill(x, y, x + WIDTH, y + 31, Ui.PANEL);
        graphics.renderOutline(x, y, WIDTH, 31, Ui.GOLD_DARK);
        String level = String.valueOf(mount.steedLevel());
        int right = x + WIDTH - BOX - 7;
        graphics.drawString(font, level, right - font.width(level), y + 4, Ui.GOLD);
        StableScreen.fit(graphics, mount.getName(), x + 5, y + 4, right - x - 10 - font.width(level), Ui.TEXT);
        boolean breathes = mount.kind().hasBreath();
        Ui.bar(graphics, x + 5, y + 15, right - x - 5, breathes ? 6 : 9, mount.getHealth() / mount.getMaxHealth(), HEALTH);
        if (breathes) {
            Ui.bar(graphics, x + 5, y + 22, right - x - 5, 5, mount.breath(), BREATH);
        }
        int cooldown = mount.cooldown();
        int box = x + WIDTH - BOX - 4;
        int top = y + 7;
        graphics.fill(box, top, box + BOX, top + BOX, Ui.PANEL_DEEP);
        int covered = Mth.ceil((BOX - 2F) * cooldown / mount.cooldownTicks());
        graphics.fill(box + 1, top + 1, box + BOX - 1, top + BOX - 1, 0xFF000000 | mount.kind().color);
        graphics.fill(box + 1, top + BOX - 1 - Math.min(BOX - 2, covered), box + BOX - 1, top + BOX - 1, 0xC0000000);
        graphics.renderOutline(box, top, BOX, BOX, cooldown == 0 ? Ui.GOLD : Ui.PANEL_LIGHT);
        String label = cooldown > 0 ? String.valueOf(Mth.positiveCeilDiv(cooldown, 20)) : ATTACK_KEY.getTranslatedKeyMessage().getString();
        graphics.drawCenteredString(font, label, box + BOX / 2, top + 5, cooldown == 0 ? Ui.TEXT : Ui.TEXT_DIM);
    }
}

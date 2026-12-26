package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/** Os títulos em uso, um por linha, acima do nome dos outros jogadores. */
final class TitleTag {
    private static final int REACH = 32;

    private TitleTag() {}

    static void draw(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || player.isDiscrete() || player.isInvisible() || Cinema.isActive()
                || player == Minecraft.getInstance().getCameraEntity() || player.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > REACH * REACH) {
            return;
        }
        String title = player.getData(ModAttachments.SHOWN_TITLE);
        Vec3 at = player.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getViewYRot(event.getPartialTick()));
        if (title.isEmpty() || at == null) {
            return;
        }
        String[] worn = title.split(",");
        Font font = Minecraft.getInstance().font;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x, at.y + 0.76, at.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.02F, -0.02F, 0.02F);
        for (int i = 0; i < worn.length; i++) {
            Component text = Component.translatable("title.minesla." + worn[i]);
            font.drawInBatch(text, -font.width(text) / 2F, -10 * (worn.length - 1 - i), Ui.GOLD, false, pose.last().pose(), event.getMultiBufferSource(),
                    Font.DisplayMode.NORMAL, 0x40000000, event.getPackedLight());
        }
        pose.popPose();
    }
}

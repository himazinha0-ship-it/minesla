package dev.minesla.rpg.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.entity.SpellProjectile;
import dev.minesla.rpg.magic.School;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

public final class SpellProjectileRenderer extends EntityRenderer<SpellProjectile> {
    public SpellProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpellProjectile entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        School school = entity.spell().school();
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() / 2, 0);
        // O eixo Y do desenho passa a apontar para a direção do voo.
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(90 - Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        pose.mulPose(Axis.YP.rotationDegrees(age * 24));
        float pulse = 1 + 0.12F * Mth.sin(age * 1.3F);
        switch (entity.spell()) {
            case FIREBALL -> {
                Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                glow.sphere(0.2F * pulse, school.light(), 0.95F);
                glow.sphere(0.34F * pulse, school.color(), 0.5F);
                glow.tube(-1.5F, 0, -0.1F, 0.32F, 8, 0, 0xFF2A00, 0, school.color(), 0.55F);
            }
            case IGNEOUS_LANCE -> {
                Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                glow.crystal(-1.3F, 0.3F, 1.1F, 0.16F, school.color(), 0xFFFFE0, 1);
                glow.tube(-2.6F, 0, 0.2F, 0.34F, 8, 0, 0xFF2A00, 0, school.color(), 0.35F);
            }
            case VOID_ORB -> {
                new Glow(buffers.getBuffer(RenderType.debugQuads()), pose).sphere(0.3F * pulse, 0x08000F, 1);
                Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                glow.sphere(0.42F * pulse, school.color(), 0.35F);
                glow.ring(0, 0.4F, 0.75F * pulse, school.color(), 0.8F, 0);
            }
            default -> new Glow(buffers.getBuffer(RenderType.lightning()), pose)
                    .crystal(-0.35F, 0.05F, 0.5F, 0.11F, school.color(), school.light(), 0.95F);
        }
        pose.popPose();
    }

    @Override
    protected int getBlockLightLevel(SpellProjectile entity, BlockPos pos) {
        return LightTexture.block(LightTexture.FULL_BLOCK);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellProjectile entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.client.magic.Glow;
import dev.minesla.rpg.kingdom.festival.Token;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** As peças dos jogos da festa, feitas de blocos pequenos e de luz. */
public final class TokenRenderer extends EntityRenderer<Token> {
    private static final Map<Integer, Block> STARS = Map.of(0xFF6A7A, Blocks.RED_CONCRETE, 0xFFD84A, Blocks.YELLOW_CONCRETE, 0x6AE8A0, Blocks.LIME_CONCRETE,
            0x6AB8FF, Blocks.LIGHT_BLUE_CONCRETE, 0xD08AFF, Blocks.PURPLE_CONCRETE);

    public TokenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(Token token, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(token.getBoundingBox().inflate(10));
    }

    @Override
    public void render(Token token, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = token.tickCount + partialTick;
        float power = token.power();
        int color = token.color();
        pose.pushPose();
        switch (token.kind()) {
            case TARGET -> {
                pose.scale(power, power, power);
                pose.mulPose(Axis.YP.rotationDegrees(age * 4));
                cube(Blocks.SNOW_BLOCK, 0, 0, 0, 0.9F, pose, buffers);
                cube(Blocks.CARVED_PUMPKIN, 0, 0.85F, 0, 0.6F, pose, buffers);
                light(pose, buffers).ring(-0.1F, 0.6F, 0.95F, color, 0.6F, 0);
            }
            case RING -> {
                pose.mulPose(Axis.YP.rotationDegrees(-token.getYRot()));
                pose.translate(0, 1.7, 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                Glow glow = light(pose, buffers);
                float beat = 1 + Mth.sin(age * 0.2F) * 0.04F * power;
                glow.tube(-0.12F, 1.6F * beat, 0.12F, 1.6F * beat, 24, 0, color, 0.3F + power * 0.6F, color, 0.3F + power * 0.6F);
                glow.ring(0, 1.35F * beat, 1.6F * beat, color, 0, 0.2F + power * 0.6F);
                glow.ring(0, 1.6F * beat, 2 * beat, color, 0.2F + power * 0.3F, 0);
            }
            case FIREFLY -> {
                pose.translate(0, 0.35, 0);
                Glow glow = light(pose, buffers);
                float beat = 0.75F + 0.25F * Mth.sin(age * 0.35F + token.getId());
                glow.sphere(0.1F, 0xFFFFE0, 0.95F);
                glow.sphere(0.22F * beat, color, 0.5F);
                glow.sphere(0.42F * beat, color, 0.18F);
            }
            case EMBER -> {
                pose.translate(0, 0.06, 0);
                Glow glow = light(pose, buffers);
                glow.ring(0, 0, 1.5F * power, color, 0.15F, 0.45F);
                glow.ring(0.01F, 1.38F, 1.5F, 0xFFD08A, 0.3F, 0.9F);
                pose.translate(0, (1 - power) * 11 + 0.4, 0);
                pose.mulPose(Axis.YP.rotationDegrees(age * 17));
                pose.mulPose(Axis.XP.rotationDegrees(age * 23));
                cube(Blocks.MAGMA_BLOCK, 0, -0.3F, 0, 0.6F, pose, buffers);
            }
            case STAR -> {
                // A cor fica em um bloco de verdade, porque a luz sozinha desbota de dia.
                cube(STARS.getOrDefault(color, Blocks.WHITE_CONCRETE), 0, -0.85F, 0, 0.75F, pose, buffers);
                pose.translate(0, 0.7 + Mth.sin(age * 0.06F + token.getId()) * 0.06, 0);
                pose.mulPose(Axis.YP.rotationDegrees(age * 2));
                Glow glow = light(pose, buffers);
                float size = 0.55F + power * 0.35F;
                glow.crystal(-size, 0, size, size * 0.7F, color, power > 0.4F ? 0xFFFFFF : color, 0.25F + power * 0.75F);
                if (power > 0) {
                    glow.sphere(0.7F + power * 0.6F, color, power * 0.35F);
                }
            }
            case GONG -> {
                pose.translate(0, 0.35, 0);
                cube(Blocks.GOLD_BLOCK, 0, 0, 0, 1, pose, buffers);
                cube(Blocks.CUT_COPPER, 0, 1, 0, 0.7F, pose, buffers);
            }
            case SPARK -> {
                Glow glow = light(pose, buffers);
                int hot = power > 0.5F ? 0xFFFFFF : color;
                glow.crystal(-0.35F, 0, 0.35F, 0.3F, color, hot, 1);
                glow.sphere(0.5F + power * 0.4F, color, 0.25F + power * 0.3F);
            }
        }
        pose.popPose();
        super.render(token, yaw, partialTick, pose, buffers, light);
    }

    private static Glow light(PoseStack pose, MultiBufferSource buffers) {
        return new Glow(buffers.getBuffer(RenderType.lightning()), pose);
    }

    /** Um bloco pequeno, com o meio da base em um ponto. */
    private static void cube(Block block, float x, float y, float z, float size, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(x - size / 2, y, z - size / 2);
        pose.scale(size, size, size);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Token token) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

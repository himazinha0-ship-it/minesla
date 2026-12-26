package dev.minesla.rpg.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.client.magic.Glow;
import dev.minesla.rpg.entity.BossShot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

public final class BossShotRenderer extends EntityRenderer<BossShot> {
    private static final ItemStack ARROW = new ItemStack(Items.ARROW);

    private final ItemStack blade = BossKind.CORRUPTED_ARCHMAGE.weapon(false);
    private final ItemStack spear = BossKind.VOID_GUARDIAN.weapon(true);

    public BossShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BossShot shot, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        BossShot.Kind kind = shot.kind();
        float age = shot.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0, shot.getBbHeight() / 2, 0);
        // O eixo Y do desenho aponta para a direção do voo.
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, shot.yRotO, shot.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(90 - Mth.lerp(partialTick, shot.xRotO, shot.getXRot())));
        switch (kind) {
            case ROCK -> {
                pose.mulPose(Axis.of(new Vector3f(0.6F, 0.5F, 0.6F)).rotationDegrees(age * 17));
                pose.scale(1.3F, 1.3F, 1.3F);
                pose.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.MAGMA_BLOCK.defaultBlockState(), pose, buffers,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            case BOULDER, BOMB -> {
                pose.mulPose(Axis.of(new Vector3f(0.6F, 0.5F, 0.6F)).rotationDegrees(age * 17));
                pose.scale(0.9F, 0.9F, 0.9F);
                pose.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                        (kind == BossShot.Kind.BOMB ? Blocks.TNT : Blocks.COBBLED_DEEPSLATE).defaultBlockState(), pose, buffers,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            case GEAR -> gear(new Glow(buffers.getBuffer(RenderType.lightning()), pose), kind, age * 0.5F);
            case ASH_WAVE, FROST_WAVE, BLOOD_WAVE, ECLIPSE_WAVE -> wave(new Glow(buffers.getBuffer(RenderType.lightning()), pose), kind, Math.min(1, age / 5));
            case ARCANE_BLADE -> {
                pose.mulPose(Axis.ZP.rotationDegrees(age * 48));
                item(blade, 1.5F, shot, pose, buffers);
            }
            case HORIZON_SPEAR -> {
                // Nas mãos de um jogador, voa a arma que ele está usando.
                item(shot.getOwner() instanceof Player player && !player.getMainHandItem().isEmpty() ? player.getMainHandItem() : spear, 1.8F, shot, pose, buffers);
                new Glow(buffers.getBuffer(RenderType.lightning()), pose)
                        .tube(-4, 0, 1.4F, 0.35F, 8, age * 0.4F, kind.color(), 0, kind.light(), 0.5F);
            }
            case SPARK_ARROW -> {
                pose.pushPose();
                // O desenho da flecha aponta para o canto; o giro a deixa na direção do voo.
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                item(ARROW, 0.9F, shot, pose, buffers);
                pose.popPose();
                Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                glow.sphere(0.12F + 0.04F * Mth.sin(age * 1.7F), kind.light(), 0.9F);
                glow.tube(-1.8F, 0, 0, 0.14F, 6, age * 0.5F, kind.color(), 0, kind.color(), 0.6F);
            }
            default -> {
                pose.mulPose(Axis.YP.rotationDegrees(age * 24));
                float pulse = 1 + 0.12F * Mth.sin(age * 1.3F);
                Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                glow.sphere(0.18F * pulse, kind.light(), 0.95F);
                glow.sphere(0.32F * pulse, kind.color(), 0.5F);
                glow.tube(-1.6F, 0, -0.1F, 0.3F, 8, 0, kind.color(), 0, kind.color(), 0.6F);
            }
        }
        pose.popPose();
    }

    /** Engrenagem de luz girando no plano do voo. */
    private static void gear(Glow glow, BossShot.Kind kind, float turn) {
        for (int i = 0; i < 16; i++) {
            float a = turn + i * Mth.PI / 8;
            float b = a + Mth.PI / 8;
            float outer = i % 2 == 0 ? 0.62F : 0.46F;
            glow.quad(spoke(a, outer), spoke(b, outer), spoke(b, 0.24F), spoke(a, 0.24F), kind.color(), 0.95F, kind.light(), 0.9F);
        }
    }

    private static Vector3f spoke(float angle, float radius) {
        return new Vector3f(Mth.cos(angle) * radius, Mth.sin(angle) * radius, 0);
    }

    /** Lua crescente de fogo, com a ponta para a frente. */
    private static void wave(Glow glow, BossShot.Kind kind, float grow) {
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float a = Mth.PI * (0.12F + 0.76F * i / parts);
            float b = Mth.PI * (0.12F + 0.76F * (i + 1) / parts);
            float outer = 1.9F * grow;
            float thickA = 0.75F * Mth.sin(a) * grow;
            float thickB = 0.75F * Mth.sin(b) * grow;
            glow.quad(crescent(a, outer), crescent(b, outer), crescent(b, outer - thickB), crescent(a, outer - thickA),
                    kind.light(), 0.95F, kind.color(), 0.15F);
        }
    }

    private static Vector3f crescent(float angle, float radius) {
        return new Vector3f(Mth.cos(angle) * radius, Mth.sin(angle) * radius - 1, 0);
    }

    /** O item em pé no eixo Y, centrado no meio dele. */
    private static void item(ItemStack stack, float size, BossShot shot, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, pose, buffers, shot.level(), 0);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BossShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

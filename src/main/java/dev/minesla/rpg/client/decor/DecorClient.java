package dev.minesla.rpg.client.decor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.decor.DisplayBlock;
import dev.minesla.rpg.decor.TrainingDummy;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

/** O que os blocos decorativos desenham além do próprio modelo, e o balanço de quem bebeu demais. */
public final class DecorClient {
    private static final ModelResourceLocation DUMMY = ModelResourceLocation.standalone(Minesla.id("block/decor/training_dummy"));
    /** Só a partir da terceira dose. */
    private static final int STEADY_DOSES = 2;

    private DecorClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(DUMMY));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModEntities.SEAT.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), DummyRenderer::new);
            event.registerBlockEntityRenderer(DecorBlocks.SHOWN.get(), context -> new ShownRenderer());
        });
        FarRooms.register(modBus);
        NeoForge.EVENT_BUS.addListener(DecorClient::sway);
    }

    private static void sway(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        MobEffectInstance dizzy = minecraft.player == null ? null : minecraft.player.getEffect(ModEffects.TIPSY);
        if (dizzy == null || dizzy.getAmplifier() < STEADY_DOSES) {
            return;
        }
        double time = minecraft.player.tickCount + event.getPartialTick();
        // Some aos poucos nos últimos segundos, e respeita a opção de distorção do jogo.
        double force = (dizzy.getAmplifier() - STEADY_DOSES + 1) * Math.min(1, dizzy.getDuration() / 60.0) * minecraft.options.screenEffectScale().get();
        event.setRoll((float) (event.getRoll() + Math.sin(time * 0.06) * 2.2 * force));
        event.setYaw((float) (event.getYaw() + Math.sin(time * 0.043) * 1.2 * force));
        event.setPitch((float) (event.getPitch() + Math.sin(time * 0.051) * 0.8 * force));
    }

    /** O item do prato fica deitado; o do suporte, de pé e atravessado na parede. */
    private static final class ShownRenderer implements BlockEntityRenderer<DisplayBlock.Shown> {
        @Override
        public void render(DisplayBlock.Shown shown, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            ItemStack item = shown.item();
            if (item.isEmpty() || !(shown.getBlockState().getBlock() instanceof DisplayBlock block)) {
                return;
            }
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - shown.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
            if (block.isPlate()) {
                pose.translate(0, 0.1, 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(0.5F, 0.5F, 0.5F);
            } else {
                pose.translate(0, 0.52, 0.26);
                pose.mulPose(Axis.ZP.rotationDegrees(-45));
                pose.scale(0.95F, 0.95F, 0.95F);
            }
            Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, shown.getLevel(), 0);
            pose.popPose();
        }
    }

    private static final class DummyRenderer extends EntityRenderer<TrainingDummy> {
        private DummyRenderer(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.4F;
        }

        @Override
        public void render(TrainingDummy dummy, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, dummy.yBodyRotO, dummy.yBodyRot)));
            float shake = Math.max(0, dummy.hurtTime - partial);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(shake * 1.3F) * shake * 1.2F));
            // O modelo está na metade do tamanho, porque um bloco não pode passar de dois de altura.
            pose.scale(2, 2, 2);
            pose.translate(-0.25, 0, -0.25);
            Minecraft minecraft = Minecraft.getInstance();
            RenderType type = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
            minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(type), null, minecraft.getModelManager().getModel(DUMMY), 1, 1, 1,
                    light, OverlayTexture.pack(0, dummy.hurtTime > 0), ModelData.EMPTY, type);
            pose.popPose();
            super.render(dummy, yaw, partial, pose, buffers, light);
        }

        @Override
        protected boolean shouldShowName(TrainingDummy dummy) {
            return false;
        }

        @Override
        public ResourceLocation getTextureLocation(TrainingDummy dummy) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}

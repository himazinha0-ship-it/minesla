package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.border.Wagon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** A carroça das caravanas, com a lona na cor do país. */
public final class WagonRenderer extends GeoEntityRenderer<Wagon> {
    public WagonRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Minesla.id("wagon")) {
            @Override
            public ResourceLocation getAnimationResource(Wagon wagon) {
                return Minesla.id("animations/wagon.animation.json");
            }

            @Override
            public ResourceLocation getTextureResource(Wagon wagon) {
                return Minesla.id("textures/entity/wagon_" + wagon.country().id() + ".png");
            }
        });
        shadowRadius = 1.4F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void render(Wagon wagon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, wagon.yRotO, wagon.getYRot())));
        super.render(wagon, 0, partialTick, pose, buffers, light);
        pose.popPose();
    }
}

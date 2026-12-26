package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.people.Carriage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** A carruagem e o cavalo, que é só um desenho: não é uma criatura no mundo. */
public final class CarriageRenderer extends GeoEntityRenderer<Carriage> {
    private Horse horse;

    public CarriageRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Minesla.id("carriage")) {
            @Override
            public net.minecraft.resources.ResourceLocation getAnimationResource(Carriage carriage) {
                return Minesla.id("animations/carriage.animation.json");
            }
        });
        shadowRadius = 1.6F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void render(Carriage carriage, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-carriage.getYRot()));
        super.render(carriage, 0, partialTick, pose, buffers, light);
        pose.popPose();
        if (horse == null || horse.level() != carriage.level()) {
            horse = EntityType.HORSE.create(carriage.level());
        }
        if (horse != null) {
            horse.tickCount = carriage.tickCount;
            horse.setYRot(carriage.getYRot());
            horse.yBodyRot = horse.yBodyRotO = horse.yHeadRot = horse.yHeadRotO = carriage.getYRot();
            pose.pushPose();
            var ahead = carriage.side().yRot((float) Math.PI / 2).scale(3.2);
            pose.translate(ahead.x, 0, ahead.z);
            entityRenderDispatcher.getRenderer(horse).render(horse, carriage.getYRot(), partialTick, pose, buffers, light);
            pose.popPose();
        }
    }
}

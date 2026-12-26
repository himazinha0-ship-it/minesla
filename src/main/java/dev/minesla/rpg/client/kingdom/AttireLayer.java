package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.people.Person;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/** Desenha os acessórios de {@link Attire}, presos ao corpo e à pose de quem os usa. */
final class AttireLayer extends RenderLayer<Person, PersonModel> {
    private static final RenderType SHEET = RenderType.entityCutoutNoCull(Minesla.id("textures/entity/people/accessories.png"));

    AttireLayer(RenderLayerParent<Person, PersonModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Person person, float walk, float walkSpeed, float partialTick, float age,
            float headYaw, float headPitch) {
        List<Attire.Worn> worn = Attire.of(person.skin());
        if (worn.isEmpty() || person.isInvisible()) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(SHEET);
        int overlay = LivingEntityRenderer.getOverlayCoords(person, 0);
        // A capa abre com o passo e respira um pouco quando a pessoa está parada.
        float lift = 5 + Math.min(walkSpeed, 1) * 42 + Mth.sin(age * 0.07F) * 1.5F + Mth.sin(walk * 0.6F) * walkSpeed * 5;
        float wave = 3 + Math.min(walkSpeed, 1) * 12 + Mth.sin(age * 0.07F - 1) * 2 + Mth.sin(walk * 0.6F - 1) * walkSpeed * 9;
        for (Attire.Bone bone : Attire.Bone.values()) {
            pose.pushPose();
            hold(bone, pose, lift, wave);
            for (Attire.Worn each : worn) {
                for (Attire.Box box : each.piece().boxes()) {
                    if (box.bone() == bone) {
                        box.part().render(pose, buffer, box.glows() ? LightTexture.FULL_BRIGHT : light, overlay, box.isTrim() ? each.trim() : each.main());
                    }
                }
            }
            pose.popPose();
        }
    }

    private void hold(Attire.Bone bone, PoseStack pose, float lift, float wave) {
        PersonModel model = getParentModel();
        switch (bone) {
            case HEAD -> model.head.translateAndRotate(pose);
            case BODY -> model.body.translateAndRotate(pose);
            case RIGHT_ARM -> model.rightArm.translateAndRotate(pose);
            case LEFT_ARM -> model.leftArm.translateAndRotate(pose);
            case CAPE, CAPE_END -> {
                model.body.translateAndRotate(pose);
                pose.translate(0, 0.2F / 16, 2.4F / 16);
                pose.mulPose(Axis.XP.rotationDegrees(lift));
                if (bone == Attire.Bone.CAPE_END) {
                    pose.translate(0, 10 / 16.0F, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-wave * 0.6F));
                }
            }
        }
    }
}

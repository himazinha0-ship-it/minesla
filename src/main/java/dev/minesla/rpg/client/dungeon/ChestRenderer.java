package dev.minesla.rpg.client.dungeon;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.dungeon.DungeonChestBlock.Box;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Desenha os baús das dungeons. O do boss é maior. */
public final class ChestRenderer extends GeoBlockRenderer<Box> {
    private static final float BOSS_SCALE = 1.45F;

    private static final class Model extends GeoModel<Box> {
        private static String name(Box box, boolean own) {
            return box.theme().getSerializedName() + (own && box.getBlockState().getValue(DungeonChestBlock.BOSS) && box.theme().isQuest() ? "_boss" : "") + "_chest";
        }

        @Override
        public ResourceLocation getModelResource(Box box) {
            return Minesla.id("geo/block/" + name(box, true) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Box box) {
            return Minesla.id("textures/block/" + name(box, true) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(Box box) {
            return Minesla.id("animations/" + name(box, false) + ".animation.json");
        }
    }

    public ChestRenderer() {
        super(new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, Box box, BakedGeoModel model, boolean isReRender, float partialTick, int light,
            int overlay) {
        float size = box.getBlockState().getValue(DungeonChestBlock.BOSS) ? BOSS_SCALE : 1;
        super.scaleModelForRender(width * size, height * size, pose, box, model, isReRender, partialTick, light, overlay);
    }

    /** Tampas e asas passam do bloco. */
    @Override
    public AABB getRenderBoundingBox(Box box) {
        return new AABB(box.getBlockPos()).inflate(1.5);
    }
}

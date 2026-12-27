package dev.minesla.rpg.kingdom.festival;

import com.mojang.math.Transformation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Um enfeite da festa: o desenho de um bloco, sem mexer na cidade. Nunca é salvo. */
final class Prop extends Display.BlockDisplay {
    /**
     * @param middle o meio da base
     * @param turn   giro em volta desse ponto
     */
    Prop(Level level, BlockState state, Vec3 middle, Vector3f size, Quaternionf turn) {
        super(EntityType.BLOCK_DISPLAY, level);
        setPos(middle);
        Vector3f corner = turn.transform(new Vector3f(-size.x / 2, 0, -size.z / 2));
        CompoundTag tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new Transformation(corner, turn, size, new Quaternionf())).getOrThrow());
        tag.putFloat("view_range", 1.2F);
        readAdditionalSaveData(tag);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}

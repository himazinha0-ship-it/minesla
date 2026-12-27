package dev.minesla.rpg.decor;

import dev.minesla.rpg.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O lugar de quem está sentado. É invisível, some quando a pessoa levanta e nunca é salvo. */
public final class Seat extends Entity {
    public Seat(EntityType<? extends Seat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Se há um assento ali e ninguém nele. */
    public static boolean isFree(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof DecorBlock block && block.spec().seat() > 0
                && level.getEntitiesOfClass(Seat.class, new AABB(pos)).isEmpty();
    }

    /** Senta alguém no móvel, virado para a frente dele. Não faz nada se o lugar já tem dono. */
    public static boolean sit(Level level, BlockPos pos, LivingEntity sitter) {
        BlockState state = level.getBlockState(pos);
        if (!isFree(level, pos) || !(state.getBlock() instanceof DecorBlock block)) {
            return false;
        }
        Seat seat = new Seat(ModEntities.SEAT.get(), level);
        Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
        Vec3 at = DecorSpec.spin(8, block.spec().seat() * 16, 7, facing);
        seat.moveTo(pos.getX() + at.x, pos.getY() + at.y, pos.getZ() + at.z, facing.toYRot(), 0);
        level.addFreshEntity(seat);
        sitter.setYRot(facing.toYRot());
        sitter.setYBodyRot(facing.toYRot());
        sitter.setYHeadRot(facing.toYRot());
        return sitter.startRiding(seat, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (getPassengers().isEmpty() || !(level().getBlockState(blockPosition()).getBlock() instanceof DecorBlock block)
                || block.spec().seat() == 0)) {
            ejectPassengers();
            discard();
        }
    }

    /** Na frente do móvel, se couber; senão, em cima dele. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Direction front = getDirection();
        for (BlockPos pos : new BlockPos[] {blockPosition().relative(front), blockPosition().relative(front.getClockWise()),
                blockPosition().relative(front.getCounterClockWise())}) {
            Vec3 free = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), pos, false);
            if (free != null) {
                return free;
            }
        }
        passenger.setPose(Pose.STANDING);
        return position().add(0, 0.1, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}

package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.travel.Travel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A carruagem parada em uma estação. A porta fica do lado direito dela. */
public final class Carriage extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Carriage.class, EntityDataSerializers.BOOLEAN);
    /** No meio de uma cena, ninguém esbarra nela. */
    private static final EntityDataAccessor<Boolean> BUSY = SynchedEntityData.defineId(Carriage.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation OPENING = RawAnimation.begin().thenPlayAndHold("animation.carriage.open");
    private static final RawAnimation CLOSING = RawAnimation.begin().thenPlayAndHold("animation.carriage.close");

    private static final RawAnimation IDLE = RawAnimation.begin().thenPlayAndHold("animation.carriage.idle");

    /** Só no cliente: se a porta já abriu alguma vez, para não bater sozinha ao aparecer. */
    private boolean opened;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Carriage(EntityType<? extends Carriage> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Em frente à porta, no chão. */
    public Vec3 outside() {
        return position().add(side().scale(2.6));
    }

    public Vec3 inside() {
        return position().add(side().scale(0.3)).add(0, 0.9, 0);
    }

    /** Direção da porta. */
    public Vec3 side() {
        return Vec3.directionFromRotation(0, getYRot() + 90);
    }

    public void setOpen(boolean open) {
        entityData.set(OPEN, open);
    }

    public void setBusy(boolean busy) {
        entityData.set(BUSY, busy);
    }

    public boolean isBusy() {
        return entityData.get(BUSY);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OPEN, false);
        builder.define(BUSY, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !entityData.get(BUSY);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) {
            Travel.askDriver(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "door", 0, state -> {
            if (entityData.get(OPEN)) {
                opened = true;
                return state.setAndContinue(OPENING);
            }
            return state.setAndContinue(opened ? CLOSING : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}

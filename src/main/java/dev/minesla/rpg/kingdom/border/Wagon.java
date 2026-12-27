package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A carroça de uma caravana. Quem a move é {@link Convoy}; no cliente ela só desliza de uma posição à outra. */
public final class Wagon extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> COUNTRY = SynchedEntityData.defineId(Wagon.class, EntityDataSerializers.INT);
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("animation.wagon.roll");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int steps;
    private double toX;
    private double toY;
    private double toZ;
    private float toYaw;

    public Wagon(EntityType<? extends Wagon> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public Country country() {
        return Country.values()[entityData.get(COUNTRY)];
    }

    void setCountry(Country country) {
        entityData.set(COUNTRY, country.ordinal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COUNTRY, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && steps > 0) {
            setPos(getX() + (toX - getX()) / steps, getY() + (toY - getY()) / steps, getZ() + (toZ - getZ()) / steps);
            setYRot(getYRot() + Mth.wrapDegrees(toYaw - getYRot()) / steps);
            steps--;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count) {
        toX = x;
        toY = y;
        toZ = z;
        toYaw = yaw;
        steps = 3;
    }

    private boolean isRolling() {
        return Math.hypot(getX() - xOld, getZ() - zOld) > 0.02;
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
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && getFirstPassenger() instanceof Soldier merchant) {
            BorderTalk.open(server, merchant);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheels", 0, state -> isRolling() ? state.setAndContinue(ROLL) : PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}

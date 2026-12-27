package dev.minesla.rpg.finale;

import dev.minesla.rpg.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O que os reis põem no chão da arena para ajudar. É só o desenho e o prazo: {@link LastBattle} decide o que cada um faz. */
public final class Boon extends Entity {
    public enum Kind {
        /** Escudo de gelo de Isolda. */
        DOME,
        /** Círculo de cura de Morgana. */
        HEALING,
        /** Portal curto de Orin; sempre dois. */
        GATE,
        /** O grande portal da sala do trono. */
        GREAT_GATE,
        /** O chamado de Rubra, em volta de quem o recebe. */
        RALLY
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Boon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Boon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Boon.class, EntityDataSerializers.INT);

    public Boon(EntityType<? extends Boon> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static Boon place(ServerLevel level, Kind kind, Vec3 at, float radius, int life, float yaw) {
        Boon boon = new Boon(ModEntities.BOON.get(), level);
        boon.entityData.set(KIND, kind.ordinal());
        boon.entityData.set(RADIUS, radius);
        boon.entityData.set(LIFE, life);
        boon.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(boon);
        return boon;
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    /** De 0 a 1: aparece e some em meio segundo. */
    public float strength(float partialTick) {
        float age = tickCount + partialTick;
        return Mth.clamp(Math.min(age / 10, (entityData.get(LIFE) - age) / 10), 0, 1);
    }

    boolean covers(Entity target) {
        return !isRemoved() && target.position().subtract(position()).horizontalDistance() < radius() - 0.2 && Math.abs(target.getY() - getY()) < radius();
    }

    /** Some aos poucos, antes do prazo. */
    void fade() {
        entityData.set(LIFE, Math.min(entityData.get(LIFE), tickCount + 10));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= entityData.get(LIFE)) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(RADIUS, 1F).define(LIFE, 100);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}

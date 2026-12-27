package dev.minesla.rpg.kingdom.people;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

/** Gente: moradores, guardas, bandidos e aventureiros têm o mesmo corpo e mudam só a aparência. */
public abstract class Person extends PathfinderMob {
    /** Textura em {@code textures/entity/people/<nome>.png}. */
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(Person.class, EntityDataSerializers.STRING);

    private static final EntityDataAccessor<Integer> GESTURE = SynchedEntityData.defineId(Person.class, EntityDataSerializers.INT);
    /** Ticks para o corpo passar de uma pose à outra. */
    private static final float GESTURE_TICKS = 7;

    private Gesture gestureBefore = Gesture.NONE;
    private Gesture gestureNow = Gesture.NONE;
    private int gestureAt;

    protected Person(EntityType<? extends Person> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
            ground.setCanFloat(true);
        }
        setPathfindingMalus(PathType.DANGER_FIRE, 16);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, "nevaria_noble_0");
        builder.define(GESTURE, 0);
    }

    public String skin() {
        return entityData.get(SKIN);
    }

    public void setSkin(String skin) {
        entityData.set(SKIN, skin);
    }

    public Gesture gesture() {
        return gestureNow;
    }

    public Gesture gestureBefore() {
        return gestureBefore;
    }

    public void setGesture(Gesture gesture) {
        entityData.set(GESTURE, gesture.ordinal());
    }

    /** Quanto da pose atual já chegou, de 0 a 1. */
    public float gestureBlend(float partialTick) {
        float passed = Math.clamp((tickCount - gestureAt + partialTick) / GESTURE_TICKS, 0F, 1F);
        return passed * passed * (3 - 2 * passed);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GESTURE.equals(key)) {
            gestureBefore = gestureNow;
            gestureNow = Gesture.values()[entityData.get(GESTURE)];
            gestureAt = tickCount;
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 50;
    }
}

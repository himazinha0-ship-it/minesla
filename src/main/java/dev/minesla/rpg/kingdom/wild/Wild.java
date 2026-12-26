package dev.minesla.rpg.kingdom.wild;

import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/** O que {@link WildAnimal} e {@link WildMonster} têm em comum. */
public interface Wild extends GeoEntity {
    WildKind kind();

    WildFight fight();

    /** Parado, andando ou nadando, mais os golpes, que são disparados pelo servidor. */
    static <T extends Mob & Wild> void addController(T mob, AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<T> controller = new AnimationController<>(mob, "main", 4, state -> {
            T self = state.getAnimatable();
            if (self.isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("death"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop(movement(self)));
        });
        WildAttacks.of(mob.kind()).stream().map(WildAttack::animation).distinct()
                .forEach(name -> controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
        controllers.add(controller);
    }

    private static <T extends Mob & Wild> String movement(T mob) {
        float speed = mob.walkAnimation.speed();
        WildKind.Body body = mob.kind().body();
        boolean inTheAir = !mob.onGround() && !mob.isInWater();
        if (body == WildKind.Body.PENGUIN && mob.isInWater()) {
            return "swim";
        }
        if (body == WildKind.Body.HERON && inTheAir) {
            return "glide";
        }
        if (mob instanceof WindHorse horse && horse.isStanding()) {
            return "rear";
        }
        if (body == WildKind.Body.HORSE && inTheAir) {
            return "jump";
        }
        boolean runs = body == WildKind.Body.BEAST || body == WildKind.Body.HORSE || body == WildKind.Body.BOAR;
        return speed <= 0.08F ? "idle" : runs && speed > 0.75F ? "run" : "walk";
    }
}

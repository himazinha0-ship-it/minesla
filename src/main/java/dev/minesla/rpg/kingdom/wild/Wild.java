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
            float speed = self.walkAnimation.speed();
            WildKind.Body body = self.kind().body();
            String name = "idle";
            if (body == WildKind.Body.PENGUIN && self.isInWater()) {
                name = "swim";
            } else if (speed > 0.08F) {
                name = body == WildKind.Body.BEAST && speed > 0.75F ? "run" : "walk";
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop(name));
        });
        WildAttacks.of(mob.kind()).stream().map(WildAttack::animation).distinct()
                .forEach(name -> controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
        controllers.add(controller);
    }
}

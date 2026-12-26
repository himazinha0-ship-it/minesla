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

    /** Escondido: o caracol na casca, a árvore dormindo ou a aranha fora de vista. */
    default boolean isHidden() {
        return false;
    }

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
            if (self.isHidden() && body != WildKind.Body.SHADOW) {
                name = "hide";
            } else if (body == WildKind.Body.OWL && !self.onGround()) {
                name = "fly";
            } else if (body == WildKind.Body.PENGUIN && self.isInWater()) {
                name = "swim";
            } else if (speed > 0.08F) {
                name = runs(body) && speed > 0.75F ? "run" : "walk";
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop(name));
        });
        WildAttacks.of(mob.kind()).stream().map(WildAttack::animation).distinct()
                .forEach(name -> controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
        if (mob.kind().body() == WildKind.Body.TREE) {
            controller.triggerableAnim("wake", RawAnimation.begin().thenPlay("wake"));
        }
        controllers.add(controller);
    }

    private static boolean runs(WildKind.Body body) {
        return body == WildKind.Body.BEAST || body == WildKind.Body.DEER || body == WildKind.Body.PANTHER;
    }
}

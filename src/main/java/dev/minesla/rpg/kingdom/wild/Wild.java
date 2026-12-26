package dev.minesla.rpg.kingdom.wild;

import net.minecraft.tags.BlockTags;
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
            return state.setAndContinue(RawAnimation.begin().thenLoop(pose(self, self.kind().body())));
        });
        WildAttacks.of(mob.kind()).stream().map(WildAttack::animation).distinct()
                .forEach(name -> controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
        controllers.add(controller);
    }

    private static String pose(Mob mob, WildKind.Body body) {
        if (body == WildKind.Body.PENGUIN && mob.isInWater()) {
            return "swim";
        }
        if (body == WildKind.Body.TOUCAN && !mob.onGround()) {
            return "fly";
        }
        float speed = mob.walkAnimation.speed();
        if (speed > 0.08F) {
            return body.runs() && speed > 0.75F ? "run" : "walk";
        }
        // Sem alvo, a aranha espera enterrada; só as costas aparecem.
        boolean hidden = body == WildKind.Body.DUNE_SPIDER && !mob.isAggressive() && mob.getBlockStateOn().is(BlockTags.SAND);
        return hidden ? "buried" : "idle";
    }
}

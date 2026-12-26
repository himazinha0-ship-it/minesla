package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.people.Person;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** O corpo dos jogadores, com as poses de {@link Gesture} por cima do andar normal. */
final class PersonModel extends PlayerModel<Person> {
    PersonModel(ModelPart root) {
        super(root, false);
    }

    @Override
    public void setupAnim(Person person, float walk, float walkSpeed, float age, float headYaw, float headPitch) {
        super.setupAnim(person, walk, walkSpeed, age, headYaw, headPitch);
        float blend = person.gestureBlend(age - person.tickCount);
        apply(person.gestureBefore(), 1 - blend);
        apply(person.gesture(), blend);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        hat.copyFrom(head);
    }

    private void apply(Gesture gesture, float weight) {
        if (gesture == Gesture.NONE || weight <= 0) {
            return;
        }
        turn(rightArm, gesture.rightX, gesture.rightY, gesture.rightZ, weight);
        turn(leftArm, gesture.leftX, gesture.leftY, gesture.leftZ, weight);
        head.xRot = Mth.lerp(weight, head.xRot, gesture.head * Mth.DEG_TO_RAD);
        if (gesture == Gesture.KNEEL) {
            for (ModelPart part : new ModelPart[] {head, body, rightArm, leftArm, rightLeg, leftLeg}) {
                part.y += 8 * weight;
            }
            turn(rightLeg, 72, 6, 0, weight);
            turn(leftLeg, 72, -6, 0, weight);
            jacket.copyFrom(body);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }

    private static void turn(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = Mth.lerp(weight, part.xRot, x * Mth.DEG_TO_RAD);
        part.yRot = Mth.lerp(weight, part.yRot, y * Mth.DEG_TO_RAD);
        part.zRot = Mth.lerp(weight, part.zRot, z * Mth.DEG_TO_RAD);
    }
}

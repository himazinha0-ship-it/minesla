package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.kingdom.festival.Token.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Os seis jogos, um por reino. */
final class Games {
    private Games() {}

    /** Nevária: acertar bonecos que aparecem e somem, só com bolas de neve. */
    static final class Snowballs extends Game {
        private static final int LIFE = 70;

        Snowballs(Fair fair, ServerPlayer player) {
            super(fair, player, 8, 45 * 20);
        }

        @Override
        protected void begin() {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.SNOWBALL, 16));
        }

        @Override
        protected void play() {
            if (time % 26 == 0) {
                double angle = random.nextDouble() * Math.PI * 2;
                double reach = 5 + random.nextDouble() * 4;
                Token target = add(Kind.TARGET, middle.add(Math.cos(angle) * reach, 0.4 + random.nextDouble() * 3, Math.sin(angle) * reach), 0xDDF2FF, 0);
                target.motion = new Vec3(-Math.sin(angle), 0, Math.cos(angle)).scale(0.05 + random.nextDouble() * 0.05);
            }
            for (Token target : tokens()) {
                target.setPos(target.position().add(target.motion));
                target.setPower(Math.min(1, Math.min(target.tickCount, LIFE - target.tickCount) / 8F));
                if (target.tickCount >= LIFE) {
                    target.discard();
                }
            }
            if (time % 100 == 99 && !player.getInventory().contains(new ItemStack(Items.SNOWBALL))) {
                player.getInventory().placeItemBackInInventory(new ItemStack(Items.SNOWBALL, 8));
            }
        }

        @Override
        protected void hit(Token token, Entity with) {
            if (with instanceof Snowball) {
                burst(ParticleTypes.ITEM_SNOWBALL, token.position().add(0, 0.7, 0), 24, 0.4);
                sound(SoundEvents.SNOW_BREAK, token.position(), 1, 1.2F);
                sound(SoundEvents.NOTE_BLOCK_BELL.value(), token.position(), 1, 1 + score() * 0.1F);
                token.discard();
                point();
            }
        }
    }

    /** Trovália: bater no gongo quando a faísca chega ao topo do mastro. */
    static final class Thunder extends Game {
        private static final float TOP = 0.82F;
        static final double MAST = 7;
        private Token spark;
        private double phase;
        private int rest;

        Thunder(Fair fair, ServerPlayer player) {
            super(fair, player, 5, 40 * 20);
        }

        @Override
        protected void begin() {
            add(Kind.GONG, middle, 0xE0A060, 0);
            spark = add(Kind.SPARK, middle.add(0, 2, 0), 0xFFE060, 1);
        }

        /** A altura da faísca, de 0 a 1. */
        private float height() {
            return (float) (0.5 - 0.5 * Math.cos(phase));
        }

        @Override
        protected void play() {
            // Cada acerto deixa a faísca mais rápida.
            phase += rest > 0 ? 0 : 0.085 + score() * 0.022;
            rest--;
            spark.setPos(middle.add(0, 1.9 + height() * MAST, 0));
            spark.setPower(height() >= TOP ? 1 : 0);
        }

        @Override
        protected void hit(Token token, Entity with) {
            if (token.kind() != Kind.GONG || rest > 0) {
                return;
            }
            rest = 16;
            if (height() >= TOP) {
                sound(SoundEvents.BELL_BLOCK, middle, 2, 0.7F + score() * 0.1F);
                sound(SoundEvents.TRIDENT_THUNDER.value(), middle, 0.6F, 1.5F);
                burst(ParticleTypes.ELECTRIC_SPARK, spark.position(), 40, 0.6);
                phase = 0;
                point();
            } else {
                sound(SoundEvents.ANVIL_LAND, middle, 0.4F, 0.6F);
                phase = 0;
            }
        }
    }

    /** Solária: atravessar as argolas em ordem, em volta da praça. */
    static final class Race extends Game {
        private static final int RINGS = 14;

        Race(Fair fair, ServerPlayer player) {
            super(fair, player, RINGS, 45 * 20);
        }

        private Vec3 ring(int index) {
            double angle = Math.PI * 2 * index / (RINGS / 2.0);
            Vec3 center = fair.center();
            return fair.ground(center.x + Math.cos(angle) * 31, center.z + 7 + Math.sin(angle) * 11);
        }

        @Override
        protected void begin() {
            next();
        }

        private void next() {
            for (int i = score(); i < Math.min(RINGS, score() + 2); i++) {
                Vec3 at = ring(i);
                Vec3 way = ring(i + 1).subtract(ring(i - 1));
                Token ring = add(Kind.RING, at, i == score() ? 0xFFD84A : 0x8A6A20, i);
                ring.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
                ring.setPower(i == score() ? 1 : 0.3F);
            }
        }

        @Override
        protected void play() {
            Vec3 at = ring(score());
            if (player.position().subtract(at).horizontalDistance() < 1.9 && Math.abs(player.getY() - at.y) < 4) {
                sound(SoundEvents.NOTE_BLOCK_CHIME.value(), at, 1, 0.8F + score() * 0.08F);
                burst(ParticleTypes.WAX_ON, at.add(0, 1.5, 0), 20, 0.8);
                tokens().forEach(Entity::discard);
                point();
                if (!isOver()) {
                    next();
                }
            }
        }
    }

    /** Umbrália: apanhar vaga-lumes que fogem. */
    static final class Fireflies extends Game {
        Fireflies(Fair fair, ServerPlayer player) {
            super(fair, player, 12, 45 * 20);
        }

        @Override
        protected void begin() {
            for (int i = 0; i < 6; i++) {
                release();
            }
        }

        private void release() {
            double angle = random.nextDouble() * Math.PI * 2;
            add(Kind.FIREFLY, middle.add(Math.cos(angle) * 7, 1 + random.nextDouble() * 1.5, Math.sin(angle) * 7), random.nextBoolean() ? 0xC8FF6A : 0xB08AFF, 0);
        }

        @Override
        protected void play() {
            for (Token fly : tokens()) {
                Vec3 at = fly.position();
                Vec3 away = at.subtract(player.position().add(0, 1, 0));
                if (away.length() < 1.3) {
                    caught(fly);
                    if (isOver()) {
                        return;
                    }
                    continue;
                }
                Vec3 pull = middle.add(0, 1.6, 0).subtract(at).scale(0.006);
                Vec3 fear = away.length() < 4 ? away.normalize().scale(0.03) : Vec3.ZERO;
                Vec3 whim = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian()).scale(0.03);
                fly.motion = fly.motion.scale(0.92).add(pull).add(fear).add(whim);
                if (fly.motion.length() > 0.26) {
                    fly.motion = fly.motion.normalize().scale(0.26);
                }
                Vec3 to = at.add(fly.motion);
                fly.setPos(to.x, Mth.clamp(to.y, middle.y + 0.5, middle.y + 2.8), to.z);
            }
        }

        private void caught(Token fly) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, fly.position(), 1.2F, 0.8F + score() * 0.08F);
            burst(ParticleTypes.GLOW, fly.position(), 10, 0.2);
            fly.discard();
            point();
            if (!isOver()) {
                release();
            }
        }

        @Override
        protected void hit(Token token, Entity with) {
            if (with == player) {
                caught(token);
            }
        }
    }

    /** Cindária: ficar no círculo sem ser tocado pelas brasas. Elas não machucam, mas contam. */
    static final class Embers extends Game {
        private static final int FALL = 26;
        private static final int CHANCES = 3;
        private int burned;

        Embers(Fair fair, ServerPlayer player) {
            super(fair, player, 30, 30 * 20);
        }

        @Override
        protected void begin() {}

        @Override
        protected void play() {
            if (time % 20 == 19) {
                point();
            }
            int pace = Math.max(3, 9 - time / 90);
            if (time % pace == 0) {
                boolean aimed = random.nextInt(3) == 0;
                double angle = random.nextDouble() * Math.PI * 2;
                double reach = Math.sqrt(random.nextDouble()) * (RADIUS - 1.5);
                Vec3 at = aimed ? new Vec3(player.getX(), middle.y, player.getZ()) : middle.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);
                add(Kind.EMBER, at, 0xFF7A2A, 0);
            }
            for (Token ember : tokens()) {
                ember.setPower(ember.tickCount / (float) FALL);
                if (ember.tickCount >= FALL) {
                    burst(ParticleTypes.LAVA, ember.position().add(0, 0.2, 0), 5, 0.3);
                    sound(SoundEvents.FIRECHARGE_USE, ember.position(), 0.3F, 1.3F);
                    if (player.position().subtract(ember.position()).horizontalDistance() < 1.5 && player.getY() < middle.y + 2) {
                        scorched();
                    }
                    ember.discard();
                }
            }
            if (player.position().subtract(middle).horizontalDistance() > RADIUS) {
                player.displayClientMessage(Component.translatable("festival.minesla.outside"), true);
                if (time > 40) {
                    finish(End.LOST);
                }
            }
        }

        private void scorched() {
            burned++;
            sound(SoundEvents.PLAYER_HURT_ON_FIRE, player.position(), 0.6F, 1.2F);
            player.sendSystemMessage(Component.translatable("festival.minesla.burned", burned, CHANCES));
            if (burned >= CHANCES) {
                finish(End.LOST);
            }
        }
    }

    /** Estelária: repetir a ordem em que as estrelas acenderam. */
    static final class Stars extends Game {
        private static final int[] COLORS = {0xFF6A7A, 0xFFD84A, 0x6AE8A0, 0x6AB8FF, 0xD08AFF};
        private static final int LONGEST = 6;
        private static final int BEAT = 14;
        private final int[] order = new int[LONGEST];
        private int length = 3;
        private int shown;
        private int given;
        private int wait = 10;
        private int lastHit;

        Stars(Fair fair, ServerPlayer player) {
            super(fair, player, LONGEST - 2, 75 * 20);
        }

        /** A ordem que vale agora. */
        int[] order() {
            return java.util.Arrays.copyOf(order, length);
        }

        @Override
        protected void begin() {
            for (int i = 0; i < COLORS.length; i++) {
                double angle = Math.PI * 2 * i / COLORS.length - Math.PI / 2;
                add(Kind.STAR, middle.add(Math.cos(angle) * 4.5, 0.9, Math.sin(angle) * 4.5), COLORS[i], i);
            }
            shuffle();
        }

        private void shuffle() {
            for (int i = 0; i < LONGEST; i++) {
                order[i] = random.nextInt(COLORS.length);
            }
            shown = 0;
            given = 0;
            wait = 24;
        }

        private void light(int star) {
            for (Token token : tokens()) {
                if (token.index == star) {
                    token.setPower(1);
                    sound(SoundEvents.NOTE_BLOCK_CHIME.value(), token.position(), 1.2F, (float) Math.pow(2, (star * 3 - 4) / 12.0));
                    burst(ParticleTypes.END_ROD, token.position().add(0, 0.7, 0), 6, 0.2);
                }
            }
        }

        @Override
        protected void play() {
            for (Token token : tokens()) {
                token.setPower(Math.max(0, token.power() - 0.09F));
            }
            if (--wait <= 0 && shown < length) {
                light(order[shown++]);
                wait = BEAT;
                if (shown == length) {
                    player.sendSystemMessage(Component.translatable("festival.minesla.stars.turn", length));
                }
            }
        }

        @Override
        protected void hit(Token token, Entity with) {
            // Um golpe com duas armas acerta duas vezes, mas é um toque só.
            if (shown < length || wait > BEAT - 4 || time - lastHit < 5) {
                return;
            }
            lastHit = time;
            light(token.index);
            if (token.index != order[given]) {
                sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), middle, 1.5F, 0.6F);
                finish(End.LOST);
            } else if (++given == length) {
                point();
                if (!isOver()) {
                    length++;
                    shuffle();
                }
            }
        }
    }
}

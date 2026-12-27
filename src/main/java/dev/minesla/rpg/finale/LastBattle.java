package dev.minesla.rpg.finale;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * A batalha dos seis reinos contra o Dragão do Vazio, da reunião no trono até a volta. Só existe uma por vez e nada dela é salvo. Quem cai
 * acorda em Estelária com os itens, e a luta só se perde quando todos caem.
 */
public final class LastBattle {
    public static final int SOLDIERS_EACH = 10;
    private static final int ACTIVE_EACH = 2;
    private static final int REINFORCE = 100;
    private static final int FLIGHT = 300;
    private static final int GATE_LIFE = 300;
    private static final float DOME = 5;
    private static final float FALL_HURT = 0.15F;
    private static final float RALLY = 1.25F;

    private enum Phase { COUNCIL, RISE, FIGHT, FALL }

    private static @Nullable LastBattle current;

    private final ServerLevel level;
    private final Arena arena;
    private final List<ServerPlayer> party;
    private final int strength;
    private @Nullable Council council;
    private @Nullable GroupScene scene;
    private Phase phase = Phase.COUNCIL;
    private int age;
    private int quiet;
    private boolean won;

    private final Map<Country, Monarch> kings = new EnumMap<>(Country.class);
    private final Map<Country, Integer> reserves = new EnumMap<>(Country.class);
    private final List<Soldier> soldiers = new ArrayList<>();
    private final ServerBossEvent army = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
    private @Nullable VoidDragon dragon;

    private final List<Boon> domes = new ArrayList<>();
    private @Nullable Boon healing;
    private @Nullable Boon gateIn;
    private @Nullable Boon gateOut;
    private final Map<UUID, Boon> rallied = new HashMap<>();
    private final Map<UUID, Integer> crossed = new HashMap<>();
    private final Map<Country, Integer> readyAt = new EnumMap<>(Country.class);
    private Vec3 fallCenter = Arena.CENTER;
    private float fallYaw;

    private LastBattle(ServerLevel level, List<ServerPlayer> party) {
        this.level = level;
        this.party = new ArrayList<>(party);
        arena = new Arena(level);
        strength = Math.clamp((int) (party.stream().mapToInt(player -> StatService.get(player).level()).max().orElse(1) * 0.9F), 40, 270);
        for (Country country : Country.values()) {
            reserves.put(country, SOLDIERS_EACH);
        }
        army.setVisible(false);
    }

    public static @Nullable LastBattle current() {
        return current;
    }

    public static void clear() {
        current = null;
    }

    public static boolean isInParty(Player player) {
        return current != null && current.party.stream().anyMatch(each -> each.getUUID().equals(player.getUUID()));
    }

    /**
     * Começa tudo.
     *
     * @param host o rei Orin no trono, para a reunião, ou {@code null} para ir direto à arena
     */
    public static boolean start(List<ServerPlayer> party, @Nullable Citizen host) {
        if (current != null || party.isEmpty()) {
            return false;
        }
        ServerLevel level = Arena.level(party.getFirst().server);
        if (level == null) {
            return false;
        }
        LastBattle battle = new LastBattle(level, party);
        current = battle;
        if (host != null) {
            battle.council = new Council(host, battle.party, battle.strength);
        }
        return true;
    }

    // De um lado para o outro

    public static void tick(MinecraftServer server) {
        if (current != null) {
            current.tick();
        }
        ServerLevel arena = server.getTickCount() % 20 == 0 ? Arena.level(server) : null;
        if (arena != null) {
            for (ServerPlayer player : List.copyOf(arena.players())) {
                if (!isInParty(player) && !player.isSpectator() && !player.isCreative() && player.isAlive()) {
                    sendHome(player);
                }
            }
        }
    }

    private void tick() {
        party.removeIf(player -> player.hasDisconnected() || player.isRemoved());
        if (party.isEmpty()) {
            lose();
            return;
        }
        age++;
        boolean ready = arena.build();
        switch (phase) {
            case COUNCIL -> {
                if ((council == null || council.tick(party)) && ready) {
                    if (council != null) {
                        council.close();
                    }
                    rise();
                }
            }
            case RISE -> riseTick();
            case FIGHT -> fight();
            case FALL -> fallTick();
        }
    }

    /** Todos na arena, e o dragão ainda na escuridão. */
    private void rise() {
        phase = Phase.RISE;
        List<Integer> actors = new ArrayList<>();
        for (Country country : Country.values()) {
            Monarch king = ModEntities.MONARCH.get().create(level);
            double side = (country.ordinal() - 2.5) * 5;
            Vec3 at = GroupScene.local(Arena.CENTER, 0, -45 + Math.abs(side) * 0.25, side, 0);
            king.moveTo(at.x, at.y, at.z, 0, 0);
            king.become(country, strength);
            king.walkTo(at, 1);
            level.addFreshEntity(king);
            kings.put(country, king);
            actors.add(king.getId());
            for (int i = 0; i < ACTIVE_EACH; i++) {
                send(country, GroupScene.local(Arena.CENTER, 0, -49, side + i * 1.8 - 0.9, 0));
            }
        }
        dragon = VoidDragon.enter(level, this, Arena.CENTER, Arena.RADIUS);
        dragon.stage(GroupScene.local(Arena.CENTER, 0, 78, 0, -46));
        actors.add(dragon.getId());
        scene = GroupScene.start(GroupScene.Kind.RISE, level, party, Arena.CENTER, 0, actors);
    }

    private void riseTick() {
        int now = scene.age();
        if (now == 20) {
            kings.get(Country.ESTELARIA).say("dark");
        }
        if (now == 40) {
            dragon.glide(GroupScene.local(Arena.CENTER, 0, 62, 0, 34), 1.5);
            dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 9, 0.5F);
        }
        if (now > 40 && now < 170 && now % 14 == 0) {
            dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 9, 0.55F);
        }
        if (now == 118) {
            dragon.glide(Arena.CENTER.add(0, 0, 8), 1.1);
        }
        if (now == 186) {
            touchDown();
        }
        if (now == 200) {
            dragon.begin(DragonMove.ROAR);
        }
        if (now == 214) {
            kings.values().forEach(king -> king.pose(Gesture.RAISE, 50));
            kings.get(Country.NEVARIA).say("stand");
        }
        if (scene.tick(party)) {
            scene = null;
            GroupScene.end(party);
            touchDown();
            beginFight();
        }
    }

    private void touchDown() {
        if (dragon.isStaged() && dragon.mode() == VoidDragon.Mode.FLY) {
            dragon.landNow(Arena.CENTER.add(0, 0, 8));
        }
    }

    private void beginFight() {
        phase = Phase.FIGHT;
        age = 0;
        dragon.release();
        dragon.setPersistenceRequired();
        for (Monarch king : kings.values()) {
            king.setPeaceful(false);
            readyAt.put(king.country(), 200 + king.country().ordinal() * 70);
        }
        army.setVisible(true);
        party.forEach(army::addPlayer);
        station();
        tell(Component.translatable("finale.minesla.begin").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Onde cada um espera quando não alcança o dragão. */
    private void station() {
        for (Monarch king : kings.values()) {
            king.walkTo(ring(king.country().ordinal() * 60, 30), 1.1);
        }
        for (int i = 0; i < soldiers.size(); i++) {
            soldiers.get(i).stationAt(ring(i * 30 + 15, 24));
        }
    }

    private static Vec3 ring(double degrees, double away) {
        return Arena.CENTER.add(Vec3.directionFromRotation(0, (float) degrees).scale(away));
    }

    private void send(Country country, Vec3 at) {
        int left = reserves.get(country);
        if (left == 0) {
            return;
        }
        reserves.put(country, left - 1);
        Soldier soldier = ModEntities.SOLDIER.get().create(level);
        soldier.moveTo(at.x, at.y, at.z, 0, 0);
        soldier.become(country, Soldier.Duty.ALLY, 0, strength * 4 / 5, SOLDIERS_EACH - left + country.ordinal());
        level.addFreshEntity(soldier);
        soldiers.add(soldier);
    }

    private int armySize() {
        return soldiers.size() + reserves.values().stream().mapToInt(Integer::intValue).sum();
    }

    // A luta

    private void fight() {
        if (dragon.isRemoved() && !won) {
            lose();
            return;
        }
        soldiers.removeIf(soldier -> !soldier.isAlive() || soldier.isRemoved());
        if (age % REINFORCE == 0) {
            for (Country country : Country.values()) {
                if (soldiers.stream().filter(soldier -> soldier.country() == country).count() < ACTIVE_EACH && reserves.get(country) > 0) {
                    Vec3 at = ring(country.ordinal() * 60 + 20, 38);
                    send(country, at);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 40, 0.4, 0.8, 0.4, 0.05);
                }
            }
            station();
            level.getEntitiesOfClass(AbstractArrow.class, new AABB(Arena.CENTER, Arena.CENTER).inflate(80), arrow -> arrow.tickCount > 80 && !(arrow.getOwner() instanceof Player))
                    .forEach(Entity::discard);
        }
        if (age % 10 == 0) {
            army.setName(Component.translatable("finale.minesla.army", armySize(), SOLDIERS_EACH * Country.values().length));
            army.setProgress(Math.clamp(armySize() / (float) (SOLDIERS_EACH * Country.values().length), 0, 1));
        }
        if (arena.isCrumbling()) {
            arena.crumbleMore();
        }
        catchFallen();
        help();
        gates();
        heal();
        rallied.values().removeIf(Entity::isRemoved);
        rallied.forEach((id, boon) -> {
            Player player = level.getPlayerByUUID(id);
            if (player != null) {
                boon.setPos(player.position());
            }
        });
    }

    /** O portal de Orin devolve quem cai, e o susto custa um pouco de vida. */
    private void catchFallen() {
        for (ServerPlayer player : party) {
            if (player.level() == level && player.getY() < Arena.FLOOR - 14 && !player.isSpectator()) {
                Vec3 back = Arena.inside(player.position(), 30);
                player.teleportTo(level, back.x, back.y + 0.2, back.z, player.getYRot(), 0);
                player.fallDistance = 0;
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                player.setHealth(Math.max(1, player.getHealth() - player.getMaxHealth() * FALL_HURT));
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, back.x, back.y + 1, back.z, 60, 0.4, 0.9, 0.4, 0.1);
                sound(back, SoundEvents.ENDERMAN_TELEPORT, 1, 0.7F);
                player.displayClientMessage(Component.translatable("finale.minesla.caught"), true);
            }
        }
        for (Monarch king : kings.values()) {
            if (king.getY() < Arena.FLOOR - 6) {
                Vec3 back = ring(king.country().ordinal() * 60, 28);
                king.teleportTo(back.x, back.y, back.z);
                king.fallDistance = 0;
            }
        }
        soldiers.stream().filter(soldier -> soldier.getY() < Arena.FLOOR - 14).forEach(Entity::discard);
    }

    private boolean isReady(Country country) {
        Monarch king = kings.get(country);
        return king != null && !king.isKneeling() && age >= readyAt.getOrDefault(country, 0);
    }

    private Monarch use(Country country, int cooldown, Gesture gesture) {
        Monarch king = kings.get(country);
        readyAt.put(country, age + cooldown);
        king.hush();
        king.pose(gesture, 30);
        king.say("help." + level.random.nextInt(2));
        return king;
    }

    /** Cada rei ajuda do seu jeito, quando a ajuda faz sentido. */
    private void help() {
        if (!dragon.isAlive() || age % 5 != 0) {
            return;
        }
        if (dragon.move() == DragonMove.BREATH && dragon.moveAge() < 12 && isReady(Country.NEVARIA)) {
            use(Country.NEVARIA, 500, Gesture.RAISE);
            shield(110);
        }
        if (dragon.mode() == VoidDragon.Mode.FLY && dragon.modeAge() > FLIGHT && dragon.grounded(dragon.center()) && isReady(Country.TROVALIA) && dragon.strikeDown()) {
            use(Country.TROVALIA, 200, Gesture.RAISE);
            Vec3 at = dragon.position().add(0, 6, 0);
            beam(at.add(3, 60, -4), at, School.LIGHTNING, BeamPayload.STRIKE);
            sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, 9, 0.8F);
            sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 6, 0.6F);
        }
        if (dragon.mode() == VoidDragon.Mode.GROUND && isReady(Country.SOLARIA)) {
            Monarch king = use(Country.SOLARIA, 700, Gesture.RAISE);
            Vec3 at = dragon.position().add(0, 6, 0);
            beam(king.getEyePosition(), at, School.FIRE, BeamPayload.RAY);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 160, 4, 3, 4, 0.05);
            sound(at, SoundEvents.FIRECHARGE_USE, 5, 0.6F);
            dragon.scorch(300);
        }
        ServerPlayer hurt = present().stream().filter(player -> player.getHealth() < player.getMaxHealth() * 0.55F).findFirst().orElse(null);
        if (hurt != null && isReady(Country.UMBRALIA)) {
            use(Country.UMBRALIA, 520, Gesture.RAISE);
            healing = Boon.place(level, Boon.Kind.HEALING, floor(hurt.position()), 4.5F, 170, 0);
            sound(hurt.position(), SoundEvents.BEACON_POWER_SELECT, 1.5F, 1.3F);
        }
        if (isReady(Country.CINDARIA)) {
            use(Country.CINDARIA, 900, Gesture.CHEER);
            for (ServerPlayer player : present()) {
                rallied.put(player.getUUID(), Boon.place(level, Boon.Kind.RALLY, player.position(), 1.4F, 300, 0));
                sound(player.position(), SoundEvents.RAID_HORN.value(), 4, 1.2F);
            }
        }
        if (isReady(Country.ESTELARIA) && dragon.mode() == VoidDragon.Mode.GROUND && !present().isEmpty()) {
            use(Country.ESTELARIA, 640, Gesture.RAISE);
            ServerPlayer player = present().get(level.random.nextInt(present().size()));
            Vec3 near = Arena.inside(player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(4)), 42);
            Vec3 behind = Arena.inside(dragon.position().subtract(dragon.forward().scale(16)), 42);
            gateIn = Boon.place(level, Boon.Kind.GATE, near, 1.5F, GATE_LIFE, player.getYRot());
            gateOut = Boon.place(level, Boon.Kind.GATE, behind, 1.5F, GATE_LIFE, dragon.getYRot());
            sound(near, SoundEvents.END_PORTAL_FRAME_FILL, 2, 0.7F);
        }
    }

    private void gates() {
        if (gateIn == null || gateOut == null || gateIn.isRemoved() || gateOut.isRemoved()) {
            return;
        }
        for (ServerPlayer player : present()) {
            if (age < crossed.getOrDefault(player.getUUID(), 0)) {
                continue;
            }
            Boon to = gateIn.covers(player) ? gateOut : gateOut.covers(player) ? gateIn : null;
            if (to != null) {
                crossed.put(player.getUUID(), age + 50);
                player.teleportTo(level, to.getX(), to.getY(), to.getZ(), player.getYRot(), player.getXRot());
                sound(to.position(), SoundEvents.ENDERMAN_TELEPORT, 1, 1.2F);
            }
        }
    }

    private void heal() {
        if (healing == null || healing.isRemoved() || age % 10 != 0) {
            return;
        }
        for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(healing.position(), healing.position()).inflate(5, 3, 5))) {
            if (healing.covers(each) && (each instanceof Player || each instanceof Soldier)) {
                each.heal(each.getMaxHealth() * 0.03F);
                each.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL)
                        .toList().forEach(each::removeEffect);
            }
        }
    }

    // O que o dragão pergunta

    /** O escudo de Isolda segura sopros e explosões, mas não uma mordida. */
    boolean isSheltered(LivingEntity target, boolean ranged) {
        return ranged && domes.stream().anyMatch(dome -> dome.covers(target));
    }

    /** Sem o escudo, o maior golpe do dragão não teria defesa: ele espera Isolda se levantar. */
    boolean canShelter() {
        return kings.containsKey(Country.NEVARIA) && !kings.get(Country.NEVARIA).isKneeling();
    }

    void raiseDomes() {
        use(Country.NEVARIA, 400, Gesture.RAISE);
        kings.get(Country.NEVARIA).say("domes");
        tell(Component.translatable("finale.minesla.domes").withStyle(ChatFormatting.AQUA));
        shield(172);
    }

    /** Um escudo perto de cada jogador, a alguns passos dele. */
    private void shield(int life) {
        domes.removeIf(Entity::isRemoved);
        List<Vec3> placed = new ArrayList<>();
        for (ServerPlayer player : present()) {
            Vec3 away = player.position().subtract(dragon.position()).multiply(1, 0, 1).normalize().yRot(level.random.nextBoolean() ? 0.9F : -0.9F);
            Vec3 at = Arena.inside(player.position().add(away.scale(life > 150 ? 9 : 4)), Arena.CORE - 7);
            if (placed.stream().noneMatch(other -> other.distanceTo(at) < 9)) {
                placed.add(at);
                domes.add(Boon.place(level, Boon.Kind.DOME, at, DOME, life, 0));
                sound(at, SoundEvents.PLAYER_HURT_FREEZE, 2, 0.6F);
                sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, 3, 0.7F);
            }
        }
    }

    float rally(Player player) {
        return rallied.containsKey(player.getUUID()) ? RALLY : 1;
    }

    void stageBegan(int stage) {
        Monarch speaker = kings.get(stage == 2 ? Country.TROVALIA : stage == 3 ? Country.UMBRALIA : Country.CINDARIA);
        if (speaker != null) {
            speaker.say("stage." + stage);
        }
        tell(Component.translatable("finale.minesla.stage." + stage).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (stage >= 3 && !arena.isCrumbling() && dragon.radius() > Arena.CORE + 2) {
            dragon.shrink(Arena.CORE + 2);
            arena.crumble();
            sound(Arena.CENTER, SoundEvents.GENERIC_EXPLODE.value(), 9, 0.4F);
        }
    }

    // O fim

    void dragonFell() {
        won = true;
        phase = Phase.FALL;
        army.removeAllPlayers();
        domes.forEach(Boon::fade);
        dropBoons();
        for (Monster each : level.getEntitiesOfClass(Monster.class, new AABB(Arena.CENTER, Arena.CENTER).inflate(90), other -> other != dragon)) {
            each.discard();
        }
        Vec3 out = dragon.position().subtract(Arena.CENTER).multiply(1, 0, 1);
        fallCenter = new Vec3(dragon.getX(), Arena.CENTER.y, dragon.getZ());
        fallYaw = out.length() < 1 ? 0 : (float) Math.toDegrees(Math.atan2(-out.x, out.z));
        List<Integer> actors = new ArrayList<>();
        for (Monarch king : kings.values()) {
            king.setPeaceful(true);
            king.hush();
            int side = king.country().ordinal() % 2 == 0 ? -1 : 1;
            int row = king.country().ordinal() / 2;
            Vec3 at = GroupScene.local(fallCenter, fallYaw, -25 - row * 1.6, side * (3.4 + row * 1.6 + party.size() * 0.4), 0);
            king.recover();
            king.teleportTo(at.x, at.y, at.z);
            king.walkTo(at, 1);
            actors.add(king.getId());
        }
        for (int i = 0; i < soldiers.size(); i++) {
            Soldier soldier = soldiers.get(i);
            Vec3 at = GroupScene.local(fallCenter, fallYaw, -31, (i - soldiers.size() / 2.0) * 1.5, 0);
            soldier.teleportTo(at.x, at.y, at.z);
            soldier.stationAt(at);
        }
        actors.add(dragon.getId());
        scene = GroupScene.start(GroupScene.Kind.FALL, level, party, fallCenter, fallYaw, actors);
    }

    private void fallTick() {
        int now = scene.age();
        if (now == VoidDragon.DEATH_TICKS + 30) {
            kings.get(Country.SOLARIA).say("won");
        }
        if (now >= VoidDragon.DEATH_TICKS + 30 && (now - VoidDragon.DEATH_TICKS - 30) % 8 == 0) {
            int index = (now - VoidDragon.DEATH_TICKS - 30) / 8;
            if (index < soldiers.size()) {
                soldiers.get(index).setGesture(Gesture.CHEER);
            }
            if (index < kings.size()) {
                List.copyOf(kings.values()).get(index).pose(Gesture.CHEER, 160);
            }
            Vec3 at = GroupScene.local(fallCenter, fallYaw, -22 + level.random.nextInt(10), level.random.nextInt(24) - 12, 9);
            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 60, 0.2, 0.2, 0.2, 0.25);
            sound(at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3, 0.9F + level.random.nextFloat() * 0.3F);
        }
        if (now == VoidDragon.DEATH_TICKS + 110) {
            kings.get(Country.ESTELARIA).say("won");
        }
        if (scene.tick(party)) {
            List<ServerPlayer> heroes = List.copyOf(party);
            close();
            GroupScene.end(heroes);
            for (ServerPlayer hero : heroes) {
                sendHome(hero);
                Alliance.reward(hero);
            }
        }
    }

    private void lose() {
        List<ServerPlayer> left = List.copyOf(party);
        close();
        left.forEach(LastBattle::sendHome);
    }

    private void dropBoons() {
        if (healing != null) {
            healing.fade();
        }
        if (gateIn != null) {
            gateIn.fade();
            gateOut.fade();
        }
        rallied.values().forEach(Boon::fade);
        rallied.clear();
    }

    /** Tira tudo da arena. Também usado pelo comando que cancela a batalha. */
    private void close() {
        current = null;
        if (council != null) {
            council.close();
        }
        army.removeAllPlayers();
        dropBoons();
        domes.forEach(Entity::discard);
        kings.values().forEach(Entity::discard);
        soldiers.forEach(Entity::discard);
        if (dragon != null && !dragon.isRemoved()) {
            dragon.discard();
        }
        arena.hold(false);
    }

    /** Encerra a batalha para quem usou o comando. */
    public static boolean stop() {
        if (current == null) {
            return false;
        }
        List<ServerPlayer> party = List.copyOf(current.party);
        if (current.scene != null || current.council != null && current.phase == Phase.COUNCIL) {
            GroupScene.end(party);
        }
        current.lose();
        return true;
    }

    /** Leva o dragão ao começo de uma etapa; a quinta é a queda. Para os comandos. */
    public static boolean advance(int stage) {
        if (current == null || current.phase != Phase.FIGHT) {
            return false;
        }
        VoidDragon dragon = current.dragon;
        if (stage > 4) {
            dragon.kill();
        } else {
            dragon.setHealth(dragon.getMaxHealth() * (stage == 1 ? 1 : (5 - stage) / 4F - 0.01F));
        }
        return true;
    }

    /** O pátio do castelo de Estelária, diante da porta. */
    static void sendHome(ServerPlayer player) {
        Site site = Festival.capital(player.server, Country.ESTELARIA);
        ServerLevel home = player.server.getLevel(Country.ESTELARIA.dimension);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (site == null || home == null) {
            BlockPos spawn = player.server.overworld().getSharedSpawnPos();
            player.teleportTo(player.server.overworld(), spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
            return;
        }
        Vec2 gate = CityPlan.castleGate(site);
        BlockPos at = CityPlan.of(site).floor((int) gate.x, (int) gate.y + 6).above();
        player.teleportTo(home, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
    }

    // Ajudas pequenas

    /** Quem ainda está de pé na arena. */
    private List<ServerPlayer> present() {
        return party.stream().filter(player -> player.level() == level && player.isAlive() && !player.isSpectator()).toList();
    }

    private Vec3 floor(Vec3 at) {
        return new Vec3(at.x, Arena.CENTER.y, at.z);
    }

    private void tell(Component text) {
        party.forEach(player -> player.sendSystemMessage(text));
    }

    private void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    private void beam(Vec3 from, Vec3 to, School school, int style) {
        PacketDistributor.sendToPlayersInDimension(level, new BeamPayload(from, to, school, style));
    }

    // Para os comandos, os testes e as demonstrações

    public @Nullable VoidDragon dragon() {
        return dragon;
    }

    public boolean isFighting() {
        return phase == Phase.FIGHT;
    }

    public int soldiersLeft() {
        return armySize();
    }

    public @Nullable Monarch king(Country country) {
        return kings.get(country);
    }

    public List<ServerPlayer> party() {
        return List.copyOf(party);
    }

    /** Pula a cena em andamento para todos. */
    public void skipAll() {
        party.forEach(LastBattle::skip);
    }

    public static void skip(ServerPlayer player) {
        if (current != null) {
            GroupScene now = current.scene != null ? current.scene : current.phase == Phase.COUNCIL && current.council != null ? current.council.scene() : null;
            if (now != null) {
                now.skip(player);
            }
        }
    }

    private boolean isScene() {
        return scene != null || phase == Phase.COUNCIL;
    }

    // Eventos

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (current != null && event.getEntity() instanceof ServerPlayer player && isInParty(player) && current.isScene()) {
            event.setCanceled(true);
        }
    }

    /** Ninguém morre de verdade nesta luta: quem cai acorda em Estelária com tudo o que tinha. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LastBattle battle = current;
        if (battle == null || !(event.getEntity() instanceof ServerPlayer player) || player.level() != battle.level || !isInParty(player)) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        battle.party.remove(player);
        battle.army.removePlayer(player);
        Alliance.fell(player);
        sendHome(player);
        player.sendSystemMessage(Component.translatable(battle.party.isEmpty() ? "finale.minesla.lost" : "finale.minesla.fallen").withStyle(ChatFormatting.RED));
        // A lista vazia encerra a batalha no próximo tick, fora do meio deste golpe.
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (current != null && event.getEntity() instanceof ServerPlayer player && isInParty(player)) {
            if (current.phase == Phase.FIGHT) {
                Alliance.fell(player);
            } else if (current.phase == Phase.FALL) {
                Alliance.reward(player);
            }
            current.party.removeIf(each -> each.getUUID().equals(player.getUUID()));
        }
    }
}

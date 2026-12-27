package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A praça em festa: mastro com luzes, barracas, banda, gente dançando e o espaço do jogo. Tudo some quando ninguém está por perto. */
public final class Fair {
    static final int COINS = 150;
    static final int REPUTATION = 10;
    /** As barracas ficam em fila, de frente para o sul: comida da festa, bebidas, novidades e a cozinha de todo dia. */
    static final int STALLS = 4;

    private final ServerLevel level;
    private final Country country;
    private final CityPlan plan;
    private final Vec3 center;
    private final Look look;
    private final List<Entity> things = new ArrayList<>();
    private final List<Soldier> dancers = new ArrayList<>();
    private final List<Soldier> band = new ArrayList<>();
    private final Vec3 stage;
    private @Nullable Game game;
    private int time;

    /** As cores e os materiais de cada festa. */
    private record Look(Block first, Block second, Block wood, Block light, List<String> regional) {
        static Look of(Country country) {
            return switch (country) {
                case NEVARIA -> new Look(Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SEA_LANTERN, List.of("northern_stew", "honey_bread"));
                case TROVALIA -> new Look(Blocks.ORANGE_WOOL, Blocks.CYAN_WOOL, Blocks.STRIPPED_OAK_LOG, Blocks.OCHRE_FROGLIGHT, List.of("meat_pie", "silver_cheese", "fruit_juice"));
                case SOLARIA -> new Look(Blocks.YELLOW_WOOL, Blocks.RED_WOOL, Blocks.STRIPPED_ACACIA_LOG, Blocks.SHROOMLIGHT, List.of("spiced_skewer", "golden_rice", "date_sweet"));
                case UMBRALIA -> new Look(Blocks.PURPLE_WOOL, Blocks.LIME_WOOL, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.PEARLESCENT_FROGLIGHT, List.of("mushroom_soup", "purple_jelly"));
                case CINDARIA -> new Look(Blocks.RED_WOOL, Blocks.BLACK_WOOL, Blocks.STRIPPED_CRIMSON_STEM, Blocks.SHROOMLIGHT, List.of("ember_steak", "stuffed_pepper", "charcoal_bread"));
                case ESTELARIA -> new Look(Blocks.WHITE_WOOL, Blocks.MAGENTA_WOOL, Blocks.STRIPPED_CHERRY_LOG, Blocks.SEA_LANTERN, List.of("star_fruit", "moon_cake", "nectar"));
            };
        }
    }

    Fair(ServerLevel level, Site site) {
        this.level = level;
        this.country = site.country();
        this.plan = CityPlan.of(site);
        this.center = ground(site.x() + 0.5, site.z() + 0.5);
        this.look = Look.of(country);
        this.stage = at(-20, 9);
        pole();
        for (int i = 0; i < STALLS; i++) {
            stall(at(-30 + i * 6, -4), i);
        }
        stage();
        arena(at(24, 8));
        people();
    }

    /** A comida que só existe na festa daquele reino. */
    public static String food(Country country) {
        return country.id() + "_feast";
    }

    /** O enfeite que se ganha no jogo daquele reino. */
    public static String prize(Country country) {
        return country.id() + "_keepsake";
    }

    public ServerLevel level() {
        return level;
    }

    public Vec3 center() {
        return center;
    }

    public Vec3 arena() {
        return at(24, 8);
    }

    public @Nullable Game game() {
        return game;
    }

    Vec3 ground(double x, double z) {
        return new Vec3(x, plan.floor((int) Math.floor(x), (int) Math.floor(z)).getY() + 1, z);
    }

    private Vec3 at(double dx, double dz) {
        return ground(center.x + dx, center.z + dz);
    }

    // Enfeites

    private void prop(BlockState state, Vec3 middle, float x, float y, float z, Quaternionf turn) {
        add(new Prop(level, state, middle, new Vector3f(x, y, z), turn));
    }

    private void prop(Block block, Vec3 middle, float x, float y, float z) {
        prop(block.defaultBlockState(), middle, x, y, z, new Quaternionf());
    }

    /** Uma peça de decoração do mod, no tamanho dela. */
    private void decor(String id, Vec3 middle, float size, Direction facing) {
        BlockState state = DecorBlocks.get(id).defaultBlockState();
        prop(state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.setValue(HorizontalDirectionalBlock.FACING, facing) : state, middle, size, size, size, new Quaternionf());
    }

    private void add(Entity entity) {
        level.addFreshEntity(entity);
        things.add(entity);
    }

    /** O mastro no meio, com fitas e fios de luzes até oito postes. */
    private void pole() {
        Vec3 foot = at(0, 9);
        prop(look.wood, foot, 1.8F, 0.6F, 1.8F);
        for (int i = 0; i < 5; i++) {
            prop(i % 2 == 0 ? look.first : look.second, foot.add(0, 0.6 + i * 2, 0), 0.5F, 2, 0.5F);
        }
        prop(look.light, foot.add(0, 10.6, 0), 1.1F, 1.1F, 1.1F);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2 * (i + 0.5) / 8;
            Vec3 post = at(Math.cos(angle) * 10, 9 + Math.sin(angle) * 10);
            prop(look.wood, post, 0.3F, 4.2F, 0.3F);
            prop(i % 2 == 0 ? look.first : look.second, post.add(0, 4.2, 0), 0.5F, 0.5F, 0.5F);
            for (int j = 1; j < 5; j++) {
                double t = j / 5.0;
                Vec3 hang = foot.add(0, 10.4, 0).lerp(post.add(0, 4.4, 0), t).subtract(0, Math.sin(Math.PI * t) * 1.3, 0);
                prop(j % 2 == 0 ? look.light : i % 2 == 0 ? look.first : look.second, hang, 0.32F, 0.32F, 0.32F);
            }
        }
    }

    private void stall(Vec3 front, int number) {
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                prop(look.wood, front.add(x * 2.1, 0, z * 1.2), 0.22F, z > 0 ? 2.7F : 3.3F, 0.22F);
            }
        }
        // A lona cai para a frente, em cinco listras.
        Quaternionf slope = new Quaternionf().rotateX(0.23F);
        for (int i = 0; i < 5; i++) {
            Block cloth = i % 2 == 1 ? Blocks.WHITE_WOOL : number % 2 == 0 ? look.first : look.second;
            if (i % 2 == 0 && cloth == Blocks.WHITE_WOOL) {
                cloth = look.first == Blocks.WHITE_WOOL ? look.second : look.first;
            }
            prop(cloth.defaultBlockState(), front.add(-1.84 + i * 0.92, 2.98, 0), 0.92F, 0.12F, 3.1F, slope);
        }
        prop(look.wood.defaultBlockState().trySetValue(RotatedPillarBlock.AXIS, Direction.Axis.X), front.add(0, 0, 1), 4.2F, 1, 0.8F, new Quaternionf());
        String[] wares = switch (number) {
            case 0 -> new String[] {"plate", "fruit_bowl", "plate"};
            case 1 -> new String[] {"beer", "bottles", "red_wine"};
            case 2 -> new String[] {"nevaria_keepsake", "book_pile", "scrolls"};
            default -> new String[] {"bread_basket", "cheese_board", "fruit_bowl"};
        };
        for (int i = 0; i < wares.length; i++) {
            if (DecorBlocks.ids().contains(wares[i])) {
                decor(wares[i], front.add(-1.4 + i * 1.4, 1, 1), 0.85F, Direction.SOUTH);
            }
        }
        prop(look.light, front.add(1.9, 2.1, 1.2), 0.35F, 0.35F, 0.35F);
    }

    private void stage() {
        prop(look.wood.defaultBlockState().trySetValue(RotatedPillarBlock.AXIS, Direction.Axis.X), stage, 8, 0.12F, 4, new Quaternionf());
        for (int x = -1; x <= 1; x += 2) {
            prop(look.first, stage.add(x * 3.8, 0, 1.8), 0.35F, 4, 0.35F);
            prop(look.light, stage.add(x * 3.8, 4, 1.8), 0.7F, 0.7F, 0.7F);
            prop(Blocks.NOTE_BLOCK, stage.add(x * 2.8, 0.12, -1.2), 0.8F, 0.8F, 0.8F);
        }
        for (int i = 0; i < 6; i++) {
            prop(i % 2 == 0 ? look.first : look.second, stage.add(-3.1 + i * 1.25, 3 - Math.sin(Math.PI * i / 5) * 0.4, 1.8), 1.1F, 0.9F, 0.1F);
        }
    }

    /** Um círculo de luzinhas marca o espaço do jogo. */
    private void arena(Vec3 middle) {
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2 * i / 16;
            Vec3 at = ground(middle.x + Math.cos(angle) * (Game.RADIUS + 0.6), middle.z + Math.sin(angle) * (Game.RADIUS + 0.6));
            prop(i % 4 == 0 ? look.light : i % 2 == 0 ? look.first : look.second, at, 0.5F, i % 4 == 0 ? 0.8F : 0.35F, 0.5F);
        }
        if (country == Country.TROVALIA) {
            prop(Blocks.CUT_COPPER, middle, 2.4F, 0.4F, 2.4F);
            prop(Blocks.COPPER_BLOCK, middle.add(0, 0.4, 0.9), 0.35F, 9.6F, 0.35F);
            prop(Blocks.GOLD_BLOCK, middle.add(0, 1.9 + Games.Thunder.MAST * 0.82, 0.9), 0.7F, 0.25F, 0.7F);
            prop(Blocks.LIGHTNING_ROD, middle.add(0, 10, 0.9), 1, 1, 1);
        }
    }

    // Gente

    private Soldier person(Duty duty, Vec3 at, float yaw, int number) {
        Soldier person = ModEntities.SOLDIER.get().create(level);
        person.moveTo(at.x, at.y, at.z, yaw, 0);
        person.setYBodyRot(yaw);
        person.setYHeadRot(yaw);
        // O número da unidade separa os limites de compra de cada barraca.
        person.become(country, duty, number, 20, number);
        add(person);
        return person;
    }

    private void people() {
        for (int i = 0; i < STALLS; i++) {
            person(Duty.CHEF, at(-30 + i * 6, -4).subtract(0, 0, 0.3), 0, i);
        }
        person(Duty.HOST, at(12, 3), 45, 1);
        ItemStack[] instruments = {new ItemStack(Items.GOAT_HORN), new ItemStack(Items.BELL), new ItemStack(Items.STICK)};
        for (int i = 0; i < 3; i++) {
            Soldier musician = person(Duty.MUSICIAN, stage.add(-2 + i * 2, 0, 0.4), 180, i);
            musician.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, instruments[i]);
            band.add(musician);
        }
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2 * i / 8;
            dancers.add(person(Duty.REVELER, at(Math.cos(angle) * 4.5, 9 + Math.sin(angle) * 4.5), 0, i));
        }
    }

    void tick() {
        time++;
        Songs.play(level, country, stage, time);
        if (time % 8 == 0) {
            dance();
        }
        // De noite, fogos de vez em quando.
        if (time % 260 == 100 && !level.isDay()) {
            firework(at(-24 + level.random.nextInt(48), 14));
        }
        if (game != null) {
            game.tick();
            if (game.isOver()) {
                over(game);
                game = null;
            }
        }
    }

    /** Todos giram devagar em volta do mastro, pulando no ritmo. */
    private void dance() {
        double turn = time * 0.012;
        for (int i = 0; i < dancers.size(); i++) {
            Soldier dancer = dancers.get(i);
            double angle = Math.PI * 2 * i / dancers.size() + turn;
            Vec3 to = at(Math.cos(angle) * 4.5, 9 + Math.sin(angle) * 4.5);
            dancer.stationAt(to);
            dancer.setGesture((time / 24 + i) % 3 == 0 ? Gesture.CHEER : Gesture.NONE);
            if ((time / 8 + i) % 4 == 0 && dancer.onGround()) {
                dancer.getJumpControl().jump();
            }
        }
        for (int i = 0; i < band.size(); i++) {
            band.get(i).setGesture((time / 8 + i) % 2 == 0 ? i == 0 ? Gesture.DRINK : Gesture.REACH : i == 0 ? Gesture.DRINK : Gesture.GUARD);
        }
        if (time % 24 == 0) {
            level.sendParticles(ParticleTypes.NOTE, stage.x, stage.y + 2.6, stage.z, 3, 2, 0.3, 0.5, 1);
        }
    }

    private void firework(Vec3 at) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion.Shape shape = FireworkExplosion.Shape.values()[level.random.nextInt(3)];
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(shape, it.unimi.dsi.fastutil.ints.IntList.of(country.color, 0xFFFFFF),
                it.unimi.dsi.fastutil.ints.IntList.of(country.color), true, true))));
        level.addFreshEntity(new FireworkRocketEntity(level, at.x, at.y + 1, at.z, rocket));
    }

    void close() {
        things.forEach(Entity::discard);
        if (game != null) {
            game.finish(Game.End.LEFT);
        }
    }

    // Jogo

    /** Começa uma partida, se ninguém estiver jogando. */
    public boolean start(ServerPlayer player) {
        if (game != null) {
            return false;
        }
        game = Game.of(country, this, player);
        // Quem corre pela praça sai de onde está; os outros vão para o meio do círculo.
        if (country != Country.SOLARIA) {
            Vec3 spot = country == Country.TROVALIA ? arena().add(0, 0, -2.2) : arena();
            player.teleportTo(level, spot.x, spot.y, spot.z, country == Country.TROVALIA ? 0 : player.getYRot(), 0);
        }
        player.sendSystemMessage(Component.translatable("festival.minesla.rules." + country.id()));
        return true;
    }

    static boolean hasPrize(ServerPlayer player, Country country) {
        return Journey.get(player).count("festival:" + country.id(), Journey.today(player)) > 0;
    }

    private void over(Game finished) {
        ServerPlayer player = finished.player();
        if (finished.end() != Game.End.WON) {
            player.sendSystemMessage(Component.translatable(finished.end() == Game.End.LEFT ? "festival.minesla.left" : "festival.minesla.lost"));
            return;
        }
        for (int i = 0; i < 3; i++) {
            firework(arena().add(i * 3 - 3, 0, 0));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1);
        if (hasPrize(player, country)) {
            player.sendSystemMessage(Component.translatable("festival.minesla.again"));
            return;
        }
        ItemStack prize = new ItemStack(BuiltInRegistries.ITEM.get(Minesla.id(prize(country))));
        Journey.change(player, before -> before.withCoins(COINS).counted("festival:" + country.id(), 1, Journey.today(player)));
        Reputation.add(player, country, REPUTATION);
        player.sendSystemMessage(Component.translatable("festival.minesla.won", prize.getHoverName(), COINS));
        player.getInventory().placeItemBackInInventory(prize);
    }

    // Barracas

    List<Goods> goods(int stall) {
        List<Goods> goods = new ArrayList<>();
        switch (stall) {
            case 0 -> goods.add(new Goods(Minesla.id(food(country)), 1, 24));
            case 1 -> {
                for (String drink : new String[] {"beer", "mead", "cider", "red_wine", "hot_tea"}) {
                    goods.add(new Goods(Minesla.id(drink), 1, 6));
                }
            }
            case 2 -> {
                goods.add(new Goods(ResourceLocation.withDefaultNamespace("firework_rocket"), 8, 14));
                goods.add(new Goods(Minesla.id("bunting"), 6, 12));
                goods.add(new Goods(Minesla.id(country.id() + "_standard"), 2, 18));
                goods.add(new Goods(ResourceLocation.withDefaultNamespace("cake"), 1, 16));
            }
            default -> look.regional.forEach(food -> goods.add(new Goods(Minesla.id(food), 2, 16)));
        }
        return goods;
    }
}

package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.stats.PlayerStats;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * A vida de aventureiros e procurados em números. Vale igual para quem está longe e para quem virou criatura: a criatura só anda e
 * luta de verdade, e avisa aqui quando chega ou termina. Não conhece o mundo do jogo, só um {@link Realm}.
 */
public final class Life {
    /** A disputa por um contrato com um jogador. */
    public interface Chase {
        /** Onde está o alvo agora, ou {@code null} se o contrato acabou. */
        @Nullable Realm.Place where(String quarry);

        /** O aventureiro chegou primeiro. */
        void won(Hero hero, String quarry);
    }

    public static final int DAY = 24000;
    public static final int INJURED_DAYS = 3;
    private static final int JAILED_DAYS = 5;
    /** Chance de aparecer algo no caminho, a cada trecho de 100 ticks. */
    private static final float OBSTACLE = 0.012F;
    /** Quantas falas existem para cada tipo de serviço. */
    private static final int WORKS = 8;
    private static final int WALKS = 6;
    /** Abaixo deste nível, ninguém entra em dungeon. */
    private static final int DUNGEON_LEVEL = 45;

    private final Realm realm;
    private final RandomSource random;
    private final AdventureData data;
    private final Chase chase;
    private final java.util.function.LongSupplier today;

    public Life(Realm realm, RandomSource random, AdventureData data, Chase chase, java.util.function.LongSupplier today) {
        this.realm = realm;
        this.random = random;
        this.data = data;
        this.chase = chase;
        this.today = today;
    }

    Realm realm() {
        return realm;
    }

    Chase chase() {
        return chase;
    }

    /** Coloca no mundo quem ainda não está. Cada um começa em um ponto diferente do próprio dia. */
    public void settle() {
        for (Hero hero : Hero.values()) {
            if (!data.heroes.containsKey(hero)) {
                Journeyer someone = new Journeyer();
                Realm.Place home = realm.wild(hero.home, random);
                Realm.Place guild = realm.guild(home.x(), home.z());
                someone.x = guild.x();
                someone.z = guild.z();
                someone.stay(Task.RESTING, 200 + random.nextInt(6000));
                data.heroes.put(hero, someone);
            }
        }
        for (Outlaw outlaw : Outlaw.values()) {
            if (!data.outlaws.containsKey(outlaw)) {
                Journeyer someone = new Journeyer();
                Realm.Place den = realm.wild(outlaw.home, random);
                someone.x = den.x();
                someone.z = den.z();
                someone.stay(Task.HIDING, 1000 + random.nextInt(8000));
                data.outlaws.put(outlaw, someone);
            }
        }
        data.setDirty();
    }

    public void pass(Hero hero, int ticks) {
        Journeyer someone = data.heroes.get(hero);
        for (int turn = 0; ticks > 0 && turn < 1000; turn++) {
            if (someone.task == Task.HIRED) {
                someone.left -= ticks;
                return;
            }
            if (!someone.task.isMoving()) {
                int used = Math.min(ticks, Math.max(1, someone.left));
                someone.left -= used;
                ticks -= used;
                if (someone.left <= 0) {
                    finish(hero);
                }
                continue;
            }
            if (someone.task == Task.HUNTING && !track(hero)) {
                continue;
            }
            ticks -= someone.walk(ticks, realm);
            if (someone.distance() < 1) {
                arrive(hero);
            } else if (meetsTrouble(someone)) {
                trouble(someone);
            }
        }
    }

    /** Se algo aparece no caminho neste trecho. Quem volta para casa vai por estradas conhecidas. */
    boolean meetsTrouble(Journeyer someone) {
        return someone.task != Task.RETURNING && random.nextFloat() < OBSTACLE;
    }

    void trouble(Journeyer someone) {
        someone.next = someone.task;
        someone.stay(Task.OBSTACLE, 500 + random.nextInt(700));
    }

    /** Atualiza para onde o alvo disputado foi. Devolve se a disputa continua. */
    boolean track(Hero hero) {
        Journeyer someone = data.heroes.get(hero);
        Realm.Place target = chase.where(someone.quarry);
        if (target == null) {
            goHome(someone);
            return false;
        }
        someone.goalX = target.x();
        someone.goalZ = target.z();
        someone.goal = target.name();
        return true;
    }

    private void goHome(Journeyer someone) {
        someone.quarry = "";
        someone.go(Task.RETURNING, realm.guild(someone.x, someone.z));
    }

    void arrive(Hero hero) {
        Journeyer someone = data.heroes.get(hero);
        switch (someone.task) {
            case HEADING -> someone.stay(Task.WORKING, 2500 + random.nextInt(4000));
            case HUNTING -> someone.stay(Task.WORKING, 2400);
            case EXPLORING -> someone.stay(Task.DONE, 900);
            default -> {
                someone.stay(Task.RESTING, 2500 + random.nextInt(6000));
                String bought = data.pack(hero).shop(hero);
                if (bought != null) {
                    data.tell(today.getAsLong(), "gear", hero.fullName, "#" + Hero.item(bought).getDescriptionId());
                }
            }
        }
        data.setDirty();
    }

    /** O tempo da tarefa acabou, ou a criatura a terminou de verdade. */
    void finish(Hero hero) {
        Journeyer someone = data.heroes.get(hero);
        float skill = (float) hero.level / PlayerStats.MAX_LEVEL;
        switch (someone.task) {
            case OBSTACLE -> {
                if (random.nextFloat() < 0.04F * (1.2F - skill)) {
                    fall(hero, "fell_road");
                } else {
                    someone.resume();
                }
            }
            case WORKING -> {
                if (!someone.quarry.isEmpty()) {
                    contest(hero, someone, skill);
                } else if (random.nextFloat() < 0.14F * (1.1F - skill)) {
                    fall(hero, someone.goal.startsWith("dungeon") ? "fell_dungeon" : "fell_work");
                } else {
                    data.pack(hero).earn(hero, someone.goal.startsWith("dungeon"), random);
                    data.tell(today.getAsLong(), someone.goal.startsWith("dungeon") ? "dungeon" : "work", hero.fullName, "#" + someone.goal);
                    someone.stay(Task.DONE, 400);
                }
            }
            case RESTING -> choose(hero, someone);
            case INJURED -> someone.stay(Task.RESTING, 3000);
            default -> goHome(someone);
        }
        data.setDirty();
    }

    private void contest(Hero hero, Journeyer someone, float skill) {
        String quarry = someone.quarry;
        if (chase.where(quarry) == null) {
            goHome(someone);
        } else if (random.nextFloat() < 0.5F + skill * 0.35F) {
            someone.quarry = "";
            someone.stay(Task.DONE, 400);
            chase.won(hero, quarry);
        } else {
            fall(hero, "fell_contract");
        }
    }

    /** Vencido: acorda na taverna mais próxima e leva dias para sarar. */
    public void fall(Hero hero, String news) {
        Journeyer someone = data.heroes.get(hero);
        Realm.Place inn = realm.inn(someone.x, someone.z);
        if (!news.isEmpty()) {
            data.tell(today.getAsLong(), news, hero.fullName, "#" + (someone.goal.isEmpty() ? inn.name() : someone.goal), "#" + inn.name());
        }
        data.patrons.remove(hero);
        data.pack(hero).lose();
        someone.quarry = "";
        someone.x = inn.x();
        someone.z = inn.z();
        someone.goal = inn.name();
        someone.stay(Task.INJURED, INJURED_DAYS * DAY);
        data.setDirty();
    }

    private void choose(Hero hero, Journeyer someone) {
        float roll = random.nextFloat();
        if (roll < 0.35F && hero.level >= DUNGEON_LEVEL) {
            Realm.Place dungeon = realm.dungeon(someone.x, someone.z, random);
            if (dungeon != null) {
                someone.go(Task.HEADING, dungeon);
                return;
            }
        }
        // De vez em quando muda de país.
        Country here = Country.at(someone.x, someone.z);
        Country country = here == null || random.nextInt(5) == 0 ? Country.values()[random.nextInt(4)] : here;
        Realm.Place place = realm.wild(country, random);
        if (roll < 0.75F) {
            someone.go(Task.HEADING, new Realm.Place(place.x(), place.z(), "work.minesla." + random.nextInt(WORKS)));
        } else {
            someone.go(Task.EXPLORING, new Realm.Place(place.x(), place.z(), "walk.minesla." + random.nextInt(WALKS)));
        }
    }

    // Procurados

    public void pass(Outlaw outlaw, int ticks) {
        Journeyer someone = data.outlaws.get(outlaw);
        someone.health = Math.min(1, someone.health + ticks / (float) DAY);
        for (int turn = 0; ticks > 0 && turn < 1000; turn++) {
            if (someone.task.isMoving()) {
                ticks -= someone.walk(ticks, realm);
                if (someone.distance() < 1) {
                    hide(outlaw);
                }
            } else {
                int used = Math.min(ticks, Math.max(1, someone.left));
                someone.left -= used;
                ticks -= used;
                if (someone.left <= 0) {
                    move(outlaw);
                }
            }
        }
    }

    void hide(Outlaw outlaw) {
        Journeyer someone = data.outlaws.get(outlaw);
        someone.stay(Task.HIDING, 5000 + random.nextInt(7000));
        if (random.nextInt(4) == 0) {
            data.tell(today.getAsLong(), "robbery." + random.nextInt(4), outlaw.fullName, "#" + realm.guild(someone.x, someone.z).name());
        }
        data.setDirty();
    }

    /** Levanta acampamento. Quem estava preso escapa. */
    void move(Outlaw outlaw) {
        Journeyer someone = data.outlaws.get(outlaw);
        Realm.Place next = realm.wild(outlaw.home, random);
        if (someone.task == Task.JAILED) {
            someone.x = next.x();
            someone.z = next.z();
            someone.health = 1;
            someone.stay(Task.HIDING, 5000);
            data.tell(today.getAsLong(), "escaped", outlaw.fullName, "#country.minesla." + outlaw.home.id());
        } else {
            someone.go(Task.HEADING, next);
        }
        data.setDirty();
    }

    public void jail(Outlaw outlaw, String captor) {
        data.outlaws.get(outlaw).stay(Task.JAILED, JAILED_DAYS * DAY);
        data.tell(today.getAsLong(), "captured", outlaw.fullName, captor);
    }
}

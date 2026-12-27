package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Uma música curta e original por reino, tocada com os sons dos blocos de nota. Cada letra é uma nota, de {@code a} (a mais grave) a
 * {@code y}, em semitons; o ponto é uma pausa.
 */
final class Songs {
    /**
     * @param step   ticks de cada nota
     * @param melody partes de 16 notas
     * @param bass   uma nota a cada quatro da melodia
     * @param drums  {@code x} bumbo, {@code o} caixa, {@code -} chimbal
     */
    private record Song(int step, Holder<SoundEvent> voice, Holder<SoundEvent> deep, List<String> melody, List<String> bass, String drums) {}

    private static final Map<Country, Song> ALL = new EnumMap<>(Country.class);

    static {
        String[] north = {"m.o.p.t.r.p.o.p.", "m.o.p.t.w.t.r...", "k.m.o.r.p.o.m.k.", "m.o.p.o.m......."};
        ALL.put(Country.NEVARIA, new Song(3, SoundEvents.NOTE_BLOCK_BELL, SoundEvents.NOTE_BLOCK_BASS, List.of(north), List.of("maha", "mahh", "kfkf", "mhmm"), "x.-.o.-.x.-.o.--"));
        String[] storm = {"h.lho.lhq.o.l.h.", "j.mjq.mjt.q.o.m.", "h.lho.lht.v.t.q.", "o.q.o.l.h...h..."};
        ALL.put(Country.TROVALIA, new Song(2, SoundEvents.NOTE_BLOCK_BANJO, SoundEvents.NOTE_BLOCK_BASS, List.of(storm), List.of("hoho", "jqjq", "hoho", "jqhh"), "x-o-x-o-x-o-x-oo"));
        String[] sun = {"g.hkl.k.h.g.h...", "l.nol.k.h.k.l...", "o.p.o.l.k.h.k.l.", "k.h.g.h.g......."};
        ALL.put(Country.SOLARIA, new Song(3, SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_DIDGERIDOO, List.of(sun), List.of("gggn", "gglg", "hhkg", "hhgg"), "x--ox-o-x--ox-oo"));
        String[] shade = {"e.h.l...k.h.e...", "e.h.m...l.k.h...", "q.p.m.l.h.l.k.h.", "e.h.g.d.e......."};
        ALL.put(Country.UMBRALIA, new Song(4, SoundEvents.NOTE_BLOCK_XYLOPHONE, SoundEvents.NOTE_BLOCK_GUITAR, List.of(shade), List.of("elel", "ehhe", "mlhh", "edee"), "x...o...x.x.o..-"));
        String[] cinder = {"f.f.i.f.k.i.f.d.", "f.f.i.k.m.k.i.k.", "r.p.m.k.m.k.i.f.", "d.f.i.d.f.f.f..."};
        ALL.put(Country.CINDARIA, new Song(3, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE, SoundEvents.NOTE_BLOCK_DIDGERIDOO, List.of(cinder), List.of("ffdf", "ffik", "kkif", "ddff"), "x.o.x.o.xxo.x.oo"));
        String[] star = {"h...o...m.l.j...", "h...o...q.t.v...", "x.v.t.q.o.q.t...", "o.m.l.j.h......."};
        ALL.put(Country.ESTELARIA, new Song(4, SoundEvents.NOTE_BLOCK_CHIME, SoundEvents.NOTE_BLOCK_HARP, List.of(star), List.of("hoqo", "hoqo", "jqjq", "jqhh"), "x.....-.o.....-."));
    }

    private Songs() {}

    static void play(ServerLevel level, Country country, Vec3 at, int time) {
        Song song = ALL.get(country);
        if (time % song.step != 0) {
            return;
        }
        int note = time / song.step;
        // Cada parte toca duas vezes; na segunda, com uma voz mais aguda por cima.
        int part = note / 32 % song.melody.size();
        boolean again = note / 16 % 2 == 1;
        int beat = note % 16;
        char lead = song.melody.get(part).charAt(beat);
        sound(level, at, song.voice, lead, 1.6F);
        if (again) {
            sound(level, at, SoundEvents.NOTE_BLOCK_HARP, lead, 0.8F);
        }
        if (beat % 4 == 0) {
            sound(level, at, song.deep, song.bass.get(part).charAt(beat / 4), 1.6F);
        }
        switch (song.drums.charAt(beat)) {
            case 'x' -> sound(level, at, SoundEvents.NOTE_BLOCK_BASEDRUM, 'm', 1.2F);
            case 'o' -> sound(level, at, SoundEvents.NOTE_BLOCK_SNARE, 'm', 0.8F);
            case '-' -> sound(level, at, SoundEvents.NOTE_BLOCK_HAT, 'm', 0.6F);
            default -> { }
        }
    }

    private static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, char note, float volume) {
        if (note != '.') {
            level.playSeededSound(null, at.x, at.y + 1, at.z, sound, SoundSource.RECORDS, volume, (float) Math.pow(2, (note - 'a' - 12) / 12.0), 0);
        }
    }
}

package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.util.RandomSource;

/** Nomes próprios, um jeito para cada país. As aparências pares podem ter barba e usam os nomes de posição ímpar. */
public final class Names {
    private static final String[][] FIRST = {
            {"Astrid", "Bjorn", "Sigrid", "Leif", "Freya", "Ulf", "Ingrid", "Ivar", "Helga", "Torsten", "Runa", "Sven", "Liv", "Erik", "Ylva", "Gunnar",
                    "Dagny", "Haldor", "Tove", "Ragnar", "Signe", "Orm", "Eira", "Knut", "Solveig", "Vidar", "Thora", "Aksel", "Brynja", "Hakon"},
            {"Berta", "Osvaldo", "Greta", "Ferro", "Hilda", "Bruno", "Odila", "Conrado", "Marta", "Tibor", "Elga", "Dimas", "Runhild", "Otto", "Petra", "Gastão",
                    "Zelda", "Magno", "Irma", "Rufo", "Tilda", "Baldur", "Norma", "Hugo", "Adela", "Klaus", "Vera", "Ernesto", "Lotte", "Anselmo"},
            {"Amira", "Samir", "Leila", "Omar", "Nadia", "Karim", "Safira", "Rashid", "Yasmin", "Tariq", "Dalila", "Hakim", "Samara", "Nasser", "Zaira", "Jamal",
                    "Aisha", "Farid", "Soraya", "Malik", "Inaya", "Zayd", "Layla", "Idris", "Mina", "Bashir", "Nura", "Salim", "Hana", "Yusuf"},
            {"Selene", "Corvo", "Lilith", "Mordan", "Nyx", "Vesper", "Isolda", "Dorian", "Morgana", "Silas", "Ravena", "Lucian", "Hester", "Ambros", "Elvira",
                    "Balthus", "Ondina", "Cassius", "Sibila", "Edgar", "Lenora", "Viktor", "Mirela", "Osric", "Perpétua", "Radu", "Zora", "Emil", "Ofélia", "Igor"},
            {"Ígnea", "Ragnor", "Brasa", "Vulkan", "Carmina", "Durgan", "Escarlate", "Forjo", "Cínzia", "Mordrek", "Faísca", "Torvald", "Pira", "Kragan", "Ruina",
                    "Basalto", "Fúlvia", "Braz", "Ardena", "Gromm", "Calida", "Ferrão", "Rubina", "Igneo", "Tália", "Drago", "Fornalha", "Caldo", "Sálvia", "Hefesto"},
            {"Lyra", "Altair", "Vega", "Órion", "Celeste", "Rigel", "Estela", "Sírius", "Aurora", "Cosmo", "Andrômeda", "Castor", "Mira", "Pólux", "Electra", "Leônidas",
                    "Alcione", "Ícaro", "Cassiopeia", "Deneb", "Halley", "Argo", "Spica", "Zênite", "Nova", "Perseu", "Astra", "Caelum", "Selênia", "Arturo"}};
    private static final String[][] LAST = {
            {"Neveforte", "Pinhobravo", "Geleira", "Lobocinza", "Barbagelo", "Ventonorte", "Pedrafria", "Ursoalto", "Nevoalta", "Fogobrando",
                    "Machadazul", "Montebranco", "Chifredouro", "Gelofino", "Aurora", "Rioquieto", "Peleclara", "Lanternal", "Trenobom", "Invernal"},
            {"Martelouro", "Pedraviva", "Ferrugem", "Bigorna", "Carvalhal", "Minafunda", "Penhasco", "Ouropreto", "Forjalta", "Granito",
                    "Trovoada", "Barbaruiva", "Cinzel", "Rochedo", "Picareta", "Bronzeado", "Fundição", "Montalto", "Lascapedra", "Faísca"},
            {"Areiadourada", "Solnascente", "Palmeiral", "Ventoquente", "Dunalta", "Oásis", "Luzclara", "Escaravelho", "Canelal", "Âmbar",
                    "Miragem", "Falcão", "Sedafina", "Pratazul", "Turquesa", "Caravana", "Estrelasul", "Mirra", "Açafrão", "Tâmara"},
            {"Luanova", "Corvonegro", "Sombralta", "Brumal", "Espinheiro", "Velafria", "Noitefunda", "Cinzaprata", "Roxanoite", "Olhodelua",
                    "Teiafina", "Cripta", "Murmúrio", "Névoa", "Crepúsculo", "Salgueiro", "Morcegal", "Lamúria", "Vinhanegra", "Penumbra"},
            {"Martelobrasa", "Cinzaviva", "Magmar", "Pedranegra", "Ferrorrubro", "Aço-Quente", "Carvoeiro", "Labareda", "Fornalheiro", "Tiçãozal",
                    "Braseiro", "Bigornal", "Fuligem", "Lavaclara", "Escória", "Chamalta", "Obsidiana", "Rubrassol", "Punhodaço", "Temperado"},
            {"Poeiradestrela", "Luzdistante", "Cometa", "Véudenoite", "Constelar", "Meia-Lua", "Nebulosa", "Órbita", "Astrolábio", "Eclipsal",
                    "Horizonte", "Lumefrio", "Céufundo", "Meteoro", "Solstício", "Clarestela", "Vazio-Calmo", "Prisma", "Equinócio", "Sidéreo"}};

    private static final String[] RULERS = {"Rainha Isolda", "Rei Bastião", "Rei Azir", "Rainha Morgana", "Rainha Rubra", "Rei Orin"};

    private Names() {}

    public static String ruler(Country country) {
        return RULERS[country.ordinal()];
    }

    public static String pick(Country country, int look, RandomSource random) {
        String[] first = FIRST[country.ordinal()];
        String[] last = LAST[country.ordinal()];
        return first[random.nextInt(first.length / 2) * 2 + 1 - look % 2] + " " + last[random.nextInt(last.length)];
    }
}

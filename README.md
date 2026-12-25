# Minesla RPG

Mod de RPG para Minecraft Java 1.21.1 com NeoForge. Em desenvolvimento: a fase 1 (status e níveis) está em teste.

## Instalar

1. Instale o Minecraft Java 1.21.1 e o [NeoForge](https://neoforged.net/) 21.1.200 ou mais novo, da linha 21.1.
2. Coloque o `.jar` do mod na pasta `mods` (no Windows, `%appdata%\.minecraft\mods`).
3. Abra o perfil NeoForge no launcher. Em multiplayer, o servidor também precisa do mod.

## O que já existe

- O jogador começa com 5 corações.
- Seis atributos: Força, Defesa, Destreza, Vida, Magia e Vigor. Magia e Vigor passam a ter uso nas próximas fases.
- XP de RPG ao matar mobs e minerar minérios, até o nível 300, com 2 pontos por nível.
- Cada atributo vai até 150 pontos. No máximo: +500% de dano, velocidade de ataque, resistência, mana, poder
  mágico e energia, e +60 corações (6 barras).
- Tela de status na tecla `K`. Segure `Shift` ao clicar para mudar 10 pontos de uma vez.
- Orbe do Esquecimento, que devolve todos os pontos gastos.

## Comandos de administrador

| Comando | Efeito |
| --- | --- |
| `/minesla xp <jogadores> <valor>` | Dá XP |
| `/minesla pontos <jogadores> <valor>` | Dá pontos extras |
| `/minesla nivel <jogadores> <valor>` | Define o nível |
| `/minesla redefinir <jogadores>` | Volta ao início |

## Compilar

`./gradlew build` com Java 21. O arquivo sai em `build/libs/`.

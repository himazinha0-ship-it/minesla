# Minesla RPG

Mod de RPG para Minecraft Java 1.21.1 com NeoForge. Em desenvolvimento: as fases 1 (status e níveis) e 2 (combate) estão em teste.

## Instalar

1. Instale o Minecraft Java 1.21.1 e o [NeoForge](https://neoforged.net/) 21.1.200 ou mais novo, da linha 21.1.
2. Coloque o `.jar` do mod na pasta `mods` (no Windows, `%appdata%\.minecraft\mods`).
3. Abra o perfil NeoForge no launcher. Em multiplayer, o servidor também precisa do mod.

## O que já existe

- O jogador começa com 5 corações.
- Seis atributos: Força, Defesa, Destreza, Vida, Magia e Vigor. Magia passa a ter uso na fase 3.
- XP de RPG ao matar mobs e minerar minérios, até o nível 300, com 2 pontos por nível.
- Cada atributo vai até 150 pontos. No máximo: +500% de dano, velocidade de ataque, resistência, mana, poder
  mágico e energia, e +60 corações (6 barras).
- Tela de status na tecla `K`. Segure `Shift` ao clicar para mudar 10 pontos de uma vez.
- Orbe do Esquecimento, que devolve todos os pontos gastos.

## Combate

| Ação | Tecla | Energia | Efeito |
| --- | --- | --- | --- |
| Rolar | `Alt esquerdo` | 25 | Rola na direção do movimento, com um instante sem levar dano |
| Parry | `V` | 15 | Na hora certa, anula o golpe, devolve a energia e atordoa. Atrasado, corta o dano pela metade |
| Habilidade | `R` | 40 a 50 | Usa a habilidade da arma na mão principal |
| Mão secundária | Botão direito | 0 | Com uma espada ou machado em cada mão, ataca com a segunda arma |

| Arma | Habilidade | Recarga |
| --- | --- | --- |
| Espada | Redemoinho: três giros que acertam tudo em volta | 6 s |
| Machado | Quebra-Terra: salta e racha o chão, jogando inimigos e blocos para cima | 10 s |
| Tridente | Investida da Tempestade: avança perfurando e termina em uma descarga | 8 s |

- As teclas podem ser trocadas em Opções > Controles.
- `/gamerule mineslaSkillsBreakBlocks false` impede as habilidades de quebrar blocos. Baús, minérios e blocos muito
  duros nunca quebram.
- O tremor da câmera pode ser reduzido ou desligado em `config/minesla-client.toml`.

## Comandos de administrador

| Comando | Efeito |
| --- | --- |
| `/minesla xp <jogadores> <valor>` | Dá XP |
| `/minesla pontos <jogadores> <valor>` | Dá pontos extras |
| `/minesla nivel <jogadores> <valor>` | Define o nível |
| `/minesla redefinir <jogadores>` | Volta ao início |

## Compilar

`./gradlew build` com Java 21. O arquivo sai em `build/libs/`.

# Minesla RPG

Mod de RPG para Minecraft Java 1.21.1 com NeoForge. Em desenvolvimento: as fases 1 (status e níveis), 2 (combate), 3 (itens e magias) e 4 (dungeons e bosses)
estão em teste.

## Instalar

1. Instale o Minecraft Java 1.21.1 e o [NeoForge](https://neoforged.net/) 21.1.200 ou mais novo, da linha 21.1.
2. Coloque o `.jar` do mod na pasta `mods` (no Windows, `%appdata%\.minecraft\mods`).
3. Abra o perfil NeoForge no launcher. Em multiplayer, o servidor também precisa do mod.

## O que já existe

- O jogador começa com 5 corações.
- Seis atributos: Força, Defesa, Destreza, Vida, Magia e Vigor. Magia aumenta a mana e o poder dos cajados.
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
| Mão secundária | Botão direito | 0 | Com uma arma de uma mão em cada mão, ataca com a segunda arma |

| Arma | Habilidade | Recarga |
| --- | --- | --- |
| Espada | Redemoinho: três giros que acertam tudo em volta | 6 s |
| Adaga | Golpe das Sombras: aparece nas costas do alvo e acerta um crítico | 5 s |
| Katana | Corte Relâmpago: atravessa os inimigos cortando todos | 6 s |
| Machado de Guerra | Racha-Chão: abre o chão em linha reta | 9 s |
| Martelo | Terremoto: impacto enorme que quebra blocos e atordoa | 12 s |
| Espada Gigante | Onda Cortante: golpe carregado que lança uma onda de energia | 9 s |
| Lança | Empalar: corre com a lança, arrasta e arremessa | 7 s |
| Foice | Colheita: puxa os inimigos, corta e recupera vida | 8 s |
| Machado | Quebra-Terra: salta e racha o chão, jogando inimigos e blocos para cima | 10 s |
| Tridente | Investida da Tempestade: avança perfurando e termina em uma descarga | 8 s |

- As teclas podem ser trocadas em Opções > Controles.
- `/gamerule mineslaSkillsBreakBlocks false` impede as habilidades e magias de quebrar blocos. Baús, minérios e blocos muito
  duros nunca quebram.
- O tremor da câmera pode ser reduzido ou desligado em `config/minesla-client.toml`.

## Minérios

| Dimensão | Minérios | Picareta mínima |
| --- | --- | --- |
| Overworld | Mithril (abaixo de Y 24), Cristal de Mana (abaixo de Y 48) | Ferro |
| Overworld | Oricalco (abaixo de Y 0) | Diamante |
| Nether | Sangrita, Cristal de Brasa e, mais raro, Infernita (Y 8 a 40) | Diamante |
| End | Astralita, Cristal Estelar e, mais rara, Vazionita | Diamante |

Metais fazem armas, ferramentas e armaduras. Cristais fazem armaduras e melhoram cajados.
Do mais fraco ao mais forte: Mithril, Oricalco, Sangrita, Infernita, Astralita, Vazionita.

## Receitas

`M` é a barra do metal, `/` é um graveto e `.` é um espaço vazio. O livro de receitas mostra todas ao pegar o material.

| Espada | Adaga | Katana | Machado de Guerra | Martelo | Espada Gigante | Lança | Foice |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `M` | `M` | `..M` | `MMM` | `MMM` | `.MM` | `..M` | `MMM` |
| `M` | `/` | `.M.` | `M/M` | `MMM` | `.MM` | `./.` | `../` |
| `/` | | `/..` | `./.` | `./.` | `/..` | `/..` | `./.` |

- **Armaduras:** a forma normal do jogo, com um núcleo em um dos espaços vazios (no peitoral e nas botas, em cima no
  meio; no elmo e nas calças, embaixo do meio da primeira linha).
  - Núcleo de Guerra (4 barras de ferro em volta de um bloco de redstone): mais defesa, dano e energia.
  - Núcleo Arcano (4 fragmentos de ametista em volta de um bloco de lápis-lazúli): mais mana, poder e regeneração.
- **Trocar o foco:** na mesa de ferraria, peça pronta mais o outro núcleo, sem molde. Encantamentos e desgaste ficam.
- Vestir as 4 peças do mesmo minério e foco dá um bônus, escrito na descrição da peça.
- **Cajado do Aprendiz:** 2 gravetos na diagonal, 2 fragmentos de ametista e o item da escola em cima no meio e à direita.
  Fogo usa blocos de carvão; Gelo, blocos de neve; Raio, blocos de cobre; Vazio, pérolas do End.
- **Níveis seguintes:** o cajado anterior no centro, 2 cristais e 2 itens da escola (vara de blaze, gelo azul, para-raios
  ou olho do End). Adepto usa Cristal de Mana; Mestre, de Brasa; Arquimago, Estelar.

## Magias

Botão direito conjura. Segure `G` para abrir a roda e solte sobre a magia, ou agache e gire a roda do mouse.
A mana volta sozinha, do zero ao máximo em 30 s.

| Cajado | Magias | Poder | Fogo | Gelo | Raio | Vazio |
| --- | --- | --- | --- | --- | --- | --- |
| Aprendiz | 2 | 100% | Bola de Fogo, Passo Flamejante | Estilhaço, Chão Congelado | Faísca, Investida Trovejante | Esfera do Vazio, Teleporte |
| Adepto | 4 | 140% | Muralha de Chamas, Lança Ígnea | Escudo Glacial, Prisão de Gelo | Corrente de Raios, Campo Estático | Atração, Drenar Vida |
| Mestre | 5 | 190% | Erupção | Nevasca | Tempestade | Fenda |
| Arquimago | 6 | 250% | Meteoro | Avalanche | Julgamento | Buraco Negro |

## Dungeons e bosses

As dungeons aparecem sozinhas em terreno novo. Em um mundo antigo, é preciso andar até regiões ainda não exploradas. As salas
mudam a cada vez.

| Dungeon | Onde | Boss | Armas que ele usa e solta |
| --- | --- | --- | --- |
| `forgotten_crypt`: Cripta Esquecida | Overworld, no subsolo, com uma entrada de pedra na superfície | Rei Sepulcral | Ruína do Rei (espadão) |
| `arcane_tower`: Torre Arcana | Overworld, em montanhas e colinas | Arquimago Corrompido | Olho do Arquimago (cajado) e Lâmina Arcana |
| `infernal_forge`: Forja Infernal | Nether | Colosso de Magma | Coração da Forja (marreta) |
| `cathedral_of_ashes`: Catedral das Cinzas | Nether, no vale das almas e na floresta distorcida | Sacerdotisa das Cinzas | Ceifadora de Cinzas (foice) e Adaga do Ritual |
| `void_sanctuary`: Santuário do Vazio | Ilhas externas do End | Guardião do Vazio | Lança do Horizonte e Fragmento do Vazio |
| `broken_observatory`: Observatório Partido | Ilhas externas do End | Serpente Astral | Presas Astrais (o par) |

- A luta começa quando alguém entra na sala do altar. A sala se fecha, e nada dentro dela quebra até o fim. Se todos morrerem ou saírem, ela
  reabre e o boss volta com a vida cheia.
- Com metade da vida, o boss ruge e ganha golpes novos. O círculo no chão mostra onde o próximo golpe cai.
- Os bosses acompanham o nível dos jogadores e ficam mais resistentes a cada jogador a mais.
- Um boss com duas armas solta uma delas ou, em cerca de um terço das vezes, as duas. Para lutar de novo, use um Núcleo Arcano no
  altar apagado.

| Arma | Habilidade (`R`) |
| --- | --- |
| Ruína do Rei | Ruína: lança os inimigos e ergue uma fileira de lápides |
| Olho do Arquimago | Olhar Arcano: orbes das quatro escolas perseguem o alvo. Também conjura as 6 magias do Vazio |
| Lâmina Arcana | Lâmina Voadora: voa até o alvo e volta para a mão |
| Coração da Forja | Coração Partido: o impacto abre três fendas de lava |
| Ceifadora de Cinzas | Ceifa Ardente: arco largo que deixa cinzas queimando |
| Adaga do Ritual | Pacto de Sangue: gasta 15% da vida e dá +40% de dano por 12 s |
| Lança do Horizonte | Além do Horizonte: leva você até onde a lança cair |
| Fragmento do Vazio | Rasgo no Ar: abre uma fenda que suga os inimigos |
| Presa Astral | Bote Estelar: seis golpes rápidos que envenenam com luz |

Há também 6 ruínas menores, com baús e mobs: `ruined_shrine` e `lost_camp` (Overworld), `cracked_obelisk` e `ash_outpost` (Nether),
`broken_gate` e `crystal_garden` (End).

Para testar: `/locate structure minesla:forgotten_crypt` acha a mais próxima, e os ovos dos bosses estão na aba criativa do mod.

## Comandos de administrador

| Comando | Efeito |
| --- | --- |
| `/minesla xp <jogadores> <valor>` | Dá XP |
| `/minesla pontos <jogadores> <valor>` | Dá pontos extras |
| `/minesla nivel <jogadores> <valor>` | Define o nível |
| `/minesla redefinir <jogadores>` | Volta ao início |

## Compilar

`./gradlew build` com Java 21. O arquivo sai em `build/libs/`.
